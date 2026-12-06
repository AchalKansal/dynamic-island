package com.example.islandhub;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;

/** Debug-only bridge for synthetic notification lifecycle tests from adb. */
public final class DebugActivitySimulator extends BroadcastReceiver {
    private static MediaSession testSession;
    private static boolean playing;
    private static void updateState() {
        long actions = PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_SKIP_TO_NEXT;
        testSession.setPlaybackState(new PlaybackState.Builder().setActions(actions).setState(playing ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED, 0, playing ? 1f : 0f).build());
    }
    @Override public void onReceive(Context context, Intent input) {
        if ("charging".equals(input.getStringExtra("kind"))) { context.startForegroundService(new Intent(context, IslandService.class).setAction(IslandService.ACTION_PREVIEW)); return; }
        if ("music_start".equals(input.getStringExtra("kind"))) {
            if (testSession != null) testSession.release();
            testSession = new MediaSession(context, "Dynamic Island simulated music"); playing = true;
            testSession.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, "A sample song").build());
            testSession.setCallback(new MediaSession.Callback() {
                @Override public void onPlay() { playing = true; updateState(); }
                @Override public void onPause() { playing = false; updateState(); }
                @Override public void onSkipToNext() { testSession.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, "Next sample song").build()); }
            });
            updateState(); testSession.setActive(true); return;
        }
        if ("music_stop".equals(input.getStringExtra("kind"))) { if (testSession != null) { testSession.release(); testSession = null; } return; }
        Intent event = new Intent(IslandService.ACTION_NOTIFICATION).setPackage(context.getPackageName());
        if (input.getExtras() != null) event.putExtras(input.getExtras());
        context.sendBroadcast(event);
    }
}
