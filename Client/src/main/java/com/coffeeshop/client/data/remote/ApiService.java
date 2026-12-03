package com.coffeeshop.client.data.remote;

import com.coffeeshop.client.data.remote.dto.AuthResponseDto;
import com.coffeeshop.client.data.remote.dto.CategoryDto;
import com.coffeeshop.client.data.remote.dto.CreateOrderRequestDto;
import com.coffeeshop.client.data.remote.dto.LoginRequestDto;
import com.coffeeshop.client.data.remote.dto.OrderResponseDto;
import com.coffeeshop.client.data.remote.dto.ProductDto;
import com.coffeeshop.client.data.remote.dto.RegisterRequestDto;
import com.coffeeshop.client.data.remote.dto.RegisterResponseDto;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;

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
}
