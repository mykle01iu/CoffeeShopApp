package com.coffeeshop.client.model;

import com.coffeeshop.client.catalog.model.Product;
import com.coffeeshop.client.data.remote.dto.OrderResponseDto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Các phép chuyển đổi đơn thuần cho dữ liệu đơn hàng từ backend. */
public final class OrderMapper {
    private static final String INPUT_DATE_FORMAT = "yyyy-MM-dd'T'HH:mm:ss";

    private OrderMapper() { }

    /** Chuyển id backend thành mã đơn hiển thị, tối thiểu sáu chữ số. */
    public static String formatOrderId(long id) {
        return "#" + String.format(Locale.ROOT, "%06d", id);
    }

    /** Chuyển trạng thái backend thành trạng thái được hỗ trợ trong app. */
    public static OrderStatus mapStatus(String status) {
        if (status == null || status.trim().isEmpty()) return OrderStatus.PENDING;
        switch (status.trim().toUpperCase(Locale.ROOT)) {
            case "PENDING": return OrderStatus.PENDING;
            case "PREPARING": return OrderStatus.PREPARING;
            case "COMPLETED": return OrderStatus.COMPLETED;
            case "CANCELLED": return OrderStatus.CANCELLED;
            default: return OrderStatus.PENDING;
        }
    }

    public interface ProductLookup { Product find(int productId); }

    public static Order toOrder(OrderResponseDto dto, ProductLookup lookup, int fallbackImageRes) {
        if (dto == null) return null;
        List<CartItem> items = new ArrayList<>();
        int subtotal = 0;
        if (dto.items != null) {
            for (OrderResponseDto.Item item : dto.items) {
                if (item == null || item.productId == null) continue;
                int productId = item.productId.intValue();
                int quantity = item.quantity == null ? 0 : item.quantity;
                int unitPrice = item.unitPrice == null ? 0 : item.unitPrice.intValue();
                int lineTotal = item.lineTotal == null ? unitPrice * quantity : item.lineTotal.intValue();
                subtotal += lineTotal;
                Product product = lookup == null ? null : lookup.find(productId);
                if (product == null) {
                    product = new Product(productId, item.productName == null ? "" : item.productName,
                            "", unitPrice, 0f, 0, "", fallbackImageRes);
                }
                items.add(new CartItem(product, SelectedOptions.defaults(), Math.max(0, quantity)));
            }
        }
        int total = dto.totalAmount == null ? 0 : dto.totalAmount.setScale(0, BigDecimal.ROUND_HALF_UP).intValue();
        return new Order(formatOrderId(dto.id == null ? 0 : dto.id), items, subtotal, 0, 0, total, null,
                PaymentMethod.CASH, "", "", "", "", formatCreatedAt(dto.createdAt), mapStatus(dto.status), 0);
    }

    public static Order toOrder(OrderResponseDto dto, ProductLookup lookup, OrderExtras extras, int fallbackImageRes) {
        Order base = toOrder(dto, lookup, fallbackImageRes);
        if (base == null) return null;
        PaymentMethod method = PaymentMethod.CASH;
        if (extras != null && extras.paymentMethod != null) {
            try { method = PaymentMethod.valueOf(extras.paymentMethod); } catch (IllegalArgumentException ignored) { }
        }
        List<CartItem> mappedItems = new ArrayList<>();
        List<OrderItemView> views = new ArrayList<>();
        if (dto.items != null) for (OrderResponseDto.Item item : dto.items) {
            if (item == null || item.productId == null) continue;
            int productId = item.productId.intValue();
            int quantity = item.quantity == null ? 0 : item.quantity;
            int unitPrice = item.unitPrice == null ? 0 : item.unitPrice.intValue();
            int lineTotal = item.lineTotal == null ? unitPrice * quantity : item.lineTotal.intValue();
            Product product = lookup == null ? null : lookup.find(productId);
            if (product == null) product = new Product(productId, item.productName == null ? "" : item.productName, "", unitPrice, 0f, 0, "", fallbackImageRes);
            List<OrderExtras.Line> matches = new ArrayList<>();
            if (extras != null && extras.lines != null) for (OrderExtras.Line line : extras.lines) if (line.productId == productId) matches.add(line);
            SelectedOptions options = matches.size() == 1 ? optionsFrom(matches.get(0)) : SelectedOptions.defaults();
            String optionText = "";
            if (matches.size() == 1) {
                optionText = options.summary();
                if (matches.get(0).note != null && !matches.get(0).note.trim().isEmpty()) optionText += " · Ghi chú: " + matches.get(0).note.trim();
            } else if (matches.size() > 1) {
                StringBuilder summary = new StringBuilder();
                for (OrderExtras.Line line : matches) {
                    if (summary.length() > 0) summary.append(" | ");
                    summary.append(line.quantity).append(" ly: ").append(optionsFrom(line).summary());
                    if (line.note != null && !line.note.trim().isEmpty()) summary.append(" · Ghi chú: ").append(line.note.trim());
                }
                optionText = summary.toString();
            }
            mappedItems.add(new CartItem(product, options, Math.max(0, quantity)));
            views.add(new OrderItemView(product.name, quantity, lineTotal, optionText, product.imageRes, productId, options));
        }
        String receiver = extras == null ? "" : extras.receiverName;
        String phone = extras == null ? "" : extras.phone;
        String address = extras == null ? "" : extras.address;
        String note = extras == null ? "" : extras.note;
        int extrasItemsSubtotal = extras == null ? 0 : extras.itemsSubtotal;
        int itemsSubtotal = extrasItemsSubtotal > 0 ? extrasItemsSubtotal : base.subtotal;
        return new Order(base.id, mappedItems, views, itemsSubtotal, extras == null ? 0 : extras.shippingFee,
                extras == null ? 0 : extras.discount, base.total, extras == null ? null : extras.voucherCode,
                method, receiver, phone, address, note, base.createdAt, base.status, 0, extras != null,
                extrasItemsSubtotal);
    }

    public static SelectedOptions optionsFrom(OrderExtras.Line line) {
        Size size = enumValue(Size.class, line.size, Size.S);
        SugarLevel sugar = enumValue(SugarLevel.class, line.sugar, SugarLevel.HUNDRED);
        IceLevel ice = enumValue(IceLevel.class, line.ice, IceLevel.NORMAL);
        List<Topping> toppings = new ArrayList<>();
        if (line.toppingIds != null) for (String id : line.toppingIds) if (id != null) toppings.add(new Topping(id, id, 0));
        return new SelectedOptions(size, sugar, ice, toppings, line.warmUp, line.note);
    }

    private static <T extends Enum<T>> T enumValue(Class<T> type, String value, T fallback) {
        if (value == null) return fallback;
        try { return Enum.valueOf(type, value); } catch (IllegalArgumentException e) { return fallback; }
    }

    /** Định dạng ngày ISO backend; nếu không phân tích được thì giữ nguyên chuỗi gốc. */
    public static String formatCreatedAt(String createdAt) {
        if (createdAt == null || createdAt.isEmpty()) return createdAt;
        Date parsedDate = parseCreatedAt(createdAt);
        if (parsedDate == null) return createdAt;
        SimpleDateFormat output = new SimpleDateFormat("HH:mm dd/MM/yyyy", Locale.getDefault());
        return output.format(parsedDate);
    }

    private static Date parseCreatedAt(String value) {
        String secondsOnly = value.length() > 19 ? value.substring(0, 19) : value;
        SimpleDateFormat parser = new SimpleDateFormat(INPUT_DATE_FORMAT, Locale.ROOT);
        parser.setLenient(false);
        ParsePosition position = new ParsePosition(0);
        Date result = parser.parse(secondsOnly, position);
        return result != null && position.getIndex() == secondsOnly.length() ? result : null;
    }
}
