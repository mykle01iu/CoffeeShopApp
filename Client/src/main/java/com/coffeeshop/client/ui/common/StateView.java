package com.coffeeshop.client.ui.common;

import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.coffeeshop.client.R;

public final class StateView {
    private final View root;
    private final ProgressBar progress;
    private final ImageView icon;
    private final TextView title, description;
    private final Button actionButton;

    public StateView(View includedRoot) {
        root = includedRoot;
        progress = root.findViewById(R.id.stateProgress);
        icon = root.findViewById(R.id.stateIcon);
        title = root.findViewById(R.id.stateTitle);
        description = root.findViewById(R.id.stateDescription);
        actionButton = root.findViewById(R.id.stateActionButton);
    }
    public void showLoading() { root.setVisibility(View.VISIBLE); progress.setVisibility(View.VISIBLE); icon.setVisibility(View.GONE); title.setVisibility(View.GONE); description.setVisibility(View.GONE); actionButton.setVisibility(View.GONE); }
    public void showContent() { root.setVisibility(View.GONE); }
    public void showEmpty(String heading, String detail, String actionText, View.OnClickListener action) { showMessage(heading, detail, actionText, action, false); }
    public void showError(String message, View.OnClickListener retry) { showMessage(root.getContext().getString(R.string.state_error_title), message, root.getContext().getString(R.string.state_retry), retry, true); }
    private void showMessage(String heading, String detail, String button, View.OnClickListener action, boolean error) {
        root.setVisibility(View.VISIBLE); progress.setVisibility(View.GONE); icon.setVisibility(View.VISIBLE); icon.setImageResource(error ? R.drawable.ic_orders : R.drawable.ic_nav_cup);
        title.setVisibility(View.VISIBLE); title.setText(heading == null ? "" : heading); description.setVisibility(View.VISIBLE); description.setText(detail == null ? "" : detail);
        actionButton.setVisibility(action == null ? View.GONE : View.VISIBLE); actionButton.setText(button == null ? "" : button); actionButton.setOnClickListener(action);
    }
}
