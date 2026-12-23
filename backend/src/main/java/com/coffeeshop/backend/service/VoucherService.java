package com.coffeeshop.backend.service;

import com.coffeeshop.backend.util.VietnamTime;

import com.coffeeshop.backend.dto.*;
import com.coffeeshop.backend.entity.*;
import com.coffeeshop.backend.repository.*;
import com.coffeeshop.backend.util.PageableFactory;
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
public class VoucherService {
    private static final BigDecimal ZERO=new BigDecimal("0.00");
    private final UserRepository users; private final VoucherRepository vouchers; private final UserVoucherRepository userVouchers;
    private final VoucherUsageRepository usages; private final VoucherAuditRepository audits; private final ProductRepository products;
    private NotificationService notifications;
    private final TierRepository tiers; private final OrderRepository orders; private final LoyaltyService loyalty;
    public VoucherService(UserRepository users,VoucherRepository vouchers,UserVoucherRepository userVouchers,
            VoucherUsageRepository usages,VoucherAuditRepository audits,ProductRepository products,TierRepository tiers,
            OrderRepository orders,LoyaltyService loyalty){this.users=users;this.vouchers=vouchers;this.userVouchers=userVouchers;this.usages=usages;this.audits=audits;this.products=products;this.tiers=tiers;this.orders=orders;this.loyalty=loyalty;}
    @org.springframework.beans.factory.annotation.Autowired
    public VoucherService(UserRepository users,VoucherRepository vouchers,UserVoucherRepository userVouchers,
            VoucherUsageRepository usages,VoucherAuditRepository audits,ProductRepository products,TierRepository tiers,
            OrderRepository orders,LoyaltyService loyalty,NotificationService notifications){
        this(users,vouchers,userVouchers,usages,audits,products,tiers,orders,loyalty);this.notifications=notifications;
    }

    @Transactional
    public Page<UserVoucherResponse> myVouchers(String email,String status,Integer page,Integer size){
        userVouchers.expireAvailable(UserVoucherStatus.AVAILABLE,UserVoucherStatus.EXPIRED,VietnamTime.now());
        User user=user(email); UserVoucherStatus parsed=null;
        if(status!=null&&!status.isBlank()) try{parsed=UserVoucherStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));}catch(IllegalArgumentException ex){throw bad("Voucher status is invalid");}
        Pageable pageable=PageableFactory.create(page,size,"claimedAt","desc",Set.of("id","claimedAt","expiresAt","usedAt"));
        Page<UserVoucher> found=parsed==null?userVouchers.findByUser_IdOrderByClaimedAtDesc(user.getId(),pageable):userVouchers.findByUser_IdAndStatusOrderByClaimedAtDesc(user.getId(),parsed,pageable);
        return found.map(uv->response(uv,walletEligibility(user,uv)));
    }
    @Transactional
    public UserVoucherResponse myVoucher(String email,Long id){userVouchers.expireAvailable(UserVoucherStatus.AVAILABLE,UserVoucherStatus.EXPIRED,VietnamTime.now());User u=user(email);UserVoucher uv=userVouchers.findByIdAndUser_Id(id,u.getId()).orElseThrow(()->missing("Voucher not found"));return response(uv,walletEligibility(u,uv));}
    @Transactional
    public UserVoucherResponse claim(String email,String code){
        User found=user(email); User u=users.findByIdForOrderUpdate(found.getId()).orElseThrow(()->missing("User not found"));
        String normalized=normalizeCode(code); Voucher v=vouchers.findByCodeIgnoreCase(normalized).orElseThrow(()->missing("Voucher code not found"));
        v=vouchers.findByIdForUpdate(v.getId()).orElseThrow(()->missing("Voucher not found"));
        ensureCampaignOpen(v);
        if(v.getBeanCost()!=null&&v.getBeanCost()>0)throw conflict("Bean-cost vouchers must be redeemed with beans");
        if(userVouchers.existsByUser_IdAndVoucher_Id(u.getId(),v.getId()))throw conflict("This voucher is already in the member wallet");
        long used=usages.countByUserVoucher_Voucher_IdAndStatus(v.getId(),VoucherUsageStatus.USED);
        if(v.getUsageLimit()!=null&&used>=v.getUsageLimit())throw conflict("Voucher usage limit has been reached");
        ensureTier(u,v);
        UserVoucher uv=grant(u,v,VoucherSource.CODE,null);
        audits.save(new VoucherAuditLog(v,"CLAIM",actorName(email),"Claimed code"));
        if(notifications!=null)notifications.create(u,"Nhận voucher","Bạn nhận voucher "+v.getCode(),"VOUCHER","VOUCHER",String.valueOf(v.getId()),"VOUCHER:CLAIM:"+u.getId()+":"+v.getId());
        return response(uv,Eligibility.ok());
    }
    @Transactional(readOnly=true)
    public List<UserVoucherResponse> redeemable(String email){
        User u=user(email);return vouchers.findAll().stream().filter(v->v.getAvailable()&&v.getBeanCost()!=null&&v.getBeanCost()>0)
            .map(v->catalogResponse(u,v)).toList();
    }
    @Transactional
    public UserVoucherResponse redeem(String email,Long voucherId,String idempotencyKey){
        User found=user(email); User u=users.findByIdForOrderUpdate(found.getId()).orElseThrow(()->missing("User not found"));
        Voucher v=vouchers.findByIdForUpdate(voucherId).orElseThrow(()->missing("Voucher not found")); ensureCampaignOpen(v);ensureTier(u,v);
        if(v.getBeanCost()==null||v.getBeanCost()<=0)throw bad("Voucher is not redeemable with beans");
        String key="VOUCHER:REDEEM:"+normalizeKey(idempotencyKey);
        UserVoucher previous=userVouchers.findByUser_IdAndVoucher_IdForUpdate(u.getId(),v.getId()).orElse(null);
        if(previous!=null){if(previous.getSource()==VoucherSource.REDEEM&&Objects.equals(previous.getRedeemIdempotencyKey(),key))return response(previous,Eligibility.ok());throw conflict("This voucher is already in the member wallet");}
        checkUsage(v,u);
        loyalty.redeem(u.getId(),v.getBeanCost(),"VOUCHER:"+v.getId(),"Redeemed voucher "+v.getCode(),email,key);
        UserVoucher uv=grant(u,v,VoucherSource.REDEEM,null);
        uv.setRedeemIdempotencyKey(key);userVouchers.saveAndFlush(uv);
        audits.save(new VoucherAuditLog(v,"REDEEM",actorName(email),"Bean cost="+v.getBeanCost()));
        if(notifications!=null)notifications.create(u,"Đổi voucher bằng Hạt Mộc","Bạn đã đổi "+v.getCode(),"VOUCHER","VOUCHER",String.valueOf(v.getId()),"VOUCHER:REDEEM:"+u.getId()+":"+v.getId()+":"+key);
        return response(uv,Eligibility.ok());
    }
    @Transactional
    public void restoreForCancelledOrder(Order order){
        if(order==null)return;
        users.findByIdForOrderUpdate(order.getUser().getId()).orElseThrow(()->missing("User not found"));
        UserVoucher uv=userVouchers.findByUsedOrder_IdForUpdate(order.getId()).orElse(null);
        if(uv==null||uv.getStatus()!=UserVoucherStatus.USED)return;
        VoucherUsage use=usages.findUsedForUpdate(uv.getId(),order.getId(),VoucherUsageStatus.USED).orElse(null);
        if(use==null)return;
        use.setStatus(VoucherUsageStatus.RESTORED);use.setRestoredAt(VietnamTime.now());
        Voucher v=uv.getVoucher();LocalDateTime now=VietnamTime.now();
        uv.setStatus(Boolean.TRUE.equals(v.getAvailable())&&v.getEndAt().isAfter(now)&& (uv.getExpiresAt()==null||uv.getExpiresAt().isAfter(now))?UserVoucherStatus.AVAILABLE:UserVoucherStatus.EXPIRED);
        audits.save(new VoucherAuditLog(v,"RESTORE", "SYSTEM", "Order cancelled: "+order.getOrderCode()));
    }
    @Transactional
    public void markUsed(UserVoucher uv,Order order,BigDecimal discount){
        if(uv==null)return;
        if(uv.getStatus()!=UserVoucherStatus.AVAILABLE)throw conflict("Voucher is no longer available");
        uv.setStatus(UserVoucherStatus.USED);uv.setUsedOrder(order);uv.setUsedAt(VietnamTime.now());
        usages.save(new VoucherUsage(uv,order,discount));
    }

    @Transactional(readOnly=true)
    public Page<VoucherResponse> adminList(Authentication a,String search,Boolean available,Integer page,Integer size){requireAdmin(a);
        Pageable p=PageableFactory.create(page,size,"createdAt","desc",Set.of("id","code","title","startAt","endAt","createdAt","updatedAt"));
        String q=search==null||search.isBlank()?null:search.trim().toUpperCase(Locale.ROOT);
        return vouchers.search(q,available,p).map(this::response);
    }
    @Transactional(readOnly=true)
    public VoucherResponse adminGet(Authentication a,Long id){requireAdmin(a);return response(vouchers.findById(id).orElseThrow(()->missing("Voucher not found")));}
    @Transactional
    public VoucherResponse adminCreate(Authentication a,VoucherRequest request){requireAdmin(a);validate(request,null);Voucher v=new Voucher();apply(v,request,a.getName());v.setCreatedBy(actorName(a.getName()));v=vouchers.saveAndFlush(v);audits.save(new VoucherAuditLog(v,"CREATE",actorName(a.getName()),v.getCode()));return response(v);}
    @Transactional
    public VoucherResponse adminUpdate(Authentication a,Long id,VoucherRequest request){requireAdmin(a);Voucher v=vouchers.findByIdForUpdate(id).orElseThrow(()->missing("Voucher not found"));validate(request,id);apply(v,request,a.getName());v=vouchers.saveAndFlush(v);audits.save(new VoucherAuditLog(v,"UPDATE",actorName(a.getName()),v.getCode()));return response(v);}
    @Transactional
    public void adminDelete(Authentication a,Long id){requireAdmin(a);Voucher v=vouchers.findByIdForUpdate(id).orElseThrow(()->missing("Voucher not found"));
        v.setAvailable(false);v.setUpdatedBy(actorName(a.getName()));vouchers.save(v);audits.save(new VoucherAuditLog(v,"DISABLE",actorName(a.getName()),"Disabled by Admin; history retained"));}
    @Transactional(readOnly=true)
    public List<VoucherUsageResponse> usage(Authentication a,Long id){requireAdmin(a);if(!vouchers.existsById(id))throw missing("Voucher not found");return usages.findByUserVoucher_Voucher_IdOrderByUsedAtDesc(id).stream().map(u->new VoucherUsageResponse(u.getId(),u.getUserVoucher().getId(),u.getUserVoucher().getUser().getMemberCode(),u.getOrder().getOrderCode(),u.getDiscountAmount(),u.getStatus(),u.getUsedAt(),u.getRestoredAt())).toList();}
    @Transactional
    public UserVoucherResponse gift(Authentication a,String memberCode,Long voucherId){requireAdmin(a);User found=users.findByMemberCodeIgnoreCase(memberCode.trim()).orElseThrow(()->missing("Member not found"));User u=users.findByIdForOrderUpdate(found.getId()).orElseThrow(()->missing("Member not found"));Voucher v=vouchers.findByIdForUpdate(voucherId).orElseThrow(()->missing("Voucher not found"));ensureCampaignOpen(v);ensureTier(u,v);if(userVouchers.existsByUser_IdAndVoucher_Id(u.getId(),v.getId()))throw conflict("This voucher is already in the member wallet");UserVoucher uv=grant(u,v,VoucherSource.ADMIN_GIFT,a.getName());uv.setGrantedByUser(users.findByEmail(a.getName()).orElse(null));audits.save(new VoucherAuditLog(v,"GIFT",actorName(a.getName()),"Member="+u.getMemberCode()));if(notifications!=null)notifications.create(u,"Admin tặng voucher","Bạn được tặng "+v.getCode(),"VOUCHER","VOUCHER",String.valueOf(v.getId()),"VOUCHER:GIFT:"+u.getId()+":"+v.getId()+":"+a.getName());return response(uv,Eligibility.ok());}

    @Transactional(readOnly=true)
    public PriceEvaluation evaluateForOrder(User user,Long userVoucherId,String fulfillment,BigDecimal subtotal,BigDecimal shippingFee,Map<Long,BigDecimal> productLines,boolean lock){
        if(userVoucherId==null)return PriceEvaluation.none();
        UserVoucher uv=(lock?userVouchers.findByIdAndUser_IdForUpdate(userVoucherId,user.getId()):userVouchers.findByIdAndUser_Id(userVoucherId,user.getId())).orElseThrow(()->missing("Voucher not found"));
        Voucher v=lock?vouchers.findByIdForUpdate(uv.getVoucher().getId()).orElseThrow(()->missing("Voucher not found")):uv.getVoucher();
        Eligibility e=eligibility(user,v,uv,fulfillment,productLines,subtotal,shippingFee,lock);
        if(!e.eligible)throw conflict(e.reason);
        BigDecimal discount=discount(v,fulfillment,subtotal,shippingFee,productLines);
        return new PriceEvaluation(uv,v,discount);
    }
    private BigDecimal discount(Voucher v,String fulfillment,BigDecimal subtotal,BigDecimal shipping,Map<Long,BigDecimal> productLines){
        BigDecimal cap=subtotal;
        return switch(v.getType()){
            case PERCENT -> {BigDecimal d=subtotal.multiply(v.getValue()).divide(new BigDecimal("100"),2,RoundingMode.FLOOR);if(v.getMaxDiscount()!=null)d=d.min(v.getMaxDiscount());yield d.min(cap);}
            case FIXED -> v.getValue().min(cap).min(v.getMaxDiscount()==null?v.getValue():v.getMaxDiscount());
            case FREESHIP -> shipping.min(v.getValue()==null?shipping:v.getValue()).min(v.getMaxDiscount()==null?shipping:v.getMaxDiscount());
            case FREE_ITEM -> productLines.getOrDefault(v.getFreeProduct().getId(),ZERO).min(v.getMaxDiscount()==null?productLines.getOrDefault(v.getFreeProduct().getId(),ZERO):v.getMaxDiscount());
        };
    }
    private Eligibility eligibility(User u,Voucher v,UserVoucher uv,String fulfillment,Map<Long,BigDecimal> productLines,BigDecimal subtotal,BigDecimal shipping,boolean checkUsage){
        LocalDateTime now=VietnamTime.now();if(!Boolean.TRUE.equals(v.getAvailable()))return Eligibility.no("Voucher is unavailable");
        if(now.isBefore(v.getStartAt()))return Eligibility.no("Voucher has not started");if(now.isAfter(v.getEndAt()))return Eligibility.no("Voucher has expired");
        if(uv!=null&&(uv.getStatus()!=UserVoucherStatus.AVAILABLE||uv.getExpiresAt()!=null&&now.isAfter(uv.getExpiresAt())))return Eligibility.no("Voucher is not available in the wallet");
        if(subtotal.compareTo(v.getMinOrder())<0)return Eligibility.no("Order subtotal is below voucher minimum");
        if(v.getTierRequired()!=null&&!v.getTierRequired().isBlank()){Tier req=tiers.findByCodeIgnoreCase(v.getTierRequired()).orElse(null);Tier current=tiers.findByCodeIgnoreCase(u.getTier()).orElse(null);if(req==null||current==null||current.getSortOrder()<req.getSortOrder())return Eligibility.no("Member tier does not qualify");}
        if(Boolean.TRUE.equals(v.getFirstOrderOnly())&&orders.existsByUser_IdAndStatusNotIn(u.getId(),List.of("CANCELLED")))return Eligibility.no("Voucher is for the first order only");
        if(checkUsage){long global=usages.countByUserVoucher_Voucher_IdAndStatus(v.getId(),VoucherUsageStatus.USED);if(v.getUsageLimit()!=null&&global>=v.getUsageLimit())return Eligibility.no("Voucher usage limit has been reached");long perUser=usages.countByUserVoucher_Voucher_IdAndUserVoucher_User_IdAndStatus(v.getId(),u.getId(),VoucherUsageStatus.USED);if(v.getUsageLimitPerUser()!=null&&perUser>=v.getUsageLimitPerUser())return Eligibility.no("Member voucher usage limit has been reached");}
        if(v.getType()==VoucherType.FREESHIP&&fulfillment!=null&&(!"DELIVERY".equals(fulfillment)||shipping.signum()<=0))return Eligibility.no("Free-shipping voucher requires a delivery fee");
        if(v.getType()==VoucherType.FREE_ITEM&&productLines!=null&&!productLines.containsKey(v.getFreeProduct().getId()))return Eligibility.no("Free product must be included in the order");
        return Eligibility.ok();
    }
    private void checkUsage(Voucher v,User u){long global=usages.countByUserVoucher_Voucher_IdAndStatus(v.getId(),VoucherUsageStatus.USED);long per=usages.countByUserVoucher_Voucher_IdAndUserVoucher_User_IdAndStatus(v.getId(),u.getId(),VoucherUsageStatus.USED);if(v.getUsageLimit()!=null&&global>=v.getUsageLimit()||v.getUsageLimitPerUser()!=null&&per>=v.getUsageLimitPerUser())throw conflict("Voucher usage limit has been reached");}
    private void ensureCampaignOpen(Voucher v){LocalDateTime now=VietnamTime.now();if(!Boolean.TRUE.equals(v.getAvailable()))throw conflict("Voucher is unavailable");if(now.isBefore(v.getStartAt()))throw conflict("Voucher has not started");if(now.isAfter(v.getEndAt()))throw conflict("Voucher has expired");}
    private void ensureTier(User u,Voucher v){if(v.getTierRequired()==null)return;Tier required=tiers.findByCodeIgnoreCase(v.getTierRequired()).orElseThrow(()->bad("Required tier is invalid"));Tier current=tiers.findByCodeIgnoreCase(u.getTier()).orElseThrow(()->conflict("Member tier is unavailable"));if(current.getSortOrder()<required.getSortOrder())throw conflict("Member tier does not qualify");}
    private UserVoucher grant(User u,Voucher v,VoucherSource source,String actor){UserVoucher uv=new UserVoucher();uv.setUser(u);uv.setVoucher(v);uv.setSource(source);uv.setStatus(UserVoucherStatus.AVAILABLE);uv.setExpiresAt(v.getEndAt());uv.setGrantedBy(actor==null?null:actorName(actor));return userVouchers.saveAndFlush(uv);}
    private void validate(VoucherRequest r,Long id){
        if(r==null)throw bad("Voucher body is required");String code=normalizeCode(r.code());
        if(!code.matches("[A-Z0-9][A-Z0-9_-]{2,39}"))throw bad("Voucher code format is invalid");
        vouchers.findByCodeIgnoreCase(code).filter(v->!Objects.equals(v.getId(),id)).ifPresent(v->{throw conflict("Voucher code already exists");});
        if(r.startAt()==null||r.endAt()==null||!r.endAt().isAfter(r.startAt()))throw bad("Voucher endAt must be after startAt");
        if(r.minOrder()==null||r.minOrder().signum()<0||r.beanCost()==null||r.beanCost()<0)throw bad("Voucher amounts cannot be negative");
        if(r.type()==VoucherType.PERCENT&&(r.value()==null||r.value().signum()<=0||r.value().compareTo(new BigDecimal("100"))>0))throw bad("Percentage value must be above zero and at most 100");
        if((r.type()==VoucherType.FIXED||r.type()==VoucherType.FREESHIP)&&(r.value()==null||r.value().signum()<=0))throw bad("Voucher value must be positive");
        if(r.type()==VoucherType.FREE_ITEM){if(r.freeProductId()==null)throw bad("FREE_ITEM requires a product");if(r.value()!=null&&r.value().signum()!=0)throw bad("FREE_ITEM value must be zero or omitted");Product p=products.findById(r.freeProductId()).orElseThrow(()->missing("Free product not found"));if(!Boolean.TRUE.equals(p.getAvailable()))throw bad("Free product must be available");}
        else if(r.freeProductId()!=null)throw bad("freeProductId is only valid for FREE_ITEM");
        if(r.maxDiscount()!=null&&r.maxDiscount().signum()<0)throw bad("maxDiscount cannot be negative");
        if(r.tierRequired()!=null&&!r.tierRequired().isBlank()&&tiers.findByCodeIgnoreCase(r.tierRequired().trim()).isEmpty())throw bad("Required tier does not exist");
        if(r.imageUrl()!=null&&!r.imageUrl().isBlank())try{java.net.URI uri=java.net.URI.create(r.imageUrl().trim());if(!Set.of("http","https").contains(uri.getScheme()==null?"":uri.getScheme().toLowerCase(Locale.ROOT))||uri.getHost()==null)throw bad("imageUrl must be an HTTP or HTTPS URL");}catch(IllegalArgumentException ex){throw bad("imageUrl must be a valid HTTP or HTTPS URL");}
    }
    private void apply(Voucher v,VoucherRequest r,String actor){v.setCode(normalizeCode(r.code()));v.setTitle(r.title().trim());v.setDescription(trim(r.description()));v.setImageUrl(trim(r.imageUrl()));v.setType(r.type());v.setValue(scale(r.value()));v.setMaxDiscount(scale(r.maxDiscount()));v.setMinOrder(scale(r.minOrder()));v.setStartAt(r.startAt());v.setEndAt(r.endAt());v.setUsageLimit(r.usageLimit());v.setUsageLimitPerUser(r.usageLimitPerUser());v.setBeanCost(r.beanCost());v.setTierRequired(trim(r.tierRequired())==null?null:r.tierRequired().trim().toUpperCase(Locale.ROOT));v.setFirstOrderOnly(r.firstOrderOnly());v.setFreeProduct(r.freeProductId()==null?null:products.findById(r.freeProductId()).orElseThrow());v.setAvailable(r.available());v.setUpdatedBy(actorName(actor));}
    private UserVoucherResponse response(UserVoucher uv,Eligibility e){Voucher v=uv==null?null:uv.getVoucher();if(v==null)return null;return new UserVoucherResponse(uv.getId(),v.getId(),v.getCode(),v.getTitle(),v.getDescription(),v.getImageUrl(),v.getType(),v.getValue(),v.getMaxDiscount(),v.getMinOrder(),v.getBeanCost(),v.getTierRequired(),v.getStartAt(),uv.getExpiresAt(),uv.getStatus(),uv.getSource(),uv.getUsedOrder()==null?null:uv.getUsedOrder().getId(),e.eligible,e.reason,uv.getClaimedAt(),uv.getUsedAt());}
    private UserVoucherResponse catalogResponse(User u,Voucher v){Eligibility e=redeemEligibility(u,v);return new UserVoucherResponse(null,v.getId(),v.getCode(),v.getTitle(),v.getDescription(),v.getImageUrl(),v.getType(),v.getValue(),v.getMaxDiscount(),v.getMinOrder(),v.getBeanCost(),v.getTierRequired(),v.getStartAt(),v.getEndAt(),null,null,null,e.eligible,e.reason,null,null);}
    private Eligibility walletEligibility(User u,UserVoucher uv){if(uv.getStatus()!=UserVoucherStatus.AVAILABLE)return Eligibility.no("Voucher is not available in the wallet");LocalDateTime now=VietnamTime.now();if(uv.getExpiresAt()!=null&&now.isAfter(uv.getExpiresAt()))return Eligibility.no("Voucher has expired");if(!Boolean.TRUE.equals(uv.getVoucher().getAvailable()))return Eligibility.no("Voucher is unavailable");if(now.isBefore(uv.getVoucher().getStartAt()))return Eligibility.no("Voucher has not started");if(uv.getVoucher().getTierRequired()!=null){try{ensureTier(u,uv.getVoucher());}catch(ResponseStatusException ex){return Eligibility.no("Member tier does not qualify");}}return Eligibility.ok();}
    private Eligibility redeemEligibility(User u,Voucher v){LocalDateTime now=VietnamTime.now();if(!Boolean.TRUE.equals(v.getAvailable()))return Eligibility.no("Voucher is unavailable");if(now.isBefore(v.getStartAt()))return Eligibility.no("Voucher has not started");if(now.isAfter(v.getEndAt()))return Eligibility.no("Voucher has expired");if(v.getBeanCost()==null||v.getBeanCost()<=0)return Eligibility.no("Voucher is not redeemable with beans");if(v.getBeanCost()>safe(u.getBeanBalance()))return Eligibility.no("Not enough beans to redeem");if(userVouchers.existsByUser_IdAndVoucher_Id(u.getId(),v.getId()))return Eligibility.no("Voucher is already in the member wallet");if(v.getTierRequired()!=null)try{ensureTier(u,v);}catch(ResponseStatusException ex){return Eligibility.no("Member tier does not qualify");}return Eligibility.ok();}
    private VoucherResponse response(Voucher v){return new VoucherResponse(v.getId(),v.getCode(),v.getTitle(),v.getDescription(),v.getImageUrl(),v.getType(),v.getValue(),v.getMaxDiscount(),v.getMinOrder(),v.getStartAt(),v.getEndAt(),v.getUsageLimit(),v.getUsageLimitPerUser(),v.getBeanCost(),v.getTierRequired(),v.getFirstOrderOnly(),v.getFreeProduct()==null?null:v.getFreeProduct().getId(),v.getAvailable(),v.getCreatedAt(),v.getUpdatedAt());}
    private User user(String email){return users.findByEmail(email).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"User not found"));}
    private String normalizeCode(String code){if(code==null)throw bad("Voucher code is required");return code.trim().toUpperCase(Locale.ROOT);}
    private String normalizeKey(String key){if(key==null||key.isBlank()||key.trim().length()>100||key.chars().anyMatch(Character::isISOControl))throw bad("Idempotency-Key is required");return key.trim();}
    private String trim(String s){return s==null||s.isBlank()?null:s.trim();}
    private BigDecimal scale(BigDecimal n){return n==null?null:n.setScale(2,RoundingMode.HALF_UP);}
    private long safe(Long n){return n==null?0:n;}
    private String actorName(String actor){if(actor==null||actor.isBlank())return "SYSTEM";return actor.length()>150?actor.substring(0,150):actor;}
    private void requireAdmin(Authentication a){if(a==null||!a.isAuthenticated()||a.getAuthorities().stream().noneMatch(x->x.getAuthority().equals("ROLE_ADMIN")))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"ADMIN role is required");}
    private ResponseStatusException bad(String m){return new ResponseStatusException(HttpStatus.BAD_REQUEST,m);}private ResponseStatusException conflict(String m){return new ResponseStatusException(HttpStatus.CONFLICT,m);}private ResponseStatusException missing(String m){return new ResponseStatusException(HttpStatus.NOT_FOUND,m);}
    public record PriceEvaluation(UserVoucher userVoucher,Voucher voucher,BigDecimal discount){static PriceEvaluation none(){return new PriceEvaluation(null,null,ZERO);}}
    private record Eligibility(boolean eligible,String reason){static Eligibility ok(){return new Eligibility(true,null);}static Eligibility no(String r){return new Eligibility(false,r);}}
}
