package com.coffeeshop.client.ui.home;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.RemoteReviewRepository;
import com.coffeeshop.client.data.ReviewRepository;
import com.coffeeshop.client.data.ReviewValidator;
import com.coffeeshop.client.model.OrderReview;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.MmToast;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Tấm trượt đánh giá đơn hàng (1–5 sao, thẻ nhanh theo mức sao, góp ý <= 300 ký tự). */
public class ReviewSheet extends BottomSheetDialogFragment {

    public static final String RESULT_KEY = "review_submitted";
    private static final String ARG_ORDER_ID = "order_id";
    private static final String ARG_SUMMARY = "order_summary";
    private static final String ARG_DATE = "order_date";

    private int selectedRating = 0;
    private boolean lastPositiveGroup = true;
    private boolean hasRenderedTags = false;
    private boolean submitting = false;
    private final Set<String> selectedTags = new LinkedHashSet<>();

    private final ImageView[] starViews = new ImageView[5];
    private TextView captionView;
    private ChipGroup chipGroup;
    private EditText commentInput;
    private TextView counterView;
    private TextView errorView;
    private TextView submitBtn;

    public static ReviewSheet newInstance(String orderId, String summary, String date) {
        ReviewSheet sheet = new ReviewSheet();
        Bundle args = new Bundle();
        args.putString(ARG_ORDER_ID, orderId == null ? "" : orderId);
        args.putString(ARG_SUMMARY, summary == null ? "" : summary);
        args.putString(ARG_DATE, date == null ? "" : date);
        sheet.setArguments(args);
        return sheet;
    }

    @NonNull
    @Override
    public android.app.Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        com.google.android.material.bottomsheet.BottomSheetDialog dialog =
                (com.google.android.material.bottomsheet.BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        com.coffeeshop.client.ui.common.SystemInsets.configureBottomSheetForKeyboard(dialog);
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_review, container, false);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        FontUtils.applyInter(view);

        Bundle args = getArguments();
        String orderId = args != null ? args.getString(ARG_ORDER_ID, "") : "";
        String summary = args != null ? args.getString(ARG_SUMMARY, "") : "";
        String date = args != null ? args.getString(ARG_DATE, "") : "";

        TextView titleView = view.findViewById(R.id.reviewSheetTitle);
        TextView subtitleView = view.findViewById(R.id.reviewSheetSubtitle);
        LinearLayout starsRow = view.findViewById(R.id.reviewSheetStarsRow);
        captionView = view.findViewById(R.id.reviewSheetCaption);
        chipGroup = view.findViewById(R.id.reviewSheetTags);
        commentInput = view.findViewById(R.id.reviewSheetComment);
        counterView = view.findViewById(R.id.reviewSheetCounter);
        errorView = view.findViewById(R.id.reviewSheetError);
        submitBtn = view.findViewById(R.id.reviewSheetSubmit);

        titleView.setText(getString(R.string.review_sheet_title, orderId));
        if (!summary.isEmpty() && !date.isEmpty()) {
            subtitleView.setText(summary + " \u00b7 " + date);
        } else {
            subtitleView.setText(!summary.isEmpty() ? summary : date);
        }

        int starSize = dp(requireContext(), 36);
        int starMargin = dp(requireContext(), 6);
        for (int i = 0; i < 5; i++) {
            ImageView star = new ImageView(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(starSize, starSize);
            lp.setMargins(starMargin, 0, starMargin, 0);
            star.setLayoutParams(lp);
            star.setImageResource(R.drawable.ic_star_filled);
            star.setColorFilter(ContextCompat.getColor(requireContext(), R.color.mm_review_star_off));
            starViews[i] = star;
            starsRow.addView(star);
        }

        starsRow.setOnTouchListener((v, event) -> {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
                int w = v.getWidth();
                if (w > 0) {
                    int star = Math.max(1, Math.min(5, (int) (event.getX() / w * 5f) + 1));
                    if (star != selectedRating) {
                        setRating(star, true);
                    }
                }
                return true;
            }
            return false;
        });

        counterView.setText(getString(R.string.review_sheet_counter, 0));
        commentInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override
            public void afterTextChanged(Editable s) {
                int len = s == null ? 0 : Math.min(ReviewValidator.MAX_COMMENT_LENGTH, s.length());
                counterView.setText(getString(R.string.review_sheet_counter, len));
            }
        });

        submitBtn.setOnClickListener(v -> submit(orderId));
    }

    @Override
    public void onStart() {
        super.onStart();
        View view = getView();
        if (view != null && view.getParent() instanceof View) {
            ((View) view.getParent()).setBackgroundColor(Color.TRANSPARENT);
        }
    }

    private void setRating(int rating, boolean animate) {
        selectedRating = rating;
        errorView.setVisibility(View.GONE);
        int onColor = ContextCompat.getColor(requireContext(), R.color.mm_review_star_on);
        int offColor = ContextCompat.getColor(requireContext(), R.color.mm_review_star_off);
        for (int i = 0; i < 5; i++) {
            starViews[i].setColorFilter(i < rating ? onColor : offColor);
            if (animate && i == rating - 1) {
                starViews[i].animate().cancel();
                starViews[i].setScaleX(1.22f);
                starViews[i].setScaleY(1.22f);
                starViews[i].animate().scaleX(1f).scaleY(1f)
                        .setDuration(180)
                        .setInterpolator(new OvershootInterpolator())
                        .start();
            }
        }
        captionView.setText(ReviewValidator.captionForRating(rating));

        boolean isPositive = rating >= 4;
        if (!hasRenderedTags || isPositive != lastPositiveGroup) {
            selectedTags.clear();
            lastPositiveGroup = isPositive;
            hasRenderedTags = true;
            renderTags(ReviewValidator.tagsForRating(rating));
        }

        boolean valid = ReviewValidator.canSubmit(rating);
        submitBtn.setEnabled(valid && !submitting);
        submitBtn.setAlpha(valid ? 1f : 0.45f);
    }

    private void renderTags(List<String> tags) {
        chipGroup.removeAllViews();
        Context ctx = requireContext();
        int padH = dp(ctx, 14);
        int padV = dp(ctx, 7);
        for (String tag : tags) {
            TextView chip = new TextView(ctx);
            chip.setText(tag);
            chip.setTextSize(12f);
            chip.setPadding(padH, padV, padH, padV);
            chip.setClickable(true);
            chip.setFocusable(true);
            styleTagChip(chip, selectedTags.contains(tag));
            chip.setOnClickListener(v -> {
                if (selectedTags.contains(tag)) selectedTags.remove(tag);
                else selectedTags.add(tag);
                styleTagChip(chip, selectedTags.contains(tag));
            });
            chipGroup.addView(chip);
        }
    }

    private void styleTagChip(TextView chip, boolean selected) {
        Context ctx = requireContext();
        chip.setBackgroundResource(selected ? R.drawable.bg_review_chip_on : R.drawable.bg_review_chip_off);
        chip.setTextColor(ContextCompat.getColor(ctx, selected ? R.color.mm_brown_accent : R.color.mm_brown_text));
    }

    private void submit(String orderId) {
        if (submitting || !ReviewValidator.canSubmit(selectedRating)) return;
        submitting = true;
        submitBtn.setEnabled(false);
        submitBtn.setText(R.string.review_sheet_submitting);
        errorView.setVisibility(View.GONE);

        String comment = commentInput.getText() != null ? commentInput.getText().toString() : "";
        ReviewRepository repo = new RemoteReviewRepository(requireContext());
        repo.submitReview(orderId, selectedRating, new ArrayList<>(selectedTags), comment,
                new ReviewRepository.Callback() {
                    @Override
                    public void onSuccess(OrderReview review) {
                        if (!isAdded()) return;
                        Activity host = getActivity();
                        Bundle res = new Bundle();
                        res.putString(ARG_ORDER_ID, review.orderId);
                        getParentFragmentManager().setFragmentResult(RESULT_KEY, res);
                        dismissAllowingStateLoss();
                        if (host != null) {
                            if (review.beansAwarded > 0) {
                                MmToast.show(host,
                                        host.getString(R.string.review_submit_success),
                                        "+" + review.beansAwarded + " Hạt Mộc",
                                        R.drawable.ic_bean_line,
                                        null,
                                        null);
                            } else {
                                MmToast.show(host, host.getString(R.string.review_submit_success));
                            }
                        }
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) return;
                        submitting = false;
                        submitBtn.setEnabled(ReviewValidator.canSubmit(selectedRating));
                        submitBtn.setText(R.string.review_sheet_submit);
                        errorView.setText(message);
                        errorView.setVisibility(View.VISIBLE);
                    }
                });
    }

    private static int dp(Context ctx, int dp) {
        return Math.round(dp * ctx.getResources().getDisplayMetrics().density);
    }
}
