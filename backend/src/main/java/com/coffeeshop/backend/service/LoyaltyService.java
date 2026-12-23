package com.coffeeshop.backend.service;

import com.coffeeshop.backend.util.VietnamTime;

import com.coffeeshop.backend.config.LoyaltyProperties;
import com.coffeeshop.backend.dto.*;
import com.coffeeshop.backend.entity.*;
import com.coffeeshop.backend.repository.*;
import com.coffeeshop.backend.util.PageableFactory;
import com.coffeeshop.backend.util.TimestampMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class LoyaltyService {
    private static final String SEED = "SEED";
    private final UserRepository users;
    private final TierRepository tiers;
    private final BeanTransactionRepository transactions;
    private final TierHistoryRepository tierHistory;
    private final LoyaltyProperties properties;
    private NotificationService notifications;
    @PersistenceContext
    private EntityManager entityManager;

    public LoyaltyService(UserRepository users, TierRepository tiers, BeanTransactionRepository transactions,
                          TierHistoryRepository tierHistory, LoyaltyProperties properties) {
        this.users = users; this.tiers = tiers; this.transactions = transactions;
        this.tierHistory = tierHistory; this.properties = properties;
    }
    @org.springframework.beans.factory.annotation.Autowired
    public LoyaltyService(UserRepository users, TierRepository tiers, BeanTransactionRepository transactions,
                          TierHistoryRepository tierHistory, LoyaltyProperties properties, NotificationService notifications) {
        this(users,tiers,transactions,tierHistory,properties);this.notifications=notifications;
    }

    @Transactional(readOnly = true)
    public MembershipResponse myMembership(Authentication authentication) {
        User user = currentUser(authentication);
        Tier current = tiers.findByCodeIgnoreCase(user.getTier()).orElseGet(() -> defaultTier());
        List<Tier> active = tiers.findAllByAvailableTrueOrderBySortOrderAsc();
        Tier next = active.stream().filter(t -> t.getSortOrder() > current.getSortOrder()).findFirst().orElse(null);
        long qualifying = safe(user.getTierQualifyingBeans());
        long beansToNext = next == null ? 0 : Math.max(0, next.getMinBeans() - qualifying);
        BigDecimal progress = next == null ? BigDecimal.ONE : progress(current.getMinBeans(), next.getMinBeans(), qualifying);
        return new MembershipResponse(user.getMemberCode(), "MM:" + user.getMemberCode(), safe(user.getBeanBalance()),
                qualifying, current.getCode(), current.getName(), next == null ? null : next.getCode(),
                next == null ? null : next.getName(), beansToNext, progress, user.getTierSince(), benefits(current));
    }

    @Transactional(readOnly = true)
    public Page<BeanTransactionResponse> myHistory(Authentication authentication, Integer page, Integer size) {
        User user = currentUser(authentication);
        Pageable pageable = PageableFactory.create(page, size, "createdAt", "desc", Set.of("createdAt", "id", "amount"));
        return transactions.findByUser_IdOrderByCreatedAtDescIdDesc(user.getId(), pageable).map(this::response);
    }

    @Transactional(readOnly = true)
    public List<TierResponse> publicTiers() { return tiers.findAllByAvailableTrueOrderBySortOrderAsc().stream().map(this::response).toList(); }

    @Transactional(readOnly = true)
    public Page<AdminMemberResponse> adminMembers(Authentication authentication, String search, String tier,
                                                  Integer page, Integer size, String sortBy, String direction) {
        requireAdmin(authentication);
        String normalizedSearch = normalizeSearch(search);
        String normalizedTier = tier == null || tier.isBlank() ? null : tier.trim().toUpperCase(Locale.ROOT);
        if (normalizedTier != null && tiers.findByCodeIgnoreCase(normalizedTier).isEmpty()) throw bad("Tier is invalid");
        Pageable pageable = PageableFactory.create(page, size, sortBy, direction,
                Set.of("id", "name", "email", "memberCode", "tierSince", "beanBalance", "tierQualifyingBeans", "createdAt"));
        return users.searchMembers(normalizedSearch, normalizedTier, pageable).map(this::adminResponse);
    }

    @Transactional(readOnly = true)
    public AdminMemberResponse adminMember(Authentication authentication, String memberCode) {
        requireAdmin(authentication);
        return adminResponse(findMember(memberCode));
    }

    @Transactional(readOnly = true)
    public AdminMemberResponse resolveMemberQr(Authentication authentication, String qrContent) {
        requireAdmin(authentication);
        if (qrContent == null || !qrContent.trim().matches("MM:MM[A-Fa-f0-9]{12}")) throw bad("Member QR is invalid");
        return adminResponse(findMember(qrContent.trim().substring(3)));
    }

    @Transactional(readOnly = true)
    public Page<BeanTransactionResponse> adminHistory(Authentication authentication, String memberCode,
                                                      Integer page, Integer size) {
        requireAdmin(authentication);
        User user = findMember(memberCode);
        Pageable pageable = PageableFactory.create(page, size, "createdAt", "desc", Set.of("createdAt", "id", "amount"));
        return transactions.findByUser_IdOrderByCreatedAtDescIdDesc(user.getId(), pageable).map(this::response);
    }

    @Transactional
    public BeanTransactionResponse adjust(Authentication authentication, String memberCode, long amount,
                                          String reason, String idempotencyKey) {
        requireAdmin(authentication);
        if (amount == 0) throw bad("Adjustment amount cannot be zero");
        if (reason == null || reason.isBlank() || reason.trim().length() > 500) throw bad("A reason of 1 to 500 characters is required");
        String key = normalizeKey(idempotencyKey);
        User found = findMember(memberCode);
        User user = lockUser(found.getId());
        BeanTransaction prior = transactions.findByUser_IdAndIdempotencyKey(user.getId(), key).orElse(null);
        if (prior != null) {
            if (prior.getType() != BeanTransactionType.ADJUST || !prior.getAmount().equals(amount)
                    || !Objects.equals(prior.getNote(), reason.trim())) throw conflict("Idempotency key was used for a different transaction");
            return response(prior);
        }
        long before = safe(user.getBeanBalance());
        long after = addExact(before, amount);
        if (after < 0) throw bad("Adjustment cannot make bean balance negative");
        user.setBeanBalance(after);
        users.saveAndFlush(user);
        BeanTransaction tx = new BeanTransaction(null, user, null, amount, after, BeanTransactionType.ADJUST,
                key, reason.trim(), authentication.getName(), key, null);
        return response(transactions.saveAndFlush(tx));
    }

    /** Called within the same transaction as the PENDING/active -> COMPLETED order transition. */
    @Transactional
    public long earnIfEligible(Order order, String actor) {
        if (order == null || !"COMPLETED".equals(order.getStatus()) || !"PAID".equalsIgnoreCase(order.getPaymentStatus())) {
            if (order != null) order.setBeansEarned(0L);
            return 0;
        }
        User user = lockUser(order.getUser().getId());
        String key = "EARN:ORDER:" + order.getId();
        BeanTransaction prior = transactions.findByUser_IdAndIdempotencyKey(user.getId(), key).orElse(null);
        if (prior != null) {
            if (prior.getType() != BeanTransactionType.EARN || prior.getOrder() == null
                    || !prior.getOrder().getId().equals(order.getId())) throw conflict("Order earning key is already used by another ledger operation");
            order.setBeansEarned(Math.max(0L, prior.getAmount())); return Math.max(0L, prior.getAmount());
        }

        Tier current = tiers.findByCodeIgnoreCase(user.getTier()).orElseGet(this::defaultTier);
        BigDecimal merchandiseDiscount = "FREESHIP".equalsIgnoreCase(order.getVoucherType()) ? BigDecimal.ZERO : safeMoney(order.getDiscountAmount());
        BigDecimal eligibleSpend = safeMoney(order.getSubtotal()).subtract(merchandiseDiscount)
                .subtract(safeMoney(order.getTierDiscount())).max(BigDecimal.ZERO);
        BigDecimal rate = properties.getSpendPerBean();
        if (rate == null || rate.signum() <= 0) throw conflict("Loyalty spend-per-bean configuration is invalid");
        BigDecimal multiplier = current.getEarnMultiplier();
        if (multiplier == null || multiplier.signum() <= 0) throw conflict("Tier earn multiplier is invalid");
        long earned;
        try { earned = eligibleSpend.multiply(multiplier).divide(rate, 0, RoundingMode.FLOOR).longValueExact(); }
        catch (ArithmeticException ex) { throw conflict("Earned bean amount is outside supported range"); }
        order.setBeansEarned(earned);
        if (earned == 0) return 0;

        long balance = addExact(safe(user.getBeanBalance()), earned);
        long qualifying = addExact(safe(user.getTierQualifyingBeans()), earned);
        String previousTier = user.getTier() == null ? SEED : user.getTier();
        user.setBeanBalance(balance);
        user.setTierQualifyingBeans(qualifying);
        Tier promoted = highestEligibleTier(qualifying);
        LocalDateTime now = VietnamTime.now();
        if (promoted != null && promoted.getSortOrder() > current.getSortOrder()) {
            user.setTier(promoted.getCode());
            user.setTierSince(now);
            tierHistory.save(new TierHistory(null, user, previousTier, promoted.getCode(), "QUALIFYING_BEANS", now));
        }
        users.saveAndFlush(user);
        BeanTransaction tx = new BeanTransaction(null, user, order, earned, balance, BeanTransactionType.EARN,
                String.valueOf(order.getId()), "Earned on completed paid order", actorOrSystem(actor), key, null);
        transactions.saveAndFlush(tx);
        if(notifications!=null){
            notifications.create(user,"Nhận Hạt Mộc","Bạn nhận "+earned+" Hạt Mộc","BEANS","ORDER",String.valueOf(order.getId()),"BEANS:EARN:"+order.getId());
            if(promoted!=null&&promoted.getSortOrder()>current.getSortOrder())
                notifications.create(user,"Nâng hạng thành viên","Bạn đã nâng hạng lên "+promoted.getName(),"TIER","TIER",promoted.getCode(),"TIER:PROMOTE:"+user.getId()+":"+promoted.getCode());
        }
        return earned;
    }

    /** Review bonus affects spendable balance, but not purchase-based tier qualification. */
    @Transactional
    public long rewardOrderReview(Order order, String actor) {
        if (order == null || order.getId() == null) throw bad("Order is required for review reward");
        long amount = properties.getReviewRewardBeans();
        if (amount < 0) throw conflict("Review reward configuration cannot be negative");
        User user = lockUser(order.getUser().getId());
        String key = "EARN:REVIEW:ORDER:" + order.getId();
        BeanTransaction prior = transactions.findByUser_IdAndIdempotencyKey(user.getId(), key).orElse(null);
        if (prior != null) {
            if (prior.getType() != BeanTransactionType.EARN || prior.getOrder() == null
                    || !prior.getOrder().getId().equals(order.getId()))
                throw conflict("Review reward key is already used by another ledger operation");
            return Math.max(0L, prior.getAmount());
        }
        if (amount == 0) return 0;
        long balance = addExact(safe(user.getBeanBalance()), amount);
        user.setBeanBalance(balance);
        users.saveAndFlush(user);
        BeanTransaction tx = new BeanTransaction(null, user, order, amount, balance, BeanTransactionType.EARN,
                String.valueOf(order.getId()), "Earned for first valid order review", actorOrSystem(actor), key, null);
        transactions.saveAndFlush(tx);
        return amount;
    }

    /** Voucher-ready debit: it affects spendable balance only, never tier qualifying beans. */
    @Transactional
    public BeanTransactionResponse redeem(Long userId, long amount, String referenceId, String note,
                                          String actor, String idempotencyKey) {
        if (amount <= 0) throw bad("Redeem amount must be positive");
        if (referenceId == null || referenceId.isBlank()) throw bad("A voucher/reference id is required");
        String key = normalizeKey(idempotencyKey);
        User user = lockUser(userId);
        BeanTransaction prior = transactions.findByUser_IdAndIdempotencyKey(userId, key).orElse(null);
        if (prior != null) {
            if (prior.getType() != BeanTransactionType.REDEEM || prior.getAmount() != -amount
                    || !Objects.equals(prior.getReferenceId(), referenceId) || !Objects.equals(prior.getNote(), trimNote(note)))
                throw conflict("Idempotency key was used for a different transaction");
            return response(prior);
        }
        long before = safe(user.getBeanBalance());
        if (amount > before) throw conflict("Bean balance is insufficient");
        long after = before - amount;
        user.setBeanBalance(after); users.saveAndFlush(user);
        return response(transactions.saveAndFlush(new BeanTransaction(null, user, null, -amount, after,
                BeanTransactionType.REDEEM, referenceId, trimNote(note), actorOrSystem(actor), key, null)));
    }

    /** Refund policy: reverse qualifying beans in full; debit only remaining spendable balance, never below zero. */
    @Transactional
    public Optional<BeanTransactionResponse> reverseOrderEarn(Order order, String reason, String actor) {
        if (order == null) return Optional.empty();
        User user = lockUser(order.getUser().getId());
        String key = "REVERSAL:ORDER:" + order.getId();
        BeanTransaction prior = transactions.findByUser_IdAndIdempotencyKey(user.getId(), key).orElse(null);
        if (prior != null) {
            if (prior.getType() != BeanTransactionType.REVERSAL || prior.getOrder() == null
                    || !prior.getOrder().getId().equals(order.getId())) throw conflict("Order reversal key is already used by another ledger operation");
            return Optional.of(response(prior));
        }
        BeanTransaction earn = transactions.findByOrder_IdAndType(order.getId(), BeanTransactionType.EARN).orElse(null);
        if (earn == null) return Optional.empty();
        long originallyEarned = Math.max(0, earn.getAmount());
        long removed = Math.min(originallyEarned, safe(user.getBeanBalance()));
        long after = safe(user.getBeanBalance()) - removed;
        user.setBeanBalance(after);
        user.setTierQualifyingBeans(Math.max(0, safe(user.getTierQualifyingBeans()) - originallyEarned));
        users.saveAndFlush(user);
        String policyNote = trimNote(reason);
        if (removed < originallyEarned) {
            String shortfall = "Unspent reversal shortfall " + (originallyEarned - removed) + " beans was not debited to avoid a negative balance.";
            policyNote = policyNote == null ? shortfall : policyNote + "; " + shortfall;
        }
        return Optional.of(response(transactions.saveAndFlush(new BeanTransaction(null, user, order, -removed, after,
                BeanTransactionType.REVERSAL, String.valueOf(order.getId()), policyNote, actorOrSystem(actor), key, null))));
    }

    @Transactional(readOnly = true)
    public List<TierResponse> adminTiers(Authentication authentication) {
        requireAdmin(authentication); return tiers.findAllByOrderBySortOrderAsc().stream().map(this::response).toList();
    }

    @Transactional
    public TierResponse updateTier(Authentication authentication, Long id, TierUpdateRequest request) {
        requireAdmin(authentication);
        if (request == null) throw bad("Tier body is required");
        Tier tier = tiers.findById(id).orElseThrow(() -> notFound("Tier not found"));
        if (SEED.equals(tier.getCode()) && (!request.available() || request.minBeans() != 0))
            throw bad("SEED must remain available with a zero threshold");
        for (Tier other : tiers.findAll()) {
            if (!other.getId().equals(id) && other.getMinBeans().equals(request.minBeans())) throw conflict("Tier thresholds must be unique");
            if (other.getSortOrder() < tier.getSortOrder() && other.getMinBeans() >= request.minBeans()) throw bad("Tier thresholds must increase with sort order");
            if (other.getSortOrder() > tier.getSortOrder() && other.getMinBeans() <= request.minBeans()) throw bad("Tier thresholds must increase with sort order");
        }
        tier.setName(request.name().trim()); tier.setMinBeans(request.minBeans()); tier.setKeepBeans(request.keepBeans());
        tier.setEarnMultiplier(request.earnMultiplier().setScale(4, RoundingMode.HALF_UP));
        tier.setDiscountPercent(request.discountPercent().setScale(2, RoundingMode.HALF_UP));
        tier.setFreeShipPerMonth(request.freeShipPerMonth()); tier.setDescription(trimNote(request.description())); tier.setAvailable(request.available());
        return response(tiers.saveAndFlush(tier));
    }

    private Tier highestEligibleTier(long qualifying) {
        return tiers.findAllByAvailableTrueOrderBySortOrderAsc().stream().filter(t -> qualifying >= t.getMinBeans())
                .max(Comparator.comparing(Tier::getSortOrder)).orElse(null);
    }
    private Tier defaultTier() {
        return tiers.findByCodeIgnoreCase(SEED).orElseThrow(() -> conflict("Default SEED tier is not configured"));
    }
    private User currentUser(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        return users.findByEmail(auth.getName()).orElseThrow(() -> notFound("User not found"));
    }
    private User findMember(String code) {
        if (code == null || code.isBlank()) throw bad("Member code is required");
        return users.findByMemberCodeIgnoreCase(code.trim()).orElseThrow(() -> notFound("Member not found"));
    }
    private User lockUser(Long id) {
        User user = users.findByIdForOrderUpdate(id).orElseThrow(() -> notFound("User not found"));
        entityManager.refresh(user, LockModeType.PESSIMISTIC_WRITE);
        return user;
    }
    private AdminMemberResponse adminResponse(User user) {
        Tier tier = user.getTier() == null ? defaultTier() : tiers.findByCodeIgnoreCase(user.getTier()).orElseGet(this::defaultTier);
        return new AdminMemberResponse(user.getId(), user.getName(), user.getEmail(), user.getPhone(), user.getMemberCode(),
                tier.getCode(), tier.getName(), user.getTierSince(), safe(user.getBeanBalance()), safe(user.getTierQualifyingBeans()));
    }
    private TierBenefitsResponse benefits(Tier t) { return new TierBenefitsResponse(t.getEarnMultiplier(), t.getDiscountPercent(), t.getFreeShipPerMonth(), t.getKeepBeans()); }
    private TierResponse response(Tier t) { return new TierResponse(t.getId(), t.getCode(), t.getName(), t.getMinBeans(), t.getKeepBeans(),
            t.getEarnMultiplier(), t.getDiscountPercent(), t.getFreeShipPerMonth(), t.getDescription(), t.getSortOrder(), t.getAvailable(), t.getCreatedAt(), t.getUpdatedAt()); }
    private BeanTransactionResponse response(BeanTransaction tx) {
        return new BeanTransactionResponse(tx.getId(), tx.getOrder() == null ? null : tx.getOrder().getId(), tx.getAmount(),
                safe(tx.getBalanceAfter()) - tx.getAmount(), tx.getBalanceAfter(), tx.getType().name(), tx.getReferenceId(),
                tx.getNote(), tx.getPerformedBy(), TimestampMapper.toOffsetDateTime(tx.getCreatedAt()));
    }
    private BigDecimal progress(long current, long next, long qualifying) {
        long distance = next - current;
        if (distance <= 0) return BigDecimal.ONE;
        BigDecimal result = BigDecimal.valueOf(Math.max(0, qualifying - current)).divide(BigDecimal.valueOf(distance), 4, RoundingMode.HALF_UP);
        return result.min(BigDecimal.ONE).max(BigDecimal.ZERO);
    }
    private String normalizeKey(String value) {
        if (value == null || value.isBlank() || value.trim().length() > 140 || value.chars().anyMatch(Character::isISOControl))
            throw bad("Idempotency-Key must contain 1 to 140 printable characters");
        return value.trim();
    }
    private String normalizeSearch(String value) {
        if (value == null || value.isBlank()) return null;
        if (value.trim().length() > 255) throw bad("Search text is too long");
        return value.trim();
    }
    private void requireAdmin(Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || auth.getAuthorities().stream().noneMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "ADMIN role is required");
    }
    private BigDecimal safeMoney(BigDecimal value) { return value == null ? BigDecimal.ZERO : value.max(BigDecimal.ZERO); }
    private long safe(Long value) { return value == null ? 0 : value; }
    private long addExact(long a, long b) { try { return Math.addExact(a, b); } catch (ArithmeticException ex) { throw conflict("Bean balance is outside supported range"); } }
    private String actorOrSystem(String actor) { return actor == null || actor.isBlank() ? "SYSTEM" : actor; }
    private String trimNote(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private ResponseStatusException bad(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private ResponseStatusException conflict(String message) { return new ResponseStatusException(HttpStatus.CONFLICT, message); }
    private ResponseStatusException notFound(String message) { return new ResponseStatusException(HttpStatus.NOT_FOUND, message); }
}
