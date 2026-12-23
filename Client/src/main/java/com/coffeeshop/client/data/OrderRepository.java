package com.coffeeshop.client.data;

import android.content.Context;

import com.coffeeshop.client.R;
import com.coffeeshop.client.catalog.data.CatalogStore;
import com.coffeeshop.client.catalog.model.Product;
import com.coffeeshop.client.data.remote.ApiClient;
import com.coffeeshop.client.data.remote.ApiErrors;
import com.coffeeshop.client.data.remote.dto.CreateOrderRequestDto;
import com.coffeeshop.client.data.remote.dto.OrderResponseDto;
import com.coffeeshop.client.data.remote.dto.OrderStatusHistoryDto;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.model.Address;
import com.coffeeshop.client.model.CartItem;
import com.coffeeshop.client.model.Order;
import com.coffeeshop.client.model.OrderExtras;
import com.coffeeshop.client.model.SelectedOptions;
import com.coffeeshop.client.model.OrderLine;
import com.coffeeshop.client.model.OrderMapper;
import com.coffeeshop.client.model.OrderStatus;
import com.coffeeshop.client.model.PaymentMethod;
import com.coffeeshop.client.ui.common.NetworkUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import retrofit2.Call;
import retrofit2.Response;

public final class OrderRepository {
    private static String cacheEmail = "";
    private static final List<Order> ORDERS = new ArrayList<>();
    private static final Map<String, Long> BACKEND_IDS = new HashMap<>();
    private static boolean placeOrderInFlight;
    private static Order completedOrderPendingCheckout;
    private static Object checkoutListenerOwner;
    private static PlaceOrderCallback checkoutListener;
    private static Call<com.coffeeshop.client.data.remote.dto.OrderActionDtos.OrderPreviewResponseDto> activePreviewCall;
    private OrderRepository() { }

    public interface PlaceOrderCallback { void onSuccess(Order order); void onError(String message, boolean authExpired); }
    public interface PreviewCallback { void onSuccess(int subtotal, int shippingFee, int discount, int total); void onError(String message); }
    public interface OrdersCallback { void onSuccess(List<Order> orders); void onError(String message, boolean authExpired); }
    public interface HistoryCallback { void onSuccess(List<OrderStatusHistoryDto> history); void onError(String message, boolean authExpired); }
    public static final class ReorderResult {
        public final int added, skipped;
        public final CartRepository.ChangeResult limit;
        ReorderResult(int added, int skipped, CartRepository.ChangeResult limit) { this.added=added; this.skipped=skipped; this.limit=limit; }
    }

    private static synchronized void alignAccount(Context context) {
        String email = SessionManager.getEmail(context);
        if (email == null) email = "";
        if (!email.equals(cacheEmail)) {
            cacheEmail = email;
            ORDERS.clear();
            BACKEND_IDS.clear();
        }
    }

    public static synchronized void clearCache() { ORDERS.clear(); BACKEND_IDS.clear(); cacheEmail = ""; }
    public static synchronized List<Order> getOrders(Context context) {
        alignAccount(context);
        return Collections.unmodifiableList(new ArrayList<>(ORDERS));
    }
    public static synchronized Order getCachedOrder(String id) {
        for (Order order : ORDERS) if (order.id.equals(id)) return order;
        return null;
    }
    public static synchronized Order getOrderById(String id) { return getCachedOrder(id); }

    public static synchronized void markOrderReviewed(String id, int rating, String reviewText, String reviewedAt) {
        if (id == null) return;
        for (int i = 0; i < ORDERS.size(); i++) {
            Order existing = ORDERS.get(i);
            if (id.equals(existing.id)) {
                ORDERS.set(i, existing.withReview(rating, reviewText, reviewedAt));
                break;
            }
        }
    }
    public static synchronized long getBackendId(String displayId) {
        Long id = BACKEND_IDS.get(displayId);
        return id == null ? -1L : id;
    }

    public static synchronized boolean isPlaceOrderInFlight() { return placeOrderInFlight; }

    public static synchronized Order consumeCompletedOrder() {
        Order order = completedOrderPendingCheckout;
        completedOrderPendingCheckout = null;
        return order;
    }

    public static synchronized void setCheckoutListener(Object owner, PlaceOrderCallback listener) {
        checkoutListenerOwner = owner;
        checkoutListener = listener;
    }

    public static synchronized void clearCheckoutListener(Object owner) {
        if (checkoutListenerOwner == owner) { checkoutListenerOwner = null; checkoutListener = null; }
    }

    public static void fetchMyOrders(Context context, OrdersCallback callback) {
        Context app = context.getApplicationContext();
        if (!NetworkUtils.isOnline(app)) { callback.onError(app.getString(R.string.offline_message), false); return; }
        ApiClient.get(app).getMyOrders().enqueue(new retrofit2.Callback<List<OrderResponseDto>>() {
            @Override public void onResponse(Call<List<OrderResponseDto>> call, Response<List<OrderResponseDto>> response) {
                if (response.code() == 401) { callback.onError(app.getString(R.string.session_expired_message), true); return; }
                if (!response.isSuccessful() || response.body() == null) {
                    callback.onError(ApiErrors.fromResponse(response, app.getString(R.string.order_fetch_error)), false); return;
                }
                List<Order> mapped = new ArrayList<>();
                Map<String, Long> ids = new HashMap<>();
                for (OrderResponseDto dto : response.body()) {
                    if (dto == null || dto.id == null) continue;
                    Order order = OrderMapper.toOrder(dto, productId -> findProduct(productId),
                            OrderExtrasStore.get(app, SessionManager.getEmail(app), dto.id), R.drawable.logo_moc_mien_icon);
                    if (order != null) { mapped.add(order); ids.put(order.id, dto.id); }
                }
                synchronized (OrderRepository.class) {
                    alignAccount(app); ORDERS.clear(); ORDERS.addAll(mapped); BACKEND_IDS.clear(); BACKEND_IDS.putAll(ids);
                }
                callback.onSuccess(Collections.unmodifiableList(new ArrayList<>(mapped)));
            }
            @Override public void onFailure(Call<List<OrderResponseDto>> call, Throwable t) {
                if (!call.isCanceled()) callback.onError(ApiErrors.fromFailure(t), false);
            }
        });
    }

    private static Product findProduct(int id) {
        for (Product product : CatalogStore.getProducts()) if (product.id == id) return product;
        return null;
    }

    public static void fetchOrderHistory(Context context, long backendId, HistoryCallback callback) {
        Context app = context.getApplicationContext();
        if (!NetworkUtils.isOnline(app)) { callback.onError(app.getString(R.string.offline_message), false); return; }
        ApiClient.get(app).getOrderHistory(backendId).enqueue(new retrofit2.Callback<List<OrderStatusHistoryDto>>() {
            @Override public void onResponse(Call<List<OrderStatusHistoryDto>> call, Response<List<OrderStatusHistoryDto>> response) {
                if (response.code() == 401) { callback.onError(app.getString(R.string.session_expired_message), true); return; }
                if (!response.isSuccessful() || response.body() == null) { callback.onError(ApiErrors.fromResponse(response, app.getString(R.string.order_history_fetch_error)), false); return; }
                callback.onSuccess(response.body());
            }
            @Override public void onFailure(Call<List<OrderStatusHistoryDto>> call, Throwable t) { if (!call.isCanceled()) callback.onError(ApiErrors.fromFailure(t), false); }
        });
    }

    private static void expire(Context context, OrdersCallback callback) {
        SessionManager.clear(context); clearCache();
        callback.onError(context.getString(R.string.session_expired_message), true);
    }

    public static void previewOrderRemote(Context context, PaymentMethod method, Address delivery,
                                          String note, String voucherCode, PreviewCallback callback) {
        Context app = context.getApplicationContext();
        synchronized (OrderRepository.class) {
            if (activePreviewCall != null) {
                activePreviewCall.cancel();
                activePreviewCall = null;
            }
        }
        if (!SessionManager.isLoggedIn(app)) {
            if (callback != null) callback.onError(app.getString(R.string.session_expired_message));
            return;
        }
        if (!NetworkUtils.isOnline(app)) {
            if (callback != null) callback.onError(app.getString(R.string.offline_message));
            return;
        }
        List<CartItem> cartItems = new ArrayList<>(CartRepository.getSelectedItems(app));
        List<OrderLine> lines = CartRepository.toSelectedOrderItems(app);
        if (cartItems.isEmpty() && lines.isEmpty()) {
            if (callback != null) callback.onError(app.getString(R.string.checkout_no_selected_items));
            return;
        }
        ensureBackendAddressId(app, delivery, new AddressIdCallback() {
            @Override
            public void onReady(Long addressId) {
                CreateOrderRequestDto body = buildOrderRequest(cartItems, lines, method, delivery, addressId, note, voucherCode);
                if (body.items == null || body.items.isEmpty()) {
                    if (callback != null) callback.onError(app.getString(R.string.checkout_no_selected_items));
                    return;
                }
                Call<com.coffeeshop.client.data.remote.dto.OrderActionDtos.OrderPreviewResponseDto> call =
                        ApiClient.get(app).previewOrder(body);
                synchronized (OrderRepository.class) {
                    if (activePreviewCall != null) activePreviewCall.cancel();
                    activePreviewCall = call;
                }
                call.enqueue(
                        new retrofit2.Callback<com.coffeeshop.client.data.remote.dto.OrderActionDtos.OrderPreviewResponseDto>() {
                            @Override
                            public void onResponse(
                                    Call<com.coffeeshop.client.data.remote.dto.OrderActionDtos.OrderPreviewResponseDto> call,
                                    Response<com.coffeeshop.client.data.remote.dto.OrderActionDtos.OrderPreviewResponseDto> response) {
                                if (call.isCanceled()) return;
                                if (response.code() == 404 && delivery != null && addressId != null) {
                                    recreateAddressForCurrentUser(app, delivery, new AddressIdCallback() {
                                        @Override
                                        public void onReady(Long newId) {
                                            CreateOrderRequestDto retryBody = buildOrderRequest(
                                                    cartItems, lines, method, delivery, newId, note, voucherCode);
                                            Call<com.coffeeshop.client.data.remote.dto.OrderActionDtos.OrderPreviewResponseDto> retryCall =
                                                    ApiClient.get(app).previewOrder(retryBody);
                                            synchronized (OrderRepository.class) {
                                                activePreviewCall = retryCall;
                                            }
                                            retryCall.enqueue(
                                                    new retrofit2.Callback<com.coffeeshop.client.data.remote.dto.OrderActionDtos.OrderPreviewResponseDto>() {
                                                        @Override
                                                        public void onResponse(
                                                                Call<com.coffeeshop.client.data.remote.dto.OrderActionDtos.OrderPreviewResponseDto> c2,
                                                                Response<com.coffeeshop.client.data.remote.dto.OrderActionDtos.OrderPreviewResponseDto> r2) {
                                                            handlePreviewResponse(app, r2, callback);
                                                        }

                                                        @Override
                                                        public void onFailure(
                                                                Call<com.coffeeshop.client.data.remote.dto.OrderActionDtos.OrderPreviewResponseDto> c2,
                                                                Throwable t2) {
                                                            if (!c2.isCanceled() && callback != null) {
                                                                callback.onError(ApiErrors.fromFailure(t2));
                                                            }
                                                        }
                                                    });
                                        }

                                        @Override
                                        public void onError(String message, boolean authExpired) {
                                            if (callback != null) callback.onError(message);
                                        }
                                    });
                                    return;
                                }
                                handlePreviewResponse(app, response, callback);
                            }

                            @Override
                            public void onFailure(
                                    Call<com.coffeeshop.client.data.remote.dto.OrderActionDtos.OrderPreviewResponseDto> call,
                                    Throwable t) {
                                if (!call.isCanceled() && callback != null) callback.onError(ApiErrors.fromFailure(t));
                            }
                        });
            }

            @Override
            public void onError(String message, boolean authExpired) {
                if (callback != null) callback.onError(message);
            }
        });
    }

    private interface AddressIdCallback {
        void onReady(Long addressId);
        void onError(String message, boolean authExpired);
    }

    private static void handlePreviewResponse(
            Context app,
            Response<com.coffeeshop.client.data.remote.dto.OrderActionDtos.OrderPreviewResponseDto> response,
            PreviewCallback callback) {
        if (!response.isSuccessful() || response.body() == null) {
            android.util.Log.w("OrderRepo", "previewOrder failed HTTP " + response.code());
            if (callback != null) {
                callback.onError(ApiErrors.fromResponse(response, app.getString(R.string.order_create_error)));
            }
            return;
        }
        com.coffeeshop.client.data.remote.dto.OrderActionDtos.OrderPreviewResponseDto p = response.body();
        int sub = p.subtotal == null ? 0 : p.subtotal.intValue();
        int ship = p.shippingFee == null ? 0 : p.shippingFee.intValue();
        int disc = p.discountAmount == null ? 0 : p.discountAmount.intValue();
        int tot = p.totalAmount == null ? Math.max(0, sub + ship - disc) : p.totalAmount.intValue();
        if (callback != null) callback.onSuccess(sub, ship, disc, tot);
    }

    private static void ensureBackendAddressId(Context app, Address delivery, AddressIdCallback cb) {
        if (delivery == null) {
            cb.onReady(null);
            return;
        }
        Long existing = parsePositiveId(delivery.id);
        if (existing != null) {
            cb.onReady(existing);
            return;
        }
        recreateAddressForCurrentUser(app, delivery, cb);
    }

    private static void recreateAddressForCurrentUser(Context app, Address delivery, AddressIdCallback cb) {
        com.coffeeshop.client.data.remote.dto.AddressDto req = new com.coffeeshop.client.data.remote.dto.AddressDto();
        if (delivery.label == Address.AddressLabel.OFFICE) {
            req.label = "WORK";
        } else if (delivery.label == Address.AddressLabel.OTHER) {
            req.label = "OTHER";
            req.customLabel = "Khác";
        } else {
            req.label = "HOME";
        }
        req.receiverName = delivery.receiverName != null && !delivery.receiverName.trim().isEmpty()
                ? delivery.receiverName.trim() : "Khách hàng";
        req.receiverPhone = delivery.phone != null && !delivery.phone.trim().isEmpty()
                ? delivery.phone.trim() : "0900000000";
        req.street = delivery.street != null && !delivery.street.trim().isEmpty()
                ? delivery.street.trim() : "-";
        req.ward = delivery.ward != null && !delivery.ward.trim().isEmpty()
                ? delivery.ward.trim() : "-";
        req.district = delivery.district != null && !delivery.district.trim().isEmpty()
                ? delivery.district.trim() : "-";
        req.province = delivery.city != null && !delivery.city.trim().isEmpty()
                ? delivery.city.trim() : "-";
        req.isDefault = delivery.isDefault;
        ApiClient.get(app).createAddress(req).enqueue(new retrofit2.Callback<com.coffeeshop.client.data.remote.dto.AddressDto>() {
            @Override
            public void onResponse(
                    Call<com.coffeeshop.client.data.remote.dto.AddressDto> call,
                    Response<com.coffeeshop.client.data.remote.dto.AddressDto> response) {
                if (response.code() == 401) {
                    cb.onError(app.getString(R.string.session_expired_message), true);
                    return;
                }
                if (!response.isSuccessful() || response.body() == null || response.body().id == null) {
                    android.util.Log.w("OrderRepo", "createAddress failed HTTP " + response.code());
                    cb.onError(ApiErrors.fromResponse(response, app.getString(R.string.order_create_error)), false);
                    return;
                }
                long newId = response.body().id;
                AddressRepository.get(app).replaceId(delivery.id, String.valueOf(newId));
                cb.onReady(newId);
            }

            @Override
            public void onFailure(Call<com.coffeeshop.client.data.remote.dto.AddressDto> call, Throwable t) {
                if (!call.isCanceled()) cb.onError(ApiErrors.fromFailure(t), false);
            }
        });
    }

    private static CreateOrderRequestDto buildOrderRequest(
            List<CartItem> cartItems, List<OrderLine> lines, PaymentMethod method,
            Address delivery, Long deliveryAddressId, String note, String voucherCode) {
        List<CreateOrderRequestDto.Item> requestItems = new ArrayList<>();
        for (CartItem ci : cartItems) {
            if (ci.product == null || ci.product.id <= 0) continue;
            CreateOrderRequestDto.Item reqItem = new CreateOrderRequestDto.Item(
                    (long) ci.product.id, ci.quantity);
            com.coffeeshop.client.data.remote.dto.ProductDto dto = CatalogStore.dtoOf(ci.product.id);
            if (ci.options != null) {
                if (ci.options.size != null) {
                    reqItem.size = resolveOrderSize(dto, ci.options.size.name());
                }
                if (ci.options.sugar != null && supportsSugar(dto)) {
                    reqItem.sugarLevel = mapSugar(ci.options.sugar);
                }
                if (ci.options.ice != null && supportsIce(dto)) {
                    reqItem.iceLevel = mapIce(ci.options.ice);
                }
                if (supportsTemperature(dto)) {
                    reqItem.temperature = ci.options.warmUp ? "HOT" : "COLD";
                    if (ci.options.warmUp) {
                        reqItem.warmUp = true;
                    }
                }
                List<Long> toppingIds = resolveToppingIds(dto, ci.options.toppings);
                if (!toppingIds.isEmpty()) {
                    reqItem.toppingIds = toppingIds;
                }
                if (ci.options.note != null && !ci.options.note.trim().isEmpty()) {
                    reqItem.note = ci.options.note.trim();
                }
            }
            requestItems.add(reqItem);
        }
        if (requestItems.isEmpty()) {
            for (OrderLine line : lines) {
                if (line.productId > 0) requestItems.add(new CreateOrderRequestDto.Item(line.productId, line.quantity));
            }
        }
        CreateOrderRequestDto body = new CreateOrderRequestDto(requestItems);
        String cleanNote = note == null || note.trim().isEmpty() ? null : note.trim();
        if (deliveryAddressId != null) {
            body.fulfillment = "DELIVERY";
            body.addressId = deliveryAddressId;
            body.shipNote = cleanNote;
        } else {
            body.fulfillment = "PICKUP";
        }
        body.paymentMethod = (method == null || method == PaymentMethod.CASH) ? "COD" : "VIETQR";
        body.note = cleanNote;
        body.userVoucherId = VoucherRepository.getUserVoucherId(voucherCode);
        return body;
    }

    public static void placeOrderRemote(Context context, PaymentMethod method, Address delivery, String note,
                                        int shippingFee, int discount, String voucherCode, PlaceOrderCallback callback) {
        Context app = context.getApplicationContext();
        synchronized (OrderRepository.class) {
            if (placeOrderInFlight) {
                callback.onError(app.getString(R.string.checkout_order_in_progress), false);
                return;
            }
            placeOrderInFlight = true;
        }
        if (!NetworkUtils.isOnline(app)) { endPlaceOrder(); callback.onError(app.getString(R.string.offline_message), false); return; }
        List<OrderLine> lines = CartRepository.toSelectedOrderItems(app);
        if (lines.isEmpty()) { endPlaceOrder(); callback.onError(app.getString(R.string.checkout_no_selected_items), false); return; }
        if (lines.size() > 50) { endPlaceOrder(); callback.onError(app.getString(R.string.cart_limit_products), false); return; }
        List<CartItem> cartItems = new ArrayList<>(CartRepository.getSelectedItems(app));
        String accountEmail = SessionManager.getEmail(app);
        ensureBackendAddressId(app, delivery, new AddressIdCallback() {
            @Override
            public void onReady(Long addressId) {
                sendCreateOrder(app, cartItems, lines, method, delivery, addressId, note, shippingFee, discount, voucherCode, accountEmail, true, callback);
            }

            @Override
            public void onError(String message, boolean authExpired) {
                notifyPlaceOrderError(callback, message, authExpired);
            }
        });
    }

    private static void sendCreateOrder(
            Context app, List<CartItem> cartItems, List<OrderLine> lines, PaymentMethod method,
            Address delivery, Long addressId, String note, int shippingFee, int discount,
            String voucherCode, String accountEmail, boolean allowAddressRetry, PlaceOrderCallback callback) {
        CreateOrderRequestDto body = buildOrderRequest(cartItems, lines, method, delivery, addressId, note, voucherCode);
        String idempotencyKey = UUID.randomUUID().toString();
        ApiClient.get(app).createOrder(idempotencyKey, body).enqueue(new retrofit2.Callback<OrderResponseDto>() {
            @Override public void onResponse(Call<OrderResponseDto> call, Response<OrderResponseDto> response) {
                if (response.code() == 401) { notifyPlaceOrderError(callback, app.getString(R.string.session_expired_message), true); return; }
                if (allowAddressRetry && response.code() == 404 && delivery != null && addressId != null) {
                    recreateAddressForCurrentUser(app, delivery, new AddressIdCallback() {
                        @Override
                        public void onReady(Long newId) {
                            sendCreateOrder(app, cartItems, lines, method, delivery, newId, note, shippingFee, discount, voucherCode, accountEmail, false, callback);
                        }

                        @Override
                        public void onError(String message, boolean authExpired) {
                            notifyPlaceOrderError(callback, message, authExpired);
                        }
                    });
                    return;
                }
                OrderResponseDto dto = response.body();
                if (!response.isSuccessful() || dto == null || dto.id == null) {
                    android.util.Log.w("OrderRepo", "createOrder failed HTTP " + response.code());
                    notifyPlaceOrderError(callback, ApiErrors.fromResponse(response, app.getString(R.string.order_create_error)), false);
                    return;
                }
                String receiver = delivery == null ? "" : delivery.receiverName;
                String phone = delivery == null ? "" : delivery.phone;
                String address = delivery == null ? "" : delivery.getFullAddress();
                OrderExtras extras = OrderExtrasStore.fromCart(cartItems, receiver, phone, address,
                        (method == null ? PaymentMethod.CASH : method).name(), note == null ? "" : note);
                for (CartItem item : cartItems) extras.itemsSubtotal += item.getLineTotal();
                extras.shippingFee = shippingFee;
                extras.discount = discount;
                extras.voucherCode = voucherCode;
                OrderExtrasStore.save(app, accountEmail, dto.id, extras);
                Order order = OrderMapper.toOrder(dto, productId -> findProduct(productId), extras, R.drawable.logo_moc_mien_icon);
                synchronized (OrderRepository.class) { alignAccount(app); ORDERS.add(0, order); BACKEND_IDS.put(order.id, dto.id); completedOrderPendingCheckout = order; placeOrderInFlight = false; }
                CartRepository.removeSelected(app);
                if (voucherCode != null && !voucherCode.trim().isEmpty()) {
                    VoucherRepository.clearSelectedVoucherCode(app);
                }
                com.coffeeshop.client.loyalty.RemoteLoyaltySync.syncMembershipAndVouchers(app, null);
                PlaceOrderCallback activeListener;
                synchronized (OrderRepository.class) { activeListener = checkoutListener; }
                (activeListener == null ? callback : activeListener).onSuccess(order);
            }
            @Override public void onFailure(Call<OrderResponseDto> call, Throwable t) {
                if (call.isCanceled()) endPlaceOrder();
                else notifyPlaceOrderError(callback, ApiErrors.fromFailure(t), false);
            }
        });
    }

    private static int mapSugar(com.coffeeshop.client.model.SugarLevel s) {
        switch (s) {
            case ZERO: return 0;
            case THIRTY: return 25;
            case FIFTY: return 50;
            case SEVENTY: return 75;
            default: return 100;
        }
    }

    private static String mapIce(com.coffeeshop.client.model.IceLevel ice) {
        switch (ice) {
            case NONE: return "NONE";
            case LESS: return "LESS";
            default: return "NORMAL";
        }
    }

    private static String resolveOrderSize(com.coffeeshop.client.data.remote.dto.ProductDto dto, String sizeName) {
        if (sizeName == null || sizeName.trim().isEmpty()) return null;
        if (dto == null) return sizeName;
        if (dto.sizes == null || dto.sizes.isEmpty()) return null;
        for (com.coffeeshop.client.data.remote.dto.ProductDto.SizeDto s : dto.sizes) {
            if (s != null && s.size != null && s.size.trim().equalsIgnoreCase(sizeName.trim())) {
                return s.size.trim();
            }
        }
        return sizeName;
    }

    private static boolean supportsSize(com.coffeeshop.client.data.remote.dto.ProductDto dto, String sizeName) {
        if (dto == null || dto.sizes == null || dto.sizes.isEmpty()) return false;
        for (com.coffeeshop.client.data.remote.dto.ProductDto.SizeDto s : dto.sizes) {
            if (s != null && s.size != null && s.size.equalsIgnoreCase(sizeName)) return true;
        }
        return false;
    }

    private static boolean supportsSugar(com.coffeeshop.client.data.remote.dto.ProductDto dto) {
        return dto != null && dto.customizationOptions != null
                && dto.customizationOptions.sugarPercentages != null
                && !dto.customizationOptions.sugarPercentages.isEmpty();
    }

    private static boolean supportsIce(com.coffeeshop.client.data.remote.dto.ProductDto dto) {
        return dto != null && dto.customizationOptions != null
                && dto.customizationOptions.iceLevels != null
                && !dto.customizationOptions.iceLevels.isEmpty();
    }

    private static boolean supportsTemperature(com.coffeeshop.client.data.remote.dto.ProductDto dto) {
        return dto != null && dto.customizationOptions != null
                && dto.customizationOptions.temperatures != null
                && !dto.customizationOptions.temperatures.isEmpty();
    }

    private static List<Long> resolveToppingIds(
            com.coffeeshop.client.data.remote.dto.ProductDto dto,
            List<com.coffeeshop.client.model.Topping> selected) {
        if (selected == null || selected.isEmpty()) return Collections.emptyList();
        List<Long> ids = new ArrayList<>();
        for (com.coffeeshop.client.model.Topping t : selected) {
            if (t == null) continue;
            Long id = parsePositiveId(t.id);
            if (id == null && dto != null && dto.toppings != null && t.name != null) {
                for (com.coffeeshop.client.data.remote.dto.ProductDto.ToppingDto dt : dto.toppings) {
                    if (dt != null && dt.id != null && dt.id > 0 && t.name.equalsIgnoreCase(dt.name)) {
                        id = dt.id;
                        break;
                    }
                }
            }
            if (id != null && !ids.contains(id)) {
                ids.add(id);
            }
        }
        return ids;
    }

    private static Long parsePositiveId(String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        try {
            long val = Long.parseLong(raw.trim());
            return val > 0 ? val : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    public static void cancelOrderRemote(Context context, String displayId, String reason,
                                         PlaceOrderCallback callback) {
        Context app = context.getApplicationContext();
        long backendId = getBackendId(displayId);
        if (backendId <= 0) {
            if (callback != null) callback.onError(app.getString(R.string.order_history_cancel_unavailable), false);
            return;
        }
        if (!NetworkUtils.isOnline(app)) {
            if (callback != null) callback.onError(app.getString(R.string.offline_message), false);
            return;
        }
        ApiClient.get(app).cancelMyOrder(backendId,
                new com.coffeeshop.client.data.remote.dto.OrderActionDtos.CancelOrderRequestDto(reason))
                .enqueue(new retrofit2.Callback<OrderResponseDto>() {
                    @Override
                    public void onResponse(Call<OrderResponseDto> call, Response<OrderResponseDto> response) {
                        if (response.code() == 401) {
                            if (callback != null) callback.onError(app.getString(R.string.session_expired_message), true);
                            return;
                        }
                        if (!response.isSuccessful() || response.body() == null) {
                            if (callback != null) callback.onError(
                                    ApiErrors.fromResponse(response, app.getString(R.string.order_history_cancel_unavailable)), false);
                            return;
                        }
                        Order updated = OrderMapper.toOrder(response.body(), OrderRepository::findProduct,
                                OrderExtrasStore.get(app, SessionManager.getEmail(app), backendId),
                                R.drawable.logo_moc_mien_icon);
                        synchronized (OrderRepository.class) {
                            for (int i = 0; i < ORDERS.size(); i++) {
                                if (ORDERS.get(i).id.equals(displayId)) {
                                    ORDERS.set(i, updated);
                                    break;
                                }
                            }
                        }
                        if (callback != null) callback.onSuccess(updated);
                    }

                    @Override
                    public void onFailure(Call<OrderResponseDto> call, Throwable t) {
                        if (!call.isCanceled() && callback != null) callback.onError(ApiErrors.fromFailure(t), false);
                    }
                });
    }

    private static synchronized void endPlaceOrder() { placeOrderInFlight = false; }

    private static void notifyPlaceOrderError(PlaceOrderCallback fallback, String message, boolean authExpired) {
        PlaceOrderCallback activeListener;
        synchronized (OrderRepository.class) { placeOrderInFlight = false; activeListener = checkoutListener; }
        (activeListener == null ? fallback : activeListener).onError(message, authExpired);
    }

    public static synchronized CartRepository.ChangeResult reorder(Context context, Order order) {
        if (context == null || order == null || order.items == null) return CartRepository.ChangeResult.OK;
        for (CartItem item : order.items) {
            CartRepository.ChangeResult result = CartRepository.add(context, item.product, item.options, item.quantity);
            if (result != CartRepository.ChangeResult.OK) return result;
        }
        return CartRepository.ChangeResult.OK;
    }

    public static ReorderResult reorderFromHistory(Context context, Order order, OrderExtras extras) {
        int added = 0;
        int skipped = 0;
        if (order == null || order.itemViews == null) return new ReorderResult(0, 0, null);
        for (com.coffeeshop.client.model.OrderItemView view : order.itemViews) {
            Product available = findProduct(view.productId);
            if (available == null) { skipped++; continue; }
            List<OrderExtras.Line> matching = new ArrayList<>();
            if (extras != null && extras.lines != null) for (OrderExtras.Line line : extras.lines) if (line.productId == view.productId) matching.add(line);
            if (matching.size() >= 2) {
                for (OrderExtras.Line line : matching) {
                    CartRepository.ChangeResult result = CartRepository.add(context, available, restoreOptions(line, available, context), line.quantity);
                    if (result != CartRepository.ChangeResult.OK) return new ReorderResult(added, skipped, result);
                    added += line.quantity;
                }
            } else {
                SelectedOptions options = matching.size() == 1 ? restoreOptions(matching.get(0), available, context) : view.options;
                CartRepository.ChangeResult result = CartRepository.add(context, available, options, view.quantity);
                if (result != CartRepository.ChangeResult.OK) return new ReorderResult(added, skipped, result);
                added += view.quantity;
            }
        }
        return new ReorderResult(added, skipped, null);
    }

    private static com.coffeeshop.client.model.SelectedOptions restoreOptions(OrderExtras.Line line, Product product, Context context) {
        com.coffeeshop.client.model.SelectedOptions base = OrderMapper.optionsFrom(line);
        java.util.Set<String> selected = new java.util.HashSet<>();
        if (line.toppingIds != null) selected.addAll(line.toppingIds);
        List<com.coffeeshop.client.model.Topping> toppings = OptionsConfig.toppings(product, selected, context);
        return new com.coffeeshop.client.model.SelectedOptions(base.size, base.sugar, base.ice, toppings, base.warmUp, base.note);
    }
}
