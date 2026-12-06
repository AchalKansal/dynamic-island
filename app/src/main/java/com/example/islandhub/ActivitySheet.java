package com.example.islandhub;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/** User-opened, non-modal details sheet and a touch target below the system status bar. */
final class ActivitySheet {
    static final class Action {
        final String label; final Runnable action;
        Action(String label, Runnable action) { this.label = label; this.action = action; }
    }
    private final Context context;
    private final WindowManager windows;
    private final FrameLayout handle;
    private final WindowManager.LayoutParams handleParams, sheetParams;
    private LinearLayout sheet;
    private boolean handleAdded, sheetAdded;
    private String identity, heading, body;
    private Drawable icon;
    private List<Action> actions = new ArrayList<>();
    private int islandBottom;

    ActivitySheet(Context context, WindowManager windows) {
        this.context = context; this.windows = windows;
        handle = new FrameLayout(context); handle.setContentDescription("Open activity details"); handle.setOnClickListener(v -> open());
        View mark = new View(context); mark.setBackground(shape(0xffa27a65, 3));
        FrameLayout.LayoutParams markParams = new FrameLayout.LayoutParams(dp(22), dp(3), Gravity.TOP | Gravity.CENTER_HORIZONTAL); markParams.topMargin = dp(3); handle.addView(mark, markParams);
        handleParams = window(dp(72), dp(48)); handleParams.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        sheetParams = window(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT); sheetParams.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
    }
    private int dp(int value) { return Math.round(value * context.getResources().getDisplayMetrics().density); }
    private GradientDrawable shape(int color, int radius) { GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d; }
    private WindowManager.LayoutParams window(int width, int height) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(width, height, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
        if (Build.VERSION.SDK_INT >= 30) p.setFitInsetsTypes(0); return p;
    }
    private int inset(boolean top) {
        if (Build.VERSION.SDK_INT < 30) return dp(top ? 32 : 24);
        android.graphics.Insets value = windows.getCurrentWindowMetrics().getWindowInsets().getInsetsIgnoringVisibility(top ? WindowInsets.Type.statusBars() : WindowInsets.Type.navigationBars());
        return top ? value.top : value.bottom;
    }
    void setContent(String id, String title, String message, Drawable activityIcon, List<Action> available, int x, int bottom) {
        boolean changed = identity != null && !identity.equals(id);
        boolean contentChanged = changed || !android.text.TextUtils.equals(heading, title) || !android.text.TextUtils.equals(body, message) || !sameActions(available);
        identity = id; heading = title; body = message; icon = activityIcon; actions = available; islandBottom = bottom;
        if (changed) close();
        handleParams.x = x; handleParams.y = Math.max(inset(true), islandBottom);
        try { if (!handleAdded) { windows.addView(handle, handleParams); handleAdded = true; } else windows.updateViewLayout(handle, handleParams); } catch (RuntimeException ignored) { }
        if (sheetAdded && contentChanged) render();
    }
    private boolean sameActions(List<Action> next) { if (actions.size() != next.size()) return false; for (int i = 0; i < actions.size(); i++) if (!actions.get(i).label.equals(next.get(i).label)) return false; return true; }
    private TextView label(String text, int size, int color, boolean bold) { TextView t = new TextView(context); t.setText(text); t.setTextSize(size); t.setTextColor(color); if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t; }
    private Button button(String text, boolean primary) { Button b = new Button(context); b.setText(text); b.setAllCaps(false); b.setTextColor(primary ? 0xff24150f : 0xfff6e9df); b.setTextSize(16); b.setBackground(shape(primary ? 0xfff58e45 : 0xff493a34, 18)); b.setMinHeight(dp(52)); return b; }
    private void render() {
        sheet.removeAllViews();
        FrameLayout top = new FrameLayout(context);
        View grip = new View(context); grip.setBackground(shape(0xff94796d, 4)); FrameLayout.LayoutParams gp = new FrameLayout.LayoutParams(dp(44), dp(5), Gravity.TOP | Gravity.CENTER_HORIZONTAL); gp.topMargin = dp(7); top.addView(grip, gp);
        TextView close = label("×", 25, 0xffd8c8bf, false); close.setGravity(Gravity.CENTER); close.setContentDescription("Close activity details"); close.setOnClickListener(v -> close()); top.addView(close, new FrameLayout.LayoutParams(dp(48), dp(48), Gravity.RIGHT | Gravity.TOP)); sheet.addView(top, new LinearLayout.LayoutParams(-1, dp(48)));
        ImageView badge = new ImageView(context); badge.setPadding(dp(13), dp(13), dp(13), dp(13)); badge.setScaleType(ImageView.ScaleType.FIT_CENTER); badge.setBackground(shape(0xff57392b, 20));
        if (icon != null) badge.setImageDrawable(icon); else { badge.setImageResource(identity.startsWith("timer") ? R.drawable.ic_activity_timer : identity.startsWith("music") ? R.drawable.ic_activity_music : identity.startsWith("charging") ? R.drawable.ic_activity_charging : R.drawable.ic_activity_live); badge.setColorFilter(0xffff9942); }
        badge.setContentDescription(heading); sheet.addView(badge, new LinearLayout.LayoutParams(dp(64), dp(64)));
        String value = body == null || body.trim().isEmpty() ? "Activity update" : body.trim();
        int split = value.indexOf(" · "); int skip = 3;
        if (split < 0) { split = value.indexOf('\n'); skip = 1; }
        if (split < 0) { int sentence = value.indexOf(". "); if (sentence >= 0 && sentence < 90) { split = sentence + 1; skip = 1; } }
        String headline = split > 0 ? value.substring(0, split).trim() : value;
        String detail = split > 0 ? value.substring(Math.min(value.length(), split + skip)).trim() : "";
        LinearLayout copy = new LinearLayout(context); copy.setOrientation(LinearLayout.VERTICAL); copy.setPadding(0, dp(18), 0, dp(4));
        TextView title = label(headline, 27, 0xfffff7f1, false); title.setTypeface(Typeface.create("serif", Typeface.NORMAL)); copy.addView(title);
        if (!detail.isEmpty()) { TextView subtitle = label(detail, 16, 0xffbcaaa1, false); subtitle.setPadding(0, dp(7), 0, 0); copy.addView(subtitle); }
        ScrollView scroll = new ScrollView(context) { @Override protected void onMeasure(int width, int height) { super.onMeasure(width, View.MeasureSpec.makeMeasureSpec(dp(160), View.MeasureSpec.AT_MOST)); } };
        scroll.addView(copy); sheet.addView(scroll, new LinearLayout.LayoutParams(-1, -2));
        for (int i = 0; i < actions.size(); i++) { Action item = actions.get(i); Button b = button(item.label, i == 0); b.setOnClickListener(v -> item.action.run()); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(52)); p.topMargin = dp(i == 0 ? 20 : 8); sheet.addView(b, p); }
    }
    void open() {
        if (identity == null || sheetAdded) return;
        sheet = new LinearLayout(context); sheet.setOrientation(LinearLayout.VERTICAL); sheet.setPadding(dp(24), dp(6), dp(24), dp(26)); GradientDrawable background = shape(0xff261f1c, 32); background.setStroke(dp(1), 0xff57453c); sheet.setBackground(background); render();
        int width = context.getResources().getDisplayMetrics().widthPixels; sheetParams.width = Math.max(dp(200), Math.min(dp(480), width - dp(16))); sheetParams.y = inset(false);
        try { windows.addView(sheet, sheetParams); sheetAdded = true; sheet.setAlpha(0f); sheet.setTranslationY(dp(20)); sheet.animate().alpha(1f).translationY(0).setDuration(220).start(); } catch (RuntimeException ignored) { sheet = null; }
    }
    void close() { if (sheetAdded) { sheet.animate().cancel(); windows.removeView(sheet); sheetAdded = false; sheet = null; } }
    boolean isOpen() { return sheetAdded; }
    void hide() { close(); identity = null; if (handleAdded) { windows.removeView(handle); handleAdded = false; } }
}
