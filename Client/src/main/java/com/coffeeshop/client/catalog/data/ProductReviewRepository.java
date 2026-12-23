package com.coffeeshop.client.catalog.data;

import android.content.Context;

import com.coffeeshop.client.catalog.model.Product;
import com.coffeeshop.client.catalog.model.ProductReview;
import com.coffeeshop.client.data.remote.ApiClient;
import com.coffeeshop.client.data.remote.ApiErrors;
import com.coffeeshop.client.data.remote.dto.ProductReviewDtos;
import com.coffeeshop.client.model.OrderMapper;
import com.coffeeshop.client.ui.common.NetworkUtils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Lấy đánh giá sản phẩm từ API GET /api/products/{id}/reviews?page=0&size=20. */
public final class ProductReviewRepository {

    public static final int DEFAULT_PAGE_SIZE = 20;
    private static final Pattern FRACTION_PATTERN =
            Pattern.compile("^(\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2})\\.(\\d+)(.*)$");

    public interface ReviewsCallback {
        void onLoaded(float averageRating, int totalReviews, List<ProductReview> reviews);
        void onError(String message);
    }

    private ProductReviewRepository() { }

    public static List<ProductReview> getReviews(Product product) {
        return Collections.emptyList();
    }

    public static int getReviewCount(int productId) {
        return 0;
    }

    public static void fetchReviews(Context context, int productId, ReviewsCallback callback) {
        fetchReviews(context, productId, 0, DEFAULT_PAGE_SIZE, callback);
    }

    public static void fetchReviews(Context context, int productId, int page, int size, ReviewsCallback callback) {
        if (context == null || productId <= 0) {
            if (callback != null) callback.onLoaded(0f, 0, Collections.emptyList());
            return;
        }
        Context app = context.getApplicationContext();
        if (!NetworkUtils.isOnline(app)) {
            if (callback != null) callback.onError("Không có kết nối mạng.");
            return;
        }
        ApiClient.get(app).getProductReviews(productId, Math.max(0, page), Math.max(1, size))
                .enqueue(new Callback<ProductReviewDtos.ProductReviewsResponseDto>() {
                    @Override
                    public void onResponse(
                            Call<ProductReviewDtos.ProductReviewsResponseDto> call,
                            Response<ProductReviewDtos.ProductReviewsResponseDto> response) {
                        if (response.code() == 404) {
                            if (callback != null) callback.onLoaded(0f, 0, Collections.emptyList());
                            return;
                        }
                        if (!response.isSuccessful() || response.body() == null) {
                            if (callback != null) {
                                callback.onError(ApiErrors.fromResponse(response, "Không tải được đánh giá"));
                            }
                            return;
                        }
                        ProductReviewDtos.ProductReviewsResponseDto body = response.body();
                        List<ProductReview> list = new ArrayList<>();
                        if (body.reviews != null) {
                            for (ProductReviewDtos.ReviewItemDto dto : body.reviews) {
                                if (dto == null) continue;
                                String author;
                                if (dto.customerName != null && !dto.customerName.trim().isEmpty()) {
                                    author = dto.customerName.trim();
                                } else if (dto.orderId != null && dto.orderId > 0) {
                                    author = "Đơn " + OrderMapper.formatOrderId(dto.orderId);
                                } else {
                                    author = "";
                                }
                                float r = dto.rating != null ? dto.rating : 0f;
                                String comment = dto.comment != null ? dto.comment.trim() : "";
                                String date = formatDate(dto.reviewedAt);
                                list.add(new ProductReview(author, r, comment, date));
                            }
                        }
                        float avg = body.averageRating != null ? body.averageRating.floatValue() : 0f;
                        int total = body.reviewCount != null ? body.reviewCount : list.size();
                        if (callback != null) callback.onLoaded(avg, total, list);
                    }

                    @Override
                    public void onFailure(Call<ProductReviewDtos.ProductReviewsResponseDto> call, Throwable t) {
                        if (!call.isCanceled() && callback != null) {
                            callback.onError(ApiErrors.fromFailure(t));
                        }
                    }
                });
    }

    private static String formatDate(String iso) {
        if (iso == null || iso.trim().isEmpty()) return "";
        String s = iso.trim();
        Matcher m = FRACTION_PATTERN.matcher(s);
        if (m.matches()) {
            String frac = (m.group(2) + "000").substring(0, 3);
            s = m.group(1) + "." + frac + m.group(3);
        }
        TimeZone vnTz = TimeZone.getTimeZone("Asia/Ho_Chi_Minh");
        SimpleDateFormat outFmt = new SimpleDateFormat("HH:mm · dd/MM/yyyy", Locale.ROOT);
        outFmt.setTimeZone(vnTz);
        String[] patterns = {
                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd'T'HH:mm:ss.SSS",
                "yyyy-MM-dd'T'HH:mm:ss",
                "yyyy-MM-dd"
        };
        for (String pattern : patterns) {
            try {
                SimpleDateFormat inFmt = new SimpleDateFormat(pattern, Locale.ROOT);
                inFmt.setTimeZone(pattern.endsWith("'Z'") ? TimeZone.getTimeZone("UTC") : vnTz);
                inFmt.setLenient(false);
                Date date = inFmt.parse(s);
                if (date != null) return outFmt.format(date);
            } catch (ParseException ignored) { }
        }
        if (s.length() >= 10) {
            String[] p = s.substring(0, 10).split("-");
            if (p.length == 3) return p[2] + "/" + p[1] + "/" + p[0];
        }
        return s;
    }
}
