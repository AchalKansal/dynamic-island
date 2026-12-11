package com.example.islandhub;

import android.Manifest;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final int INK = Color.rgb(25, 29, 43), MUTED = Color.rgb(94, 101, 119), ACCENT = Color.rgb(83, 69, 206);
    private SharedPreferences prefs;
    private TextView status, setupNote, appsCount, previewIsland, cameraNote;
    private Button power, overlayButton, accessButton;
    private FrameLayout preview;
    private SeekBar width, height, x, y;
    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density + .5f); }
    private int pxToDp(int n) { return Math.round(n / getResources().getDisplayMetrics().density); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state); prefs = getSharedPreferences("island", MODE_PRIVATE);
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(Color.rgb(246, 247, 251));
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(20), dp(24), dp(20), dp(32)); scroll.addView(root); setContentView(scroll);
        // The decor view/insets controller is not available until after content is attached.
        if (Build.VERSION.SDK_INT >= 30) {
            android.view.WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) controller.setSystemBarsAppearance(android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS, android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS);
        } else {
            getWindow().getDecorView().setSystemUiVisibility(getWindow().getDecorView().getSystemUiVisibility() | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
        if (Build.VERSION.SDK_INT >= 30) scroll.setOnApplyWindowInsetsListener((v, insets) -> { android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars()); scroll.setPadding(0, bars.top, 0, bars.bottom); return insets; });
        TextView eyebrow = text("DYNAMIC ISLAND", 12, ACCENT, true); eyebrow.setLetterSpacing(.12f); root.addView(eyebrow);
        TextView title = text("A little more at a glance.", 30, INK, true); title.setPadding(0, dp(6), 0, dp(8)); root.addView(title);
        root.addView(text("Keep the things you care about close, without opening an app.", 15, MUTED, false));

        LinearLayout main = card(root); status = text("", 17, INK, true); main.addView(status);
        setupNote = text("", 14, MUTED, false); setupNote.setPadding(0, dp(5), 0, dp(12)); main.addView(setupNote);
        power = button("", true); power.setOnClickListener(v -> { if (IslandService.running) { stopService(new Intent(this, IslandService.class)); power.postDelayed(this::updateStatus, 200); } else startIsland(false); }); main.addView(power);
        overlayButton = button("Allow display over apps", false); overlayButton.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())))); main.addView(overlayButton);
        accessButton = button("Allow music & app updates", false); accessButton.setOnClickListener(v -> new android.app.AlertDialog.Builder(this).setTitle("See music and app updates").setMessage("Dynamic Island can access notifications and media information, including potentially private content, even when the app is closed. It uses this information to show music and updates from apps you choose. It processes the information on your device and does not send it to us or share it. You can hide notification details and revoke access in Settings.").setPositiveButton("Continue to settings", (d,w) -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))).setNegativeButton("Not now", null).show()); main.addView(accessButton);

        LinearLayout appearance = card(root); section(appearance, "When should it appear?", "Choose what feels right for you.");
        RadioGroup modes = new RadioGroup(this); RadioButton activity = radio("Only when something is happening"); RadioButton always = radio("Always show a small island"); modes.addView(activity); modes.addView(always); appearance.addView(modes);
        if (prefs.getBoolean("always", false)) always.setChecked(true); else activity.setChecked(true);
        modes.setOnCheckedChangeListener((group, id) -> { prefs.edit().putBoolean("always", id == always.getId()).apply(); refresh(); });

        LinearLayout content = card(root); section(content, "What to show", "Choose the moments you want to see.");
        Switch music = toggle("Music and podcasts", prefs.getBoolean("music", true)); content.addView(music); music.setOnCheckedChangeListener((b, checked) -> { prefs.edit().putBoolean("music", checked).apply(); refresh(); });
        Switch charging = toggle("Charging", prefs.getBoolean("charging", true)); content.addView(charging); charging.setOnCheckedChangeListener((b, checked) -> { prefs.edit().putBoolean("charging", checked).apply(); refresh(); });
        appsCount = text("", 14, MUTED, false); appsCount.setPadding(0, dp(14), 0, dp(2)); content.addView(appsCount);
        Button choose = button("Choose apps", false); choose.setOnClickListener(v -> new android.app.AlertDialog.Builder(this).setTitle("Choose which apps appear").setMessage("Dynamic Island reads the names and identifiers of apps installed on this device to show you a list to choose from. This list stays on your device and is not sent to us. Your selections are saved on your device.").setPositiveButton("Continue", (d,w) -> chooseApps()).setNegativeButton("Not now", null).show()); content.addView(choose);
        Switch privateText = toggle("Hide notification details", prefs.getBoolean("private_notifications", true)); content.addView(privateText); privateText.setOnCheckedChangeListener((b, checked) -> { prefs.edit().putBoolean("private_notifications", checked).apply(); refresh(); });
        TextView privacy = text("When on, messages and other details stay private on the island.", 13, MUTED, false); privacy.setPadding(0, dp(2), 0, 0); content.addView(privacy);
        Button privacyInfo = button("Privacy policy", false); privacyInfo.setOnClickListener(v -> showPrivacyPolicy()); content.addView(privacyInfo);

        LinearLayout tryCard = card(root); section(tryCard, "Try your island", "See how it looks before you need it.");
        Button previewButton = button("Show charging preview", false); previewButton.setOnClickListener(v -> startIsland(true)); tryCard.addView(previewButton);
        Button timer = button("Start a 1-minute test timer", false); timer.setOnClickListener(v -> startAction(IslandService.ACTION_TIMER)); tryCard.addView(timer);
        Button cancel = button("Cancel test timer", false); cancel.setOnClickListener(v -> startAction(IslandService.ACTION_CANCEL_TIMER)); tryCard.addView(cancel);

        LinearLayout customize = card(root); section(customize, "Make it fit", "Adjust the island around your camera.");
        Button adjust = button("Adjust size & position", false); customize.addView(adjust);
        LinearLayout details = new LinearLayout(this); details.setOrientation(LinearLayout.VERTICAL); details.setVisibility(View.GONE); customize.addView(details);
        adjust.setOnClickListener(v -> { boolean open = details.getVisibility() != View.VISIBLE; details.setVisibility(open ? View.VISIBLE : View.GONE); adjust.setText(open ? "Hide adjustments" : "Adjust size & position"); });
        cameraNote = text("Move the sliders until the island fits your camera. The preview is approximate.", 14, MUTED, false); cameraNote.setPadding(0, dp(8), 0, dp(10)); details.addView(cameraNote);
        preview = new FrameLayout(this); preview.setBackground(shape(Color.rgb(228,231,239), 18)); details.addView(preview, new LinearLayout.LayoutParams(-1, dp(110)));
        previewIsland = text("", 12, INK, false); previewIsland.setBackground(shape(Color.rgb(15,16,20), 40)); preview.addView(previewIsland); preview.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob) -> updatePreview());
        width = slider(details, "Width", "width", 24, 160, 48); height = slider(details, "Height", "height", 12, 60, 28);
        x = slider(details, "Move left or right", "x", -150, 150, 0); y = slider(details, "Move down", "y", 4, 100, 4);
        Button detect = button("Find my camera", false); detect.setOnClickListener(v -> detectCutout()); details.addView(detect);
        updateStatus();
        if (!prefs.getBoolean("calibrated", false)) scroll.post(() -> { detectCutout(); prefs.edit().putBoolean("calibrated", true).apply(); });
    }
    private GradientDrawable shape(int color, int radius) { GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d; }
    private TextView text(String value, int size, int color, boolean bold) { TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color); if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t; }
    private LinearLayout card(LinearLayout root) { LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(18), dp(18), dp(18), dp(18)); c.setBackground(shape(Color.WHITE, 22)); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(16); root.addView(c,p); return c; }
    private void section(LinearLayout c, String title, String description) { c.addView(text(title, 19, INK, true)); TextView t = text(description, 14, MUTED, false); t.setPadding(0, dp(4), 0, dp(8)); c.addView(t); }
    private Button button(String title, boolean primary) { Button b = new Button(this); b.setText(title); b.setAllCaps(false); b.setTextSize(15); b.setTextColor(primary ? Color.WHITE : ACCENT); b.setTypeface(Typeface.DEFAULT, Typeface.BOLD); b.setBackground(shape(primary ? ACCENT : Color.rgb(241,240,252), 14)); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(48)); p.topMargin = dp(8); b.setLayoutParams(p); return b; }
    private RadioButton radio(String label) { RadioButton r = new RadioButton(this); r.setId(View.generateViewId()); r.setText(label); r.setTextColor(INK); r.setTextSize(15); r.setPadding(0, dp(4), 0, dp(4)); return r; }
    private Switch toggle(String label, boolean checked) { Switch s = new Switch(this); s.setText(label); s.setTextColor(INK); s.setTextSize(15); s.setPadding(0, dp(12), 0, dp(8)); s.setChecked(checked); return s; }
    private boolean hasAccess() { String enabled = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners"); return enabled != null && enabled.contains(new ComponentName(this, ActivityListener.class).flattenToString()); }
    private void updateStatus() {
        boolean overlay = Settings.canDrawOverlays(this), active = IslandService.running;
        status.setText(active ? "Your island is on" : "Your island is off"); setupNote.setText(!overlay ? "First, allow the island to appear over other apps." : active ? "It will appear based on your choices below." : "Turn it on when you’re ready.");
        power.setText(active ? "Turn off island" : "Turn on island"); overlayButton.setVisibility(overlay ? View.GONE : View.VISIBLE); accessButton.setVisibility(hasAccess() ? View.GONE : View.VISIBLE);
        int count = prefs.getStringSet("notification_apps", Collections.emptySet()).size(); appsCount.setText(count == 0 ? "No apps selected yet" : count + (count == 1 ? " app selected" : " apps selected"));
    }
    private void chooseApps() {
        List<ResolveInfo> apps = getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        Collections.sort(apps, (a,b) -> a.loadLabel(getPackageManager()).toString().compareToIgnoreCase(b.loadLabel(getPackageManager()).toString()));
        ArrayList<String> names = new ArrayList<>(), packages = new ArrayList<>();
        for (ResolveInfo a : apps) { String pkg = a.activityInfo.packageName; if (!pkg.equals(getPackageName()) && !packages.contains(pkg)) { names.add(a.loadLabel(getPackageManager()).toString()); packages.add(pkg); } }
        Set<String> selected = new HashSet<>(prefs.getStringSet("notification_apps", Collections.emptySet())); boolean[] checked = new boolean[packages.size()]; for (int i=0; i<checked.length; i++) checked[i] = selected.contains(packages.get(i));
        new android.app.AlertDialog.Builder(this).setTitle("Choose apps to show").setMultiChoiceItems(names.toArray(new String[0]), checked, (d,i,on) -> { if (on) selected.add(packages.get(i)); else selected.remove(packages.get(i)); }).setPositiveButton("Save", (d,w) -> { prefs.edit().putStringSet("notification_apps", new HashSet<>(selected)).apply(); refresh(); updateStatus(); }).setNegativeButton("Cancel", null).show();
    }
    private void showPrivacyPolicy() {
        try (java.io.InputStream input = getAssets().open("privacy_policy.html"); java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096]; int count; while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            CharSequence policy = android.text.Html.fromHtml(output.toString("UTF-8"), android.text.Html.FROM_HTML_MODE_LEGACY);
            android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this).setMessage(policy).setPositiveButton("Done", null).create();
            dialog.setOnShowListener(d -> { TextView message = dialog.findViewById(android.R.id.message); if (message != null) { message.setTextIsSelectable(true); message.setMovementMethod(android.text.method.LinkMovementMethod.getInstance()); } }); dialog.show();
        } catch (java.io.IOException e) { new android.app.AlertDialog.Builder(this).setTitle("Privacy policy unavailable").setMessage("Contact offlinecoders@gmail.com for a copy of the privacy policy.").setPositiveButton("Done", null).show(); }
    }
    private SeekBar slider(LinearLayout root, String title, String key, int min, int max, int fallback) {
        TextView caption = text(title, 14, INK, false); caption.setPadding(0, dp(12), 0, 0); root.addView(caption); SeekBar bar = new SeekBar(this); bar.setContentDescription(title); bar.setMax(max-min); bar.setProgress(Math.max(min, Math.min(max, prefs.getInt(key, fallback)))-min); root.addView(bar);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { public void onProgressChanged(SeekBar s, int progress, boolean user) { if (user) { prefs.edit().putInt(key, progress+min).apply(); updatePreview(); refresh(); } } public void onStartTrackingTouch(SeekBar s) {} public void onStopTrackingTouch(SeekBar s) {} }); return bar;
    }
    private void updatePreview() { if (preview.getWidth() == 0) return; float ratio = (float)preview.getWidth() / getResources().getDisplayMetrics().widthPixels; int w = Math.max(1,(int)(dp(prefs.getInt("width",48))*ratio)), h = Math.max(1,(int)(dp(prefs.getInt("height",28))*ratio)); FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(w,h,Gravity.TOP|Gravity.CENTER_HORIZONTAL); p.leftMargin = (int)(dp(prefs.getInt("x",0))*ratio); p.topMargin = (int)(dp(Math.max(4,prefs.getInt("y",4)))*ratio); previewIsland.setLayoutParams(p); }
    private void detectCutout() {
        if (Build.VERSION.SDK_INT < 28 || getWindow().getDecorView().getRootWindowInsets() == null || getWindow().getDecorView().getRootWindowInsets().getDisplayCutout() == null) { cameraNote.setText("We couldn’t find a camera cutout. You can adjust the island yourself."); return; }
        Rect top = null; for (Rect r : getWindow().getDecorView().getRootWindowInsets().getDisplayCutout().getBoundingRects()) if (r.top <= 0 && (top == null || r.width()*r.height() > top.width()*top.height())) top = r;
        if (top == null) { cameraNote.setText("We couldn’t find a top camera cutout. Adjust the island yourself."); return; }
        int screenWidth = getResources().getDisplayMetrics().widthPixels; int nw = Math.max(24, Math.min(160, pxToDp(top.width())+8)), nh = Math.max(12, Math.min(60, pxToDp(top.height())+4)); int nx = Math.max(-150,Math.min(150,pxToDp(top.centerX()-screenWidth/2))), ny = Math.max(4,Math.min(100,pxToDp(top.top)));
        prefs.edit().putInt("width",nw).putInt("height",nh).putInt("x",nx).putInt("y",ny).putInt("camera_width",pxToDp(top.width())).apply(); width.setProgress(nw-24); height.setProgress(nh-12); x.setProgress(nx+150); y.setProgress(ny-4); updatePreview(); refresh(); cameraNote.setText("Camera found. Fine-tune the fit if needed.");
    }
    private boolean startIsland(boolean sample) {
        if (!Settings.canDrawOverlays(this)) { new android.app.AlertDialog.Builder(this).setTitle("Let your island appear").setMessage("Allow Dynamic Island to display over other apps so you can see it while using your phone.").setPositiveButton("Open settings",(d,w) -> startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())))).setNegativeButton("Not now",null).show(); return false; }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        Intent intent = new Intent(this, IslandService.class); if (sample) intent.setAction(IslandService.ACTION_PREVIEW); startForegroundService(intent); power.postDelayed(this::updateStatus,200); return true;
    }
    private void startAction(String action) { if (!Settings.canDrawOverlays(this)) { startIsland(false); return; } startForegroundService(new Intent(this,IslandService.class).setAction(action)); power.postDelayed(this::updateStatus,200); }
    private void refresh() { sendBroadcast(new Intent(IslandService.ACTION_REFRESH).setPackage(getPackageName())); }
    @Override protected void onResume() { super.onResume(); if (status != null) { updateStatus(); refresh(); } }
}
