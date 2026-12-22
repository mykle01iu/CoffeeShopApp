package com.coffeeshop.client.ui.home;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.OrderRepository;
import com.coffeeshop.client.model.Order;
import com.coffeeshop.client.model.OrderItemView;
import com.coffeeshop.client.model.OrderTotals;
import com.coffeeshop.client.model.PaymentMethod;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.MoneyFormat;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

/** Màn Đặt hàng thành công (tone nâu be). */
public class OrderSuccessActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        WindowInsetsControllerCompat ctrl = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        ctrl.setAppearanceLightStatusBars(true);

        setContentView(R.layout.activity_order_success);
        FontUtils.applyInter(findViewById(android.R.id.content));

        View scroll = findViewById(R.id.orderSuccessScroll);
        View bottomBar = findViewById(R.id.orderSuccessBottomBar);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.orderSuccessRoot), (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            scroll.setPadding(0, sys.top, 0, 0);
            bottomBar.setPadding(dp(20), dp(8), dp(20), dp(16) + sys.bottom);
            return insets;
        });

        View circle = findViewById(R.id.orderSuccessCircle);
        circle.setScaleX(0.5f);
        circle.setScaleY(0.5f);
        circle.setAlpha(0f);
        circle.animate()
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(300L)
                .setInterpolator(new OvershootInterpolator(1.2f))
                .start();

        String orderId = getIntent().getStringExtra("orderId");
        Order order = OrderRepository.getOrderById(orderId);

        TextView codeText = findViewById(R.id.orderCodeText);
        TextView totalText = findViewById(R.id.orderTotalText);
        TextView totalLabel = findViewById(R.id.orderSuccessTotalLabel);
        View shippingRow = findViewById(R.id.orderSuccessShippingRow);
        TextView shippingText = findViewById(R.id.orderSuccessShipping);
        View discountRow = findViewById(R.id.orderSuccessDiscountRow);
        TextView discountText = findViewById(R.id.orderSuccessDiscount);
        LinearLayout itemsContainer = findViewById(R.id.orderSuccessItemsContainer);
        View beansBox = findViewById(R.id.orderSuccessBeansBox);
        TextView beansText = findViewById(R.id.orderSuccessBeansText);

        String displayCode = order != null ? order.id : (orderId != null ? orderId : "");
        if (savedInstanceState == null && !displayCode.isEmpty()) {
            String rawId = displayCode.replace("#", "").replaceFirst("^0+", "");
            if (rawId.isEmpty()) rawId = displayCode.replace("#", "");
            new com.coffeeshop.client.data.RemoteNotificationRepository(this).addLocalNotification(
                    com.coffeeshop.client.model.NotificationType.ORDER,
                    "Đặt đơn " + displayCode + " thành công",
                    "Mộc Miên đang chuẩn bị món cho bạn.",
                    "order/" + rawId);
        }
        codeText.setText(displayCode);
        bindQr(displayCode);

        if (order != null) {
            OrderTotals.Result totals = order.hasLocalTotals
                    ? OrderTotals.payable(order.total, order.extrasItemsSubtotal, order.shippingFee, order.discount)
                    : OrderTotals.payable(order.total, (Integer) null, null);
            totalText.setText(MoneyFormat.format(this, totals.amount));
            totalLabel.setText(getString(R.string.order_success_total_method, paymentLabel(order.paymentMethod)));

            renderItems(itemsContainer, order);

            if (order.shippingFee > 0) {
                shippingRow.setVisibility(View.VISIBLE);
                shippingText.setText(MoneyFormat.format(this, order.shippingFee));
            }
            if (order.discount > 0) {
                discountRow.setVisibility(View.VISIBLE);
                discountText.setText("-" + MoneyFormat.format(this, order.discount));
            }

            int beansEarned = Math.max(0, order.pointsEarned);
            if (beansEarned > 0) {
                beansBox.setVisibility(View.VISIBLE);
                beansText.setText(getString(R.string.order_success_beans_hint, beansEarned));
            }
        } else {
            totalLabel.setText(getString(R.string.order_success_total_method, getString(R.string.order_payment_cash)));
        }

        findViewById(R.id.btnViewOrders).setOnClickListener(v -> {
            if (orderId != null && !orderId.isEmpty()) {
                Intent detail = new Intent(this, OrderDetailActivity.class);
                detail.putExtra("orderId", orderId);
                startActivity(detail);
            } else {
                Intent list = new Intent(this, OrdersActivity.class);
                list.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(list);
            }
            finish();
        });

        findViewById(R.id.btnBackToHome).setOnClickListener(v -> navigateHome());
    }

    private void renderItems(LinearLayout container, Order order) {
        container.removeAllViews();
        if (order.itemViews == null || order.itemViews.isEmpty()) return;
        int total = order.itemViews.size();
        int show = Math.min(3, total);
        int textColor = ContextCompat.getColor(this, R.color.mm_brown_text);
        int subColor = ContextCompat.getColor(this, R.color.mm_brown_sub);

        for (int i = 0; i < show; i++) {
            OrderItemView item = order.itemViews.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) rp.topMargin = dp(4);

            TextView left = new TextView(this);
            left.setText(item.quantity + "× " + item.name);
            left.setTextColor(textColor);
            left.setTextSize(13f);
            left.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView right = new TextView(this);
            right.setText(MoneyFormat.format(this, item.lineTotal));
            right.setTextColor(textColor);
            right.setTextSize(13f);

            row.addView(left);
            row.addView(right);
            container.addView(row, rp);
        }

        if (total > 3) {
            TextView more = new TextView(this);
            more.setText(getString(R.string.order_success_more_items, total - 3));
            more.setTextColor(subColor);
            more.setTextSize(12f);
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            mp.topMargin = dp(3);
            container.addView(more, mp);
        }
    }

    private String paymentLabel(@Nullable PaymentMethod method) {
        if (method == PaymentMethod.WALLET) return getString(R.string.order_payment_wallet);
        if (method == PaymentMethod.CARD) return getString(R.string.order_payment_card);
        return getString(R.string.order_payment_cash);
    }

    private void bindQr(@Nullable String content) {
        View qrBox = findViewById(R.id.orderSuccessQrBox);
        ImageView qrImg = findViewById(R.id.orderSuccessQr);
        if (content == null || content.trim().isEmpty()) {
            qrBox.setVisibility(View.GONE);
            return;
        }
        try {
            int size = dp(40);
            BitMatrix matrix = new QRCodeWriter().encode(content.trim(), BarcodeFormat.QR_CODE, size, size);
            Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            int fg = ContextCompat.getColor(this, R.color.mm_brown_text);
            for (int x = 0; x < size; x++) {
                for (int y = 0; y < size; y++) {
                    bmp.setPixel(x, y, matrix.get(x, y) ? fg : Color.WHITE);
                }
            }
            qrImg.setImageBitmap(bmp);
            qrBox.setVisibility(View.VISIBLE);
        } catch (Exception e) {
            qrBox.setVisibility(View.GONE);
        }
    }

    @Override
    public void onBackPressed() {
        navigateHome();
    }

    private void navigateHome() {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
