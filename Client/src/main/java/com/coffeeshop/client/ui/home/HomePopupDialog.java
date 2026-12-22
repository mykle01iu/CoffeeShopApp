package com.coffeeshop.client.ui.home;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.coffeeshop.client.R;

import java.util.List;

/** Popup giới thiệu món mới khi mở Trang chủ (chỉ hiện 1 lần mỗi ngày theo giờ Việt Nam). */
public class HomePopupDialog extends DialogFragment {
    private static final String PREFS = "moc_mien_home_popup";
    private static final String KEY_LAST_SHOWN = "popup_last_shown";
    private static final String KEY_DISABLED = "popup_disabled";

    public static void resetForLogin(Context context) {
        if (context == null) return;
        context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_LAST_SHOWN)
                .apply();
    }

    public static void showIfNeeded(Context context, FragmentManager fm) {
        if (isRunningInstrumentationTest()) return;
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (prefs.getBoolean(KEY_DISABLED, false)) return;
        String today = GreetingProvider.getTodayVnDateKey();
        if (today.equals(prefs.getString(KEY_LAST_SHOWN, ""))) return;
        if (fm.findFragmentByTag("home_popup") != null) return;
        prefs.edit().putString(KEY_LAST_SHOWN, today).apply();
        new HomePopupDialog().show(fm, "home_popup");
    }

    private static boolean isRunningInstrumentationTest() {
        try {
            Class.forName("androidx.test.platform.app.InstrumentationRegistry");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(STYLE_NO_FRAME, android.R.style.Theme_Translucent_NoTitleBar);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_home_popup, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        View card = view.findViewById(R.id.popupCard);
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int screenH = getResources().getDisplayMetrics().heightPixels;
        int maxH = Math.round(screenH * 0.68f);
        int cardW = Math.max(0, screenW - Math.round(56 * getResources().getDisplayMetrics().density));
        int desiredH = Math.round(cardW * 1.25f);
        ViewGroup.LayoutParams lp = card.getLayoutParams();
        lp.height = Math.min(desiredH, maxH);
        card.setLayoutParams(lp);

        List<Integer> images = HomeImages.getPopupImages(requireContext());
        ViewPager2 pager = view.findViewById(R.id.popupPager);
        pager.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                ImageView iv = new ImageView(parent.getContext());
                iv.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                return new RecyclerView.ViewHolder(iv) { };
            }

            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
                ImageView iv = (ImageView) holder.itemView;
                iv.setImageResource(images.get(position));
                iv.setOnClickListener(v -> {
                    dismissAllowingStateLoss();
                    startActivity(new Intent(requireContext(), MenuActivity.class));
                });
            }

            @Override
            public int getItemCount() {
                return images.size();
            }
        });

        LinearLayout dots = view.findViewById(R.id.popupDots);
        if (images.size() > 1) {
            dots.setVisibility(View.VISIBLE);
            renderDots(dots, images.size(), 0);
            pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
                @Override
                public void onPageSelected(int position) {
                    renderDots(dots, images.size(), position);
                }
            });
        } else {
            dots.setVisibility(View.GONE);
        }

        view.findViewById(R.id.popupCloseBtn).setOnClickListener(v -> dismissAllowingStateLoss());
        view.findViewById(R.id.popupRootScrim).setOnClickListener(v -> dismissAllowingStateLoss());
        card.setOnClickListener(v -> { });
    }

    private void renderDots(LinearLayout container, int count, int activeIndex) {
        container.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < count; i++) {
            View dot = new View(requireContext());
            boolean active = i == activeIndex;
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    Math.round((active ? 18 : 6) * d),
                    Math.round(6 * d));
            if (i > 0) params.setMarginStart(Math.round(6 * d));
            dot.setLayoutParams(params);
            dot.setBackgroundResource(active ? R.drawable.bg_home_popup_dot_active : R.drawable.bg_home_popup_dot_inactive);
            container.addView(dot);
        }
    }
}
