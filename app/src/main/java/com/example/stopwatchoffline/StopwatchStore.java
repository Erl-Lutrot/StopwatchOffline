package com.example.stopwatchoffline;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Persistent source of truth for the stopwatch.
 *
 * elapsedRealtime() includes time spent with the screen off, so the stopwatch
 * stays accurate while the Activity/WebView is paused.
 */
public final class StopwatchStore {
    private static final String PREFS = "stopwatch_state";
    private static final String KEY_STATE = "state";
    private static final String KEY_ACCUMULATED_MS = "accumulated_ms";
    private static final String KEY_STARTED_REALTIME_MS = "started_realtime_ms";
    private static final String KEY_STARTED_WALL_MS = "started_wall_ms";
    private static final String KEY_LAPS = "laps";

    public static final String STATE_DEFAULT = "default";
    public static final String STATE_RUNNING = "running";
    public static final String STATE_STOPPED = "stopped";

    private StopwatchStore() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static synchronized boolean isRunning(Context context) {
        return STATE_RUNNING.equals(getState(context));
    }

    public static synchronized String getState(Context context) {
        return prefs(context).getString(KEY_STATE, STATE_DEFAULT);
    }

    public static synchronized void start(Context context) {
        if (isRunning(context)) {
            return;
        }

        prefs(context).edit()
                .putString(KEY_STATE, STATE_RUNNING)
                .putLong(KEY_STARTED_REALTIME_MS, SystemClock.elapsedRealtime())
                .putLong(KEY_STARTED_WALL_MS, System.currentTimeMillis())
                .apply();
    }

    public static synchronized void stop(Context context) {
        if (!isRunning(context)) {
            return;
        }

        long total = getElapsedMs(context);
        prefs(context).edit()
                .putString(KEY_STATE, STATE_STOPPED)
                .putLong(KEY_ACCUMULATED_MS, total)
                .remove(KEY_STARTED_REALTIME_MS)
                .remove(KEY_STARTED_WALL_MS)
                .apply();
    }

    public static synchronized void reset(Context context) {
        prefs(context).edit()
                .putString(KEY_STATE, STATE_DEFAULT)
                .putLong(KEY_ACCUMULATED_MS, 0L)
                .remove(KEY_STARTED_REALTIME_MS)
                .remove(KEY_STARTED_WALL_MS)
                .remove(KEY_LAPS)
                .apply();
    }

    public static synchronized long getElapsedMs(Context context) {
        SharedPreferences preferences = prefs(context);
        long accumulated = Math.max(0L, preferences.getLong(KEY_ACCUMULATED_MS, 0L));

        if (!STATE_RUNNING.equals(preferences.getString(KEY_STATE, STATE_DEFAULT))) {
            return accumulated;
        }

        long nowRealtime = SystemClock.elapsedRealtime();
        long startedRealtime = preferences.getLong(KEY_STARTED_REALTIME_MS, nowRealtime);
        long currentSegment = nowRealtime - startedRealtime;

        // elapsedRealtime() resets after a full device reboot. In that case,
        // fall back to wall-clock time so an already-running stopwatch remains
        // meaningful when the app is opened again.
        if (currentSegment < 0L) {
            long startedWall = preferences.getLong(KEY_STARTED_WALL_MS, System.currentTimeMillis());
            currentSegment = Math.max(0L, System.currentTimeMillis() - startedWall);
        }

        return accumulated + Math.max(0L, currentSegment);
    }

    public static synchronized void addLap(Context context) {
        if (!isRunning(context)) {
            return;
        }

        JSONArray laps = readLaps(context);
        laps.put(getElapsedMs(context));
        prefs(context).edit().putString(KEY_LAPS, laps.toString()).apply();
    }

    public static synchronized long getCurrentLapMs(Context context) {
        long total = getElapsedMs(context);
        JSONArray laps = readLaps(context);
        if (laps.length() == 0) {
            return total;
        }
        long lastLapMark = laps.optLong(laps.length() - 1, 0L);
        return Math.max(0L, total - lastLapMark);
    }

    public static synchronized String getStateJson(Context context) {
        long elapsed = getElapsedMs(context);
        JSONArray storedLaps = readLaps(context);
        JSONArray outputLaps = new JSONArray();

        // UI lists newest lap first, matching the original Base44 version.
        for (int index = storedLaps.length() - 1; index >= 0; index--) {
            long mark = storedLaps.optLong(index, 0L);
            JSONObject lap = new JSONObject();
            try {
                lap.put("number", index + 1);
                lap.put("liveAtCreation", mark);
            } catch (JSONException ignored) {
                // JSONObject backed by primitive values should not fail.
            }
            outputLaps.put(lap);
        }

        JSONObject result = new JSONObject();
        try {
            result.put("state", getState(context));
            result.put("elapsed", elapsed);
            result.put("currentLap", getCurrentLapMs(context));
            result.put("laps", outputLaps);
        } catch (JSONException ignored) {
            // JSONObject backed by primitive values should not fail.
        }
        return result.toString();
    }

    private static JSONArray readLaps(Context context) {
        String raw = prefs(context).getString(KEY_LAPS, "[]");
        try {
            return new JSONArray(raw == null ? "[]" : raw);
        } catch (JSONException ignored) {
            return new JSONArray();
        }
    }
}
