package com.coffeeshop.client.loyalty;

import android.content.Context;

import com.coffeeshop.client.data.remote.ApiClient;
import com.coffeeshop.client.data.remote.dto.MembershipDtos;
import com.coffeeshop.client.data.remote.dto.NotificationDtos;
import com.coffeeshop.client.data.remote.dto.VoucherDtos;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.ui.common.NetworkUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Đồng bộ dữ liệu Thành viên (Hạt Mộc) và Ví Voucher từ backend khi đã đăng nhập. */
public final class RemoteLoyaltySync {
    private RemoteLoyaltySync() { }

    public static void syncMembershipAndVouchers(Context context, Runnable onUpdated) {
        if (context == null) return;
        Context app = context.getApplicationContext();
        if (!SessionManager.isLoggedIn(app) || !NetworkUtils.isOnline(app)) return;

        ApiClient.get(app).getMyMembership().enqueue(new Callback<MembershipDtos.MembershipDto>() {
            @Override
            public void onResponse(Call<MembershipDtos.MembershipDto> call,
                                   Response<MembershipDtos.MembershipDto> response) {
                if (response.isSuccessful() && response.body() != null && response.body().beanBalance != null) {
                    DemoLoyaltyRepository.getInstance().setBeansBalance(response.body().beanBalance);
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
                            DemoLoyaltyRepository.getInstance().replaceAvailableFromServer(mapped);
                            if (onUpdated != null) onUpdated.run();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<NotificationDtos.SpringPageDto<VoucherDtos.UserVoucherDto>> call,
                            Throwable t) { }
                });

        ApiClient.get(app).getRedeemableVouchers()
                .enqueue(new Callback<List<VoucherDtos.RedeemableVoucherDto>>() {
                    @Override
                    public void onResponse(Call<List<VoucherDtos.RedeemableVoucherDto>> call,
                                           Response<List<VoucherDtos.RedeemableVoucherDto>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            List<DealItem> mapped = new ArrayList<>();
                            for (VoucherDtos.RedeemableVoucherDto dto : response.body()) {
                                DealItem item = mapRedeemable(dto);
                                if (item != null) mapped.add(item);
                            }
                            if (mapped != null) {
                                DemoLoyaltyRepository.getInstance().replaceRedeemableFromServer(mapped);
                                if (onUpdated != null) onUpdated.run();
                            }
                        }
                    }

                    @Override
                    public void onFailure(Call<List<VoucherDtos.RedeemableVoucherDto>> call, Throwable t) { }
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
                                            DemoLoyaltyRepository.getInstance().replaceUsedOrExpiredFromServer(usedList);
                                            if (onUpdated != null) onUpdated.run();
                                        }

                                        @Override
                                        public void onFailure(
                                                Call<NotificationDtos.SpringPageDto<VoucherDtos.UserVoucherDto>> call2,
                                                Throwable t) {
                                            DemoLoyaltyRepository.getInstance().replaceUsedOrExpiredFromServer(usedList);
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
        String cond = dto.description != null && !dto.description.isEmpty()
                ? dto.description
                : (dto.minOrder != null && dto.minOrder.intValue() > 0
                    ? "Đơn từ " + dto.minOrder.intValue() + "đ"
                    : "Áp dụng tại app & quầy");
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
                dto.userVoucherId);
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
        if (iso == null || iso.length() < 10) return "31/12/2026";
        String ymd = iso.substring(0, 10);
        String[] p = ymd.split("-");
        if (p.length == 3) return p[2] + "/" + p[1] + "/" + p[0];
        return ymd;
    }
}
