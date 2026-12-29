package com.example.myapplication.ui;

import com.example.myapplication.model.Category;
import com.example.myapplication.model.Order;

public interface Navigator {
    void showLogin();
    void showDashboard();
    void showRevenue();
    void showCategories();
    void showCategoryManagement();
    void showUsers();
    void showCreateEvent();
    void showVoucherManagement();
    void showMore();
    void showOrders();
    void showOrders(String status);
    void showTodayOrders();
    void showOrderDetail(Order order);
    default void showOrderDetail(Order order, Runnable onBack) { showOrderDetail(order); }
    void showCustomerOrderDetail(int customerId, Order order);
    void showProducts(Category category);
    void logout();
    default void setSubScreenBack(Runnable onBack) { }
    default void clearSubScreenBack() { }
}
