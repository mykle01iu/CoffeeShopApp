package com.coffeeshop.client.loyalty;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** 4 hạng thành viên Mộc Miên theo số Hạt Mộc tích luỹ (TODO: đồng bộ ngưỡng khi backend hỗ trợ). */
public enum MemberTier {
    HAT_MAM(0, "Hạt Mầm"),
    CHOI_NON(200, "Chồi Non"),
    LA_XANH(600, "Lá Xanh"),
    HOA_GAO(1500, "Hoa Gạo");

    public final int minPoints;
    public final String displayName;

    MemberTier(int minPoints, String displayName) {
        this.minPoints = minPoints;
        this.displayName = displayName;
    }

    @NonNull
    public static MemberTier tierOf(int points) {
        int safe = Math.max(0, points);
        if (safe >= HOA_GAO.minPoints) return HOA_GAO;
        if (safe >= LA_XANH.minPoints) return LA_XANH;
        if (safe >= CHOI_NON.minPoints) return CHOI_NON;
        return HAT_MAM;
    }

    @Nullable
    public MemberTier nextTier() {
        switch (this) {
            case HAT_MAM:
                return CHOI_NON;
            case CHOI_NON:
                return LA_XANH;
            case LA_XANH:
                return HOA_GAO;
            default:
                return null;
        }
    }

    public static int pointsToNext(int points) {
        int safe = Math.max(0, points);
        MemberTier current = tierOf(safe);
        MemberTier next = current.nextTier();
        if (next == null) return 0;
        return Math.max(0, next.minPoints - safe);
    }
}
