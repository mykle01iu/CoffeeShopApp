package com.coffeeshop.client.data;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Quy tắc kiểm tra và dữ liệu nhãn/nhận xét nhanh cho tính năng đánh giá đơn. */
public final class ReviewValidator {
    public static final int MAX_COMMENT_LENGTH = 300;

    private static final List<String> POSITIVE_TAGS = Collections.unmodifiableList(Arrays.asList(
            "Đồ uống ngon",
            "Giao nhanh",
            "Đóng gói đẹp",
            "Đúng món",
            "Giá hợp lý"
    ));

    private static final List<String> NEGATIVE_TAGS = Collections.unmodifiableList(Arrays.asList(
            "Giao chậm",
            "Sai món",
            "Đổ/hỏng",
            "Không ngon",
            "Nhân viên chưa tốt"
    ));

    private ReviewValidator() { }

    public static boolean canSubmit(int rating) {
        return rating >= 1 && rating <= 5;
    }

    public static String sanitizeComment(String comment) {
        if (comment == null) return "";
        String trimmed = comment.trim();
        if (trimmed.length() <= MAX_COMMENT_LENGTH) return trimmed;
        return trimmed.substring(0, MAX_COMMENT_LENGTH);
    }

    public static List<String> tagsForRating(int rating) {
        if (rating >= 4 && rating <= 5) return POSITIVE_TAGS;
        if (rating >= 1 && rating <= 3) return NEGATIVE_TAGS;
        return Collections.emptyList();
    }

    public static String captionForRating(int rating) {
        switch (rating) {
            case 1: return "Tệ \uD83D\uDE1E";
            case 2: return "Chưa ổn";
            case 3: return "Bình thường";
            case 4: return "Rất ngon \uD83D\uDE0B";
            case 5: return "Tuyệt vời \uD83C\uDF38";
            default: return "";
        }
    }
}
