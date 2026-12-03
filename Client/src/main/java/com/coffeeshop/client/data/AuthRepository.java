package com.coffeeshop.client.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.coffeeshop.client.data.remote.ApiClient;
import com.coffeeshop.client.data.remote.ApiErrors;
import com.coffeeshop.client.data.remote.dto.AuthResponseDto;
import com.coffeeshop.client.data.remote.dto.LoginRequestDto;
import com.coffeeshop.client.data.remote.dto.RegisterRequestDto;
import com.coffeeshop.client.data.remote.dto.RegisterResponseDto;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.ui.auth.LocalAuthRepository;

import retrofit2.Call;
import retrofit2.Response;

public final class AuthRepository {

    public interface Callback {
        void onSuccess();
        void onError(String errorMessage);
    }

    private AuthRepository() { }

    /** POST /api/auth/login -> lưu token + thông tin user. Callback chạy trên main thread. */
    public static void login(Context context, String email, String password, Callback callback) {
        Context app = context.getApplicationContext();
        ApiClient.get(app).login(new LoginRequestDto(email.trim(), password))
                .enqueue(new retrofit2.Callback<AuthResponseDto>() {
                    @Override
                    public void onResponse(Call<AuthResponseDto> call, Response<AuthResponseDto> response) {
                        AuthResponseDto body = response.body();
                        if (!response.isSuccessful() || body == null || body.token == null || body.token.isEmpty()) {
                            String fallback = "Email hoặc mật khẩu không đúng";
                            String message = response.code() == 401 || response.code() == 403
                                    ? fallback : ApiErrors.fromResponse(response, fallback);
                            callback.onError(message);
                            return;
                        }
                        String userEmail = body.email == null ? email.trim() : body.email;
                        String name = body.name == null ? "" : body.name;
                        SessionManager.save(app, body.token, name, userEmail, body.role);
                        // Giữ cho các màn Profile/EditProfile (vẫn đọc LocalAuthRepository) hiển thị đúng người dùng.
                        LocalAuthRepository.saveRemoteSession(app, name, userEmail);
                        callback.onSuccess();
                    }

                    @Override
                    public void onFailure(Call<AuthResponseDto> call, Throwable t) {
                        callback.onError(ApiErrors.fromFailure(t));
                    }
                });
    }

    /** POST /api/auth/register. Backend không trả token nên đăng ký xong sẽ tự đăng nhập. */
    public static void register(Context context, String name, String email, String password, Callback callback) {
        Context app = context.getApplicationContext();
        ApiClient.get(app).register(new RegisterRequestDto(name.trim(), email.trim(), password))
                .enqueue(new retrofit2.Callback<RegisterResponseDto>() {
                    @Override
                    public void onResponse(Call<RegisterResponseDto> call, Response<RegisterResponseDto> response) {
                        if (!response.isSuccessful()) {
                            callback.onError(ApiErrors.fromResponse(response, "Đăng ký không thành công. Vui lòng thử lại."));
                            return;
                        }
                        login(app, email, password, callback);
                    }

                    @Override
                    public void onFailure(Call<RegisterResponseDto> call, Throwable t) {
                        callback.onError(ApiErrors.fromFailure(t));
                    }
                });
    }

    public static boolean isLoggedIn(Context context) {
        return SessionManager.isLoggedIn(context);
    }

    /** Xóa token và phiên đăng nhập. */
    public static void logout(Context context) {
        CartRepository.clear(context);
        OrderRepository.clearCache();
        SessionManager.clear(context);
        LocalAuthRepository.logout(context);
    }

    /** Đổi mật khẩu: backend chưa có API nên vẫn kiểm tra local như cũ. */
    public static void changePassword(Context context, String oldPassword, String newPassword, Callback callback) {
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            boolean valid = LocalAuthRepository.checkPassword(context, oldPassword);
            if (!valid) {
                if (callback != null) callback.onError("Mật khẩu hiện tại không đúng");
                return;
            }
            LocalAuthRepository.setAccountPassword(context, newPassword);
            if (callback != null) callback.onSuccess();
        }, 1000);
    }
}
