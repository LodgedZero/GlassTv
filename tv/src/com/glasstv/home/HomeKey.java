package com.glasstv.home;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ResolveInfo;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import java.util.HashSet;
import java.util.Set;

/** Sends the Home button to GlassTv. The TV's own home screen stays installed underneath. */
public final class HomeKey extends AccessibilityService {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Set<String> stockHomes = new HashSet<>();
    private final Runnable listenAgain = () -> filterKeys(true);
    private long windowStart, pausedUntil;
    private int redirects;
    private BroadcastReceiver volume;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        stockHomes.clear();
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        for (ResolveInfo i : getPackageManager().queryIntentActivities(home, 0)) stockHomes.add(i.activityInfo.name);
        filterKeys(true);
        if (volume == null) {
            // On this TV a key filter stops held volume from repeating, so step aside after each change.
            volume = new BroadcastReceiver() {
                @Override
                public void onReceive(Context c, Intent i) {
                    filterKeys(false);
                    handler.removeCallbacks(listenAgain);
                    handler.postDelayed(listenAgain, 4000);
                }
            };
            registerReceiver(volume, new IntentFilter("android.media.VOLUME_CHANGED_ACTION"));
        }
    }

    private void filterKeys(boolean on) {
        AccessibilityServiceInfo info = getServiceInfo();
        if (info == null) return;
        if (on) info.flags |= AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
        else info.flags &= ~AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
        setServiceInfo(info);
    }

    @Override
    protected boolean onKeyEvent(KeyEvent e) {
        if (e.getKeyCode() != KeyEvent.KEYCODE_HOME) return false;
        if (SystemClock.elapsedRealtime() < pausedUntil) return false;
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) open();
        return true;
    }

    /** Catches the times the TV opens its own home screen without the Home button. */
    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || e.getClassName() == null) return;
        if (!stockHomes.contains(e.getClassName().toString())) return;
        long now = SystemClock.elapsedRealtime();
        if (now < pausedUntil) return;
        if (now - windowStart > 15000) {
            windowStart = now;
            redirects = 0;
        }
        // If GlassTv keeps falling back to the old home screen, let the old one stay usable.
        if (++redirects > 4) pausedUntil = now + 120000;
        else open();
    }

    private void open() {
        try {
            startActivity(new Intent(this, Home.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (RuntimeException e) {
            pausedUntil = SystemClock.elapsedRealtime() + 120000;
        }
    }

    @Override
    public void onInterrupt() { }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(listenAgain);
        if (volume != null) unregisterReceiver(volume);
        volume = null;
        super.onDestroy();
    }
}
