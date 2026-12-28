package com.example.myapplication.data;

import android.os.Handler;
import android.os.Looper;
import android.net.Uri;

import com.example.myapplication.BuildConfig;
import com.example.myapplication.auth.SessionManager;
import com.example.myapplication.model.Category;
import com.example.myapplication.model.Product;
import com.example.myapplication.model.Order;
import com.example.myapplication.model.UserProfile;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.text.NumberFormat;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Category and product requests to the CoffeeShop backend. */
public final class BackendApi {
    private static final String BASE_URL = BuildConfig.ADMIN_BACKEND_BASE_URL + "/api/";
    private static final int TIMEOUT_MS = 12000;
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(3);
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private final SessionManager session;

    public BackendApi(SessionManager session) {
        this.session = session;
    }

    public static final class ApiError {
        public final int statusCode;
        public final String message;

        private ApiError(int statusCode, String message) {
            this.statusCode = statusCode;
            this.message = message;
        }
    }

    public interface Callback<T> {
        void onSuccess(T result);
        void onError(ApiError error);
    }

    public static final class EventPost {
        public final long id;
        public final String slug, title, summary, content, imageUrl, publishedAt;
        public final boolean available;
        EventPost(long id, String slug, String title, String summary, String content, String imageUrl,
                  String publishedAt, boolean available) {
            this.id = id; this.slug = slug; this.title = title; this.summary = summary;
            this.content = content; this.imageUrl = imageUrl; this.publishedAt = publishedAt;
            this.available = available;
        }
    }

    public static final class AdminVoucher {
        public final long id;
        public final String code, title, description, imageUrl, type, startAt, endAt, tierRequired;
        public final double value, maxDiscount, minOrder;
        public final Integer usageLimit, usageLimitPerUser;
        public final long beanCost;
        public final boolean firstOrderOnly, available;
        public final Long freeProductId;
        AdminVoucher(JSONObject row) {
            id = row.optLong("id"); code = row.optString("code"); title = row.optString("title");
            description = row.optString("description"); imageUrl = row.optString("imageUrl");
            type = row.optString("type", "PERCENT"); value = row.optDouble("value");
            maxDiscount = row.optDouble("maxDiscount"); minOrder = row.optDouble("minOrder");
            startAt = row.optString("startAt"); endAt = row.optString("endAt");
            usageLimit = row.isNull("usageLimit") ? null : row.optInt("usageLimit");
            usageLimitPerUser = row.isNull("usageLimitPerUser") ? null : row.optInt("usageLimitPerUser");
            beanCost = row.optLong("beanCost"); tierRequired = row.optString("tierRequired");
            firstOrderOnly = row.optBoolean("firstOrderOnly");
            freeProductId = row.isNull("freeProductId") ? null : row.optLong("freeProductId");
            available = row.optBoolean("available");
        }
    }

    public static final class VoucherTier {
        public final long id;
        public final String code, name;
        public final boolean available;
        VoucherTier(JSONObject row) {
            id = row.optLong("id"); code = row.optString("code");
            name = row.optString("name"); available = row.optBoolean("available", true);
        }
        @Override public String toString() { return name; }
    }

    public static final class VoucherUsage {
        public final String memberCode, orderCode, status, usedAt, restoredAt;
        public final double discountAmount;
        VoucherUsage(JSONObject row) {
            memberCode = row.optString("memberCode"); orderCode = row.optString("orderCode");
            status = row.optString("status"); usedAt = row.optString("usedAt");
            restoredAt = row.optString("restoredAt"); discountAmount = row.optDouble("discountAmount");
        }
    }

    public static final class VoucherMember {
        public final String name, memberCode, phone, email, tier;
        VoucherMember(JSONObject row) {
            name = row.optString("name"); memberCode = row.optString("memberCode");
            phone = row.optString("phone"); email = row.optString("email"); tier = row.optString("tierName");
        }
    }

    public static final class VoucherMemberPage {
        public final List<VoucherMember> members;
        public final int totalPages;
        VoucherMemberPage(JSONObject page) {
            JSONArray rows = page.optJSONArray("content");
            List<VoucherMember> result = new ArrayList<>();
            if (rows != null) for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.optJSONObject(i);
                if (row != null) result.add(new VoucherMember(row));
            }
            members = result; totalPages = page.optInt("totalPages", 1);
        }
    }


    public static final class DailyStatistics {
        public final String date;
        public final long orderCount;
        public final double revenue;

        DailyStatistics(String date, long orderCount, double revenue) {
            this.date = date;
            this.orderCount = orderCount;
            this.revenue = revenue;
        }
    }

    public static final class AdminStatistics {
        public final long totalOrders;
        public final double totalRevenue;
        public final long totalUsers;
        public final long totalProducts;
        public final List<DailyStatistics> dailyStatistics;
        public final double revenueToday;
        public final double revenueYesterday;
        public final double revenueWeek;
        public final double revenueMonth;
        public final long pendingOrders;
        public final long preparingOrders;
        public final long deliveringOrders;
        public final long completedOrders;
        public final long cancelledOrders;
        public final Map<String, Long> membersByTier;

        AdminStatistics(long totalOrders, double totalRevenue, long totalUsers,
                        long totalProducts, List<DailyStatistics> dailyStatistics,
                        double revenueToday, double revenueYesterday,
                        double revenueWeek, double revenueMonth,
                        long pendingOrders, long preparingOrders,
                        long deliveringOrders, long completedOrders,
                        long cancelledOrders, Map<String, Long> membersByTier) {
            this.totalOrders = totalOrders;
            this.totalRevenue = totalRevenue;
            this.totalUsers = totalUsers;
            this.totalProducts = totalProducts;
            this.dailyStatistics = dailyStatistics;
            this.revenueToday = revenueToday;
            this.revenueYesterday = revenueYesterday;
            this.revenueWeek = revenueWeek;
            this.revenueMonth = revenueMonth;
            this.pendingOrders = pendingOrders;
            this.preparingOrders = preparingOrders;
            this.deliveringOrders = deliveringOrders;
            this.completedOrders = completedOrders;
            this.cancelledOrders = cancelledOrders;
            this.membersByTier = membersByTier;
        }
    }

    public static final class TopSellingProduct {
        public final int productId;
        public final long quantity;

        TopSellingProduct(int productId, long quantity) {
            this.productId = productId;
            this.quantity = quantity;
        }
    }

    public static final class ProductSearchPage {
        public final List<Product> products;
        public final long totalElements;
        public final int totalPages;
        public final int page;

        ProductSearchPage(List<Product> products, long totalElements, int totalPages, int page) {
            this.products = products;
            this.totalElements = totalElements;
            this.totalPages = totalPages;
            this.page = page;
        }
    }

    private interface Parser<T> {
        T parse(String body) throws Exception;
    }

    public void getCategories(Callback<List<Category>> callback) {
        request("GET", "categories", null, body -> {
            JSONArray array = new JSONArray(body);
            List<Category> categories = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.getJSONObject(i);
                categories.add(new Category((int) item.optLong("id"), item.optString("code"),
                        item.optString("name"), nullableString(item, "description"),
                        item.optBoolean("available", true)));
            }
            return categories;
        }, callback);
    }

    public void getProducts(Callback<List<Product>> callback) {
        request("GET", "products", null, body -> {
            JSONArray array = new JSONArray(body);
            List<Product> products = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) {
                products.add(parseProductObject(array.getJSONObject(i)));
            }
            return products;
        }, callback);
    }

    /** Searches and filters products through the backend's pageable catalog endpoint. */
    public void searchProducts(String search, String category, Boolean available,
                               int page, int size, String sortBy, String direction,
                               Callback<ProductSearchPage> callback) {
        Uri.Builder url = Uri.parse(BASE_URL + "products/search").buildUpon();
        if (search != null && !search.trim().isEmpty()) url.appendQueryParameter("search", search.trim());
        if (category != null && !category.trim().isEmpty()) url.appendQueryParameter("category", category.trim());
        if (available != null) url.appendQueryParameter("available", available.toString());
        url.appendQueryParameter("page", String.valueOf(Math.max(0, page)));
        url.appendQueryParameter("size", String.valueOf(Math.max(1, size)));
        if (sortBy != null && !sortBy.isEmpty()) url.appendQueryParameter("sortBy", sortBy);
        if (direction != null && !direction.isEmpty()) url.appendQueryParameter("direction", direction);
        String path = url.build().toString().substring(BASE_URL.length());
        request("GET", path, null, body -> {
            JSONObject response = new JSONObject(body);
            JSONArray rows = response.optJSONArray("content");
            List<Product> products = new ArrayList<>();
            if (rows != null) for (int i = 0; i < rows.length(); i++) {
                JSONObject item = rows.optJSONObject(i);
                if (item == null) continue;
                products.add(parseProductObject(item));
            }
            return new ProductSearchPage(products, response.optLong("totalElements"),
                    response.optInt("totalPages"), response.optInt("number", page));
        }, callback);
    }

    /** Loads the user directory available to administrators. */
    public void getAdminUsers(Callback<List<UserProfile>> callback) {
        request("GET", "users/admin", null, body -> {
            JSONArray array = new JSONArray(body);
            List<UserProfile> users = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.getJSONObject(i);
                String phone = nullableString(item, "phone");
                if (phone.isEmpty()) phone = nullableString(item, "phoneNumber");
                users.add(new UserProfile((int) item.optLong("id"),
                        item.optString("name", ""), item.optString("email", ""),
                        phone, item.optString("role", ""), nullableString(item, "createdAt")));
            }
            return users;
        }, callback);
    }

    /** Loads real orders for the authenticated administrator. */
    public void getAdminOrders(Callback<List<Order>> callback) {
        request("GET", "orders/admin", null, body -> {
            JSONArray array = new JSONArray(body);
            List<Order> orders = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) orders.add(parseOrder(array.getJSONObject(i)));
            return orders;
        }, callback);
    }

    /** Gets the admin order page. Status and date bounds are the backend-supported filters. */
    public void getAdminOrdersPage(String status, String fromDate, String toDate, int page, int size,
                                   String sortBy, String direction, Callback<OrderPage> callback) {
        Uri.Builder url = Uri.parse(BASE_URL + "orders/admin/page").buildUpon()
                .appendQueryParameter("page", String.valueOf(Math.max(0, page)))
                .appendQueryParameter("size", String.valueOf(Math.max(1, size)));
        if (status != null && !status.isEmpty()) url.appendQueryParameter("status", status);
        if (fromDate != null && !fromDate.isEmpty()) url.appendQueryParameter("fromDate", fromDate);
        if (toDate != null && !toDate.isEmpty()) url.appendQueryParameter("toDate", toDate);
        if (sortBy != null && !sortBy.isEmpty()) url.appendQueryParameter("sortBy", sortBy);
        if (direction != null && !direction.isEmpty()) url.appendQueryParameter("direction", direction);
        String path = url.build().toString().substring(BASE_URL.length());
        request("GET", path, null, body -> {
            JSONObject response = new JSONObject(body);
            JSONArray content = response.optJSONArray("content");
            List<Order> orders = new ArrayList<>();
            if (content != null) for (int i = 0; i < content.length(); i++) orders.add(parseOrder(content.getJSONObject(i)));
            return new OrderPage(orders, response.optLong("totalElements"), response.optInt("totalPages"), response.optInt("number"));
        }, callback);
    }

    public static final class OrderPage {
        public final List<Order> orders;
        public final long totalElements;
        public final int totalPages, page;
        OrderPage(List<Order> orders, long totalElements, int totalPages, int page) {
            this.orders = orders; this.totalElements = totalElements; this.totalPages = totalPages; this.page = page;
        }
    }

    public void getAdminOrder(long id, Callback<Order> callback) {
        request("GET", "orders/admin/" + id, null, body -> parseOrder(new JSONObject(body)), callback);
    }

    public void getAdminOrderByCode(String orderCode, Callback<Order> callback) {
        request("GET", "orders/admin/by-code/" + Uri.encode(orderCode), null,
                body -> parseOrder(new JSONObject(body)), callback);
    }

    private static Order parseOrder(JSONObject item) throws Exception {
        JSONArray lines = item.optJSONArray("items");
        List<Order.Item> orderItems = new ArrayList<>();
        if (lines != null) for (int j = 0; j < lines.length(); j++) {
            JSONObject line = lines.optJSONObject(j);
            if (line == null) continue;
            int quantity = line.optInt("quantity");
            if (quantity < 1) continue;
            JSONArray toppingRows = line.optJSONArray("toppings");
            List<String> toppings = new ArrayList<>();
            if (toppingRows != null) for (int t = 0; t < toppingRows.length(); t++) {
                JSONObject topping = toppingRows.optJSONObject(t);
                if (topping != null) toppings.add(topping.optString("name", "") + "  ·  "
                        + NumberFormat.getNumberInstance(new Locale("vi", "VN"))
                        .format(money(topping.optDouble("unitPrice"))) + " đ");
            }
            orderItems.add(new Order.Item(line.optString("productName", "Sản phẩm"), quantity,
                    money(line.optDouble("unitPrice")), money(line.optDouble("lineTotal")),
                    nullableString(line, "size"), line.optInt("sugarLevel"), nullableString(line, "iceLevel"),
                    nullableString(line, "temperature"), line.optBoolean("warmUp"), nullableString(line, "note"), toppings));
        }
        long id = item.optLong("id");
        return new Order(id, "#" + id, item.optString("customerName", "Khách hàng"),
                item.optString("customerEmail", ""), nullableString(item, "customerPhone"),
                item.optString("createdAt", ""), displayOrderStatus(item.optString("status", "PENDING")),
                nullableString(item, "fulfillment"), nullableString(item, "shipAddress"),
                nullableString(item, "paymentMethod"), nullableString(item, "note"),
                money(item.optDouble("subtotal", -1)), money(item.optDouble("shippingFee")),
                money(item.optDouble("discountAmount")), money(item.optDouble("tierDiscount")),
                money(item.optDouble("totalAmount")), nullableString(item, "orderCode"),
                nullableString(item, "shipName"), nullableString(item, "shipPhone"),
                nullableString(item, "shipNote"), nullableString(item, "storeName"), nullableString(item, "tableNo"),
                nullableString(item, "paymentStatus"), nullableString(item, "paymentReference"),
                nullableString(item, "paymentNote"), nullableString(item, "cancelReason"),
                nullableString(item, "updatedAt"), nullableString(item, "paymentConfirmedAt"),
                nullableString(item, "paymentConfirmedBy"), orderItems.toArray(new Order.Item[0]));
    }

    private static int money(double value) { return (int) Math.round(value); }

    /** Loads aggregate and daily reporting for the administrator dashboard. */
    public void getAdminStatistics(Callback<AdminStatistics> callback) {
        request("GET", "admin/statistics", null, body -> {
            JSONObject response = new JSONObject(body);
            JSONArray rows = response.optJSONArray("dailyStatistics");
            List<DailyStatistics> daily = new ArrayList<>();
            if (rows != null) for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.optJSONObject(i);
                if (row == null) continue;
                daily.add(new DailyStatistics(row.optString("date", ""),
                        row.optLong("orderCount"), row.optDouble("revenue")));
            }
            JSONObject tiersJson = response.optJSONObject("membersByTier");
            Map<String, Long> membersByTier = new LinkedHashMap<>();
            if (tiersJson != null) {
                java.util.Iterator<String> keys = tiersJson.keys();
                while (keys.hasNext()) {
                    String key = keys.next();
                    membersByTier.put(key, tiersJson.optLong(key));
                }
            }
            return new AdminStatistics(response.optLong("totalOrders"),
                    response.optDouble("totalRevenue"), response.optLong("totalUsers"),
                    response.optLong("totalProducts"), daily,
                    response.optDouble("revenueToday"),
                    response.optDouble("revenueYesterday"),
                    response.optDouble("revenueWeek"),
                    response.optDouble("revenueMonth"),
                    response.optLong("pendingOrders"),
                    response.optLong("preparingOrders"),
                    response.optLong("deliveringOrders"),
                    response.optLong("completedOrders"),
                    response.optLong("cancelledOrders"),
                    membersByTier);
        }, callback);
    }

    /** Loads top selling products in the last 30 days from backend statistics. */
    public void getTopSellingProducts(Callback<List<TopSellingProduct>> callback) {
        request("GET", "admin/statistics/products", null, body -> {
            JSONObject response = new JSONObject(body);
            JSONArray top = response.optJSONArray("topSelling");
            List<TopSellingProduct> list = new ArrayList<>();
            if (top != null) {
                for (int i = 0; i < top.length(); i++) {
                    JSONArray pair = top.optJSONArray(i);
                    if (pair == null || pair.length() < 2) continue;
                    list.add(new TopSellingProduct(pair.optInt(0), pair.optLong(1)));
                }
            }
            return list;
        }, callback);
    }

    /** Updates an order using a backend OrderStatus enum value. */
    public void updateOrderStatus(long orderId, String status, Callback<String> callback) {
        updateOrderStatus(orderId, status, null, callback);
    }

    public void updateOrderStatus(long orderId, String status, String reason, Callback<String> callback) {
        JSONObject body = new JSONObject();
        try {
            body.put("status", status);
            if (reason != null && !reason.trim().isEmpty()) body.put("reason", reason.trim());
        } catch (Exception exception) {
            callback.onError(new ApiError(0, exception.getMessage()));
            return;
        }
        request("PUT", "orders/" + orderId + "/status", body,
                response -> new JSONObject(response).optString("toStatus", status), callback);
    }

    public void confirmOrderPayment(long orderId, String reference, String note, Callback<Order> callback) {
        JSONObject body = new JSONObject();
        try { if (reference != null) body.put("reference", reference.trim()); if (note != null) body.put("note", note.trim()); }
        catch (Exception exception) { callback.onError(new ApiError(0, exception.getMessage())); return; }
        request("POST", "orders/" + orderId + "/payment/confirm", body,
                response -> parseOrder(new JSONObject(response)), callback);
    }

    public void refundOrder(long orderId, String reason, String refundReference, String idempotencyKey,
                            Callback<Order> callback) {
        JSONObject body = new JSONObject();
        try {
            body.put("reason", reason.trim());
            if (refundReference != null) body.put("refundReference", refundReference.trim());
            body.put("idempotencyKey", idempotencyKey);
        } catch (Exception exception) { callback.onError(new ApiError(0, exception.getMessage())); return; }
        request("POST", "orders/" + orderId + "/payment/refund", body,
                response -> parseOrder(new JSONObject(response)), callback);
    }

    /** Loads status history for an order visible to the signed-in administrator. */
    public void getOrderHistory(long orderId, Callback<List<String>> callback) {
        request("GET", "orders/" + orderId + "/history", null, response -> {
            JSONArray array = new JSONArray(response);
            List<String> history = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.getJSONObject(i);
                String fromStatus = item.isNull("fromStatus")
                        ? "Tạo đơn" : displayOrderStatus(item.optString("fromStatus"));
                String toStatus = displayOrderStatus(item.optString("toStatus", ""));
                String changedAt = item.optString("changedAt", "");
                String changedBy = item.optString("changedBy", "");
                history.add(fromStatus + " → " + toStatus
                        + (changedBy.isEmpty() ? "" : " · Người thực hiện: " + changedBy)
                        + (changedAt.isEmpty() ? "" : " · " + changedAt));
            }
            return history;
        }, callback);
    }

    private static String displayOrderStatus(String status) {
        switch (status) {
            case "PENDING": return "Chờ xác nhận";
            case "CONFIRMED": return "Đã xác nhận";
            case "PREPARING": return "Đang chuẩn bị";
            case "DELIVERING": return "Đang giao";
            case "READY": return "Sẵn sàng nhận";
            case "COMPLETED": return "Hoàn thành";
            case "CANCELLED": return "Đã hủy";
            default: return status;
        }
    }

    public void createCategory(String code, String name, String description, boolean available,
                               Callback<Category> callback) {
        JSONObject body = new JSONObject();
        try {
            body.put("code", code);
            body.put("name", name);
            body.put("description", description);
            body.put("available", available);
        } catch (Exception exception) {
            callback.onError(new ApiError(0, exception.getMessage()));
            return;
        }
        request("POST", "categories", body, BackendApi::parseCategory, callback);
    }

    public void updateCategory(Category category, String code, String name, String description, boolean available,
                               Callback<Category> callback) {
        JSONObject body = new JSONObject();
        try {
            body.put("code", code);
            body.put("name", name);
            body.put("description", description);
            body.put("available", available);
        } catch (Exception exception) {
            callback.onError(new ApiError(0, exception.getMessage()));
            return;
        }
        request("PUT", "categories/" + category.id, body, BackendApi::parseCategory, callback);
    }

    public void deleteCategory(int id, Callback<Void> callback) {
        request("DELETE", "categories/" + id, null, body -> null, callback);
    }

    public void createEvent(String slug, String title, String summary, String content,
                            String imageUrl, Callback<String> callback) {
        request("POST", "admin/posts", eventBody(slug, title, summary, content, imageUrl,
                        java.time.LocalDateTime.now().withNano(0).toString(), true),
                response -> response, callback);
    }

    public void getAdminEvents(Callback<List<EventPost>> callback) {
        request("GET", "admin/posts", null, response -> {
            JSONArray rows = new JSONArray(response);
            List<EventPost> events = new ArrayList<>();
            for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.optJSONObject(i);
                if (row != null && "EVENT".equalsIgnoreCase(row.optString("type"))) {
                    events.add(new EventPost(row.optLong("id"), row.optString("slug"),
                            row.optString("title"), row.optString("summary"),
                            row.optString("content"), row.optString("imageUrl"),
                            row.optString("publishedAt"), row.optBoolean("available", true)));
                }
            }
            return events;
        }, callback);
    }

    public void updateEvent(EventPost event, String slug, String title, String summary,
                            String content, String imageUrl, Callback<String> callback) {
        request("PUT", "admin/posts/" + event.id,
                eventBody(slug, title, summary, content, imageUrl, event.publishedAt, event.available),
                response -> response, callback);
    }

    public void deleteEvent(long id, Callback<Void> callback) {
        request("DELETE", "admin/posts/" + id, null, body -> null, callback);
    }

    public void getAdminVouchers(String search, Boolean available, Callback<List<AdminVoucher>> callback) {
        StringBuilder path = new StringBuilder("admin/vouchers?page=0&size=100");
        if (search != null && !search.trim().isEmpty()) path.append("&search=").append(Uri.encode(search.trim()));
        if (available != null) path.append("&available=").append(available);
        request("GET", path.toString(), null, response -> {
            JSONObject page = new JSONObject(response);
            JSONArray rows = page.optJSONArray("content");
            List<AdminVoucher> vouchers = new ArrayList<>();
            if (rows != null) for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.optJSONObject(i);
                if (row != null) vouchers.add(new AdminVoucher(row));
            }
            return vouchers;
        }, callback);
    }

    public void getVoucherTiers(Callback<List<VoucherTier>> callback) {
        request("GET", "admin/tiers", null, response -> {
            JSONArray rows = new JSONArray(response);
            List<VoucherTier> tiers = new ArrayList<>();
            for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.optJSONObject(i);
                if (row != null) tiers.add(new VoucherTier(row));
            }
            return tiers;
        }, callback);
    }

    public void saveAdminVoucher(Long id, JSONObject body, Callback<AdminVoucher> callback) {
        request(id == null ? "POST" : "PUT", "admin/vouchers" + (id == null ? "" : "/" + id),
                body, response -> new AdminVoucher(new JSONObject(response)), callback);
    }

    public void disableAdminVoucher(long id, Callback<Void> callback) {
        request("DELETE", "admin/vouchers/" + id, null, body -> null, callback);
    }

    public void getVoucherUsage(long id, Callback<List<VoucherUsage>> callback) {
        request("GET", "admin/vouchers/" + id + "/usage", null, response -> {
            JSONArray rows = new JSONArray(response);
            List<VoucherUsage> usage = new ArrayList<>();
            for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.optJSONObject(i);
                if (row != null) usage.add(new VoucherUsage(row));
            }
            return usage;
        }, callback);
    }

    public void giftVoucher(String memberCode, long voucherId, Callback<String> callback) {
        JSONObject body = new JSONObject();
        try { body.put("memberCode", memberCode); body.put("voucherId", voucherId); }
        catch (Exception error) { callback.onError(new ApiError(0, error.getMessage())); return; }
        request("POST", "admin/vouchers/gift", body, response -> response, callback);
    }

    public void searchVoucherMembers(String query, Callback<List<VoucherMember>> callback) {
        request("GET", "admin/members?search=" + Uri.encode(query == null ? "" : query.trim())
                + "&page=0&size=8", null, response -> {
            JSONArray rows = new JSONObject(response).optJSONArray("content");
            List<VoucherMember> members = new ArrayList<>();
            if (rows != null) for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.optJSONObject(i);
                if (row != null) members.add(new VoucherMember(row));
            }
            return members;
        }, callback);
    }

    public void getVoucherMembersPage(String query, int page, Callback<VoucherMemberPage> callback) {
        StringBuilder path = new StringBuilder("admin/members?page=").append(Math.max(0, page))
                .append("&size=100&sortBy=name&direction=asc");
        if (query != null && !query.trim().isEmpty()) path.append("&search=").append(Uri.encode(query.trim()));
        request("GET", path.toString(), null, response -> new VoucherMemberPage(new JSONObject(response)), callback);
    }


    private JSONObject eventBody(String slug, String title, String summary, String content,
                                 String imageUrl, String publishedAt, boolean available) {
        JSONObject body = new JSONObject();
        try {
            body.put("slug", slug); body.put("title", title); body.put("summary", summary);
            body.put("content", content); body.put("imageUrl", imageUrl);
            body.put("type", "EVENT");
            body.put("publishedAt", publishedAt);
            body.put("available", available);
        } catch (Exception exception) { return null; }
        return body;
    }

    public void createProduct(String categoryCode, String name, double price, String description,
                              String imageUrl, boolean available, Callback<Product> callback) {
        createProduct(categoryCode, name, price, description, imageUrl, available, false, false, false, callback);
    }

    public void createProduct(String categoryCode, String name, double price, String description,
                              String imageUrl, boolean available, boolean supportsSugar,
                              boolean supportsIce, boolean supportsTemperature, Callback<Product> callback) {
        JSONObject body = productBody(categoryCode, name, price, description, imageUrl, available,
                supportsSugar, supportsIce, supportsTemperature);
        if (body == null) {
            callback.onError(new ApiError(0, "Không thể tạo dữ liệu sản phẩm."));
            return;
        }
        request("POST", "products", body, BackendApi::parseProduct, callback);
    }

    public void updateProduct(Product product, String categoryCode, String name, double price,
                              String description, String imageUrl, boolean available,
                              Callback<Product> callback) {
        updateProduct(product, categoryCode, name, price, description, imageUrl, available,
                product.supportsSugar, product.supportsIce, product.supportsTemperature, callback);
    }

    public void updateProduct(Product product, String categoryCode, String name, double price,
                              String description, String imageUrl, boolean available,
                              boolean supportsSugar, boolean supportsIce, boolean supportsTemperature,
                              Callback<Product> callback) {
        JSONObject body = productBody(categoryCode, name, price, description, imageUrl, available,
                supportsSugar, supportsIce, supportsTemperature);
        if (body == null) {
            callback.onError(new ApiError(0, "Không thể tạo dữ liệu sản phẩm."));
            return;
        }
        request("PUT", "products/" + product.id, body, BackendApi::parseProduct, callback);
    }

    public void deleteProduct(int id, Callback<Void> callback) {
        request("DELETE", "products/" + id, null, body -> null, callback);
    }

    public void getProductSizes(int productId, Callback<List<Product.SizeOption>> callback) {
        request("GET", "admin/products/" + productId + "/sizes", null, body -> {
            JSONArray array = new JSONArray(body);
            List<Product.SizeOption> list = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.optJSONObject(i);
                if (item == null) continue;
                list.add(new Product.SizeOption(
                        item.optLong("id"),
                        item.optString("size", ""),
                        item.optDouble("priceAddition", 0)));
            }
            return list;
        }, callback);
    }

    public void addProductSize(int productId, String size, double priceAddition,
                               Callback<Product.SizeOption> callback) {
        JSONObject body = new JSONObject();
        try {
            body.put("size", size);
            body.put("priceAddition", priceAddition);
        } catch (Exception exception) {
            callback.onError(new ApiError(0, exception.getMessage()));
            return;
        }
        request("POST", "admin/products/" + productId + "/sizes", body,
                BackendApi::parseSizeOption, callback);
    }

    public void updateProductSize(long sizeId, String size, double priceAddition,
                                  Callback<Product.SizeOption> callback) {
        JSONObject body = new JSONObject();
        try {
            body.put("size", size);
            body.put("priceAddition", priceAddition);
        } catch (Exception exception) {
            callback.onError(new ApiError(0, exception.getMessage()));
            return;
        }
        request("PUT", "admin/products/sizes/" + sizeId, body,
                BackendApi::parseSizeOption, callback);
    }

    public void deleteProductSize(long sizeId, Callback<Void> callback) {
        request("DELETE", "admin/products/sizes/" + sizeId, null, body -> null, callback);
    }

    public void getAvailableToppings(Callback<List<Product.ToppingOption>> callback) {
        request("GET", "products/toppings", null, BackendApi::parseToppings, callback);
    }

    public void syncToppingCatalog(Callback<List<Product.ToppingOption>> callback) {
        getProducts(new Callback<List<Product>>() {
            @Override public void onSuccess(List<Product> products) {
                getAdminToppings(new Callback<List<Product.ToppingOption>>() {
                    @Override public void onSuccess(List<Product.ToppingOption> existing) {
                        List<Product> sourceProducts = new ArrayList<>();
                        if (products != null) for (Product product : products) {
                            if ("TOPPING".equalsIgnoreCase(product.categoryCode)) sourceProducts.add(product);
                        }
                        syncToppingProducts(sourceProducts, existing == null ? new ArrayList<>() : existing,
                                0, callback);
                    }
                    @Override public void onError(ApiError error) { callback.onError(error); }
                });
            }
            @Override public void onError(ApiError error) { callback.onError(error); }
        });
    }

    private void getAdminToppings(Callback<List<Product.ToppingOption>> callback) {
        request("GET", "admin/toppings", null, BackendApi::parseToppings, callback);
    }

    private void syncToppingProducts(List<Product> products, List<Product.ToppingOption> existing,
                                     int index, Callback<List<Product.ToppingOption>> callback) {
        if (index >= products.size()) {
            getAvailableToppings(new Callback<List<Product.ToppingOption>>() {
                @Override public void onSuccess(List<Product.ToppingOption> activeToppings) {
                    syncToppingsToEnabledProducts(activeToppings, callback);
                }
                @Override public void onError(ApiError error) { callback.onError(error); }
            });
            return;
        }
        Product product = products.get(index);
        Product.ToppingOption match = null;
        for (Product.ToppingOption topping : existing) {
            if (topping.name.equalsIgnoreCase(product.name)) { match = topping; break; }
        }
        Callback<Product.ToppingOption> savedCallback = new Callback<Product.ToppingOption>() {
            @Override public void onSuccess(Product.ToppingOption saved) {
                if (saved != null) existing.add(saved);
                syncToppingProducts(products, existing, index + 1, callback);
            }
            @Override public void onError(ApiError error) { callback.onError(error); }
        };
        if (match == null) createTopping(product.name, product.description, product.price,
                product.available, savedCallback);
        else updateTopping(match.id, product.name, product.description, product.price,
                product.available, savedCallback);
    }

    private void syncToppingsToEnabledProducts(List<Product.ToppingOption> toppings,
                                                Callback<List<Product.ToppingOption>> callback) {
        getProducts(new Callback<List<Product>>() {
            @Override public void onSuccess(List<Product> products) {
                List<Product> enabledProducts = new ArrayList<>();
                if (products != null) for (Product product : products) {
                    if (!"TOPPING".equalsIgnoreCase(product.categoryCode) && !product.toppings.isEmpty()) {
                        enabledProducts.add(product);
                    }
                }
                syncProductToppings(enabledProducts, toppings, 0, callback);
            }
            @Override public void onError(ApiError error) { callback.onError(error); }
        });
    }

    private void syncProductToppings(List<Product> products, List<Product.ToppingOption> toppings,
                                     int index, Callback<List<Product.ToppingOption>> callback) {
        if (index >= products.size()) { callback.onSuccess(toppings); return; }
        Product product = products.get(index);
        ensureProductHasToppings(product.id, toppings, new Callback<Void>() {
            @Override public void onSuccess(Void result) {
                syncProductToppings(products, toppings, index + 1, callback);
            }
            @Override public void onError(ApiError error) { callback.onError(error); }
        });
    }

    private void ensureProductHasToppings(int productId, List<Product.ToppingOption> toppings,
                                          Callback<Void> callback) {
        getProductToppings(productId, new Callback<List<Product.ToppingOption>>() {
            @Override public void onSuccess(List<Product.ToppingOption> existing) {
                java.util.Set<Long> existingIds = new java.util.HashSet<>();
                if (existing != null) for (Product.ToppingOption topping : existing) existingIds.add(topping.id);
                ensureMissingProductToppings(productId, toppings, existingIds, 0, callback);
            }
            @Override public void onError(ApiError error) { callback.onError(error); }
        });
    }

    private void ensureMissingProductToppings(int productId, List<Product.ToppingOption> toppings,
                                              java.util.Set<Long> existingIds, int index,
                                              Callback<Void> callback) {
        if (index >= toppings.size()) { callback.onSuccess(null); return; }
        Product.ToppingOption topping = toppings.get(index);
        if (existingIds.contains(topping.id)) {
            ensureMissingProductToppings(productId, toppings, existingIds, index + 1, callback);
            return;
        }
        addProductTopping(productId, topping.id, new Callback<Void>() {
            @Override public void onSuccess(Void result) {
                existingIds.add(topping.id);
                ensureMissingProductToppings(productId, toppings, existingIds, index + 1, callback);
            }
            @Override public void onError(ApiError error) {
                if (error.statusCode == 409) {
                    existingIds.add(topping.id);
                    ensureMissingProductToppings(productId, toppings, existingIds, index + 1, callback);
                } else callback.onError(error);
            }
        });
    }

    private void createTopping(String name, String description, double price, boolean available,
                               Callback<Product.ToppingOption> callback) {
        request("POST", "admin/toppings", toppingBody(name, description, price, available),
                BackendApi::parseTopping, callback);
    }

    private void updateTopping(long id, String name, String description, double price, boolean available,
                               Callback<Product.ToppingOption> callback) {
        request("PUT", "admin/toppings/" + id, toppingBody(name, description, price, available),
                BackendApi::parseTopping, callback);
    }

    public void setToppingAvailabilityByName(String name, boolean available, Callback<Void> callback) {
        getAdminToppings(new Callback<List<Product.ToppingOption>>() {
            @Override public void onSuccess(List<Product.ToppingOption> toppings) {
                for (Product.ToppingOption topping : toppings) {
                    if (!topping.name.equalsIgnoreCase(name)) continue;
                    updateTopping(topping.id, topping.name, null, topping.price, available,
                            new Callback<Product.ToppingOption>() {
                                @Override public void onSuccess(Product.ToppingOption result) { callback.onSuccess(null); }
                                @Override public void onError(ApiError error) { callback.onError(error); }
                            });
                    return;
                }
                callback.onSuccess(null);
            }
            @Override public void onError(ApiError error) { callback.onError(error); }
        });
    }

    private static JSONObject toppingBody(String name, String description, double price, boolean available) {
        JSONObject body = new JSONObject();
        try {
            body.put("name", name);
            body.put("description", description == null ? JSONObject.NULL : description);
            body.put("price", price);
            body.put("available", available);
        } catch (Exception ignored) { return null; }
        return body;
    }

    public void getProductToppings(int productId, Callback<List<Product.ToppingOption>> callback) {
        request("GET", "admin/products/" + productId + "/toppings", null,
                BackendApi::parseToppings, callback);
    }

    public void addProductTopping(int productId, long toppingId, Callback<Void> callback) {
        JSONObject body = new JSONObject();
        try { body.put("toppingId", toppingId); }
        catch (Exception exception) { callback.onError(new ApiError(0, exception.getMessage())); return; }
        request("POST", "admin/products/" + productId + "/toppings", body, response -> null, callback);
    }

    public void deleteProductTopping(int productId, long toppingId, Callback<Void> callback) {
        request("DELETE", "admin/products/" + productId + "/toppings/" + toppingId,
                null, response -> null, callback);
    }

    private static JSONObject productBody(String categoryCode, String name, double price,
                                          String description, String imageUrl, boolean available,
                                          boolean supportsSugar, boolean supportsIce,
                                          boolean supportsTemperature) {
        try {
            JSONObject body = new JSONObject();
            body.put("category", categoryCode);
            body.put("name", name);
            body.put("price", price);
            body.put("description", description);
            body.put("imageUrl", imageUrl == null || imageUrl.trim().isEmpty()
                    ? JSONObject.NULL : imageUrl.trim());
            body.put("available", available);
            body.put("supportsSugar", supportsSugar);
            body.put("supportsIce", supportsIce);
            body.put("supportsTemperature", supportsTemperature);
            return body;
        } catch (Exception ignored) {
            return null;
        }
    }

    private <T> void request(String method, String path, JSONObject requestBody,
                             Parser<T> parser, Callback<T> callback) {
        final String token = session.getToken();
        EXECUTOR.execute(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(BASE_URL + path).openConnection();
                connection.setRequestMethod(method);
                connection.setConnectTimeout(TIMEOUT_MS);
                connection.setReadTimeout(TIMEOUT_MS);
                connection.setRequestProperty("Accept", "application/json");
                if (token != null && !token.isEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer " + token);
                }
                if (requestBody != null) {
                    connection.setDoOutput(true);
                    connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                    try (OutputStream output = connection.getOutputStream()) {
                        output.write(requestBody.toString().getBytes(StandardCharsets.UTF_8));
                    }
                }

                int status = connection.getResponseCode();
                InputStream stream = status >= 200 && status < 300
                        ? connection.getInputStream() : connection.getErrorStream();
                String responseBody = readBody(stream);
                if (status < 200 || status >= 300) {
                    throw new ApiRequestException(status, errorMessage(responseBody, status));
                }
                T result = parser.parse(responseBody);
                MAIN_HANDLER.post(() -> callback.onSuccess(result));
            } catch (ApiRequestException exception) {
                ApiError error = new ApiError(exception.statusCode, exception.getMessage());
                MAIN_HANDLER.post(() -> callback.onError(error));
            } catch (Exception exception) {
                String message = exception.getMessage();
                if (message == null || message.trim().isEmpty()) {
                    message = "Không kết nối được backend. Kiểm tra backend và địa chỉ API.";
                }
                ApiError error = new ApiError(0, message);
                MAIN_HANDLER.post(() -> callback.onError(error));
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private static Category parseCategory(String body) throws Exception {
        JSONObject item = new JSONObject(body);
        return new Category((int) item.optLong("id"), item.optString("code"),
                item.optString("name"), nullableString(item, "description"),
                item.optBoolean("available", true));
    }

    private static Product parseProduct(String body) throws Exception {
        return parseProductObject(new JSONObject(body));
    }

    private static Product parseProductObject(JSONObject item) {
        JSONArray sizesArray = item.optJSONArray("sizes");
        List<Product.SizeOption> sizes = new ArrayList<>();
        if (sizesArray != null) {
            for (int i = 0; i < sizesArray.length(); i++) {
                JSONObject s = sizesArray.optJSONObject(i);
                if (s == null) continue;
                sizes.add(new Product.SizeOption(
                        s.optLong("id"),
                        s.optString("size", ""),
                        s.optDouble("priceAddition", 0)));
            }
        }
        JSONArray toppingsArray = item.optJSONArray("toppings");
        List<Product.ToppingOption> toppings = toppingsArray == null
                ? new ArrayList<>() : parseToppings(toppingsArray);
        JSONObject options = item.optJSONObject("customizationOptions");
        boolean supportsSugar = options != null && options.optJSONArray("sugarPercentages") != null
                && options.optJSONArray("sugarPercentages").length() > 0;
        boolean supportsIce = options != null && options.optJSONArray("iceLevels") != null
                && options.optJSONArray("iceLevels").length() > 0;
        boolean supportsTemperature = options != null && options.optJSONArray("temperatures") != null
                && options.optJSONArray("temperatures").length() > 0;
        return new Product((int) item.optLong("id"), item.optString("category", ""),
                item.optString("name"), item.optDouble("price"),
                nullableString(item, "description"), nullableString(item, "imageUrl"),
                item.optBoolean("available", true), sizes, toppings, supportsSugar, supportsIce, supportsTemperature);
    }

    private static List<Product.ToppingOption> parseToppings(String body) throws Exception {
        return parseToppings(new JSONArray(body));
    }

    private static List<Product.ToppingOption> parseToppings(JSONArray array) {
        List<Product.ToppingOption> result = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.optJSONObject(i);
            if (item != null) result.add(new Product.ToppingOption(item.optLong("id"),
                    item.optString("name", "Topping"), item.optDouble("price", 0)));
        }
        return result;
    }

    private static Product.ToppingOption parseTopping(String body) throws Exception {
        JSONObject item = new JSONObject(body);
        return new Product.ToppingOption(item.optLong("id"), item.optString("name", "Topping"),
                item.optDouble("price", 0));
    }

    private static Product.SizeOption parseSizeOption(String body) throws Exception {
        JSONObject s = new JSONObject(body);
        return new Product.SizeOption(
                s.optLong("id"),
                s.optString("size", ""),
                s.optDouble("priceAddition", 0));
    }

    private static String nullableString(JSONObject item, String key) {
        return item.isNull(key) ? "" : item.optString(key, "");
    }

    private static String readBody(InputStream stream) throws Exception {
        if (stream == null) return "";
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            StringBuilder body = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) body.append(line);
            return body.toString();
        }
    }

    private static String errorMessage(String body, int status) {
        try {
            JSONObject error = new JSONObject(body);
            String message = error.optString("message", "");
            if (!message.isEmpty()) return message;
            message = error.optString("detail", "");
            if (!message.isEmpty()) return message;
            message = error.optString("title", "");
            if (!message.isEmpty()) return message;
            JSONObject nested = error.optJSONObject("error");
            if (nested != null) {
                message = nested.optString("message", "");
                if (!message.isEmpty()) return message;
                message = nested.optString("detail", "");
                if (!message.isEmpty()) return message;
            }
        } catch (Exception ignored) {
            if (body != null && !body.trim().isEmpty()) return body.trim();
        }
        if (status == 401) return "Phiên đăng nhập hết hạn. Vui lòng đăng nhập lại.";
        if (status == 403) return "Tài khoản không có quyền ADMIN hoặc phiên đăng nhập không còn hợp lệ.";
        if (status == 404) return "Dữ liệu không còn tồn tại trên backend.";
        if (status == 400) return "Dữ liệu gửi lên không hợp lệ (HTTP 400).";
        if (status == 409) return "Dữ liệu bị xung đột (HTTP 409).";
        return "Backend trả về HTTP " + status + ".";
    }

    private static final class ApiRequestException extends Exception {
        final int statusCode;

        ApiRequestException(int statusCode, String message) {
            super(message);
            this.statusCode = statusCode;
        }
    }
}
