package com.example.islandhub;

import android.content.Context;
import android.graphics.Color;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.ImageView;

/** Two content regions leave the center clear for the camera cutout. */
final class IslandContent extends LinearLayout {
    private final TextView right;
    private final ImageView iconView;
    private final View cameraSpace;
    IslandContent(Context context) {
        super(context); setOrientation(HORIZONTAL); setGravity(Gravity.CENTER_VERTICAL);
        right = part(context, Gravity.CENTER);
        LinearLayout leading = new LinearLayout(context); leading.setOrientation(HORIZONTAL); leading.setGravity(Gravity.CENTER); leading.setPadding(dp(8), 0, 0, 0);
        iconView = new ImageView(context); iconView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        leading.addView(iconView, new LayoutParams(dp(22), dp(22)));
        right.setPadding(0, 0, dp(8), 0);
        cameraSpace = new View(context);
        addView(leading, new LayoutParams(0, LayoutParams.MATCH_PARENT, 1));
        addView(cameraSpace, new LayoutParams(dp(40), 1));
        addView(right, new LayoutParams(0, LayoutParams.MATCH_PARENT, 1));
    }
    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + .5f); }
    private TextView part(Context context, int gravity) { TextView v = new TextView(context); v.setGravity(gravity); v.setTextColor(0xfffff4eb); v.setTextSize(14); v.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD); v.setSingleLine(true); v.setEllipsize(TextUtils.TruncateAt.END); return v; }
    void setCameraWidth(int widthDp) { LayoutParams p = (LayoutParams) cameraSpace.getLayoutParams(); p.width = dp(Math.max(32, Math.min(120, widthDp))); cameraSpace.setLayoutParams(p); }
    void setLiveSummary(String appName, String summary, android.graphics.drawable.Drawable appIcon) { iconView.setVisibility(View.VISIBLE); if (appIcon == null) { iconView.setImageResource(R.drawable.ic_activity_live); iconView.setColorFilter(0xffff9942); } else { iconView.clearColorFilter(); iconView.setImageDrawable(appIcon); } right.setText(summary == null ? "Update" : summary); }
    void setSummary(int icon, CharSequence summary) { iconView.setVisibility(View.VISIBLE); iconView.setImageResource(icon); iconView.setColorFilter(0xffff9942); right.setText(summary); }
    void clear() { iconView.setVisibility(View.GONE); right.setText(""); }
    void setEllipsize(TextUtils.TruncateAt ignored) { }
}
