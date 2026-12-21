package com.coffeeshop.client.ui.home;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.OrderRepository;
import com.coffeeshop.client.model.Order;
import com.coffeeshop.client.model.OrderTotals;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.SystemInsets;


public class OrderSuccessActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_success);
        SystemInsets.applyEdgeToEdge(this);
        FontUtils.applyInter(findViewById(android.R.id.content));
        ((TextView) findViewById(R.id.orderSuccessTitle)).setTypeface(FontUtils.lora(this, 600));

        String orderId = getIntent().getStringExtra("orderId");
        Order order = OrderRepository.getOrderById(orderId);

        TextView codeText = findViewById(R.id.orderCodeText);
        TextView totalText = findViewById(R.id.orderTotalText);
        TextView itemsTotal = findViewById(R.id.orderSuccessItemsTotal);
        TextView shipping = findViewById(R.id.orderSuccessShipping);
        TextView discount = findViewById(R.id.orderSuccessDiscount);
        View localRows = findViewById(R.id.orderSuccessLocalTotals);
        View localNote = findViewById(R.id.orderSuccessTotalsNote);

        if (order != null) {
            codeText.setText(order.id);
            OrderTotals.Result totals = order.hasLocalTotals
                    ? OrderTotals.payable(order.total, order.extrasItemsSubtotal, order.shippingFee, order.discount)
                    : OrderTotals.payable(order.total, (Integer) null, null);
            totalText.setText(com.coffeeshop.client.ui.common.MoneyFormat.format(this, totals.amount));
            localRows.setVisibility(totals.hasLocalAdjustments ? View.VISIBLE : View.GONE);
            localNote.setVisibility(totals.hasLocalAdjustments ? View.VISIBLE : View.GONE);
            if (totals.hasLocalAdjustments) {
                itemsTotal.setText(getString(R.string.order_items_amount_label) + ": " + com.coffeeshop.client.ui.common.MoneyFormat.format(this, totals.itemsSubtotal));
                shipping.setText(getString(R.string.checkout_shipping_label) + ": " + com.coffeeshop.client.ui.common.MoneyFormat.format(this, order.shippingFee));
                discount.setText(getString(R.string.checkout_discount_label) + ": -" + com.coffeeshop.client.ui.common.MoneyFormat.format(this, order.discount));
            }
        } else if (orderId != null) {
            codeText.setText(orderId);
            localRows.setVisibility(View.GONE);
            localNote.setVisibility(View.GONE);
        }

        Button btnViewOrders = findViewById(R.id.btnViewOrders);
        btnViewOrders.setOnClickListener(v -> {
            Intent intent = new Intent(this, OrdersActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        });

        Button btnBackToHome = findViewById(R.id.btnBackToHome);
        btnBackToHome.setOnClickListener(v -> navigateHome());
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
}
