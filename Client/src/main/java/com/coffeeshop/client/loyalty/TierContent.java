package com.coffeeshop.client.loyalty;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;

import com.coffeeshop.client.R;

import java.util.Arrays;
import java.util.List;

/** Nội dung tĩnh cho màn Các hạng thành viên (quyền lợi, bảng so sánh, cách xét hạng). */
public final class TierContent {

    public static final class BenefitItem {
        @DrawableRes
        public final int iconRes;
        public final String title;
        public final String description;

        public BenefitItem(@DrawableRes int iconRes, String title, String description) {
            this.iconRes = iconRes;
            this.title = title;
            this.description = description;
        }
    }

    public static final class CompareRow {
        public final String label;
        public final String[] values; // 4 phần tử: HAT_MAM, CHOI_NON, LA_XANH, HOA_GAO

        public CompareRow(String label, String hatMam, String choiNon, String laXanh, String hoaGao) {
            this.label = label;
            this.values = new String[]{hatMam, choiNon, laXanh, hoaGao};
        }
    }

    private TierContent() {
    }

    @NonNull
    public static String rangeText(@NonNull MemberTier tier) {
        switch (tier) {
            case HAT_MAM:
                return "0 – 29 Hạt Mộc";
            case CHOI_NON:
                return "30 – 199 Hạt Mộc";
            case LA_XANH:
                return "200 – 599 Hạt Mộc";
            case HOA_GAO:
            default:
                return "Từ 600 Hạt Mộc";
        }
    }

    @NonNull
    public static List<BenefitItem> benefitsFor(@NonNull MemberTier tier) {
        switch (tier) {
            case CHOI_NON:
                return Arrays.asList(
                        new BenefitItem(R.drawable.ic_gift, "Quà nảy mầm",
                                "Tặng 1 ly size M khi lên hạng Chồi Non"),
                        new BenefitItem(R.drawable.ic_gift, "Ly mừng tuổi mới",
                                "Tặng 1 ly miễn phí trong tháng sinh nhật"),
                        new BenefitItem(R.drawable.ic_bean_line, "Ưu đãi tích hạt",
                                "Mỗi 10.000đ được 1 Hạt Mộc, giữ hạng 30 hạt/chu kỳ")
                );
            case LA_XANH:
                return Arrays.asList(
                        new BenefitItem(R.drawable.ic_bean_line, "Tích hạt ×1,2",
                                "Mỗi 10.000đ được 1,2 Hạt Mộc"),
                        new BenefitItem(R.drawable.ic_tier_percent, "Giảm 5% mỗi hoá đơn",
                                "Tự áp dụng khi thanh toán"),
                        new BenefitItem(R.drawable.ic_delivery_scooter, "Miễn phí giao",
                                "2 lượt miễn phí giao hàng mỗi tháng"),
                        new BenefitItem(R.drawable.ic_tier_cup, "Nâng size M → L",
                                "1 lần nâng size miễn phí mỗi tuần"),
                        new BenefitItem(R.drawable.ic_gift, "Quà lên hạng & sinh nhật",
                                "Tặng 1 ly size L khi lên hạng & tháng sinh nhật")
                );
            case HOA_GAO:
                return Arrays.asList(
                        new BenefitItem(R.drawable.ic_bean_line, "Tích hạt ×1,5",
                                "Mỗi 10.000đ được 1,5 Hạt Mộc"),
                        new BenefitItem(R.drawable.ic_tier_percent, "Giảm 10% mỗi hoá đơn",
                                "Tự áp dụng khi thanh toán"),
                        new BenefitItem(R.drawable.ic_delivery_scooter, "Gió mang tới",
                                "Miễn phí giao không giới hạn, đơn từ 99k"),
                        new BenefitItem(R.drawable.ic_tier_cup, "Nâng sớm",
                                "Nâng size M → L miễn phí mỗi ngày"),
                        new BenefitItem(R.drawable.ic_gift, "Quà nảy mầm",
                                "1 ly size L + ly sứ Mộc Miên khi lên hạng"),
                        new BenefitItem(R.drawable.ic_gift, "Ly mừng tuổi mới",
                                "1 ly + 1 bánh miễn phí trong tháng sinh nhật")
                );
            case HAT_MAM:
            default:
                return Arrays.asList(
                        new BenefitItem(R.drawable.ic_bean_line, "Ưu đãi tích hạt",
                                "Đổi Hạt Mộc thành E-Voucher, 1 Hạt Mộc = 1.000đ"),
                        new BenefitItem(R.drawable.ic_gift, "Quà chào mừng",
                                "Giảm 20% ly đầu tiên đặt trên app")
                );
        }
    }

    @NonNull
    public static List<CompareRow> comparisonRows() {
        return Arrays.asList(
                new CompareRow("Chi tiêu tích luỹ", "< 300k", "≥ 300k", "≥ 2tr", "≥ 6tr"),
                new CompareRow("Mốc Hạt Mộc", "0", "30", "200", "600"),
                new CompareRow("Tích hạt nhanh", "×1", "×1", "×1,2", "×1,5"),
                new CompareRow("Quà nảy mầm (lên hạng)", "—", "✓", "✓", "✓"),
                new CompareRow("Ly mừng tuổi mới", "—", "✓", "✓", "✓"),
                new CompareRow("Ưu đãi mỗi hoá đơn", "—", "—", "5%", "10%"),
                new CompareRow("Miễn phí giao", "—", "—", "2/tháng", "∞"),
                new CompareRow("Nâng size M→L", "—", "—", "1/tuần", "1/ngày"),
                new CompareRow("Giữ hạng / chu kỳ", "—", "30", "150", "400")
        );
    }

    @NonNull
    public static List<BenefitItem> rulesFor(@NonNull MemberTier viewedTier) {
        BenefitItem fifth;
        switch (viewedTier) {
            case HAT_MAM:
                fifth = new BenefitItem(R.drawable.ic_tier_chevron_up, "Lên Chồi Non",
                        "Bạn lên hạng ngay khi tích đủ 30 Hạt Mộc \uD83C\uDF31");
                break;
            case CHOI_NON:
                fifth = new BenefitItem(R.drawable.ic_tier_chevron_up, "Lên Lá Xanh",
                        "Bạn lên hạng ngay khi tích đủ 200 Hạt Mộc \uD83C\uDF3F");
                break;
            case LA_XANH:
                fifth = new BenefitItem(R.drawable.ic_tier_chevron_up, "Lên Hoa Gạo",
                        "Bạn lên hạng ngay khi tích đủ 600 Hạt Mộc \uD83C\uDF38");
                break;
            case HOA_GAO:
            default:
                fifth = new BenefitItem(R.drawable.ic_tier_chevron_up, "Hạng cao nhất",
                        "Bạn đã ở đỉnh hành trình nở hoa của Mộc Miên \uD83C\uDF38");
                break;
        }
        return Arrays.asList(
                new BenefitItem(R.drawable.ic_bean_line, "10.000đ = 1 Hạt Mộc",
                        "Mỗi 10.000đ chi tiêu hợp lệ được tích 1 Hạt Mộc, áp dụng cho mọi hạng."),
                new BenefitItem(R.drawable.ic_tier_calendar, "Chu kỳ xét hạng 365 ngày",
                        "Tính từ ngày lên hạng. Hạng Hạt Mầm không có chu kỳ."),
                new BenefitItem(R.drawable.ic_tier_lock, "Xét hạng không làm mất Hạt Mộc",
                        "Hạt Mộc không hết hạn và được giữ nguyên qua mỗi lần xét hạng."),
                new BenefitItem(R.drawable.ic_tier_chevron_up, "Chỉ xuống 1 hạng",
                        "Không đủ mốc giữ hạng thì xuống 1 hạng, không về thẳng Hạt Mầm."),
                fifth
        );
    }
}
