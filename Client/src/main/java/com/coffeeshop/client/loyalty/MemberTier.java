package com.coffeeshop.client.loyalty;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** 4 hạng thành viên Mộc Miên theo số Hạt Mộc tích luỹ (TODO: đồng bộ ngưỡng khi backend hỗ trợ). */
public enum MemberTier {
    HAT_MAM(0, "Hạt Mầm", "\uD83C\uDF31"),
    CHOI_NON(30, "Chồi Non", "\uD83C\uDF3F"),
    LA_XANH(200, "Lá Xanh", "\uD83C\uDF43"),
    HOA_GAO(600, "Hoa Gạo", "\uD83C\uDF38");

    public final int minPoints;
    public final String displayName;
    public final String emoji;

    MemberTier(int minPoints, String displayName, String emoji) {
        this.minPoints = minPoints;
        this.displayName = displayName;
        this.emoji = emoji;
    }

    @NonNull
    public String titleWithEmoji() {
        return displayName + " " + emoji;
    }

    @NonNull
    public static MemberTier fromCode(@Nullable String code, int fallbackPoints) {
        if (code != null) {
            String upper = code.trim().toUpperCase(java.util.Locale.ROOT);
            for (MemberTier t : values()) {
                if (t.name().equals(upper)) return t;
            }
        }
        return tierOf(fallbackPoints);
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

    /** Tiến độ trong hạng hiện tại từ 0.0f đến 1.0f; hạng cao nhất trả về 1.0f. */
    public static float progress(int points) {
        int safe = Math.max(0, points);
        MemberTier current = tierOf(safe);
        MemberTier next = current.nextTier();
        if (next == null) return 1.0f;
        float span = Math.max(1f, next.minPoints - current.minPoints);
        return Math.min(1.0f, Math.max(0.0f, (safe - current.minPoints) / span));
    }
}
