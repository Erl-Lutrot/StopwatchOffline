package com.example.stopwatchoffline;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;

public class MainActivity extends Activity {
    private static final int NOTIFICATION_PERMISSION_REQUEST = 100;
    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        requestNotificationPermissionIfNeeded();

        webView = new WebView(this);
        webView.setBackgroundColor(0xFF0A0A0A);
        webView.setVerticalScrollBarEnabled(false);
        webView.setHorizontalScrollBarEnabled(false);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);

        webView.addJavascriptInterface(new NativeBridge(), "Android");
        webView.loadUrl("file:///android_asset/index.html");
        setContentView(webView);

        // Recover the foreground service if Android recreated only the Activity.
        StopwatchService.ensureRunning(this);
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    NOTIFICATION_PERMISSION_REQUEST
            );
        }
    }

    private final class NativeBridge {
        @JavascriptInterface
        public String getStopwatchState() {
            return StopwatchStore.getStateJson(MainActivity.this);
        }

        @JavascriptInterface
        public void startStopwatch() {
            runOnUiThread(() -> StopwatchService.sendAction(MainActivity.this, StopwatchService.ACTION_START));
        }

        @JavascriptInterface
        public void stopStopwatch() {
            runOnUiThread(() -> StopwatchService.sendAction(MainActivity.this, StopwatchService.ACTION_STOP));
        }

        @JavascriptInterface
        public void resetStopwatch() {
            runOnUiThread(() -> StopwatchService.sendAction(MainActivity.this, StopwatchService.ACTION_RESET));
        }

        @JavascriptInterface
        public void addLap() {
            runOnUiThread(() -> StopwatchService.sendAction(MainActivity.this, StopwatchService.ACTION_LAP));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        StopwatchService.ensureRunning(this);
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.removeJavascriptInterface("Android");
            webView.destroy();
        }
        super.onDestroy();
    }
}
