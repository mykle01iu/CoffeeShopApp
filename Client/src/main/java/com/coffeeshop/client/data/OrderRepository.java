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

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Response;

public final class OrderRepository {
    private static String cacheEmail = "";
    private static final List<Order> ORDERS = new ArrayList<>();
    private static final Map<String, Long> BACKEND_IDS = new HashMap<>();
    private OrderRepository() { }

    public interface PlaceOrderCallback { void onSuccess(Order order); void onError(String message, boolean authExpired); }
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
    public static synchronized long getBackendId(String displayId) {
        Long id = BACKEND_IDS.get(displayId);
        return id == null ? -1L : id;
    }

    public static void fetchMyOrders(Context context, OrdersCallback callback) {
        Context app = context.getApplicationContext();
        ApiClient.get(app).getMyOrders().enqueue(new retrofit2.Callback<List<OrderResponseDto>>() {
            @Override public void onResponse(Call<List<OrderResponseDto>> call, Response<List<OrderResponseDto>> response) {
                if (response.code() == 401 || response.code() == 403) { expire(app, callback); return; }
                if (!response.isSuccessful() || response.body() == null) {
                    callback.onError(ApiErrors.fromResponse(response, "Không tải được danh sách đơn hàng"), false); return;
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
                callback.onError(ApiErrors.fromFailure(t), false);
            }
        });
    }

    private static Product findProduct(int id) {
        for (Product product : CatalogStore.getProducts()) if (product.id == id) return product;
        return null;
    }

    public static void fetchOrderHistory(Context context, long backendId, HistoryCallback callback) {
        Context app = context.getApplicationContext();
        ApiClient.get(app).getOrderHistory(backendId).enqueue(new retrofit2.Callback<List<OrderStatusHistoryDto>>() {
            @Override public void onResponse(Call<List<OrderStatusHistoryDto>> call, Response<List<OrderStatusHistoryDto>> response) {
                if (response.code() == 401 || response.code() == 403) { SessionManager.clear(app); clearCache(); callback.onError("Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại", true); return; }
                if (!response.isSuccessful() || response.body() == null) { callback.onError(ApiErrors.fromResponse(response, "Không tải được lịch sử trạng thái"), false); return; }
                callback.onSuccess(response.body());
            }
            @Override public void onFailure(Call<List<OrderStatusHistoryDto>> call, Throwable t) { callback.onError(ApiErrors.fromFailure(t), false); }
        });
    }

    private static void expire(Context context, OrdersCallback callback) {
        SessionManager.clear(context); clearCache();
        callback.onError("Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại", true);
    }

    public static void placeOrderRemote(Context context, PaymentMethod method, Address delivery, String note,
                                        int shippingFee, int discount, String voucherCode, PlaceOrderCallback callback) {
        Context app = context.getApplicationContext();
        List<OrderLine> lines = CartRepository.toSelectedOrderItems(app);
        if (lines.isEmpty()) { callback.onError("Chưa chọn món nào để đặt", false); return; }
        if (lines.size() > 50) { callback.onError("Giỏ tối đa 50 món", false); return; }
        List<CartItem> cartItems = new ArrayList<>(CartRepository.getSelectedItems(app));
        String accountEmail = SessionManager.getEmail(app);
        List<CreateOrderRequestDto.Item> requestItems = new ArrayList<>();
        for (OrderLine line : lines) requestItems.add(new CreateOrderRequestDto.Item(line.productId, line.quantity));
        ApiClient.get(app).createOrder(new CreateOrderRequestDto(requestItems)).enqueue(new retrofit2.Callback<OrderResponseDto>() {
            @Override public void onResponse(Call<OrderResponseDto> call, Response<OrderResponseDto> response) {
                if (response.code() == 401 || response.code() == 403) { SessionManager.clear(app); clearCache(); callback.onError("Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại", true); return; }
                OrderResponseDto dto = response.body();
                if (!response.isSuccessful() || dto == null || dto.id == null) { callback.onError(orderError(response), false); return; }
                String receiver = delivery == null ? "" : delivery.receiverName;
                String phone = delivery == null ? "" : delivery.phone;
                String address = delivery == null ? "" : delivery.getFullAddress();
                OrderExtras extras = OrderExtrasStore.fromCart(cartItems, receiver, phone, address,
                        (method == null ? PaymentMethod.CASH : method).name(), note == null ? "" : note);
                extras.shippingFee = shippingFee;
                extras.discount = discount;
                extras.voucherCode = voucherCode;
                OrderExtrasStore.save(app, accountEmail, dto.id, extras);
                Order order = OrderMapper.toOrder(dto, productId -> findProduct(productId), extras, R.drawable.logo_moc_mien_icon);
                synchronized (OrderRepository.class) { alignAccount(app); ORDERS.add(0, order); BACKEND_IDS.put(order.id, dto.id); }
                CartRepository.removeSelected(app);
                callback.onSuccess(order);
            }
            @Override public void onFailure(Call<OrderResponseDto> call, Throwable t) { callback.onError(ApiErrors.fromFailure(t), false); }
        });
    }

    private static String orderError(Response<?> response) {
        String msg = ApiErrors.fromResponse(response, "Không thể tạo đơn hàng. Vui lòng thử lại.");
        switch (msg) {
            case "San pham bi trung trong don": return "Sản phẩm bị trùng trong đơn";
            case "San pham hoac so luong khong hop le": return "Sản phẩm hoặc số lượng không hợp lệ";
            case "Danh sach san pham khong hop le": return "Danh sách sản phẩm không hợp lệ";
            case "Khong tim thay san pham": return "Không tìm thấy sản phẩm";
            case "San pham dang ngung ban": return "Sản phẩm đang ngừng bán";
            default: break;
        }
        if (response.code() == 404) return "Không tìm thấy sản phẩm";
        if (response.code() == 409) return "Sản phẩm đang ngừng bán";
        return msg;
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
