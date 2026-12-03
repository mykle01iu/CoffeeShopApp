package com.coffeeshop.client.data.remote;

import com.coffeeshop.client.data.remote.dto.AuthResponseDto;
import com.coffeeshop.client.data.remote.dto.CategoryDto;
import com.coffeeshop.client.data.remote.dto.CreateOrderRequestDto;
import com.coffeeshop.client.data.remote.dto.LoginRequestDto;
import com.coffeeshop.client.data.remote.dto.OrderResponseDto;
import com.coffeeshop.client.data.remote.dto.ProductDto;
import com.coffeeshop.client.data.remote.dto.RegisterRequestDto;
import com.coffeeshop.client.data.remote.dto.RegisterResponseDto;
import com.coffeeshop.client.data.remote.dto.OrderStatusHistoryDto;
import com.coffeeshop.client.data.remote.dto.UserProfileDto;
import com.coffeeshop.client.data.remote.dto.UpdateProfileRequestDto;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;

/** Các endpoint backend Client dùng. Base URL đã gồm tiền tố /api/. */
public interface ApiService {

    @POST("auth/login")
    Call<AuthResponseDto> login(@Body LoginRequestDto request);

    @POST("auth/register")
    Call<RegisterResponseDto> register(@Body RegisterRequestDto request);

    @GET("categories")
    Call<List<CategoryDto>> getCategories();

    @GET("products")
    Call<List<ProductDto>> getProducts();

    @POST("orders")
    Call<OrderResponseDto> createOrder(@Body CreateOrderRequestDto body);

    @GET("orders/my")
    Call<List<OrderResponseDto>> getMyOrders();

    @GET("orders/{id}/history")
    Call<List<OrderStatusHistoryDto>> getOrderHistory(@Path("id") long id);

    @GET("users/me")
    Call<UserProfileDto> getMe();

    @PUT("users/me")
    Call<UserProfileDto> updateMe(@Body UpdateProfileRequestDto body);
}
