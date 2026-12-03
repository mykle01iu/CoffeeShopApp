package com.coffeeshop.client.data;

import android.content.Context;
import com.coffeeshop.client.data.remote.ApiClient;
import com.coffeeshop.client.data.remote.ApiErrors;
import com.coffeeshop.client.data.remote.dto.UpdateProfileRequestDto;
import com.coffeeshop.client.data.remote.dto.UserProfileDto;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.ui.auth.LocalAuthRepository;
import retrofit2.Call;
import retrofit2.Response;

public final class ProfileRepository {
    public interface Callback { void onSuccess(UserProfileDto profile); void onError(String message, boolean authExpired); }
    private ProfileRepository() { }
    public static void fetchMe(Context context, Callback callback) { request(context, null, callback); }
    public static void updateName(Context context, String name, Callback callback) { request(context, name, callback); }
    private static void request(Context context, String name, Callback callback) {
        Context app = context.getApplicationContext();
        Call<UserProfileDto> call = name == null ? ApiClient.get(app).getMe() : ApiClient.get(app).updateMe(new UpdateProfileRequestDto(name.trim()));
        call.enqueue(new retrofit2.Callback<UserProfileDto>() {
            @Override public void onResponse(Call<UserProfileDto> call, Response<UserProfileDto> response) {
                if (response.code() == 401 || response.code() == 403) {
                    SessionManager.clear(app); callback.onError("Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại", true); return;
                }
                UserProfileDto dto = response.body();
                if (!response.isSuccessful() || dto == null) {
                    String error = ApiErrors.fromResponse(response, "Không thể cập nhật hồ sơ");
                    if ("Ten khong duoc de trong".equals(error)) error = "Tên không được để trống";
                    if ("Ten phai co tu 1 den 100 ky tu".equals(error) || "Ten khong duoc vuot qua 100 ky tu".equals(error)) error = "Tên phải có từ 1 đến 100 ký tự";
                    callback.onError(error, false); return;
                }
                SessionManager.updateName(app, dto.name);
                LocalAuthRepository.saveRemoteSession(app, dto.name, dto.email);
                callback.onSuccess(dto);
            }
            @Override public void onFailure(Call<UserProfileDto> call, Throwable t) { callback.onError(ApiErrors.fromFailure(t), false); }
        });
    }
}
