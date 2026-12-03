package com.coffeeshop.client.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.coffeeshop.client.model.CartItem;
import com.coffeeshop.client.model.Order;
import com.coffeeshop.client.model.OrderStatus;
import com.coffeeshop.client.model.Address;
import com.coffeeshop.client.model.PaymentMethod;
import com.coffeeshop.client.model.Voucher;
import com.coffeeshop.client.model.VoucherType;
import com.coffeeshop.client.model.OrderLine;
import com.coffeeshop.client.model.OrderMapper;
import com.coffeeshop.client.data.remote.ApiClient;
import com.coffeeshop.client.data.remote.ApiErrors;
import com.coffeeshop.client.data.remote.dto.CreateOrderRequestDto;
import com.coffeeshop.client.data.remote.dto.OrderResponseDto;
import com.coffeeshop.client.data.session.SessionManager;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Response;

public final class OrderRepository {
    private static int orderCounter = 82122;
    private static final List<Order> ORDER_LIST = new ArrayList<>();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private OrderRepository() { }

    public interface PlaceOrderCallback {
        void onSuccess(Order order);
        void onError(String message, boolean authExpired);
    }

    public static synchronized List<Order> getOrders(Context context) {
        return Collections.unmodifiableList(new ArrayList<>(ORDER_LIST));
    }

    /** @deprecated Đơn giả, không dùng cho Checkout. */
    @Deprecated
    public static synchronized Order placeOrder(Context context, PaymentMethod paymentMethod, Address delivery, String note, String voucherCode) {
        if (context == null) return null;

        List<CartItem> cartItems = CartRepository.getItems(context);
        int subtotal = CartRepository.subtotal(context);
        int shippingFee = 15000;

        Voucher v = VoucherRepository.getVoucherByCode(voucherCode);
        int discount = VoucherRepository.calculateDiscount(v, subtotal, shippingFee);
        if (v != null && v.type == VoucherType.FREESHIP) {
            shippingFee = 0;
        }

        int total = Math.max(0, subtotal + shippingFee - discount);
        int pointsEarned = total / 10000; // 1 điểm cho mỗi 10.000đ
        String orderId = "#" + String.format(Locale.getDefault(), "%06d", orderCounter++);
        String dateStr = new SimpleDateFormat("HH:mm dd/MM/yyyy", Locale.getDefault()).format(new Date());

        Order newOrder = new Order(
                orderId,
                cartItems,
                subtotal,
                shippingFee,
                discount,
                total,
                voucherCode,
                paymentMethod != null ? paymentMethod : PaymentMethod.CASH,
                delivery.receiverName,
                delivery.phone,
                delivery.getFullAddress(),
                note != null ? note : "",
                dateStr,
                OrderStatus.PREPARING,
                pointsEarned
        );

        ORDER_LIST.add(0, newOrder);
        CartRepository.clear(context);

        // Giả lập: sau 15 giây tự chuyển sang COMPLETED và cộng điểm
        MAIN_HANDLER.postDelayed(() -> completeOrder(newOrder.id), 15000L);

        return newOrder;
    }

    /** Gửi giỏ hàng lên backend để tạo đơn thật. */
    public static void placeOrderRemote(Context context, PaymentMethod method, Address delivery, String note, PlaceOrderCallback callback) {
        if (context == null || callback == null) return;
        Context app = context.getApplicationContext();
        List<OrderLine> orderLines = CartRepository.toSelectedOrderItems(app);
        if (orderLines.isEmpty()) {
            callback.onError("Chưa chọn món nào để đặt", false);
            return;
        }
        if (orderLines.size() > 50) {
            callback.onError("Giỏ tối đa 50 món", false);
            return;
        }

        List<CartItem> cartItems = new ArrayList<>(CartRepository.getSelectedItems(app));
        List<CreateOrderRequestDto.Item> requestItems = new ArrayList<>();
        for (OrderLine line : orderLines) requestItems.add(new CreateOrderRequestDto.Item(line.productId, line.quantity));
        CreateOrderRequestDto request = new CreateOrderRequestDto(requestItems);

        ApiClient.get(app).createOrder(request).enqueue(new retrofit2.Callback<OrderResponseDto>() {
            @Override
            public void onResponse(Call<OrderResponseDto> call, Response<OrderResponseDto> response) {
                if (response.code() == 401 || response.code() == 403) {
                    SessionManager.clear(app);
                    callback.onError("Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại", true);
                    return;
                }
                OrderResponseDto body = response.body();
                if (!response.isSuccessful() || body == null || body.id == null) {
                    callback.onError(orderError(response), false);
                    return;
                }

                int total = body.totalAmount == null ? 0 : body.totalAmount.intValue();
                Address safeDelivery = delivery;
                String receiverName = safeDelivery == null ? "" : safeDelivery.receiverName;
                String phone = safeDelivery == null ? "" : safeDelivery.phone;
                String fullAddress = safeDelivery == null ? "" : safeDelivery.getFullAddress();
                PaymentMethod safeMethod = method == null ? PaymentMethod.CASH : method;
                String createdAt = OrderMapper.formatCreatedAt(body.createdAt);
                Order order = new Order(
                        OrderMapper.formatOrderId(body.id),
                        cartItems,
                        total,
                        0,
                        0,
                        total,
                        null,
                        safeMethod,
                        receiverName,
                        phone,
                        fullAddress,
                        note == null ? "" : note,
                        createdAt,
                        OrderMapper.mapStatus(body.status),
                        0);
                synchronized (OrderRepository.class) {
                    ORDER_LIST.add(0, order);
                }
                // Chỉ xoá các món vừa đặt; món chưa chọn vẫn nằm trong giỏ.
                CartRepository.removeSelected(app);
                callback.onSuccess(order);
            }

            @Override
            public void onFailure(Call<OrderResponseDto> call, Throwable throwable) {
                callback.onError(ApiErrors.fromFailure(throwable), false);
            }
        });
    }

    private static String orderError(Response<?> response) {
        String backendMessage = ApiErrors.fromResponse(response, "Không thể tạo đơn hàng. Vui lòng thử lại.");
        switch (backendMessage) {
            case "San pham bi trung trong don": return "Sản phẩm bị trùng trong đơn";
            case "San pham hoac so luong khong hop le": return "Sản phẩm hoặc số lượng không hợp lệ";
            case "Danh sach san pham khong hop le": return "Danh sách sản phẩm không hợp lệ";
            case "Khong tim thay san pham": return "Không tìm thấy sản phẩm";
            case "San pham dang ngung ban": return "Sản phẩm đang ngừng bán";
            default: break;
        }
        if (response.code() == 404) return "Không tìm thấy sản phẩm";
        if (response.code() == 409) return "Sản phẩm đang ngừng bán";
        return backendMessage;
    }

    private static synchronized void completeOrder(String orderId) {
        for (int i = 0; i < ORDER_LIST.size(); i++) {
            Order o = ORDER_LIST.get(i);
            if (o.id.equals(orderId) && o.status == OrderStatus.PREPARING) {
                Order updated = new Order(
                        o.id, o.items, o.subtotal, o.shippingFee, o.discount,
                        o.total, o.voucherCode, o.paymentMethod, o.receiverName, o.phone, o.address,
                        o.note, o.createdAt, OrderStatus.COMPLETED, o.pointsEarned
                );
                ORDER_LIST.set(i, updated);
                if (o.pointsEarned > 0) {
                    String dateStr = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date());
                    PointsRepository.addTransaction("Đơn hàng " + o.id, o.pointsEarned, dateStr);
                }
                break;
            }
        }
    }

    public static synchronized boolean cancelOrder(Context context, String orderId) {
        if (orderId == null) return false;
        for (int i = 0; i < ORDER_LIST.size(); i++) {
            Order o = ORDER_LIST.get(i);
            if (o.id.equals(orderId) && o.status == OrderStatus.PREPARING) {
                Order cancelled = new Order(
                        o.id, o.items, o.subtotal, o.shippingFee, o.discount,
                        o.total, o.voucherCode, o.paymentMethod, o.receiverName, o.phone, o.address,
                        o.note, o.createdAt, OrderStatus.CANCELLED, 0
                );
                ORDER_LIST.set(i, cancelled);

                // Trả lại voucher nếu có
                if (o.voucherCode != null && !o.voucherCode.isEmpty()) {
                    VoucherRepository.restore(context, o.voucherCode);
                }
                return true;
            }
        }
        return false;
    }

    public static synchronized CartRepository.ChangeResult reorder(Context context, Order order) {
        if (context == null || order == null || order.items == null) return CartRepository.ChangeResult.OK;
        for (CartItem item : order.items) {
            CartRepository.ChangeResult result = CartRepository.add(context, item.product, item.options, item.quantity);
            if (result != CartRepository.ChangeResult.OK) return result;
        }
        return CartRepository.ChangeResult.OK;
    }

    public static synchronized Order getOrderById(String orderId) {
        if (orderId == null) return null;
        for (Order o : ORDER_LIST) {
            if (o.id.equals(orderId)) return o;
        }
        return null;
    }
}
