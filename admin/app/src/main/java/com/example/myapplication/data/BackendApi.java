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
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.getJSONObject(i);
                JSONArray lines = item.optJSONArray("items");
                List<Order.Item> orderItems = new ArrayList<>();
                if (lines != null) for (int j = 0; j < lines.length(); j++) {
                    JSONObject line = lines.optJSONObject(j);
                    if (line == null) continue;
                    int quantity = line.optInt("quantity");
                    int unitPrice = (int) Math.round(line.optDouble("unitPrice"));
                    if (quantity < 1) continue;
                    orderItems.add(new Order.Item(line.optString("productName", "Sản phẩm"), quantity, unitPrice));
                }
                int total = (int) Math.round(item.optDouble("totalAmount"));
                String status = displayOrderStatus(item.optString("status", "PENDING"));
                String customerPhone = nullableString(item, "customerPhone");
                if (customerPhone.isEmpty()) customerPhone = nullableString(item, "phone");
                orders.add(new Order("#" + item.optLong("id"),
                        item.optString("customerName", "Khách hàng"),
                        item.optString("customerEmail", ""), customerPhone,
                        item.optString("createdAt", ""),
                        status, total,
                        orderItems.toArray(new Order.Item[0])));
            }
            return orders;
        }, callback);
    }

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
        JSONObject body = new JSONObject();
        try {
            body.put("status", status);
        } catch (Exception exception) {
            callback.onError(new ApiError(0, exception.getMessage()));
            return;
        }
        request("PUT", "orders/" + orderId + "/status", body,
                response -> new JSONObject(response).optString("toStatus", status), callback);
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
            case "PREPARING": return "Đang chuẩn bị";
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

    public void createProduct(String categoryCode, String name, double price, String description,
                              String imageUrl, boolean available, Callback<Product> callback) {
        JSONObject body = productBody(categoryCode, name, price, description, imageUrl, available);
        if (body == null) {
            callback.onError(new ApiError(0, "Không thể tạo dữ liệu sản phẩm."));
            return;
        }
        request("POST", "products", body, BackendApi::parseProduct, callback);
    }

    public void updateProduct(Product product, String categoryCode, String name, double price,
                              String description, String imageUrl, boolean available,
                              Callback<Product> callback) {
        JSONObject body = productBody(categoryCode, name, price, description, imageUrl, available);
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

    private static JSONObject productBody(String categoryCode, String name, double price,
                                          String description, String imageUrl, boolean available) {
        try {
            JSONObject body = new JSONObject();
            body.put("category", categoryCode);
            body.put("name", name);
            body.put("price", price);
            body.put("description", description);
            body.put("imageUrl", imageUrl == null || imageUrl.trim().isEmpty()
                    ? JSONObject.NULL : imageUrl.trim());
            body.put("available", available);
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
        return new Product((int) item.optLong("id"), item.optString("category", ""),
                item.optString("name"), item.optDouble("price"),
                nullableString(item, "description"), nullableString(item, "imageUrl"),
                item.optBoolean("available", true), sizes);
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
            JSONObject nested = error.optJSONObject("error");
            if (nested != null) {
                message = nested.optString("message", "");
                if (!message.isEmpty()) return message;
            }
        } catch (Exception ignored) {
            // Use the HTTP status if the backend did not return a JSON error.
        }
        if (status == 401) return "Phiên đăng nhập hết hạn. Vui lòng đăng nhập lại.";
        if (status == 403) return "Tài khoản không có quyền ADMIN hoặc phiên đăng nhập không còn hợp lệ.";
        if (status == 404) return "Dữ liệu không còn tồn tại trên backend.";
        if (status == 409) return "Mã danh mục đã tồn tại.";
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
