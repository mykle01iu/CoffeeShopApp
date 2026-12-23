package com.coffeeshop.client.catalog.ui;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.coffeeshop.client.R;
import com.coffeeshop.client.catalog.data.ProductRepository;
import com.coffeeshop.client.catalog.data.CatalogStore;
import com.coffeeshop.client.catalog.data.ProductReviewRepository;
import com.coffeeshop.client.catalog.model.Product;
import com.coffeeshop.client.catalog.model.ProductReview;
import com.coffeeshop.client.data.FavoriteRepository;
import com.coffeeshop.client.data.CartRepository;
import com.coffeeshop.client.ui.home.ProductOptionsSheet;
import com.coffeeshop.client.ui.common.UiGuard;
import com.google.android.material.snackbar.Snackbar;

import java.text.NumberFormat;
import java.util.Locale;

public class ProductDetailActivity extends Activity {
    public static final String EXTRA_PRODUCT_ID = "productId";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_product_detail);
        com.coffeeshop.client.ui.common.SystemInsets.applyEdgeToEdge(this);
        com.coffeeshop.client.ui.common.FontUtils.applyInter(findViewById(android.R.id.content));

        findViewById(R.id.detailBack).setOnClickListener(v -> finish());

        int id = getIntent().getIntExtra(EXTRA_PRODUCT_ID, -1);
        Product product = null;
        for (Product p : ProductRepository.getProducts()) {
            if (p.id == id) {
                product = p;
                break;
            }
        }

        View scroll = findViewById(R.id.detailScroll);
        View error = findViewById(R.id.detailError);

        if (product == null) {
            scroll.setVisibility(View.GONE);
            findViewById(R.id.detailAddToCart).setVisibility(View.GONE);
            error.setVisibility(View.VISIBLE);
            error.findViewById(R.id.notFoundBack).setOnClickListener(v -> finish());
            return;
        }
        Product selectedProduct=product;
        findViewById(R.id.detailAddToCart).setOnClickListener(v->{
            if (!CatalogStore.isLoaded()) {
                com.coffeeshop.client.ui.common.Snack.show(findViewById(android.R.id.content), R.string.menu_not_loaded, Snackbar.LENGTH_LONG)
                        .setAction(R.string.state_retry, retry -> CatalogStore.load(this, new CatalogStore.LoadCallback() {
                            @Override public void onLoaded() { if (UiGuard.isAlive(ProductDetailActivity.this)) showOptions(selectedProduct); }
                            @Override public void onError(String message) { if (UiGuard.isAlive(ProductDetailActivity.this)) com.coffeeshop.client.ui.common.Snack.show(findViewById(android.R.id.content), message, Snackbar.LENGTH_LONG).show(); }
                        })).show();
                return;
            }
            showOptions(selectedProduct);
        });

        ImageButton detailFavorite = findViewById(R.id.detailFavorite);
        if (detailFavorite != null) {
            final Product finalProduct = product;
            boolean isFav = FavoriteRepository.isFavorite(this, product.id);
            updateFavoriteBtn(detailFavorite, isFav);

            detailFavorite.setOnClickListener(v -> {
                boolean newFav = FavoriteRepository.toggleFavorite(this, finalProduct.id);
                updateFavoriteBtn(detailFavorite, newFav);
                Toast.makeText(this, getString(newFav ? R.string.home_favorite_added : R.string.home_favorite_removed, finalProduct.name), Toast.LENGTH_SHORT).show();
            });
        }

        com.coffeeshop.client.ui.common.ImageLoader.load((ImageView) findViewById(R.id.detailImage), product);
        ((TextView) findViewById(R.id.detailName)).setText(product.name);
        ((TextView) findViewById(R.id.detailName)).setTypeface(com.coffeeshop.client.ui.common.FontUtils.lora(this, 600));
        ((TextView) findViewById(R.id.detailCategory)).setText(product.category);
        ((TextView) findViewById(R.id.detailPrice)).setText(getString(R.string.product_price_format, NumberFormat.getIntegerInstance(new Locale("vi", "VN")).format(product.price)));

        TextView rating = findViewById(R.id.detailRating);
        rating.setVisibility(product.rating > 0f ? View.VISIBLE : View.GONE);
        if (product.rating > 0f) {
            rating.setText(getString(R.string.product_rating_format, stars(product.rating), product.rating, product.reviewCount));
        }
        TextView detailDesc = findViewById(R.id.detailDescription);
        String desc = product.description != null ? product.description.trim() : "";
        detailDesc.setText(desc);
        detailDesc.setVisibility(desc.isEmpty() ? View.GONE : View.VISIBLE);
        ((TextView) findViewById(R.id.reviewCount)).setText(getString(R.string.product_review_count_format, product.reviewCount));

        LinearLayout reviewList = findViewById(R.id.reviewListContainer);
        rating.setOnClickListener(v -> ((ScrollView) findViewById(R.id.detailScroll)).smoothScrollTo(0, findViewById(R.id.reviewListContainer).getTop()));

        currentProductId = product.id;
        loadRemoteReviews(product.id, 0);
    }

    private int currentProductId = -1;
    private int currentReviewPage = 0;
    private int totalReviewCount = 0;
    private float currentAvgRating = 0f;
    private boolean loadingReviews = false;
    private final java.util.List<ProductReview> loadedReviews = new java.util.ArrayList<>();

    @Override
    protected void onResume() {
        super.onResume();
        if (currentProductId > 0) {
            loadRemoteReviews(currentProductId, 0);
        }
    }

    private void loadRemoteReviews(int productId, int page) {
        if (loadingReviews) return;
        loadingReviews = true;
        ProductReviewRepository.fetchReviews(
                this, productId, page, ProductReviewRepository.DEFAULT_PAGE_SIZE,
                new ProductReviewRepository.ReviewsCallback() {
                    @Override
                    public void onLoaded(float averageRating, int totalReviews, java.util.List<ProductReview> reviews) {
                        loadingReviews = false;
                        if (isFinishing() || isDestroyed()) return;
                        if (page == 0) {
                            loadedReviews.clear();
                        }
                        currentReviewPage = page;
                        currentAvgRating = averageRating;
                        totalReviewCount = Math.max(totalReviews, loadedReviews.size() + (reviews == null ? 0 : reviews.size()));
                        if (reviews != null) {
                            loadedReviews.addAll(reviews);
                        }
                        renderReviews(productId, reviews != null ? reviews.size() : 0);
                    }

                    @Override
                    public void onError(String message) {
                        loadingReviews = false;
                    }
                });
    }

    private void renderReviews(int productId, int lastPageSize) {
        TextView rating = findViewById(R.id.detailRating);
        TextView countView = findViewById(R.id.reviewCount);
        LinearLayout reviewList = findViewById(R.id.reviewListContainer);
        if (rating != null) {
            if (currentAvgRating > 0f && totalReviewCount > 0) {
                rating.setVisibility(View.VISIBLE);
                rating.setText(getString(R.string.product_rating_format, stars(currentAvgRating), currentAvgRating, totalReviewCount));
            } else {
                rating.setVisibility(View.GONE);
            }
        }
        if (countView != null) {
            countView.setText(getString(R.string.product_review_count_format, totalReviewCount));
        }
        if (reviewList == null) return;
        reviewList.removeAllViews();
        if (loadedReviews.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Chưa có đánh giá nào cho món này.");
            empty.setTextSize(13f);
            empty.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.mm_brown_hint));
            empty.setPadding(0, 16, 0, 16);
            reviewList.addView(empty);
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(this);
        for (ProductReview review : loadedReviews) {
            View row = inflater.inflate(R.layout.item_product_review, reviewList, false);
            TextView authorView = row.findViewById(R.id.reviewAuthor);
            if (review.author == null || review.author.isEmpty()) {
                authorView.setVisibility(View.GONE);
            } else {
                authorView.setVisibility(View.VISIBLE);
                authorView.setText(review.author);
            }
            ((TextView) row.findViewById(R.id.reviewDate)).setText(review.date);
            TextView reviewStars = row.findViewById(R.id.reviewStars);
            reviewStars.setVisibility(review.rating > 0f ? View.VISIBLE : View.GONE);
            if (review.rating > 0f) {
                reviewStars.setText(getString(R.string.product_review_stars_format, stars(review.rating), review.rating));
            }
            TextView commentView = row.findViewById(R.id.reviewComment);
            commentView.setText(review.comment);
            commentView.setVisibility(review.comment == null || review.comment.isEmpty() ? View.GONE : View.VISIBLE);
            reviewList.addView(row);
        }
        boolean hasMore = loadedReviews.size() < totalReviewCount
                && lastPageSize >= ProductReviewRepository.DEFAULT_PAGE_SIZE;
        if (hasMore) {
            TextView loadMore = new TextView(this);
            loadMore.setText("Xem thêm đánh giá");
            loadMore.setTextSize(14f);
            loadMore.setTypeface(com.coffeeshop.client.ui.common.FontUtils.beVietnamPro(this, 600));
            loadMore.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.mm_brown_accent));
            loadMore.setGravity(android.view.Gravity.CENTER);
            loadMore.setPadding(0, 20, 0, 20);
            loadMore.setOnClickListener(v -> loadRemoteReviews(productId, currentReviewPage + 1));
            reviewList.addView(loadMore);
        }
    }

    private void showOptions(Product selectedProduct) {
        ProductOptionsSheet.show(this, selectedProduct, null, (options, quantity) -> {
            CartRepository.ChangeResult result=CartRepository.add(this,selectedProduct,options,quantity);
            if(result!=CartRepository.ChangeResult.OK){com.coffeeshop.client.ui.common.Snack.show(findViewById(android.R.id.content),result==CartRepository.ChangeResult.LIMIT_PRODUCTS?R.string.cart_limit_products:R.string.cart_limit_quantity,Snackbar.LENGTH_LONG).show();return;}
            String size=options.size==null?getString(R.string.options_no_size):options.size.label;
            com.coffeeshop.client.ui.common.Snack.show(findViewById(android.R.id.content),getString(R.string.options_added_snackbar,selectedProduct.name,size,CartRepository.totalQuantity(this)),Snackbar.LENGTH_SHORT).show();
        });
    }

    private void updateFavoriteBtn(ImageButton btn, boolean isFav) {
        if (isFav) {
            btn.setImageResource(R.drawable.ic_favorite_filled);
            btn.setColorFilter(androidx.core.content.ContextCompat.getColor(this, R.color.coffee_error));
        } else {
            btn.setImageResource(R.drawable.ic_favorite_border);
            btn.setColorFilter(androidx.core.content.ContextCompat.getColor(this, R.color.coffee_muted));
        }
    }

    private static String stars(float score) {
        int full = Math.max(0, Math.min(5, Math.round(score)));
        StringBuilder value = new StringBuilder();
        for (int i = 0; i < 5; i++) value.append(i < full ? '★' : '☆');
        return value.toString();
    }
}
