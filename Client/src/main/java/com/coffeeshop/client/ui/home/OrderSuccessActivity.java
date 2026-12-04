package com.coffeeshop.client.ui.home;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.OrderRepository;
import com.coffeeshop.client.model.Order;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.SystemInsets;


public class OrderSuccessActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_success);
        SystemInsets.apply(this);
        FontUtils.applyInter(findViewById(android.R.id.content));
        ((TextView) findViewById(R.id.orderSuccessTitle)).setTypeface(FontUtils.lora(this, 600));

        String orderId = getIntent().getStringExtra("orderId");
        Order order = OrderRepository.getOrderById(orderId);

        TextView codeText = findViewById(R.id.orderCodeText);
        TextView totalText = findViewById(R.id.orderTotalText);

        if (order != null) {
            codeText.setText(order.id);
            totalText.setText(com.coffeeshop.client.ui.common.MoneyFormat.format(this, order.total));
        } else if (orderId != null) {
            codeText.setText(orderId);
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
