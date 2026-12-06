package com.example.islandhub;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.content.Intent;
import android.app.Notification;
import java.util.Set;
import java.util.Collections;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.os.Build;

/** Grants access to active media sessions after the user enables notification access. */
public class ActivityListener extends NotificationListenerService {
    private final BroadcastReceiver sync = new BroadcastReceiver() { @Override public void onReceive(Context c, Intent i) { syncActive(); } };
    // Before API 33, the signature permission restricts the receiver to this app.
    @android.annotation.SuppressLint("UnspecifiedRegisterReceiverFlag")
    @Override public void onCreate() { super.onCreate(); IntentFilter f = new IntentFilter("com.example.islandhub.SYNC"); if (Build.VERSION.SDK_INT >= 33) registerReceiver(sync, f, Context.RECEIVER_NOT_EXPORTED); else registerReceiver(sync, f, getPackageName() + ".INTERNAL", null); }
    @Override public void onDestroy() { unregisterReceiver(sync); super.onDestroy(); }
    private void syncActive() { try { StatusBarNotification[] notifications = getActiveNotifications(); if (notifications != null) for (StatusBarNotification n : notifications) onNotificationPosted(n); } catch (RuntimeException ignored) { } }
    @Override public void onListenerConnected() { syncActive(); }
    @Override public void onListenerDisconnected() { sendBroadcast(new Intent(IslandService.ACTION_REFRESH).setPackage(getPackageName())); }
    @Override public void onNotificationPosted(StatusBarNotification notification) {
        Set<String> selected = getSharedPreferences("island", MODE_PRIVATE).getStringSet("notification_apps", Collections.emptySet());
        if (!selected.contains(notification.getPackageName()) || notification.getPackageName().equals(getPackageName())) return;
        if ((notification.getNotification().flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
        if (Notification.CATEGORY_TRANSPORT.equals(notification.getNotification().category) || notification.getNotification().extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) return;
        CharSequence title = notification.getNotification().extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence content = notification.getNotification().extras.getCharSequence(Notification.EXTRA_TEXT);
        CharSequence bigText = notification.getNotification().extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
        boolean ongoing = notification.isOngoing();
        boolean hidden = getSharedPreferences("island", MODE_PRIVATE).getBoolean("private_notifications", true);
        String text = hidden ? (ongoing ? "Ongoing activity" : "New notification") : (title == null ? "New notification" : title.toString());
        if (!hidden && content != null && content.length() > 0) text += " · " + content;
        int max = notification.getNotification().extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0), progress = notification.getNotification().extras.getInt(Notification.EXTRA_PROGRESS, 0);
        if (!hidden && max > 0 && !notification.getNotification().extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE)) text += " · " + Math.min(100, Math.max(0, progress * 100 / max)) + "%";
        String full = text;
        if (!hidden && bigText != null && bigText.length() > 0 && !bigText.toString().contentEquals(content == null ? "" : content)) full += "\n" + bigText;
        if (full.length() > 4096) full = full.substring(0, 4096);
        String appName; try { appName = getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(notification.getPackageName(), 0)).toString(); } catch (android.content.pm.PackageManager.NameNotFoundException e) { appName = "Activity"; }
        String summary = Notification.CATEGORY_NAVIGATION.equals(notification.getNotification().category) ? ActivitySummary.navigation(title == null ? null : title.toString(), content == null ? null : content.toString(), hidden) : ActivitySummary.compact(full, hidden);
        Intent event = new Intent(IslandService.ACTION_NOTIFICATION).setPackage(getPackageName()).putExtra("key", notification.getKey()).putExtra("text", text).putExtra("full_text", full).putExtra("summary", summary).putExtra("app_name", appName).putExtra("ongoing", ongoing).putExtra("package", notification.getPackageName());
        if (notification.getNotification().contentIntent != null) event.putExtra("open", notification.getNotification().contentIntent);
        sendBroadcast(event);
    }
    @Override public void onNotificationRemoved(StatusBarNotification notification) { sendBroadcast(new Intent(IslandService.ACTION_NOTIFICATION).setPackage(getPackageName()).putExtra("key", notification.getKey()).putExtra("removed", true)); }
}
