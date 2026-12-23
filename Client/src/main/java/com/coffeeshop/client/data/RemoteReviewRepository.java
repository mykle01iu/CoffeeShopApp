package com.coffeeshop.client.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.coffeeshop.client.data.remote.ApiClient;
import com.coffeeshop.client.data.remote.ApiErrors;
import com.coffeeshop.client.data.remote.dto.OrderActionDtos;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.model.CartItem;
import com.coffeeshop.client.model.Order;
import com.coffeeshop.client.model.OrderReview;
import com.coffeeshop.client.model.OrderStatus;
import com.coffeeshop.client.ui.common.NetworkUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Quản lý đánh giá đơn hàng gửi lên Backend API (POST /api/orders/my/{id}/review).
 */
public class RemoteReviewRepository implements ReviewRepository {

    private static final String PREF_NAME = "mm_order_reviews";
    private static final String KEY_REVIEWS = "reviews_json";

    private final Context appContext;
    private final SharedPreferences prefs;

    public RemoteReviewRepository(Context context) {
        this.appContext = context.getApplicationContext();
        String email = SessionManager.getEmail(appContext);
        String suffix = (email == null || email.trim().isEmpty())
                ? "guest"
                : email.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
        this.prefs = appContext.getSharedPreferences(PREF_NAME + "_" + suffix, Context.MODE_PRIVATE);
    }

    @Override
    public List<Order> getPendingReviews() {
        List<Order> all = OrderRepository.getOrders(appContext);
        Set<String> reviewedIds = reviewedOrderIds();
        List<Order> pending = new ArrayList<>();
        for (Order o : all) {
            if (o != null && o.status == OrderStatus.COMPLETED
                    && o.rating == null && !reviewedIds.contains(o.id)) {
                pending.add(o);
            }
        }
        return pending;
    }

    @Override
    public List<OrderReview> getMyReviews() {
        List<OrderReview> local = loadLocalReviews();
        java.util.Map<String, OrderReview> localByOrder = new java.util.LinkedHashMap<>();
        for (OrderReview r : local) {
            if (r != null && r.orderId != null) localByOrder.put(r.orderId, r);
        }
        List<OrderReview> merged = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Order o : OrderRepository.getOrders(appContext)) {
            if (o != null && o.rating != null && o.rating > 0) {
                OrderReview loc = localByOrder.get(o.id);
                List<String> tags = loc != null ? loc.tags : java.util.Collections.emptyList();
                String comment = o.reviewText != null ? o.reviewText.trim()
                        : (loc != null ? loc.comment : "");
                String date = (o.reviewedAt != null && !o.reviewedAt.isEmpty())
                        ? o.reviewedAt
                        : (loc != null && !loc.createdAt.isEmpty() ? loc.createdAt : o.createdAt);
                merged.add(new OrderReview(o.id, o.rating, tags, comment, date, formatOrderSummary(o)));
                seen.add(o.id);
            }
        }
        for (OrderReview r : local) {
            if (r != null && !seen.contains(r.orderId)) {
                merged.add(r);
            }
        }
        return merged;
    }

    private List<OrderReview> loadLocalReviews() {
        String raw = prefs.getString(KEY_REVIEWS, "[]");
        List<OrderReview> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj == null) continue;
                List<String> tags = new ArrayList<>();
                JSONArray tagArr = obj.optJSONArray("tags");
                if (tagArr != null) {
                    for (int t = 0; t < tagArr.length(); t++) {
                        String tag = tagArr.optString(t, "");
                        if (!tag.isEmpty()) tags.add(tag);
                    }
                }
                list.add(new OrderReview(
                        obj.optString("orderId", ""),
                        obj.optInt("rating", 0),
                        tags,
                        obj.optString("comment", ""),
                        obj.optString("createdAt", ""),
                        obj.optString("orderSummary", "")
                ));
            }
        } catch (JSONException ignored) { }
        return list;
    }

    @Override
    public boolean hasReviewed(String orderId) {
        if (orderId == null || orderId.trim().isEmpty()) return false;
        Order order = OrderRepository.getOrderById(orderId);
        if (order != null && order.rating != null && order.rating > 0) return true;
        return reviewedOrderIds().contains(orderId);
    }

    public OrderReview getReviewForOrder(String orderId) {
        if (orderId == null) return null;
        for (OrderReview r : getMyReviews()) {
            if (orderId.equals(r.orderId)) return r;
        }
        return null;
    }

    @Override
    public void submitReview(String orderId, int rating, List<String> tags, String comment, Callback callback) {
        if (orderId == null || orderId.trim().isEmpty()) {
            if (callback != null) callback.onError("Không xác định được mã đơn hàng");
            return;
        }
        if (!ReviewValidator.canSubmit(rating)) {
            if (callback != null) callback.onError("Vui lòng chọn số sao đánh giá");
            return;
        }
        if (hasReviewed(orderId)) {
            if (callback != null) callback.onError("Đơn hàng này đã được đánh giá");
            return;
        }
        if (!SessionManager.isLoggedIn(appContext)) {
            if (callback != null) callback.onError("Vui lòng đăng nhập để gửi đánh giá");
            return;
        }
        if (!NetworkUtils.isOnline(appContext)) {
            if (callback != null) callback.onError("Không có kết nối mạng. Vui lòng thử lại.");
            return;
        }
        long backendId = OrderRepository.getBackendId(orderId);
        if (backendId <= 0) {
            if (callback != null) callback.onError("Không tìm thấy mã đơn hàng trên hệ thống");
            return;
        }

        String safeComment = ReviewValidator.sanitizeComment(comment);
        String summary = buildOrderSummary(orderId);
        SimpleDateFormat fmt = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        fmt.setTimeZone(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
        String createdAt = fmt.format(new Date());

        OrderReview review = new OrderReview(orderId, rating, tags, safeComment, createdAt, summary);

        ApiClient.get(appContext)
                .reviewMyOrder(backendId, new OrderActionDtos.ReviewOrderRequestDto(rating, safeComment))
                .enqueue(new retrofit2.Callback<OrderActionDtos.ReviewOrderResponseDto>() {
                    @Override
                    public void onResponse(
                            Call<OrderActionDtos.ReviewOrderResponseDto> call,
                            Response<OrderActionDtos.ReviewOrderResponseDto> response) {
                        if (response.isSuccessful()) {
                            OrderActionDtos.ReviewOrderResponseDto body = response.body();
                            int beansAwarded = (body != null && body.beansAwarded != null)
                                    ? Math.max(0, body.beansAwarded.intValue())
                                    : 0;
                            int finalRating = rating;
                            String finalComment = safeComment;
                            String finalDate = createdAt;
                            if (body != null && body.order != null) {
                                if (body.order.rating != null && body.order.rating > 0) {
                                    finalRating = body.order.rating;
                                }
                                if (body.order.reviewText != null) {
                                    finalComment = body.order.reviewText.trim();
                                }
                                String mappedDate = com.coffeeshop.client.model.OrderMapper.formatCreatedAt(body.order.reviewedAt);
                                if (mappedDate != null && !mappedDate.isEmpty()) {
                                    finalDate = mappedDate;
                                }
                            }
                            OrderReview saved = new OrderReview(orderId, finalRating, tags, finalComment, finalDate, summary, beansAwarded);
                            List<OrderReview> current = loadLocalReviews();
                            current.add(0, saved);
                            saveAll(current);
                            OrderRepository.markOrderReviewed(orderId, finalRating, finalComment, finalDate);
                            com.coffeeshop.client.loyalty.RemoteLoyaltySync.syncMembershipAndVouchers(appContext, null);
                            com.coffeeshop.client.ui.home.PointsHistoryBottomSheet.refreshHistoryInBackground(appContext);
                            if (callback != null) callback.onSuccess(saved);
                        } else {
                            if (callback != null) callback.onError(
                                    ApiErrors.fromResponse(response, "Không gửi được đánh giá"));
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<OrderActionDtos.ReviewOrderResponseDto> call,
                            Throwable t) {
                        if (callback != null) callback.onError(ApiErrors.fromFailure(t));
                    }
                });
    }

    private Set<String> reviewedOrderIds() {
        Set<String> ids = new HashSet<>();
        for (OrderReview r : getMyReviews()) {
            ids.add(r.orderId);
        }
        return ids;
    }

    private String buildOrderSummary(String orderId) {
        for (Order o : OrderRepository.getOrders(appContext)) {
            if (o != null && orderId.equals(o.id)) {
                return formatOrderSummary(o);
            }
        }
        return "";
    }

    public static String formatOrderSummary(Order order) {
        if (order == null || order.items == null || order.items.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        int limit = Math.min(2, order.items.size());
        for (int i = 0; i < limit; i++) {
            if (i > 0) sb.append(", ");
            CartItem ci = order.items.get(i);
            sb.append(ci.product.name);
        }
        if (order.items.size() > 2) {
            sb.append(" +").append(order.items.size() - 2);
        } else if (order.items.size() == 1) {
            sb.append(" \u00d7").append(order.items.get(0).quantity);
        }
        return sb.toString();
    }

    private void saveAll(List<OrderReview> list) {
        JSONArray arr = new JSONArray();
        for (OrderReview r : list) {
            JSONObject obj = new JSONObject();
            try {
                obj.put("orderId", r.orderId);
                obj.put("rating", r.rating);
                JSONArray tagArr = new JSONArray();
                for (String t : r.tags) tagArr.put(t);
                obj.put("tags", tagArr);
                obj.put("comment", r.comment);
                obj.put("createdAt", r.createdAt);
                obj.put("orderSummary", r.orderSummary);
                arr.put(obj);
            } catch (JSONException ignored) { }
        }
        prefs.edit().putString(KEY_REVIEWS, arr.toString()).apply();
    }
}
