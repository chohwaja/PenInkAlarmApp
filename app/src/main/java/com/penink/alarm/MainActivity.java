package com.penink.alarm;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.webkit.WebViewAssetLoader;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * 펜 잉크 알람 / 방문 열림 알람 - 웹앱(assets/index.html)을 앱 안에서 실행합니다.
 *  - https://appassets.androidplatform.net 주소로 열어 카메라 사용 가능
 *  - 카메라 권한은 Android 기본 허용 창으로 요청
 *  - 진동, 화면 켜짐 유지는 앱이 직접 처리 (AndroidBridge)
 *  - 실행할 때마다 GitHub Pages 의 최신 화면(pen_ink_alarm.html / door_alarm.html)을 받아 와 적용
 *    (인터넷이 안 되면 마지막으로 받은 화면, 그것도 없으면 앱에 들어 있는 화면 사용)
 */
public class MainActivity extends Activity {

    private static final int REQ_CAMERA = 1001;
    private static final int REQ_FILE = 1002;
    private static final String START_URL = "https://appassets.androidplatform.net/app/index.html";
    private static final String LATEST_FILE = "web_latest.html";

    private WebView webView;
    private PermissionRequest pendingWebPermission;
    private ValueCallback<Uri[]> fileCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final WebViewAssetLoader assetLoader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .addPathHandler("/app/", path -> serveApp())
                .build();

        webView = new WebView(this);
        webView.setBackgroundColor(Color.WHITE);
        setContentView(webView);

        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setDatabaseEnabled(true);
        ws.setMediaPlaybackRequiresUserGesture(false);   // 터치 없이 알람 소리 재생
        ws.setAllowFileAccess(false);
        ws.setAllowContentAccess(true);
        ws.setUserAgentString(ws.getUserAgentString() + " PenInkAlarmApp/1.0");

        webView.addJavascriptInterface(new Bridge(), "AndroidBridge");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return assetLoader.shouldInterceptRequest(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if ("appassets.androidplatform.net".equals(uri.getHost())) return false;
                try {   // 그 밖의 링크는 바깥 브라우저로
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                } catch (Exception ignored) { }
                return true;
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            // 웹페이지가 카메라를 요청하면 → 앱 카메라 권한 확인 후 허용
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                runOnUiThread(() -> {
                    boolean wantsCamera = false;
                    for (String r : request.getResources()) {
                        if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(r)) wantsCamera = true;
                    }
                    if (!wantsCamera) { request.deny(); return; }
                    if (hasCamera()) {
                        request.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});
                    } else {
                        pendingWebPermission = request;
                        requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA);
                    }
                });
            }

            // '내 소리 파일' 선택
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                try {
                    Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.setType("audio/*");
                    startActivityForResult(Intent.createChooser(i, "알람 소리 파일 선택"), REQ_FILE);
                } catch (Exception e) {
                    fileCallback = null;
                    return false;
                }
                return true;
            }
        });

        // 처음 실행 시 카메라 권한을 미리 요청
        if (!hasCamera()) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA);
        }
        loadWithUpdate();
    }

    /** 최신 화면을 받아 본 뒤(최대 몇 초) 화면을 엶 */
    private void loadWithUpdate() {
        final String url = BuildConfig.WEB_URL;
        if (url == null || url.isEmpty()) { webView.loadUrl(START_URL); return; }
        new Thread(() -> {
            final boolean updated = fetchLatest(url);
            runOnUiThread(() -> {
                if (webView == null) return;
                webView.loadUrl(START_URL);
                if (updated) Toast.makeText(this, "최신 버전 화면을 적용했습니다.", Toast.LENGTH_SHORT).show();
            });
        }).start();
    }

    /** 저장된 최신 화면 → 없으면 앱에 들어 있는 화면 */
    private WebResourceResponse serveApp() {
        try {
            File f = new File(getFilesDir(), LATEST_FILE);
            InputStream in = f.exists() ? new FileInputStream(f) : getAssets().open("index.html");
            return new WebResourceResponse("text/html", "utf-8", in);
        } catch (IOException e) {
            return null;
        }
    }

    /** GitHub Pages 에서 최신 화면을 받아 저장. 내용이 바뀌었으면 true */
    private boolean fetchLatest(String url) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url + "?t=" + System.currentTimeMillis()).openConnection();
            c.setConnectTimeout(4000);
            c.setReadTimeout(6000);
            c.setUseCaches(false);
            c.setRequestProperty("Cache-Control", "no-cache");
            if (c.getResponseCode() != 200) return false;
            byte[] data;
            try (InputStream in = c.getInputStream()) { data = readAll(in); }
            String head = new String(data, 0, Math.min(data.length, 300), StandardCharsets.UTF_8).toLowerCase();
            if (data.length < 2000 || !head.contains("<!doctype html")) return false;   // 이상한 응답은 무시
            File f = new File(getFilesDir(), LATEST_FILE);
            if (f.exists()) {
                try (InputStream old = new FileInputStream(f)) {
                    if (Arrays.equals(readAll(old), data)) return false;              // 변경 없음
                }
            }
            File tmp = new File(getFilesDir(), LATEST_FILE + ".tmp");
            try (FileOutputStream o = new FileOutputStream(tmp)) { o.write(data); }
            return tmp.renameTo(f);
        } catch (Exception e) {
            return false;                                                             // 인터넷 없음 등
        } finally {
            if (c != null) c.disconnect();
        }
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] b = new byte[16384];
        int n;
        while ((n = in.read(b)) > 0) bo.write(b, 0, n);
        return bo.toByteArray();
    }

    private boolean hasCamera() {
        return checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode != REQ_CAMERA) return;
        boolean ok = results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED;
        if (pendingWebPermission != null) {
            if (ok) pendingWebPermission.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});
            else pendingWebPermission.deny();
            pendingWebPermission = null;
        } else if (ok) {
            webView.reload();   // 권한을 받은 뒤 다시 시작
        }
        if (!ok) {
            Toast.makeText(this, "카메라 권한이 필요합니다.\n설정 → 애플리케이션 → " + getString(R.string.app_name)
                    + " → 권한 → 카메라", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_FILE || fileCallback == null) return;
        Uri[] result = null;
        if (resultCode == RESULT_OK && data != null && data.getData() != null) {
            result = new Uri[]{data.getData()};
        }
        fileCallback.onReceiveValue(result);
        fileCallback = null;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) webView.onResume();
    }

    @Override
    protected void onPause() {
        if (webView != null) webView.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    /** 웹페이지에서 window.AndroidBridge 로 부르는 기능 */
    private class Bridge {
        @JavascriptInterface
        public void vibrate() {
            Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (v == null || !v.hasVibrator()) return;
            long[] pattern = {0, 400, 150, 400, 150, 600};
            if (Build.VERSION.SDK_INT >= 26) {
                v.vibrate(VibrationEffect.createWaveform(pattern, -1));
            } else {
                v.vibrate(pattern, -1);
            }
        }

        @JavascriptInterface
        public void keepScreenOn(final boolean on) {
            runOnUiThread(() -> {
                if (on) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            });
        }
    }
}
