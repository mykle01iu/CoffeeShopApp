package com.coffeeshop.backend.service;

import com.coffeeshop.backend.util.VietnamTime;

import com.coffeeshop.backend.config.OrderPricingProperties;
import com.coffeeshop.backend.dto.*;
import com.coffeeshop.backend.entity.*;
import com.coffeeshop.backend.repository.*;
import com.coffeeshop.backend.util.PageableFactory;
import com.coffeeshop.backend.util.TimestampMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Stream;

@Service
public class OrderService {
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final AddressRepository addressRepository;
    private final ProductSizeRepository productSizeRepository;
    private final ProductToppingRepository productToppingRepository;
    private final OrderPricingProperties pricing;
    private final CafeTableService cafeTableService;
    private final VoucherService voucherService;
    private final VietQrService vietQrService;
    private NotificationService notifications;
    private LoyaltyService loyaltyService;

    public OrderService(OrderRepository orderRepository, ProductRepository productRepository,
                        UserRepository userRepository, OrderStatusHistoryRepository historyRepository,
                        AddressRepository addressRepository, ProductSizeRepository productSizeRepository,
                        ProductToppingRepository productToppingRepository, OrderPricingProperties pricing,
                        CafeTableService cafeTableService, VoucherService voucherService,
                        VietQrService vietQrService) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.historyRepository = historyRepository;
        this.addressRepository = addressRepository;
        this.productSizeRepository = productSizeRepository;
        this.productToppingRepository = productToppingRepository;
        this.pricing = pricing;
        this.cafeTableService = cafeTableService;
        this.voucherService = voucherService;
        this.vietQrService = vietQrService;
    }
    @Autowired
    public OrderService(OrderRepository orderRepository, ProductRepository productRepository,
                        UserRepository userRepository, OrderStatusHistoryRepository historyRepository,
                        AddressRepository addressRepository, ProductSizeRepository productSizeRepository,
                        ProductToppingRepository productToppingRepository, OrderPricingProperties pricing,
                        CafeTableService cafeTableService, VoucherService voucherService,
                        VietQrService vietQrService, NotificationService notifications, LoyaltyService loyaltyService) {
        this(orderRepository,productRepository,userRepository,historyRepository,addressRepository,productSizeRepository,
                productToppingRepository,pricing,cafeTableService,voucherService,vietQrService);
        this.notifications=notifications;
        this.loyaltyService=loyaltyService;
    }

    public OrderService(OrderRepository orderRepository, ProductRepository productRepository,
                        UserRepository userRepository, OrderStatusHistoryRepository historyRepository,
                        AddressRepository addressRepository, ProductSizeRepository productSizeRepository,
                        ProductToppingRepository productToppingRepository, OrderPricingProperties pricing,
                        CafeTableService cafeTableService) {
        this(orderRepository,productRepository,userRepository,historyRepository,addressRepository,productSizeRepository,
                productToppingRepository,pricing,cafeTableService,null,null);
    }

    // Compatibility constructor for service-level tests predating checkout configuration.
    public OrderService(OrderRepository orderRepository, ProductRepository productRepository,
                        UserRepository userRepository, OrderStatusHistoryRepository historyRepository) {
        this(orderRepository, productRepository, userRepository, historyRepository, null, null, null,
                new OrderPricingProperties(), null, null, null);
    }

    @Transactional(readOnly = true)
    public OrderPreviewResponse preview(String email, CreateOrderRequest request) {
        User user = requireUser(email);
        return quote(user, request, false).toPreview();
    }

    @Transactional
    public OrderResponse createOrder(String email, CreateOrderRequest request) {
        return createOrder(email, request, null);
    }

    @Transactional
    public OrderResponse createOrder(String email, CreateOrderRequest request, String suppliedKey) {
        User found = requireUser(email);
        User user = userRepository.findByIdForOrderUpdate(found.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        validateRequest(request);
        String key = normalizeIdempotencyKey(suppliedKey, request);
        String requestHash = fingerprint(request);
        Order previous = orderRepository.findByUser_IdAndIdempotencyKey(user.getId(), key).orElse(null);
        if (previous != null) {
            if (!Objects.equals(previous.getRequestHash(), requestHash)) {
                throw conflict("Idempotency key was already used with a different request");
            }
            return toResponse(previous, true);
        }

        Quote quote = quote(user, request, true);
        Order order = new Order(user);
        order.setCustomerName(user.getName());
        order.setCustomerPhone(user.getPhone());
        order.setFulfillment(quote.fulfillment);
        order.setAddressId(quote.addressId);
        order.setShipName(quote.shipName);
        order.setShipPhone(quote.shipPhone);
        order.setShipAddress(quote.shipAddress);
        order.setShipNote(trimToNull(request.shipNote()));
        order.setNote(trimToNull(request.note()));
        order.setStoreId(quote.storeId);
        order.setStoreName(quote.storeName);
        order.setTableId(quote.tableId);
        order.setTableNo(quote.tableNo);
        order.setSubtotal(quote.subtotal);
        order.setShippingFee(quote.shippingFee);
        order.setDiscountAmount(quote.discountAmount);
        if (quote.userVoucher != null) {
            order.setUserVoucher(quote.userVoucher);
            order.setVoucherCode(quote.voucher.getCode());
            order.setVoucherTitle(quote.voucher.getTitle());
            order.setVoucherType(quote.voucher.getType().name());
        }
        order.setTierDiscount(ZERO);
        order.setPaymentMethod(quote.paymentMethod);
        order.setPaymentStatus("UNPAID");
        order.setBeansEarned(0L);
        order.setIdempotencyKey(key);
        order.setRequestHash(requestHash);
        order.recalculateTotal();
        if (order.getTotalAmount().signum() < 0) throw badRequest("Order total cannot be negative");
        if ("VIETQR".equals(order.getPaymentMethod())) {
            if (order.getTotalAmount().signum() <= 0 || order.getTotalAmount().stripTrailingZeros().scale() > 0)
                throw badRequest("Bank transfer requires a positive whole VND amount");
            byte[] paymentRandom = new byte[15];
            new java.security.SecureRandom().nextBytes(paymentRandom);
            order.setPaymentCode("MM" + HexFormat.of().withUpperCase().formatHex(paymentRandom));
            order.setPaymentExpiresAt(VietnamTime.now().plusMinutes(15));
            order.setPaymentStatus("PENDING");
        }

        for (PreparedItem prepared : quote.preparedItems) {
            OrderDetail detail = new OrderDetail(prepared.product.getId(), prepared.product.getName(),
                    prepared.unitPrice, prepared.request.quantity());
            detail.setSize(prepared.size);
            detail.setSugarLevel(prepared.request.sugarLevel());
            detail.setIceLevel(prepared.iceLevel);
            detail.setTemperature(prepared.temperature);
            detail.setWarmUp(Boolean.TRUE.equals(prepared.request.warmUp()));
            detail.setToppingPrice(prepared.toppingTotal);
            detail.setNote(trimToNull(prepared.request.note()));
            detail.setLineTotal(prepared.lineTotal);
            for (Topping topping : prepared.toppings) {
                detail.addTopping(new OrderDetailTopping(topping.getId(), topping.getName(), money(topping.getPrice())));
            }
            order.addDetail(detail);
        }

        Order saved = orderRepository.saveAndFlush(order);
        if (quote.userVoucher != null && voucherService != null) {
            voucherService.markUsed(quote.userVoucher,saved,quote.discountAmount);
            orderRepository.saveAndFlush(saved);
        }
        if (quote.tableId != null) cafeTableService.markOccupied(quote.table);
        historyRepository.save(new OrderStatusHistory(saved, null, saved.getStatus(), email));
        if(notifications!=null)notifications.create(saved.getUser(),"Đơn hàng đang chờ xử lý","Đơn "+saved.getOrderCode(),"ORDER","ORDER",String.valueOf(saved.getId()),"ORDER:STATUS:"+saved.getId()+":PENDING");
        return toResponse(saved, true);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getMyOrders(String email) {
        User user = requireUser(email);
        return orderRepository.findByUser_IdOrderByCreatedAtDesc(user.getId()).stream()
                .map(order -> toResponse(order, false)).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getMyOrder(String email, Long id) {
        User user = requireUser(email);
        Order order = orderRepository.findByIdAndUser_Id(id, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        return toResponse(order, false);
    }

    @Transactional(readOnly = true)
    public OrderResponse getAdminOrder(Long id) {
        return orderRepository.findById(id).map(order -> toResponse(order, true))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
    }

    @Transactional(readOnly = true)
    public OrderResponse getAdminOrderByCode(String orderCode) {
        return orderRepository.findByOrderCode(orderCode.trim().toUpperCase(Locale.ROOT))
                .map(order -> toResponse(order, true))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
    }

    @Transactional
    public OrderResponse cancel(String email, Long id, CancelOrderRequest request) {
        User user = requireUser(email);
        Order order = orderRepository.findByIdForStatusUpdate(id)
                .filter(found -> found.getUser().getId().equals(user.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        if (!"PENDING".equals(order.getStatus())) throw conflict("Only PENDING orders can be cancelled");
        String reason = request == null ? null : trimToNull(request.reason());
        if (reason != null && reason.length() > 500) throw badRequest("Cancel reason is too long");
        order.setCancelReason(reason);
        order.setStatus("CANCELLED");
        orderRepository.saveAndFlush(order);
        if (voucherService != null) voucherService.restoreForCancelledOrder(order);
        if (order.getTableId() != null && cafeTableService != null) cafeTableService.refreshStatus(order.getTableId());
        historyRepository.saveAndFlush(new OrderStatusHistory(order, "PENDING", "CANCELLED", email));
        return toResponse(order, false);
    }

    @Transactional
    public OrderResponse reorder(String email, Long id, String idempotencyKey) {
        User user = requireUser(email);
        Order old = orderRepository.findByIdAndUser_Id(id, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        if (old.getFulfillment() == null || old.getFulfillment().isBlank())
            throw conflict("This historical order has no fulfillment snapshot; choose fulfillment in a new checkout");
        List<CreateOrderRequest.Item> items = old.getDetails().stream().map(detail ->
                new CreateOrderRequest.Item(detail.getProductId(), detail.getQuantity(), detail.getSize(),
                        detail.getToppings().stream().map(OrderDetailTopping::getToppingId)
                                .filter(Objects::nonNull).toList(), detail.getSugarLevel(), detail.getIceLevel(),
                        detail.getTemperature(), detail.getWarmUp(), detail.getNote())).toList();
        CreateOrderRequest request = new CreateOrderRequest(items, old.getFulfillment(), old.getAddressId(),
                old.getShipNote(), old.getStoreId(), old.getTableNo(), old.getPaymentMethod(), old.getNote(), old.getTableId(), null);
        return createOrder(email, request, idempotencyKey);
    }

    @Transactional
    public OrderReviewResponse review(String email, Long id, OrderReviewRequest request) {
        if (request == null || request.rating() == null || request.rating() < 1 || request.rating() > 5) {
            throw badRequest("Rating must be from 1 to 5");
        }
        User user = requireUser(email);
        Order order = orderRepository.findByIdAndUser_IdForReview(id, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        if (!"COMPLETED".equals(order.getStatus())) throw conflict("Only completed orders can be reviewed");
        if (order.getRating() != null) throw conflict("Order has already been reviewed");
        String comment = request.comment() == null ? null : request.comment().trim();
        if (comment != null && comment.isEmpty()) comment = null;
        order.setRating(request.rating());
        order.setReviewText(comment);
        order.setReviewedAt(VietnamTime.now());
        long beansAwarded = loyaltyService.rewardOrderReview(order, email);
        return new OrderReviewResponse(toResponse(order, false), beansAwarded);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {
        return orderRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(order -> toResponse(order, true)).toList();
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> searchAllOrders(String status, LocalDate fromDate, LocalDate toDate,
                                               Integer page, Integer size, String sortBy, String direction) {
        String normalizedStatus = normalizeStatus(status);
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) throw badRequest("fromDate must not be after toDate");
        Pageable pageable = PageableFactory.create(page, size, sortBy, direction,
                Set.of("id", "createdAt", "totalAmount", "status"));
        LocalDateTime start = fromDate == null ? null : fromDate.atStartOfDay();
        LocalDateTime end = toDate == null ? null : toDate.plusDays(1).atStartOfDay();
        return orderRepository.searchAllOrders(normalizedStatus, start, end, pageable).map(order -> toResponse(order, true));
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getMyOrdersPage(String email, Integer page, Integer size, String sortBy, String direction) {
        User user = requireUser(email);
        Pageable pageable = PageableFactory.create(page, size, sortBy, direction,
                Set.of("id", "createdAt", "totalAmount", "status"));
        return orderRepository.findByUser_Id(user.getId(), pageable).map(order -> toResponse(order, false));
    }

    private Quote quote(User user, CreateOrderRequest request, boolean lockTable) {
        validateRequest(request);
        String fulfillment = normalizeFulfillment(request.fulfillment());
        String paymentMethod = normalizePaymentMethod(request.paymentMethod());
        if (!"DELIVERY".equals(fulfillment) && request.shipNote() != null) {
            throw badRequest("shipNote is only valid for DELIVERY");
        }
        if (request.tableNo() != null && request.tableNo().isBlank()) throw badRequest("tableNo cannot be blank");
        if (request.tableCode() != null && request.tableId() != null) throw badRequest("Send tableId or tableCode, not both");
        BigDecimal shippingFeeConfig = money(pricing.getShippingFee());
        BigDecimal shippingThreshold = money(pricing.getFreeShippingThreshold());
        Address address = null;
        Store store = null;
        CafeTable table = null;
        if ("DELIVERY".equals(fulfillment)) {
            if (request.addressId() == null) throw badRequest("addressId is required for DELIVERY");
            if (request.storeId() != null || request.tableId() != null || request.tableCode() != null || request.tableNo() != null)
                throw badRequest("Store and table are not valid for DELIVERY");
            address = addressRepository.findByIdAndUser_Id(request.addressId(), user.getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Address not found"));
        } else if (request.addressId() != null) {
            throw badRequest("addressId is only valid for DELIVERY");
        } else if ("PICKUP".equals(fulfillment)) {
            if (request.tableId() != null || request.tableCode() != null || request.tableNo() != null)
                throw badRequest("Table is only valid for DINE_IN");
            // An omitted fulfillment is an old checkout contract and remains usable without a store.
            if (request.fulfillment() != null && !request.fulfillment().isBlank())
                store = cafeTableService.validateStoreForPickup(request.storeId());
            else if (request.storeId() != null) store = cafeTableService.validateStoreForPickup(request.storeId());
        } else {
            if (request.storeId() == null) throw badRequest("storeId is required for DINE_IN");
            if ((request.tableId() == null) == (request.tableCode() == null)) throw badRequest("DINE_IN requires tableId or tableCode");
            table = lockTable ? cafeTableService.lockForOrder(request.storeId(), request.tableId(), request.tableCode())
                    : cafeTableService.validateForPreview(request.storeId(), request.tableId(), request.tableCode());
            store = table.getStore();
            if (request.tableNo() != null && !request.tableNo().trim().equalsIgnoreCase(table.getTableNumber()))
                throw badRequest("tableNo does not match the selected table");
        }

        List<PreparedItem> prepared = new ArrayList<>();
        BigDecimal subtotal = ZERO;
        Map<Long,BigDecimal> productLines = new HashMap<>();
        for (CreateOrderRequest.Item item : request.items()) {
            Product product = productRepository.findById(item.productId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
            if (!Boolean.TRUE.equals(product.getAvailable())) throw conflict("Product is not available");
            BigDecimal unitPrice = money(product.getPrice());
            String size = trimToNull(item.size());
            List<ProductSize> sizes = productSizeRepository.findByProductId(product.getId());
            if (sizes.isEmpty()) {
                if (size != null) throw badRequest("This product does not support a size");
            } else {
                if (size == null) throw badRequest("A product size is required");
                String requestedSize = size;
                ProductSize selected = sizes.stream().filter(row -> row.getSize().equalsIgnoreCase(requestedSize)).findFirst()
                        .orElseThrow(() -> badRequest("Selected size is not available for this product"));
                size = selected.getSize();
                unitPrice = unitPrice.add(money(selected.getPriceAddition()));
            }

            List<Long> toppingIds = item.toppingIds() == null ? List.of() : item.toppingIds();
            if (toppingIds.size() > 10 || new HashSet<>(toppingIds).size() != toppingIds.size()) {
                throw badRequest("Topping list is invalid");
            }
            List<Topping> toppings = new ArrayList<>();
            BigDecimal toppingTotal = ZERO;
            for (Long toppingId : toppingIds) {
                ProductTopping assignment = productToppingRepository.findByProductIdAndToppingId(product.getId(), toppingId)
                        .orElseThrow(() -> badRequest("Topping is not configured for this product"));
                Topping topping = assignment.getTopping();
                if (!Boolean.TRUE.equals(topping.getAvailable())) throw conflict("Selected topping is unavailable");
                toppings.add(topping);
                toppingTotal = toppingTotal.add(money(topping.getPrice()));
            }
            validateChoices(product, item);
            String iceLevel = item.iceLevel() == null ? null : item.iceLevel().trim().toUpperCase(Locale.ROOT);
            String temperature = item.temperature() == null ? null : item.temperature().trim().toUpperCase(Locale.ROOT);
            BigDecimal lineTotal = unitPrice.add(toppingTotal).multiply(BigDecimal.valueOf(item.quantity())).setScale(2, RoundingMode.UNNECESSARY);
            prepared.add(new PreparedItem(item, product, size, unitPrice, toppings, toppingTotal,
                    iceLevel, temperature, lineTotal));
            subtotal = subtotal.add(lineTotal);
            // FREE_ITEM covers the base price of one unit only; size and toppings remain payable.
            productLines.merge(product.getId(),money(product.getPrice()),BigDecimal::max);
        }
        BigDecimal shippingFee = ZERO;
        if ("DELIVERY".equals(fulfillment) && subtotal.compareTo(shippingThreshold) < 0) {
            shippingFee = shippingFeeConfig;
        }
        if (voucherService == null && request.userVoucherId() != null) throw conflict("Voucher checkout is unavailable");
        VoucherService.PriceEvaluation voucher = voucherService == null ? VoucherService.PriceEvaluation.none()
                : voucherService.evaluateForOrder(user,request.userVoucherId(),fulfillment,subtotal,shippingFee,productLines,lockTable);
        BigDecimal discount = voucher.discount();
        BigDecimal total = subtotal.add(shippingFee).subtract(discount);
        if (total.signum() < 0) throw badRequest("Order total cannot be negative");
        String addressText = address == null ? null : joinAddress(address);
        return new Quote(prepared, subtotal, shippingFee, discount, ZERO, total, fulfillment, paymentMethod,
                address == null ? null : address.getId(), address == null ? null : address.getReceiverName(),
                address == null ? null : address.getReceiverPhone(), addressText,
                store == null ? null : store.getId(), store == null ? null : store.getName(),
                table == null ? null : table.getId(), table == null ? null : table.getTableNumber(), table,
                voucher.userVoucher(),voucher.voucher());
    }

    private void validateChoices(Product product, CreateOrderRequest.Item item) {
        if (item.sugarLevel() != null && (!Boolean.TRUE.equals(product.getSupportsSugar()) || item.sugarLevel() % 25 != 0)) {
            throw badRequest("Sugar level is not supported by this product");
        }
        if (item.iceLevel() != null) {
            String ice = item.iceLevel().trim().toUpperCase(Locale.ROOT);
            if (!Boolean.TRUE.equals(product.getSupportsIce()) || !Set.of("NONE", "LESS", "NORMAL").contains(ice)) {
                throw badRequest("Ice level is not supported by this product");
            }
        }
        if (item.temperature() != null) {
            String temperature = item.temperature().trim().toUpperCase(Locale.ROOT);
            if (!Boolean.TRUE.equals(product.getSupportsTemperature()) || !Set.of("HOT", "COLD").contains(temperature)) {
                throw badRequest("Temperature is not supported by this product");
            }
        }
        if (Boolean.TRUE.equals(item.warmUp()) && !Boolean.TRUE.equals(product.getSupportsTemperature())) {
            throw badRequest("This product does not support warming");
        }
        if (Boolean.TRUE.equals(item.warmUp()) && "COLD".equalsIgnoreCase(item.temperature())) {
            throw badRequest("A cold product cannot be warmed");
        }
    }

    private OrderPreviewResponse previewResponse(Quote quote) {
        return quote.toPreview();
    }

    private OrderResponse toResponse(Order order, boolean includeCustomerPhone) {
        List<OrderResponse.ItemResponse> items = order.getDetails().stream().map(detail ->
                new OrderResponse.ItemResponse(detail.getProductId(), detail.getProductName(), detail.getUnitPrice(),
                        detail.getQuantity(), detail.getLineTotal(), detail.getSize(), detail.getSugarLevel(),
                        detail.getIceLevel(), detail.getTemperature(), detail.getWarmUp(), detail.getToppingPrice(),
                        detail.getNote(), detail.getToppings().stream().map(t -> new OrderResponse.ToppingResponse(
                                t.getToppingId(), t.getToppingName(), t.getUnitPrice())).toList())).toList();
        User user = order.getUser();
        return new OrderResponse(order.getId(), user.getId(),
                order.getCustomerName() == null ? user.getName() : order.getCustomerName(), user.getEmail(),
                order.getStatus(), order.getTotalAmount(), TimestampMapper.toOffsetDateTime(order.getCreatedAt()), items,
                includeCustomerPhone ? (order.getCustomerPhone() == null ? user.getPhone() : order.getCustomerPhone()) : null,
                order.getOrderCode(), order.getFulfillment(), order.getShipName(), order.getShipPhone(),
                order.getShipAddress(), order.getShipNote(), order.getNote(), order.getTableNo(), order.getStoreId(),
                order.getStoreName(), order.getTableId(),
                order.getSubtotal(), order.getShippingFee(), order.getDiscountAmount(), order.getTierDiscount(),
                order.getPaymentMethod(), order.getPaymentStatus(), order.getCancelReason(), order.getBeansEarned(),
                TimestampMapper.toOffsetDateTime(order.getUpdatedAt()), order.getRating(), order.getReviewText(), TimestampMapper.toOffsetDateTime(order.getReviewedAt()),
                order.getUserVoucher()==null?null:order.getUserVoucher().getId(),order.getVoucherCode(),order.getVoucherTitle(),order.getVoucherType(),
                "VIETQR".equalsIgnoreCase(order.getPaymentMethod()) && vietQrService != null
                        && !"CANCELLED".equals(order.getStatus())
                        && (order.getPaymentCode() == null || ("PENDING".equals(order.getPaymentStatus())
                        && VietnamTime.now().isBefore(order.getPaymentExpiresAt())))
                        ? vietQrService.imageUrl(order.getPaymentCode() == null ? order.getOrderCode() : order.getPaymentCode(), order.getTotalAmount()) : null,
                TimestampMapper.toOffsetDateTime(order.getPaymentConfirmedAt()), order.getPaymentConfirmedBy(), order.getPaymentReference(), order.getPaymentNote());
    }

    private User requireUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
    }

    private String normalizeIdempotencyKey(String key, CreateOrderRequest request) {
        if (key == null || key.isBlank()) {
            if (request.hasExtendedOptions()) throw badRequest("Idempotency-Key header is required for the extended order API");
            return "LEGACY-" + UUID.randomUUID();
        }
        String normalized = key.trim();
        if (normalized.length() > 100 || normalized.chars().anyMatch(Character::isISOControl)) {
            throw badRequest("Idempotency-Key must be 1 to 100 printable characters");
        }
        return normalized;
    }

    private String fingerprint(CreateOrderRequest request) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(request.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }

    private String normalizeFulfillment(String value) {
        String normalized = value == null || value.isBlank() ? "PICKUP" : value.trim().toUpperCase(Locale.ROOT);
        if (!Set.of("DELIVERY", "PICKUP", "DINE_IN").contains(normalized)) throw badRequest("Fulfillment is invalid");
        return normalized;
    }

    private String normalizePaymentMethod(String value) {
        String normalized = value == null || value.isBlank() ? "CASH" : value.trim().toUpperCase(Locale.ROOT);
        if ("BANKING".equals(normalized)) normalized = "VIETQR";
        if (!Set.of("CASH", "COD", "VIETQR").contains(normalized)) throw badRequest("Payment method is invalid");
        return normalized;
    }

    private String normalizeStatus(String value) {
        if (value == null || value.isBlank()) return null;
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        try { OrderStatus.valueOf(normalized); }
        catch (IllegalArgumentException ex) { throw badRequest("Order status is invalid"); }
        return normalized;
    }

    private String joinAddress(Address address) {
        return Stream.of(address.getStreet(), address.getWard(), address.getDistrict(), address.getProvince(), address.getDetail())
                .filter(value -> value != null && !value.isBlank()).map(String::trim).collect(java.util.stream.Collectors.joining(", "));
    }

    private BigDecimal money(BigDecimal value) {
        if (value == null || value.signum() < 0) throw conflict("Configured price is invalid");
        try { return value.setScale(2, RoundingMode.UNNECESSARY); }
        catch (ArithmeticException ex) { throw conflict("Configured price has more than two decimal places"); }
    }

    private String trimToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private ResponseStatusException badRequest(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private ResponseStatusException conflict(String message) { return new ResponseStatusException(HttpStatus.CONFLICT, message); }

    private void validateRequest(CreateOrderRequest request) {
        if (request == null || request.items() == null || request.items().isEmpty() || request.items().size() > 50) {
            throw badRequest("Order items are invalid");
        }
        for (CreateOrderRequest.Item item : request.items()) {
            if (item == null || item.productId() == null || item.productId() < 1 || item.quantity() == null
                    || item.quantity() < 1 || item.quantity() > 100) throw badRequest("Product or quantity is invalid");
            if (item.note() != null && item.note().length() > 1000) throw badRequest("Item note is too long");
        }
    }

    private record PreparedItem(CreateOrderRequest.Item request, Product product, String size,
                                BigDecimal unitPrice, List<Topping> toppings, BigDecimal toppingTotal,
                                String iceLevel, String temperature, BigDecimal lineTotal) { }

    @Transactional(readOnly = true)
    public List<OrderResponse> getAdminOrdersForTable(Long tableId) {
        if (!cafeTableService.adminTables(null, null, null).stream().anyMatch(t -> t.id().equals(tableId)))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Table not found");
        return orderRepository.findAllByTableIdOrderByCreatedAtDesc(tableId).stream().map(o -> toResponse(o, true)).toList();
    }

    private record Quote(List<PreparedItem> preparedItems, BigDecimal subtotal, BigDecimal shippingFee,
                         BigDecimal discountAmount, BigDecimal tierDiscount, BigDecimal total,
                         String fulfillment, String paymentMethod, Long addressId, String shipName,
                         String shipPhone, String shipAddress, Long storeId, String storeName,
                         Long tableId, String tableNo, CafeTable table,UserVoucher userVoucher,Voucher voucher) {
        OrderPreviewResponse toPreview() {
            List<OrderPreviewResponse.Item> items = preparedItems.stream().map(item ->
                    new OrderPreviewResponse.Item(item.product.getId(), item.product.getName(), item.size,
                            item.unitPrice, item.request.quantity(), item.toppings.stream().map(t ->
                            new OrderPreviewResponse.Topping(t.getId(), t.getName(), t.getPrice())).toList(),
                            item.request.sugarLevel(), item.iceLevel, item.temperature,
                            Boolean.TRUE.equals(item.request.warmUp()), item.request.note(), item.lineTotal)).toList();
            return new OrderPreviewResponse(items, subtotal, shippingFee, discountAmount, tierDiscount,
                    total, fulfillment, paymentMethod, "VIETQR".equals(paymentMethod) ? "PENDING" : "UNPAID",userVoucher==null?null:userVoucher.getId(),
                    voucher==null?null:voucher.getCode(),voucher==null?null:voucher.getTitle(),voucher==null?null:voucher.getType().name());
        }
    }
}
