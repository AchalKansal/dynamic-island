package com.example.islandhub;

import android.animation.ValueAnimator;
import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import java.util.*;

public class IslandService extends Service {
    static boolean running;
    static final String ACTION_REFRESH = "com.example.islandhub.REFRESH", ACTION_PREVIEW = "com.example.islandhub.PREVIEW", ACTION_TIMER = "com.example.islandhub.TIMER", ACTION_CANCEL_TIMER = "com.example.islandhub.CANCEL_TIMER", ACTION_NOTIFICATION = "com.example.islandhub.NOTIFICATION";
    private static final class ActivityEntry {
        final String label, summary, full; final PendingIntent open; final android.graphics.drawable.Drawable icon;
        ActivityEntry(Intent i, android.content.pm.PackageManager pm) { label = i.getStringExtra("app_name"); summary = i.getStringExtra("summary"); full = i.getStringExtra("full_text") == null ? i.getStringExtra("text") : i.getStringExtra("full_text"); String source = i.getStringExtra("package"); android.graphics.drawable.Drawable found = null; if (source != null) try { found = pm.getApplicationIcon(source); } catch (android.content.pm.PackageManager.NameNotFoundException ignored) { } icon = found; open = Build.VERSION.SDK_INT >= 33 ? i.getParcelableExtra("open", PendingIntent.class) : i.getParcelableExtra("open"); }
    }
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final LinkedHashMap<String, ActivityEntry> ongoing = new LinkedHashMap<>();
    private final Countdown timer = new Countdown();
    private final Runnable tick = new Runnable() { @Override public void run() { updateTimer(); updateMedia(); render(); handler.postDelayed(this, 1000); } };
    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() { @Override public void onReceive(Context c, Intent i) {
        int state = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1); boolean next = state == BatteryManager.BATTERY_STATUS_CHARGING || state == BatteryManager.BATTERY_STATUS_FULL;
        int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0), scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100); percent = scale > 0 ? level * 100 / scale : 0;
        if (batteryKnown && next && !charging && prefs().getBoolean("charging", true)) { message = "Charging"; messageUntil = SystemClock.elapsedRealtime() + 3500; }
        batteryKnown = true; charging = next; render();
    } };
    private final BroadcastReceiver receiver = new BroadcastReceiver() { @Override public void onReceive(Context c, Intent i) {
        if (ACTION_NOTIFICATION.equals(i.getAction())) {
            String key = i.getStringExtra("key"); if (key == null) return;
            if (i.getBooleanExtra("removed", false)) ongoing.remove(key);
            else if (i.getBooleanExtra("ongoing", false)) { ongoing.remove(key); ongoing.put(key, new ActivityEntry(i, getPackageManager())); }
            else if (!timer.active() && ongoing.isEmpty()) { message = i.getStringExtra("text"); messageUntil = SystemClock.elapsedRealtime() + 3500; }
        } else if (ACTION_REFRESH.equals(i.getAction())) { ongoing.clear(); message = null; messageUntil = 0; sendBroadcast(new Intent("com.example.islandhub.SYNC").setPackage(getPackageName())); }
        render();
    } };
    private WindowManager windows;
    private WindowManager.LayoutParams params;
    private IslandContent island;
    private ActivitySheet sheet;
    private boolean added, batteryKnown, charging, musicEngaged;
    private int percent;
    private String message, currentIdentity = "", activeKey;
    private long messageUntil;
    private MediaController media;
    private String mediaPackage;
    private ValueAnimator widthAnimator;

    private android.content.SharedPreferences prefs() { return getSharedPreferences("island", MODE_PRIVATE); }
    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    @android.annotation.SuppressLint("UnspecifiedRegisterReceiverFlag")
    @Override public void onCreate() {
        super.onCreate(); running = true;
        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel("island", "Island service", NotificationManager.IMPORTANCE_LOW));
        manager.createNotificationChannel(new NotificationChannel("timer_alerts", "Timer alerts", NotificationManager.IMPORTANCE_DEFAULT));
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        startForeground(1, new Notification.Builder(this, "island").setSmallIcon(android.R.drawable.ic_lock_idle_charging).setContentTitle("Dynamic Island is active").setContentText("Tap to adjust or disable the island").setContentIntent(open).setOngoing(true).build());
        windows = (WindowManager)getSystemService(WINDOW_SERVICE); sheet = new ActivitySheet(this, windows);
        island = new IslandContent(this); island.setContentDescription("Open activity details"); island.setOnClickListener(v -> sheet.open());
        GradientDrawable bg = new GradientDrawable(); bg.setColor(0xff171210); bg.setCornerRadius(dp(40)); bg.setStroke(dp(1), 0xff8a5a42); island.setBackground(bg);
        params = new WindowManager.LayoutParams(dp(48), dp(28), WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL; if (Build.VERSION.SDK_INT >= 28) params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES; if (Build.VERSION.SDK_INT >= 30) params.setFitInsetsTypes(0);
        registerReceiver(batteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        IntentFilter filter = new IntentFilter(); filter.addAction(ACTION_REFRESH); filter.addAction(ACTION_PREVIEW); filter.addAction(ACTION_NOTIFICATION);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED); else registerReceiver(receiver, filter, getPackageName() + ".INTERNAL", null);
        handler.post(tick);
    }
    private void updateTimer() { if (timer.consumeFinished(SystemClock.elapsedRealtime())) { getSystemService(NotificationManager.class).notify(2, new Notification.Builder(this, "timer_alerts").setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle("Timer finished").setAutoCancel(true).build()); message = "Timer finished"; messageUntil = SystemClock.elapsedRealtime() + 4000; } }
    private void updateMedia() {
        MediaController playing = null, paused = null;
        try {
            MediaSessionManager manager = (MediaSessionManager)getSystemService(MEDIA_SESSION_SERVICE);
            for (MediaController c : manager.getActiveSessions(new ComponentName(this, ActivityListener.class))) {
                PlaybackState s = c.getPlaybackState(); if (s == null) continue;
                if (s.getState() == PlaybackState.STATE_PLAYING) { playing = c; break; }
                if (s.getState() == PlaybackState.STATE_PAUSED && c.getPackageName().equals(mediaPackage)) paused = c;
            }
        } catch (SecurityException ignored) { }
        if (playing != null) { media = playing; mediaPackage = playing.getPackageName(); musicEngaged = true; }
        else if (paused != null && musicEngaged) media = paused;
        else { media = null; mediaPackage = null; musicEngaged = false; }
    }
    private String timerText() { long seconds = (timer.remaining(SystemClock.elapsedRealtime()) + 999) / 1000; return String.format(Locale.getDefault(), "%02d:%02d", seconds / 60, seconds % 60); }
    private String mediaTitle() { MediaMetadata m = media == null ? null : media.getMetadata(); CharSequence t = m == null ? null : m.getText(MediaMetadata.METADATA_KEY_TITLE); return t == null || t.length() == 0 ? "Playing audio" : t.toString(); }
    private void mediaToggle() { if (media == null) return; PlaybackState s = media.getPlaybackState(); if (s != null && s.getState() == PlaybackState.STATE_PLAYING) media.getTransportControls().pause(); else media.getTransportControls().play(); }
    private void render() {
        if (island == null || !Settings.canDrawOverlays(this)) { hide(); return; }
        String id = "", heading = "", body = ""; android.graphics.drawable.Drawable sheetIcon = null; int targetWidth = prefs().getInt("width",48); List<ActivitySheet.Action> actions = new ArrayList<>();
        if (timer.active()) {
            id = "timer"; heading = "Timer"; body = timerText() + (timer.paused() ? " · Paused" : " · Remaining"); island.setSummary(R.drawable.ic_activity_timer, timerText()); targetWidth = activeWidth();
            actions.add(new ActivitySheet.Action(timer.paused() ? "Resume" : "Pause", () -> { if (timer.paused()) timer.resume(SystemClock.elapsedRealtime()); else timer.pause(SystemClock.elapsedRealtime()); render(); }));
            actions.add(new ActivitySheet.Action("Cancel timer", () -> { timer.cancel(); render(); }));
        } else if (!ongoing.isEmpty()) {
            for (String key : ongoing.keySet()) activeKey = key; ActivityEntry entry = ongoing.get(activeKey); id = "activity:" + activeKey; heading = entry.label == null ? "Activity" : entry.label; body = entry.full == null ? "Activity update" : entry.full; sheetIcon = entry.icon; island.setLiveSummary(heading, entry.summary, entry.icon); targetWidth = activeWidth();
            if (entry.open != null) actions.add(new ActivitySheet.Action("Open app", () -> { ActivityEntry current = ongoing.get(activeKey); if (current != null && current.open != null) try { current.open.send(); } catch (PendingIntent.CanceledException ignored) { } }));
        } else if (media != null && musicEngaged && prefs().getBoolean("music", true)) {
            id = "music:" + mediaPackage; heading = "Now playing"; body = mediaTitle(); island.setSummary(R.drawable.ic_activity_music, body); targetWidth = activeWidth();
            PlaybackState s = media.getPlaybackState(); boolean isPlaying = s != null && s.getState() == PlaybackState.STATE_PLAYING;
            actions.add(new ActivitySheet.Action(isPlaying ? "Pause" : "Play", this::mediaToggle));
            if (s != null && (s.getActions() & PlaybackState.ACTION_SKIP_TO_NEXT) != 0) actions.add(new ActivitySheet.Action("Next track", () -> { if (media != null) media.getTransportControls().skipToNext(); }));
        } else if (message != null && (SystemClock.elapsedRealtime() < messageUntil || ("charging".equals(currentIdentity) && sheet.isOpen()))) {
            boolean isCharging = "Charging".equals(message); id = isCharging ? "charging" : "message"; heading = isCharging ? "Charging" : "Activity"; body = isCharging ? "Charging · " + percent + "% battery" : message; island.setSummary(isCharging ? R.drawable.ic_activity_charging : R.drawable.ic_activity_live, isCharging ? percent + "%" : message); targetWidth = activeWidth();
        } else if (prefs().getBoolean("always", false)) { island.clear(); }
        else { hide(); return; }
        if (!id.equals(currentIdentity)) { sheet.close(); currentIdentity = id; }
        params.x = dp(prefs().getInt("x",0)); params.y = dp(Math.max(4,prefs().getInt("y",4))); params.height = dp(id.isEmpty() ? prefs().getInt("height",28) : Math.max(36,prefs().getInt("height",28))); island.setCameraWidth(prefs().getInt("camera_width",32)+16);
        try {
            if (!added) { params.width = dp(targetWidth); windows.addView(island,params); added = true; island.setAlpha(0f); island.animate().alpha(1f).setDuration(180).start(); }
            else { windows.updateViewLayout(island,params); resize(targetWidth); }
            if (id.isEmpty()) sheet.hide(); else sheet.setContent(id, heading, body, sheetIcon, actions, params.x, params.y + params.height);
        } catch (RuntimeException e) { hide(); stopSelf(); }
    }
    private int activeWidth() { return Math.max(176, Math.min(240, prefs().getInt("camera_width", 32) + 136)); }
    private void resize(int target) {
        int dest = dp(target); if (params.width == dest || (widthAnimator != null && widthAnimator.isRunning())) return;
        int start = params.width; widthAnimator = ValueAnimator.ofInt(start,dest); widthAnimator.setDuration(220); widthAnimator.setInterpolator(new android.view.animation.DecelerateInterpolator()); widthAnimator.addUpdateListener(a -> { if (added) { params.width = (int)a.getAnimatedValue(); windows.updateViewLayout(island,params); } }); widthAnimator.start();
    }
    private void hide() { if (sheet != null) sheet.hide(); currentIdentity = ""; if (widthAnimator != null) widthAnimator.cancel(); if (added) { island.animate().cancel(); windows.removeView(island); added = false; } }
    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (i != null && ACTION_TIMER.equals(i.getAction())) timer.start(60000,SystemClock.elapsedRealtime());
        else if (i != null && ACTION_CANCEL_TIMER.equals(i.getAction())) timer.cancel();
        else if (i != null && ACTION_PREVIEW.equals(i.getAction())) { message = "Charging"; messageUntil = SystemClock.elapsedRealtime()+3500; }
        render(); sendBroadcast(new Intent("com.example.islandhub.SYNC").setPackage(getPackageName())); return START_NOT_STICKY;
    }
    @Override public void onDestroy() { running = false; handler.removeCallbacks(tick); unregisterReceiver(receiver); unregisterReceiver(batteryReceiver); hide(); super.onDestroy(); }
    @Override public IBinder onBind(Intent i) { return null; }
}
