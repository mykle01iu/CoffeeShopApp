package com.coffeeshop.client.data;

import android.content.Context;

import com.coffeeshop.client.data.remote.ApiClient;
import com.coffeeshop.client.data.remote.ApiErrors;
import com.coffeeshop.client.data.remote.dto.AuthResponseDto;
import com.coffeeshop.client.data.remote.dto.AuthSecurityDtos;
import com.coffeeshop.client.data.remote.dto.LoginRequestDto;
import com.coffeeshop.client.data.remote.dto.RegisterRequestDto;
import com.coffeeshop.client.data.remote.dto.RegisterResponseDto;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.ui.auth.LocalAuthRepository;
import com.coffeeshop.client.ui.common.NetworkUtils;
import com.coffeeshop.client.R;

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
        if (!NetworkUtils.isOnline(app)) { callback.onError(app.getString(R.string.offline_message)); return; }
        ApiClient.get(app).login(new LoginRequestDto(email.trim(), password))
                .enqueue(new retrofit2.Callback<AuthResponseDto>() {
                    @Override
                    public void onResponse(Call<AuthResponseDto> call, Response<AuthResponseDto> response) {
                        AuthResponseDto body = response.body();
                        if (!response.isSuccessful() || body == null || body.token == null || body.token.isEmpty()) {
                            String fallback = app.getString(R.string.login_error_fallback);
                            String message = response.code() == 401 || response.code() == 403
                                    ? fallback : ApiErrors.fromResponse(response, fallback);
                            callback.onError(message);
                            return;
                        }
                        String userEmail = body.email == null ? email.trim() : body.email;
                        String existingName = SessionManager.getName(app);
                        String name = (body.name != null && !body.name.trim().isEmpty())
                                ? body.name.trim()
                                : existingName;
                        SessionManager.save(app, body.token, name, userEmail, body.role);
                        com.coffeeshop.client.ui.home.HomePopupDialog.resetForLogin(app);
                        // Giữ cho các màn Profile/EditProfile (vẫn đọc LocalAuthRepository) hiển thị đúng người dùng.
                        LocalAuthRepository.saveRemoteSession(app, name, userEmail);
                        ProfileRepository.fetchMe(app, null);
                        AddressRepository.get(app).syncFromServer(app, null);
                        callback.onSuccess();
                    }

                    @Override
                    public void onFailure(Call<AuthResponseDto> call, Throwable t) {
                        if (!call.isCanceled()) callback.onError(ApiErrors.fromFailure(t));
                    }
                });
    }

    /** POST /api/auth/register. Backend không trả token nên đăng ký xong sẽ tự đăng nhập. */
    public static void register(Context context, String name, String email, String password, Callback callback) {
        register(context, name, email, null, password, callback);
    }

    /** POST /api/auth/register hỗ trợ thêm trường phone tuỳ chọn. */
    public static void register(Context context, String name, String email, String phone, String password, Callback callback) {
        register(context, name, email, phone, password, null, null, callback);
    }

    /** POST /api/auth/register gửi kèm phone, birthday (yyyy-MM-dd) và gender lên Backend. */
    public static void register(Context context, String name, String email, String phone, String password,
                                String birthday, String gender, Callback callback) {
        Context app = context.getApplicationContext();
        if (!NetworkUtils.isOnline(app)) { callback.onError(app.getString(R.string.offline_message)); return; }
        String cleanPhone = (phone == null || phone.trim().isEmpty()) ? null : phone.trim();
        String isoBirthday = ProfileRepository.toIsoDate(birthday);
        String cleanGender = (gender == null || gender.trim().isEmpty()) ? null : gender.trim();
        ApiClient.get(app).register(new RegisterRequestDto(
                        name.trim(), email.trim(), cleanPhone, password, isoBirthday, cleanGender))
                .enqueue(new retrofit2.Callback<RegisterResponseDto>() {
                    @Override
                    public void onResponse(Call<RegisterResponseDto> call, Response<RegisterResponseDto> response) {
                        if (!response.isSuccessful()) {
                            callback.onError(ApiErrors.fromResponse(response, app.getString(R.string.register_error_fallback)));
                            return;
                        }
                        SessionManager.updateName(app, name.trim());
                        if (cleanPhone != null) SessionManager.updatePhone(app, cleanPhone);
                        login(app, email, password, callback);
                    }

                    @Override
                    public void onFailure(Call<RegisterResponseDto> call, Throwable t) {
                        if (!call.isCanceled()) callback.onError(ApiErrors.fromFailure(t));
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
        UserRepository.clearCache(context);
        AddressRepository.clearCache(context);
        SessionManager.clear(context);
        com.coffeeshop.client.ui.common.AvatarProvider.clearCurrentUserId(context);
        LocalAuthRepository.logout(context);
    }

    /** POST /api/me/change-password -> đổi mật khẩu trên Backend. Callback chạy trên main thread. */
    public static void changePassword(Context context, String oldPassword, String newPassword, Callback callback) {
        Context app = context.getApplicationContext();
        if (!NetworkUtils.isOnline(app)) {
            if (callback != null) callback.onError(app.getString(R.string.offline_message));
            return;
        }
        ApiClient.get(app).changePassword(new AuthSecurityDtos.ChangePasswordRequestDto(oldPassword, newPassword))
                .enqueue(new retrofit2.Callback<Void>() {
                    @Override
                    public void onResponse(Call<Void> call, Response<Void> response) {
                        if (!response.isSuccessful()) {
                            String fallback = app.getString(R.string.password_current_invalid);
                            if (callback != null) callback.onError(ApiErrors.fromResponse(response, fallback));
                            return;
                        }
                        LocalAuthRepository.setAccountPassword(app, newPassword);
                        String email = SessionManager.getEmail(app);
                        if (email != null && !email.trim().isEmpty()) {
                            // Backend thu hồi token cũ sau khi đổi mật khẩu -> đăng nhập lại để giữ phiên hợp lệ.
                            ApiClient.get(app).login(new LoginRequestDto(email.trim(), newPassword))
                                    .enqueue(new retrofit2.Callback<AuthResponseDto>() {
                                        @Override
                                        public void onResponse(Call<AuthResponseDto> loginCall, Response<AuthResponseDto> loginResp) {
                                            AuthResponseDto body = loginResp.body();
                                            if (loginResp.isSuccessful() && body != null && body.token != null && !body.token.isEmpty()) {
                                                String userEmail = body.email == null ? email.trim() : body.email;
                                                String name = (body.name != null && !body.name.trim().isEmpty())
                                                        ? body.name.trim()
                                                        : SessionManager.getName(app);
                                                SessionManager.save(app, body.token, name, userEmail, body.role);
                                            }
                                            if (callback != null) callback.onSuccess();
                                        }

                                        @Override
                                        public void onFailure(Call<AuthResponseDto> loginCall, Throwable t) {
                                            if (callback != null) callback.onSuccess();
                                        }
                                    });
                        } else {
                            if (callback != null) callback.onSuccess();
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
}
