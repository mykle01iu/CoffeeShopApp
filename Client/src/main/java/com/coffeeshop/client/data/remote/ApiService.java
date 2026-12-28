package com.coffeeshop.client.data.remote;

import com.coffeeshop.client.data.remote.dto.AddressDto;
import com.coffeeshop.client.data.remote.dto.AuthResponseDto;
import com.coffeeshop.client.data.remote.dto.AuthSecurityDtos;
import com.coffeeshop.client.data.remote.dto.CategoryDto;
import com.coffeeshop.client.data.remote.dto.CreateOrderRequestDto;
import com.coffeeshop.client.data.remote.dto.HomeDtos;
import com.coffeeshop.client.data.remote.dto.LoginRequestDto;
import com.coffeeshop.client.data.remote.dto.MembershipDtos;
import com.coffeeshop.client.data.remote.dto.NotificationDtos;
import com.coffeeshop.client.data.remote.dto.OrderActionDtos;
import com.coffeeshop.client.data.remote.dto.OrderResponseDto;
import com.coffeeshop.client.data.remote.dto.OrderStatusHistoryDto;
import com.coffeeshop.client.data.remote.dto.ProductDto;
import com.coffeeshop.client.data.remote.dto.ProductReviewDtos;
import com.coffeeshop.client.data.remote.dto.RegisterRequestDto;
import com.coffeeshop.client.data.remote.dto.RegisterResponseDto;
import com.coffeeshop.client.data.remote.dto.StoreTableDtos;
import com.coffeeshop.client.data.remote.dto.UpdateProfileRequestDto;
import com.coffeeshop.client.data.remote.dto.UserProfileDto;
import com.coffeeshop.client.data.remote.dto.VoucherDtos;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

/** Các endpoint backend Client dùng. Base URL đã gồm tiền tố /api/. */
public interface ApiService {

    @POST("auth/login")
    Call<AuthResponseDto> login(@Body LoginRequestDto request);

    @POST("auth/register")
    Call<RegisterResponseDto> register(@Body RegisterRequestDto request);

    @POST("auth/forgot-password")
    Call<Void> forgotPassword(@Body AuthSecurityDtos.ForgotPasswordRequestDto request);

    @POST("auth/reset-password")
    Call<Void> resetPassword(@Body AuthSecurityDtos.ResetPasswordRequestDto request);

    @POST("me/change-password")
    Call<Void> changePassword(@Body AuthSecurityDtos.ChangePasswordRequestDto request);

    @GET("categories")
    Call<List<CategoryDto>> getCategories();

    @GET("products")
    Call<List<ProductDto>> getProducts();

    @GET("products/{id}")
    Call<ProductDto> getProduct(@Path("id") long id);

    @GET("products/{id}/reviews")
    Call<ProductReviewDtos.ProductReviewsResponseDto> getProductReviews(
            @Path("id") long id,
            @Query("page") int page,
            @Query("size") int size);

    @GET("products/toppings")
    Call<List<ProductDto.ToppingDto>> getToppings();

    @POST("orders/preview")
    Call<OrderActionDtos.OrderPreviewResponseDto> previewOrder(@Body CreateOrderRequestDto body);

    @POST("orders")
    Call<OrderResponseDto> createOrder(@Body CreateOrderRequestDto body);

    @POST("orders")
    Call<OrderResponseDto> createOrder(
            @Header("Idempotency-Key") String idempotencyKey,
            @Body CreateOrderRequestDto body);

    @GET("orders/my")
    Call<List<OrderResponseDto>> getMyOrders();

    @POST("orders/my/{id}/cancel")
    Call<OrderResponseDto> cancelMyOrder(
            @Path("id") long id,
            @Body OrderActionDtos.CancelOrderRequestDto body);

    @POST("orders/my/{id}/reorder")
    Call<OrderResponseDto> reorderMyOrder(
            @Header("Idempotency-Key") String idempotencyKey,
            @Path("id") long id);

    @POST("orders/my/{id}/review")
    Call<OrderActionDtos.ReviewOrderResponseDto> reviewMyOrder(
            @Path("id") long id,
            @Body OrderActionDtos.ReviewOrderRequestDto body);

    @GET("orders/{id}/history")
    Call<List<OrderStatusHistoryDto>> getOrderHistory(@Path("id") long id);

    @GET("users/me")
    Call<UserProfileDto> getMe();

    @PUT("users/me")
    Call<UserProfileDto> updateMe(@Body UpdateProfileRequestDto body);

    @GET("me/addresses")
    Call<List<AddressDto>> getMyAddresses();

    @POST("me/addresses")
    Call<AddressDto> createAddress(@Body AddressDto body);

    @PUT("me/addresses/{id}")
    Call<AddressDto> updateAddress(@Path("id") long id, @Body AddressDto body);

    @DELETE("me/addresses/{id}")
    Call<Void> deleteAddress(@Path("id") long id);

    @PATCH("me/addresses/{id}/default")
    Call<AddressDto> setDefaultAddress(@Path("id") long id);

    @GET("stores")
    Call<List<StoreTableDtos.StoreDto>> getStores();

    @GET("stores/{storeId}/tables")
    Call<List<StoreTableDtos.CafeTableDto>> getStoreTables(@Path("storeId") long storeId);

    @GET("tables/resolve")
    Call<StoreTableDtos.TableResolveDto> resolveTable(@Query("code") String code);

    @GET("me/membership")
    Call<MembershipDtos.MembershipDto> getMyMembership();

    @GET("me/beans/history")
    Call<NotificationDtos.SpringPageDto<MembershipDtos.BeanHistoryItemDto>> getBeansHistory(
            @Query("page") int page,
            @Query("size") int size);

    @GET("tiers")
    Call<List<MembershipDtos.TierInfoDto>> getTiers();

    @GET("me/vouchers")
    Call<NotificationDtos.SpringPageDto<VoucherDtos.UserVoucherDto>> getMyVouchers(
            @Query("status") String status,
            @Query("page") int page,
            @Query("size") int size);

    @POST("me/vouchers/claim")
    Call<VoucherDtos.UserVoucherDto> claimVoucher(@Body VoucherDtos.ClaimVoucherRequestDto body);

    @GET("vouchers/redeemable")
    Call<List<VoucherDtos.UserVoucherDto>> getRedeemableVouchers();

    @POST("me/vouchers/redeem")
    Call<VoucherDtos.UserVoucherDto> redeemVoucher(
            @Header("Idempotency-Key") String idempotencyKey,
            @Body VoucherDtos.RedeemVoucherRequestDto body);

    @GET("me/notifications")
    Call<NotificationDtos.SpringPageDto<NotificationDtos.NotificationItemDto>> getMyNotifications(
            @Query("page") int page,
            @Query("size") int size);

    @GET("me/notifications/unread-count")
    Call<NotificationDtos.UnreadCountDto> getUnreadNotificationCount();

    @PATCH("me/notifications/{id}/read")
    Call<Void> markNotificationRead(@Path("id") long id);

    @PATCH("me/notifications/read-all")
    Call<Void> markAllNotificationsRead();

    @GET("home")
    Call<HomeDtos.HomeResponseDto> getHome();
}
