package com.coffeeshop.client.loyalty;

import android.content.Context;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.remote.ApiClient;
import com.coffeeshop.client.data.remote.ApiErrors;
import com.coffeeshop.client.data.remote.dto.MembershipDtos;
import com.coffeeshop.client.data.remote.dto.NotificationDtos;
import com.coffeeshop.client.data.remote.dto.VoucherDtos;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.ui.common.NetworkUtils;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Đồng bộ dữ liệu Thành viên (Hạt Mộc) và Ví Voucher từ backend khi đã đăng nhập. */
public final class RemoteLoyaltySync {
    public interface VoucherActionCallback {
        void onSuccess(DealItem item);
        void onError(String message);
    }

    private RemoteLoyaltySync() { }

    public static void claimVoucher(Context context, String code, VoucherActionCallback callback) {
        if (context == null) return;
        Context app = context.getApplicationContext();
        if (!SessionManager.isLoggedIn(app)) {
            if (callback != null) callback.onError(app.getString(R.string.session_expired_message));
            return;
        }
        if (!NetworkUtils.isOnline(app)) {
            if (callback != null) callback.onError(app.getString(R.string.offline_message));
            return;
        }
        String clean = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
        ApiClient.get(app).claimVoucher(new VoucherDtos.ClaimVoucherRequestDto(clean))
                .enqueue(new Callback<VoucherDtos.UserVoucherDto>() {
                    @Override
                    public void onResponse(Call<VoucherDtos.UserVoucherDto> call,
                                           Response<VoucherDtos.UserVoucherDto> response) {
                        if (!response.isSuccessful() || response.body() == null) {
                            if (callback != null) {
                                callback.onError(ApiErrors.fromResponse(response, app.getString(R.string.deals_code_invalid)));
                            }
                            return;
                        }
                        DealItem item = mapUserVoucher(response.body(), false);
                        syncMembershipAndVouchers(app, () -> {
                            if (callback != null) callback.onSuccess(item);
                        });
                    }

                    @Override
                    public void onFailure(Call<VoucherDtos.UserVoucherDto> call, Throwable t) {
                        if (!call.isCanceled() && callback != null) {
                            callback.onError(ApiErrors.fromFailure(t));
                        }
                    }
                });
    }

    public static void redeemVoucher(Context context, long voucherId, VoucherActionCallback callback) {
        if (context == null) return;
        Context app = context.getApplicationContext();
        if (!SessionManager.isLoggedIn(app)) {
            if (callback != null) callback.onError(app.getString(R.string.session_expired_message));
            return;
        }
        if (!NetworkUtils.isOnline(app)) {
            if (callback != null) callback.onError(app.getString(R.string.offline_message));
            return;
        }
        String key = UUID.randomUUID().toString();
        ApiClient.get(app).redeemVoucher(key, new VoucherDtos.RedeemVoucherRequestDto(voucherId))
                .enqueue(new Callback<VoucherDtos.UserVoucherDto>() {
                    @Override
                    public void onResponse(Call<VoucherDtos.UserVoucherDto> call,
                                           Response<VoucherDtos.UserVoucherDto> response) {
                        if (!response.isSuccessful() || response.body() == null) {
                            if (callback != null) {
                                callback.onError(ApiErrors.fromResponse(response, app.getString(R.string.redeem_error_failed)));
                            }
                            return;
                        }
                        DealItem item = mapUserVoucher(response.body(), false);
                        syncMembershipAndVouchers(app, () -> {
                            if (callback != null) callback.onSuccess(item);
                        });
                    }

                    @Override
                    public void onFailure(Call<VoucherDtos.UserVoucherDto> call, Throwable t) {
                        if (!call.isCanceled() && callback != null) {
                            callback.onError(ApiErrors.fromFailure(t));
                        }
                    }
                });
    }

    public static void syncMembershipAndVouchers(Context context, Runnable onUpdated) {
        if (context == null) return;
        Context app = context.getApplicationContext();
        if (!SessionManager.isLoggedIn(app) || !NetworkUtils.isOnline(app)) return;

        ApiClient.get(app).getMyMembership().enqueue(new Callback<MembershipDtos.MembershipDto>() {
            @Override
            public void onResponse(Call<MembershipDtos.MembershipDto> call,
                                   Response<MembershipDtos.MembershipDto> response) {
                if (response.isSuccessful() && response.body() != null && response.body().beanBalance != null) {
                    LoyaltyStore.getInstance().setBeansBalance(response.body().beanBalance);
                    if (onUpdated != null) onUpdated.run();
                }
            }

            @Override
            public void onFailure(Call<MembershipDtos.MembershipDto> call, Throwable t) { }
        });

        ApiClient.get(app).getMyVouchers("AVAILABLE", 0, 20)
                .enqueue(new Callback<NotificationDtos.SpringPageDto<VoucherDtos.UserVoucherDto>>() {
                    @Override
                    public void onResponse(
                            Call<NotificationDtos.SpringPageDto<VoucherDtos.UserVoucherDto>> call,
                            Response<NotificationDtos.SpringPageDto<VoucherDtos.UserVoucherDto>> response) {
                        if (response.isSuccessful() && response.body() != null && response.body().content != null) {
                            List<DealItem> mapped = new ArrayList<>();
                            for (VoucherDtos.UserVoucherDto dto : response.body().content) {
                                DealItem item = mapUserVoucher(dto, false);
                                if (item != null) mapped.add(item);
                            }
                            LoyaltyStore.getInstance().replaceAvailableFromServer(mapped);
                            if (onUpdated != null) onUpdated.run();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<NotificationDtos.SpringPageDto<VoucherDtos.UserVoucherDto>> call,
                            Throwable t) { }
                });

        ApiClient.get(app).getRedeemableVouchers()
                .enqueue(new Callback<List<VoucherDtos.UserVoucherDto>>() {
                    @Override
                    public void onResponse(Call<List<VoucherDtos.UserVoucherDto>> call,
                                           Response<List<VoucherDtos.UserVoucherDto>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            List<DealItem> mapped = new ArrayList<>();
                            for (VoucherDtos.UserVoucherDto dto : response.body()) {
                                DealItem item = mapUserVoucher(dto, false);
                                if (item != null) mapped.add(item);
                            }
                            LoyaltyStore.getInstance().replaceRedeemableFromServer(mapped);
                            if (onUpdated != null) onUpdated.run();
                        }
                    }

                    @Override
                    public void onFailure(Call<List<VoucherDtos.UserVoucherDto>> call, Throwable t) { }
                });

        ApiClient.get(app).getMyVouchers("USED", 0, 20)
                .enqueue(new Callback<NotificationDtos.SpringPageDto<VoucherDtos.UserVoucherDto>>() {
                    @Override
                    public void onResponse(
                            Call<NotificationDtos.SpringPageDto<VoucherDtos.UserVoucherDto>> call,
                            Response<NotificationDtos.SpringPageDto<VoucherDtos.UserVoucherDto>> response) {
                        if (response.isSuccessful() && response.body() != null && response.body().content != null) {
                            List<DealItem> usedList = new ArrayList<>();
                            for (VoucherDtos.UserVoucherDto dto : response.body().content) {
                                DealItem item = mapUserVoucher(dto, true);
                                if (item != null) usedList.add(item);
                            }
                            ApiClient.get(app).getMyVouchers("EXPIRED", 0, 20)
                                    .enqueue(new Callback<NotificationDtos.SpringPageDto<VoucherDtos.UserVoucherDto>>() {
                                        @Override
                                        public void onResponse(
                                                Call<NotificationDtos.SpringPageDto<VoucherDtos.UserVoucherDto>> call2,
                                                Response<NotificationDtos.SpringPageDto<VoucherDtos.UserVoucherDto>> resp2) {
                                            if (resp2.isSuccessful() && resp2.body() != null && resp2.body().content != null) {
                                                for (VoucherDtos.UserVoucherDto dto : resp2.body().content) {
                                                    DealItem item = mapUserVoucher(dto, true);
                                                    if (item != null) usedList.add(item);
                                                }
                                            }
                                            LoyaltyStore.getInstance().replaceUsedOrExpiredFromServer(usedList);
                                            if (onUpdated != null) onUpdated.run();
                                        }

                                        @Override
                                        public void onFailure(
                                                Call<NotificationDtos.SpringPageDto<VoucherDtos.UserVoucherDto>> call2,
                                                Throwable t) {
                                            LoyaltyStore.getInstance().replaceUsedOrExpiredFromServer(usedList);
                                            if (onUpdated != null) onUpdated.run();
                                        }
                                    });
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<NotificationDtos.SpringPageDto<VoucherDtos.UserVoucherDto>> call,
                            Throwable t) { }
                });
    }

    private static DealItem mapUserVoucher(VoucherDtos.UserVoucherDto dto, boolean usedOrExpired) {
        if (dto == null || dto.code == null) return null;
        VoucherVisual.Kind kind = kindFromType(dto.type);
        String leftVal = leftValueFrom(kind, dto.value);
        String leftUnit = leftUnitFrom(kind);
        boolean shippingGroup = kind == VoucherVisual.Kind.FREESHIP;
        String expiry = shortDate(dto.expiresAt);
        int minOrder = dto.minOrder == null ? 0 : dto.minOrder.intValue();
        int value = dto.value == null ? 0 : dto.value.intValue();
        Integer maxDiscount = dto.maxDiscount == null ? null : dto.maxDiscount.intValue();
        String cond;
        if (dto.description != null && !dto.description.trim().isEmpty()) {
            cond = dto.description.trim();
        } else if (minOrder > 0) {
            cond = "Đơn tối thiểu " + formatVnd(minOrder);
            if (maxDiscount != null && maxDiscount > 0) {
                cond += " · Tối đa " + formatVnd(maxDiscount);
            }
        } else {
            cond = "Áp dụng tại app & quầy";
        }
        boolean eligible = dto.eligible == null || Boolean.TRUE.equals(dto.eligible);
        return new DealItem(
                dto.code,
                dto.title != null ? dto.title : dto.code,
                cond,
                expiry,
                kind,
                null,
                leftVal,
                leftUnit,
                shippingGroup,
                dto.beanCost == null ? 0 : dto.beanCost,
                usedOrExpired,
                dto.userVoucherId,
                dto.voucherId,
                dto.type,
                value,
                minOrder,
                maxDiscount,
                eligible,
                dto.ineligibleReason);
    }

    private static String formatVnd(int amount) {
        return NumberFormat.getIntegerInstance(new Locale("vi", "VN")).format(Math.max(0, amount)) + "đ";
    }

    private static DealItem mapRedeemable(VoucherDtos.RedeemableVoucherDto dto) {
        if (dto == null || dto.code == null) return null;
        VoucherVisual.Kind kind = kindFromType(dto.type);
        String leftVal = leftValueFrom(kind, dto.value);
        String leftUnit = leftUnitFrom(kind);
        boolean shippingGroup = kind == VoucherVisual.Kind.FREESHIP;
        String expiry = shortDate(dto.expiresAt);
        String cond = dto.description != null && !dto.description.isEmpty()
                ? dto.description
                : "Áp dụng mọi đơn hợp lệ";
        return new DealItem(
                dto.code,
                dto.title != null ? dto.title : dto.code,
                cond,
                expiry,
                kind,
                null,
                leftVal,
                leftUnit,
                shippingGroup,
                dto.beanCost == null ? 0 : dto.beanCost,
                false);
    }

    private static VoucherVisual.Kind kindFromType(String type) {
        if (type == null) return VoucherVisual.Kind.FIXED;
        String u = type.trim().toUpperCase(Locale.ROOT);
        if ("FREESHIP".equals(u)) return VoucherVisual.Kind.FREESHIP;
        if ("PERCENT".equals(u)) return VoucherVisual.Kind.PERCENT;
        if ("FREE_ITEM".equals(u) || "BOGO".equals(u)) return VoucherVisual.Kind.BOGO;
        return VoucherVisual.Kind.FIXED;
    }

    private static String leftValueFrom(VoucherVisual.Kind kind, java.math.BigDecimal val) {
        if (kind == VoucherVisual.Kind.FREESHIP) return "";
        if (val == null) return "0";
        int v = val.intValue();
        if (kind == VoucherVisual.Kind.PERCENT) return v + "%";
        if (kind == VoucherVisual.Kind.BOGO) return "1";
        return v >= 1000 ? (v / 1000) + "K" : String.valueOf(v);
    }

    private static String leftUnitFrom(VoucherVisual.Kind kind) {
        if (kind == VoucherVisual.Kind.FREESHIP) return "FREESHIP";
        if (kind == VoucherVisual.Kind.PERCENT) return "GIẢM";
        if (kind == VoucherVisual.Kind.BOGO) return "LY";
        return "VNĐ";
    }

    private static String shortDate(String iso) {
        if (iso == null || iso.trim().isEmpty()) return "";
        String s = iso.trim();
        java.util.TimeZone vnTz = java.util.TimeZone.getTimeZone("Asia/Ho_Chi_Minh");
        java.text.SimpleDateFormat outFmt = new java.text.SimpleDateFormat("dd/MM/yyyy", Locale.ROOT);
        outFmt.setTimeZone(vnTz);
        String[] patterns = {
                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd'T'HH:mm:ss.SSS",
                "yyyy-MM-dd'T'HH:mm:ss",
                "yyyy-MM-dd"
        };
        for (String pattern : patterns) {
            try {
                java.text.SimpleDateFormat inFmt = new java.text.SimpleDateFormat(pattern, Locale.ROOT);
                if (pattern.endsWith("'Z'")) {
                    inFmt.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
                } else {
                    inFmt.setTimeZone(vnTz);
                }
                inFmt.setLenient(false);
                java.util.Date date = inFmt.parse(s);
                if (date != null) return outFmt.format(date);
            } catch (java.text.ParseException ignored) { }
        }
        if (s.length() >= 10) {
            String ymd = s.substring(0, 10);
            String[] p = ymd.split("-");
            if (p.length == 3) return p[2] + "/" + p[1] + "/" + p[0];
        }
        return s;
    }
}
