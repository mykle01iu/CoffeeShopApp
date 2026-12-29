package com.example.myapplication.ui;

import android.app.Activity;
import android.graphics.Color;
import android.text.InputType;
import android.text.TextWatcher;
import android.text.Editable;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import com.example.myapplication.data.BackendApi;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/** Admin event list and create/edit form. */
public final class CreateEventScreen {
    private final Activity activity;
    private final Navigator navigator;
    private final BackendApi api;
    private LinearLayout eventList;

    public CreateEventScreen(Activity activity, Navigator navigator, BackendApi api) {
        this.activity = activity; this.navigator = navigator; this.api = api;
    }

    public void show() {
        LinearLayout root = OrderUi.column(activity);
        OrderUi.applyBackground(root);
        LinearLayout header = OrderUi.row(activity);
        header.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 20),
                OrderUi.dp(activity, 20), OrderUi.dp(activity, 12));
        TextView back = OrderUi.text(activity, "‹", 32, OrderUi.INK, false);
        back.setGravity(Gravity.CENTER);
        back.setBackground(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 14)));
        header.addView(back, OrderUi.params(OrderUi.dp(activity, 44), OrderUi.dp(activity, 44)));
        UiMotion.attachPressFeedback(back, 0.92f);
        back.setOnClickListener(v -> {
            AdminTabBar.setNextTransition(activity, UiMotion.TransitionType.POP);
            navigator.showMore();
        });
        TextView title = OrderUi.text(activity, "Quản lý sự kiện", 20, OrderUi.INK, true);
        LinearLayout.LayoutParams tp = OrderUi.params(0, -2);
        tp.weight = 1;
        tp.leftMargin = OrderUi.dp(activity, 12);
        header.addView(title, tp);
        TextView add = OrderUi.text(activity, "+", 27, OrderUi.COFFEE, true);
        add.setGravity(Gravity.CENTER);
        add.setBackground(OrderUi.shape(Color.rgb(243, 232, 216), OrderUi.dp(activity, 14)));
        header.addView(add, OrderUi.params(OrderUi.dp(activity, 44), OrderUi.dp(activity, 44)));
        UiMotion.attachPressFeedback(add, 0.92f);
        add.setOnClickListener(v -> showForm(null));
        root.addView(header);
        ScrollView scroll = new ScrollView(activity);
        eventList = OrderUi.column(activity);
        eventList.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 6),
                OrderUi.dp(activity, 20), OrderUi.dp(activity, 20));
        scroll.addView(eventList); root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        AdminTabBar.setContent(activity, root);
        refresh();
    }

    private void refresh() {
        if (eventList == null) return;
        eventList.removeAllViews();
        eventList.addView(OrderUi.text(activity, "Đang tải sự kiện...", 13, OrderUi.MUTED, false));
        api.getAdminEvents(new BackendApi.Callback<List<BackendApi.EventPost>>() {
            @Override public void onSuccess(List<BackendApi.EventPost> events) {
                if (eventList == null) return;
                eventList.removeAllViews();
                if (events.isEmpty()) {
                    TextView empty = OrderUi.text(activity, "Chưa có sự kiện. Hãy thêm sự kiện đầu tiên.",
                            14, OrderUi.MUTED, false);
                    empty.setPadding(0, OrderUi.dp(activity, 18), 0, 0); eventList.addView(empty); return;
                }
                for (BackendApi.EventPost event : events) addEventCard(event);
                UiMotion.animateChildrenStaggered(eventList, 6);
            }
            @Override public void onError(BackendApi.ApiError error) { showListError(error); }
        });
    }

    private void addEventCard(BackendApi.EventPost event) {
        LinearLayout card = OrderUi.card(activity); card.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams cp = OrderUi.params(-1, -2); cp.bottomMargin = OrderUi.dp(activity, 10);
        eventList.addView(card, cp);
        if (event.imageUrl != null && !event.imageUrl.trim().isEmpty()) {
            ImageView cover = new ImageView(activity);
            cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
            cover.setBackground(OrderUi.shape(Color.rgb(245, 240, 235), OrderUi.dp(activity, 13)));
            LinearLayout.LayoutParams imageParams = OrderUi.params(-1, OrderUi.dp(activity, 150));
            imageParams.bottomMargin = OrderUi.dp(activity, 13);
            card.addView(cover, imageParams);
            ProductImageLoader.load(cover, event.imageUrl);
        }
        LinearLayout meta = OrderUi.row(activity);
        TextView badge = OrderUi.text(activity, "SỰ KIỆN", 10, OrderUi.COFFEE, true);
        badge.setPadding(OrderUi.dp(activity, 9), OrderUi.dp(activity, 5),
                OrderUi.dp(activity, 9), OrderUi.dp(activity, 5));
        badge.setBackground(OrderUi.shape(Color.rgb(247, 232, 216), OrderUi.dp(activity, 10)));
        meta.addView(badge);
        TextView state = OrderUi.text(activity, event.available ? "Đang hiển thị" : "Đã ẩn", 11,
                event.available ? Color.rgb(39, 112, 65) : OrderUi.MUTED, true);
        LinearLayout.LayoutParams stateParams = OrderUi.params(-2, -2);
        stateParams.gravity = Gravity.CENTER_VERTICAL;
        stateParams.leftMargin = OrderUi.dp(activity, 9);
        meta.addView(state, stateParams);
        card.addView(meta);
        TextView eventTitle = OrderUi.text(activity, event.title, 17, OrderUi.INK, true);
        LinearLayout.LayoutParams titleParams = OrderUi.params(-1, -2);
        titleParams.topMargin = OrderUi.dp(activity, 10);
        card.addView(eventTitle, titleParams);
        if (event.summary != null && !event.summary.trim().isEmpty()) {
            TextView summary = OrderUi.text(activity, event.summary, 13, OrderUi.MUTED, false);
            summary.setMaxLines(2);
            LinearLayout.LayoutParams sp = OrderUi.params(-1, -2); sp.topMargin = OrderUi.dp(activity, 5);
            card.addView(summary, sp);
        }
        LinearLayout actions = OrderUi.row(activity);
        LinearLayout.LayoutParams ap = OrderUi.params(-1, -2); ap.topMargin = OrderUi.dp(activity, 12);
        card.addView(actions, ap);
        TextView edit = actionButton("Sửa", OrderUi.COFFEE, Color.WHITE);
        TextView delete = actionButton("Xóa", Color.rgb(252, 226, 224), Color.rgb(160, 54, 48));
        actions.addView(edit, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(0, -2, 1); dp.leftMargin = OrderUi.dp(activity, 8);
        actions.addView(delete, dp);
        UiMotion.attachPressFeedback(edit, 0.94f);
        UiMotion.attachPressFeedback(delete, 0.94f);
        edit.setOnClickListener(v -> showForm(event));
        delete.setOnClickListener(v -> AdminDialogs.confirmDelete(activity, "Xóa sự kiện",
                "Bạn có chắc muốn xóa sự kiện \"" + event.title + "\" không?",
                () -> api.deleteEvent(event.id, new BackendApi.Callback<Void>() {
                    @Override public void onSuccess(Void ignored) {
                        Toast.makeText(activity, "Đã xóa sự kiện.", Toast.LENGTH_SHORT).show(); refresh();
                    }
                    @Override public void onError(BackendApi.ApiError error) { showListError(error); }
                })));
    }

    private TextView actionButton(String label, int bg, int fg) {
        TextView button = OrderUi.text(activity, label, 13, fg, true);
        button.setGravity(Gravity.CENTER); button.setPadding(0, OrderUi.dp(activity, 10), 0, OrderUi.dp(activity, 10));
        button.setBackground(OrderUi.shape(bg, OrderUi.dp(activity, 11))); return button;
    }

    private void showForm(BackendApi.EventPost event) {
        boolean editing = event != null;
        LinearLayout form = OrderUi.column(activity);
        form.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 18),
                OrderUi.dp(activity, 20), OrderUi.dp(activity, 12));
        ScrollView scroll = new ScrollView(activity); scroll.setFillViewport(false); scroll.addView(form);
        TextView heading = OrderUi.text(activity, editing ? "Sửa sự kiện" : "Thêm sự kiện", 21, OrderUi.INK, true);
        form.addView(heading);
        EditText title = field("Tên sự kiện", false); title.setText(editing ? event.title : "");
        EditText summary = field("Mô tả ngắn", false); summary.setText(editing ? safe(event.summary) : "");
        EditText body = field("Nội dung chi tiết / cách ứng tuyển", true); body.setText(editing ? safe(event.content) : "");
        EditText imageUrl = field("https://...", false); imageUrl.setText(editing ? safe(event.imageUrl) : "");
        addField(form, "Tiêu đề *", title); addField(form, "Mô tả ngắn", summary);
        addField(form, "Nội dung *", body); addField(form, "URL ảnh", imageUrl);
        TextView previewStatus = OrderUi.text(activity, "Nhập URL để xem ảnh trước.", 12, OrderUi.MUTED, false);
        LinearLayout.LayoutParams stp = OrderUi.params(-1, -2); stp.topMargin = OrderUi.dp(activity, 6);
        form.addView(previewStatus, stp);
        ImageView preview = new ImageView(activity); preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        preview.setBackground(OrderUi.shape(Color.rgb(245, 240, 235), OrderUi.dp(activity, 12)));
        LinearLayout.LayoutParams ipp = OrderUi.params(-1, OrderUi.dp(activity, 150));
        ipp.topMargin = OrderUi.dp(activity, 7); form.addView(preview, ipp);
        loadPreview(preview, previewStatus, imageUrl.getText().toString());
        imageUrl.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                loadPreview(preview, previewStatus, s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        AlertDialog dialog = new AlertDialog.Builder(activity).create();
        LinearLayout buttons = OrderUi.row(activity);
        buttons.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 5),
                OrderUi.dp(activity, 20), OrderUi.dp(activity, 18));
        TextView cancel = actionButton("Hủy", Color.rgb(243, 237, 231), OrderUi.INK);
        TextView save = actionButton(editing ? "Lưu thay đổi" : "Đăng sự kiện", OrderUi.COFFEE, Color.WHITE);
        buttons.addView(cancel, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams svp = new LinearLayout.LayoutParams(0, -2, 1.4f); svp.leftMargin = OrderUi.dp(activity, 8);
        buttons.addView(save, svp); cancel.setOnClickListener(v -> dialog.dismiss());
        dialog.setOnDismissListener(d -> { if (!editing) refresh(); });
        save.setOnClickListener(v -> {
            String eventTitle = title.getText().toString().trim();
            String eventBody = body.getText().toString().trim();
            if (eventTitle.isEmpty() || eventBody.isEmpty()) {
                Toast.makeText(activity, "Vui lòng nhập tiêu đề và nội dung.", Toast.LENGTH_SHORT).show(); return;
            }
            save.setEnabled(false); save.setText("Đang lưu...");
            String eventSlug = editing ? event.slug : slug(eventTitle) + "-" + System.currentTimeMillis();
            BackendApi.Callback<String> callback = new BackendApi.Callback<String>() {
                @Override public void onSuccess(String result) {
                    dialog.dismiss(); Toast.makeText(activity, editing ? "Đã cập nhật sự kiện." : "Đã đăng sự kiện.", Toast.LENGTH_SHORT).show(); refresh();
                }
                @Override public void onError(BackendApi.ApiError error) {
                    save.setEnabled(true); save.setText(editing ? "Lưu thay đổi" : "Đăng sự kiện");
                    Toast.makeText(activity, "Không lưu được: " + error.message, Toast.LENGTH_LONG).show();
                }
            };
            if (editing) api.updateEvent(event, eventSlug, eventTitle, summary.getText().toString().trim(),
                    eventBody, imageUrl.getText().toString().trim(), callback);
            else api.createEvent(eventSlug, eventTitle, summary.getText().toString().trim(),
                    eventBody, imageUrl.getText().toString().trim(), callback);
        });
        dialog.setOnShowListener(ignored -> {
            android.view.Window window = dialog.getWindow();
            if (window != null) window.setBackgroundDrawableResource(android.R.color.transparent);
            LinearLayout shell = OrderUi.column(activity); shell.setBackground(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 18)));
            shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1)); shell.addView(buttons);
            dialog.setContentView(shell);
        });
        dialog.show();
        dialog.getWindow().setLayout((int)(activity.getResources().getDisplayMetrics().widthPixels * .92),
                (int)(activity.getResources().getDisplayMetrics().heightPixels * .88));
    }

    private void loadPreview(ImageView preview, TextView status, String url) {
        if (url.trim().isEmpty()) { preview.setImageDrawable(null); status.setText("Nhập URL để xem ảnh trước."); return; }
        ProductImageLoader.load(preview, url, (loaded, message) -> status.setText(message));
    }
    private EditText field(String hint, boolean multiline) {
        EditText input = new EditText(activity); input.setHint(hint); input.setTextColor(OrderUi.INK);
        input.setHintTextColor(OrderUi.MUTED); input.setTextSize(14);
        input.setInputType(multiline ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setGravity(multiline ? Gravity.TOP | Gravity.START : Gravity.CENTER_VERTICAL);
        input.setMinHeight(OrderUi.dp(activity, multiline ? 110 : 50));
        input.setPadding(OrderUi.dp(activity, 12), OrderUi.dp(activity, 9), OrderUi.dp(activity, 12), OrderUi.dp(activity, 9));
        input.setBackground(OrderUi.shape(Color.rgb(250, 248, 246), OrderUi.dp(activity, 11))); return input;
    }
    private void addField(LinearLayout parent, String label, EditText input) {
        TextView caption = OrderUi.text(activity, label, 13, OrderUi.INK, true);
        LinearLayout.LayoutParams cp = OrderUi.params(-1, -2); cp.topMargin = OrderUi.dp(activity, 12); parent.addView(caption, cp);
        LinearLayout.LayoutParams ip = OrderUi.params(-1, -2); ip.topMargin = OrderUi.dp(activity, 5); parent.addView(input, ip);
    }
    private String safe(String value) { return value == null ? "" : value; }
    private String slug(String value) {
        String normalized = Normalizer.normalize(value.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").replace('đ', 'd');
        String result = normalized.replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        return result.isEmpty() ? "su-kien" : result;
    }
    private void showListError(BackendApi.ApiError error) {
        if (eventList != null) {
            eventList.removeAllViews();
            eventList.addView(OrderUi.text(activity, "Không tải được sự kiện: " + error.message, 13,
                    Color.rgb(160, 54, 48), false));
        }
    }
}
