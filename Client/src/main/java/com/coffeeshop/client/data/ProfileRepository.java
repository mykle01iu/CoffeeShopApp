package com.coffeeshop.client.data;

import android.content.Context;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.remote.ApiClient;
import com.coffeeshop.client.data.remote.ApiErrors;
import com.coffeeshop.client.data.remote.dto.UpdateProfileRequestDto;
import com.coffeeshop.client.data.remote.dto.UserProfileDto;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.ui.auth.LocalAuthRepository;
import com.coffeeshop.client.ui.common.NetworkUtils;

import retrofit2.Call;
import retrofit2.Response;

public final class ProfileRepository {
    public interface Callback {
        void onSuccess(UserProfileDto profile);
        void onError(String message, boolean authExpired);
    }

    private ProfileRepository() { }

    public static void fetchMe(Context context, Callback callback) {
        request(context, null, null, null, null, false, callback);
    }

    public static void updateName(Context context, String name, Callback callback) {
        request(context, name, null, null, null, true, callback);
    }

    public static void updateProfile(Context context, String name, String phone, Callback callback) {
        request(context, name, phone, null, null, true, callback);
    }

    public static void updateProfile(Context context, String name, String phone,
                                     String birthday, String gender, Callback callback) {
        request(context, name, phone, toIsoDate(birthday), gender, true, callback);
    }

    public static String toIsoDate(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.matches("\\d{4}-\\d{2}-\\d{2}")) return s;
        if (s.matches("\\d{2}/\\d{2}/\\d{4}")) {
            String[] p = s.split("/");
            return p[2] + "-" + p[1] + "-" + p[0];
        }
        return null;
    }

    private static void request(Context context, String name, String phone,
                                String birthday, String gender, boolean isUpdate, Callback callback) {
        Context app = context.getApplicationContext();
        if (!NetworkUtils.isOnline(app)) {
            if (callback != null) callback.onError(app.getString(R.string.offline_message), false);
            return;
        }
        Call<UserProfileDto> call = !isUpdate
                ? ApiClient.get(app).getMe()
                : ApiClient.get(app).updateMe(new UpdateProfileRequestDto(
                        name == null ? "" : name.trim(),
                        phone == null ? null : phone.trim(),
                        birthday,
                        gender,
                        null));
        call.enqueue(new retrofit2.Callback<UserProfileDto>() {
            @Override
            public void onResponse(Call<UserProfileDto> call, Response<UserProfileDto> response) {
                if (response.code() == 401) {
                    callback.onError(app.getString(R.string.session_expired_message), true);
                    return;
                }
                UserProfileDto dto = response.body();
                if (!response.isSuccessful() || dto == null) {
                    String error = ApiErrors.fromResponse(response, app.getString(R.string.profile_update_error_fallback));
                    callback.onError(error, false);
                    return;
                }
                SessionManager.updateName(app, dto.name);
                SessionManager.updatePhone(app, dto.phone);
                com.coffeeshop.client.ui.common.AvatarProvider.saveCurrentUserId(app, dto.id);
                UserRepository.cacheFromDto(app, dto);
                if (dto.gender != null && !dto.gender.trim().isEmpty()) {
                    com.coffeeshop.client.ui.common.AvatarProvider.saveSalutationForIdAndEmail(
                            app, dto.id, dto.email, dto.gender);
                } else {
                    com.coffeeshop.client.ui.common.AvatarProvider.clearSalutation(app, dto.id, dto.email);
                }
                LocalAuthRepository.saveRemoteSession(app, dto.name, dto.email);
                if (callback != null) callback.onSuccess(dto);
            }

            @Override
            public void onFailure(Call<UserProfileDto> call, Throwable t) {
                if (!call.isCanceled() && callback != null) callback.onError(ApiErrors.fromFailure(t), false);
            }
        });
    }
}
