package com.coffeeshop.client.catalog.data;

import com.coffeeshop.client.catalog.model.Product;
import com.coffeeshop.client.catalog.model.ProductReview;

import java.util.Collections;
import java.util.List;

/** Backend chưa có API đánh giá theo sản phẩm; trả về danh sách rỗng thay vì dữ liệu mẫu. */
public final class ProductReviewRepository {
    private ProductReviewRepository() { }

    public static List<ProductReview> getReviews(Product product) {
        return Collections.emptyList();
    }

    public static int getReviewCount(int productId) {
        return 0;
    }
}
