package com.coffeeshop.client.data;

import android.content.Context;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.remote.ApiClient;
import com.coffeeshop.client.data.remote.ApiErrors;
import com.coffeeshop.client.data.remote.dto.AuthSecurityDtos;
import com.coffeeshop.client.ui.common.NetworkUtils;

import retrofit2.Call;
import retrofit2.Response;

/** Triển khai OtpRepository: dùng thật /api/auth/forgot-password và /api/auth/reset-password. */
public class ApiOtpRepository implements OtpRepository {

    private final Context appContext;

    public ApiOtpRepository(Context context) {
        this.appContext = context.getApplicationContext();
    }

    @Override
    public void sendResetOtp(String identifier, Callback callback) {
        if (!NetworkUtils.isOnline(appContext)) {
            if (callback != null) callback.onError(appContext.getString(R.string.mt_login_error_network));
            return;
        }
        ApiClient.get(appContext)
                .forgotPassword(new AuthSecurityDtos.ForgotPasswordRequestDto(identifier))
                .enqueue(new retrofit2.Callback<Void>() {
                    @Override
                    public void onResponse(Call<Void> call, Response<Void> response) {
                        if (response.isSuccessful()) {
                            if (callback != null) callback.onSuccess();
                        } else {
                            if (callback != null) callback.onError(
                                    ApiErrors.fromResponse(response, "Không gửi được mã xác thực"));
                        }
                    }

                    @Override
                    public void onFailure(Call<Void> call, Throwable t) {
                        if (!call.isCanceled() && callback != null) {
                            callback.onError(ApiErrors.fromFailure(t));
                        }
                    }
                });
    }

    @Override
    public void resetPassword(String identifier, String otp, String newPassword, Callback callback) {
        if (!NetworkUtils.isOnline(appContext)) {
            if (callback != null) callback.onError(appContext.getString(R.string.mt_login_error_network));
            return;
        }
        ApiClient.get(appContext)
                .resetPassword(new AuthSecurityDtos.ResetPasswordRequestDto(identifier, otp, newPassword))
                .enqueue(new retrofit2.Callback<Void>() {
                    @Override
                    public void onResponse(Call<Void> call, Response<Void> response) {
                        if (response.isSuccessful()) {
                            if (callback != null) callback.onSuccess();
                        } else {
                            if (callback != null) callback.onError(
                                    ApiErrors.fromResponse(response, appContext.getString(R.string.otp_error_invalid)));
                        }
                    }

                    @Override
                    public void onFailure(Call<Void> call, Throwable t) {
                        if (!call.isCanceled() && callback != null) {
                            callback.onError(ApiErrors.fromFailure(t));
                        }
                    }
                });
    }

    @Override
    public void sendRegisterOtp(String email, Callback callback) {
        // TODO(backend): Thay bằng POST /api/auth/register/send-otp {email} và POST /api/auth/register kèm "otp" khi BE hỗ trợ.
        if (callback != null) {
            callback.onError(appContext.getString(R.string.otp_register_backend_todo));
        }
    }
}
