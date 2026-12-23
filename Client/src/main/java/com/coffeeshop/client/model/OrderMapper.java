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
            SelectedOptions options = SelectedOptions.defaults();
            String optionText = "";
            if (hasRemoteOptions(item)) {
                options = optionsFromRemote(item);
                optionText = options.summary();
                if (item.note != null && !item.note.trim().isEmpty()) {
                    optionText = optionText.isEmpty()
                            ? "Ghi chú: " + item.note.trim()
                            : optionText + " · Ghi chú: " + item.note.trim();
                }
            } else if (extras != null && extras.lines != null) {
                List<OrderExtras.Line> matches = new ArrayList<>();
                for (OrderExtras.Line line : extras.lines) if (line.productId == productId) matches.add(line);
                if (matches.size() == 1) {
                    options = optionsFrom(matches.get(0));
                    optionText = options.summary();
                    if (matches.get(0).note != null && !matches.get(0).note.trim().isEmpty()) {
                        optionText += " · Ghi chú: " + matches.get(0).note.trim();
                    }
                } else if (matches.size() > 1) {
                    StringBuilder summary = new StringBuilder();
                    for (OrderExtras.Line line : matches) {
                        if (summary.length() > 0) summary.append(" | ");
                        summary.append(line.quantity).append(" ly: ").append(optionsFrom(line).summary());
                        if (line.note != null && !line.note.trim().isEmpty()) summary.append(" · Ghi chú: ").append(line.note.trim());
                    }
                    optionText = summary.toString();
                }
            }
            mappedItems.add(new CartItem(product, options, Math.max(0, quantity)));
            views.add(new OrderItemView(product.name, quantity, lineTotal, optionText, product.imageRes, productId, options));
        }
        String receiver = nonEmpty(dto.shipName, nonEmpty(dto.receiverName, extras == null ? "" : extras.receiverName));
        String phone = nonEmpty(dto.shipPhone, nonEmpty(dto.receiverPhone, extras == null ? "" : extras.phone));
        String address = nonEmpty(dto.shipAddress, nonEmpty(dto.addressSnapshot, extras == null ? "" : extras.address));
        String note = nonEmpty(dto.shipNote, nonEmpty(dto.note, extras == null ? "" : extras.note));
        int itemsSubtotal = dto.subtotal != null ? dto.subtotal.setScale(0, BigDecimal.ROUND_HALF_UP).intValue() : base.subtotal;
        int shippingFee = dto.shippingFee != null ? dto.shippingFee.setScale(0, BigDecimal.ROUND_HALF_UP).intValue() : (extras == null ? 0 : extras.shippingFee);
        int discount = dto.discountAmount != null ? dto.discountAmount.setScale(0, BigDecimal.ROUND_HALF_UP).intValue() : (extras == null ? 0 : extras.discount);
        String voucherCode = nonEmpty(dto.voucherCode, extras == null ? null : extras.voucherCode);
        boolean hasTotals = dto.subtotal != null || extras != null;
        int beansEarned = dto.beansEarned != null ? dto.beansEarned.intValue() : 0;
        String reviewedAt = formatCreatedAt(dto.reviewedAt);
        return new Order(base.id, mappedItems, views, itemsSubtotal, shippingFee,
                discount, base.total, voucherCode,
                method, receiver, phone, address, note, base.createdAt, base.status, beansEarned, hasTotals,
                itemsSubtotal, dto.rating, dto.reviewText, reviewedAt);
    }

    private static String nonEmpty(String primary, String fallback) {
        return primary != null && !primary.trim().isEmpty() ? primary.trim() : fallback;
    }

    private static boolean hasRemoteOptions(OrderResponseDto.Item item) {
        return (item.size != null && !item.size.trim().isEmpty())
                || item.sugarLevel != null
                || (item.iceLevel != null && !item.iceLevel.trim().isEmpty())
                || (item.toppings != null && !item.toppings.isEmpty())
                || Boolean.TRUE.equals(item.warmUp)
                || (item.note != null && !item.note.trim().isEmpty());
    }

    private static SelectedOptions optionsFromRemote(OrderResponseDto.Item item) {
        Size size = Size.fromName(item.size);
        SugarLevel sugar = item.sugarLevel != null ? sugarFromPercent(item.sugarLevel) : null;
        IceLevel ice = (item.iceLevel != null && !item.iceLevel.trim().isEmpty())
                ? enumValue(IceLevel.class, item.iceLevel, IceLevel.NORMAL)
                : null;
        List<Topping> toppings = new ArrayList<>();
        if (item.toppings != null) {
            for (OrderResponseDto.ToppingDto t : item.toppings) {
                if (t == null) continue;
                String id = t.id != null ? String.valueOf(t.id) : (t.name == null ? "" : t.name);
                String name = t.name != null ? t.name : id;
                int price = t.unitPrice != null ? t.unitPrice.intValue() : 0;
                toppings.add(new Topping(id, name, price));
            }
        }
        boolean warm = Boolean.TRUE.equals(item.warmUp);
        return new SelectedOptions(size, sugar, ice, toppings, warm, item.note == null ? "" : item.note);
    }

    private static SugarLevel sugarFromPercent(Integer pct) {
        if (pct == null) return SugarLevel.HUNDRED;
        if (pct <= 0) return SugarLevel.ZERO;
        if (pct <= 35) return SugarLevel.THIRTY;
        if (pct <= 60) return SugarLevel.FIFTY;
        if (pct <= 85) return SugarLevel.SEVENTY;
        return SugarLevel.HUNDRED;
    }

    public static SelectedOptions optionsFrom(OrderExtras.Line line) {
        Size size = Size.fromName(line.size);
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
