package com.nova.app;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;

import java.security.SecureRandom;

public class MainActivity extends Activity {
    private static final int AUDIO_PERMISSION_REQUEST = 1001;
    private PermissionRequest pendingAudioRequest;
    private WebView webView;
    private String sessionSecret;
    private int trustedPort = -1;
    private boolean serverStarted = false;

    private String createSessionSecret() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.encodeToString(
            bytes,
            Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING
        );
    }

    private boolean isTrustedOrigin(Uri origin) {
        return serverStarted
            && origin != null
            && "http".equalsIgnoreCase(origin.getScheme())
            && "127.0.0.1".equals(origin.getHost())
            && origin.getPort() == trustedPort;
    }

    private boolean isTrustedUrl(Uri url) {
        return isTrustedOrigin(url);
    }

    private boolean isTrustedAudioRequest(PermissionRequest request) {
        if (request == null) return false;
        String[] resources = request.getResources();

        return isTrustedOrigin(request.getOrigin())
            && resources != null
            && resources.length == 1
            && PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(resources[0]);
    }

    private class SessionBridge {
        @JavascriptInterface
        public String getSessionToken() {
            return serverStarted && sessionSecret != null ? sessionSecret : "";
        }
    }

    private void configureWebView(WebView view) {
        WebSettings settings = view.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        WebView.setWebContentsDebuggingEnabled(false);

        view.addJavascriptInterface(new SessionBridge(), "NOVA_ANDROID");
        view.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView currentView, WebResourceRequest request) {
                return !isTrustedUrl(request.getUrl());
            }

            @Override
            @SuppressWarnings("deprecation")
            public boolean shouldOverrideUrlLoading(WebView currentView, String url) {
                return !isTrustedUrl(Uri.parse(url));
            }
        });

        view.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(PermissionRequest request) {
                runOnUiThread(() -> {
                    if (!isTrustedAudioRequest(request)) {
                        request.deny();
                        return;
                    }

                    if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                            == PackageManager.PERMISSION_GRANTED) {
                        request.grant(new String[]{
                            PermissionRequest.RESOURCE_AUDIO_CAPTURE
                        });
                    } else {
                        if (pendingAudioRequest != null) {
                            pendingAudioRequest.deny();
                        }
                        pendingAudioRequest = request;
                        requestPermissions(
                            new String[]{Manifest.permission.RECORD_AUDIO},
                            AUDIO_PERMISSION_REQUEST
                        );
                    }
                });
            }

            @Override
            public void onPermissionRequestCanceled(PermissionRequest request) {
                if (pendingAudioRequest == request) {
                    pendingAudioRequest = null;
                }
            }
        });
    }

    private void showStartupError(WebView view) {
        String errorPage = "<!doctype html><html lang='fa' dir='rtl'><meta charset='utf-8'>"
            + "<meta name='viewport' content='width=device-width, initial-scale=1'>"
            + "<title>NOVA</title><body style='font-family:sans-serif;padding:24px'>"
            + "<h2>NOVA شروع نشد</h2>"
            + "<p>سرور داخلی امن NOVA راه‌اندازی نشد. به listener دیگری متصل نشدیم.</p>"
            + "<p>برنامه را ببندید و دوباره اجرا کنید.</p></body></html>";
        view.loadDataWithBaseURL("about:blank", errorPage, "text/html", "UTF-8", null);
        setContentView(view);
    }

    private void stopPythonServerQuietly() {
        try {
            if (Python.isStarted()) {
                Python.getInstance()
                    .getModule("android_bootstrap")
                    .callAttr("stop");
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        webView = new WebView(this);
        sessionSecret = createSessionSecret();

        try {
            if (!Python.isStarted()) {
                Python.start(new AndroidPlatform(this));
            }

            trustedPort = Python.getInstance()
                .getModule("android_bootstrap")
                .callAttr(
                    "start",
                    getFilesDir().getAbsolutePath(),
                    sessionSecret
                )
                .toInt();

            if (trustedPort <= 0 || trustedPort > 65535) {
                throw new IllegalStateException("NOVA returned an invalid server port");
            }
            serverStarted = true;

            configureWebView(webView);
            setContentView(webView);
            final String trustedUrl = "http://127.0.0.1:" + trustedPort;
            webView.postDelayed(() -> webView.loadUrl(trustedUrl), 500);
        } catch (Exception error) {
            android.util.Log.e("NOVA_STARTUP",
                "Startup failed: " + error.getClass().getName()
                + ": " + String.valueOf(error.getMessage()), error);
            serverStarted = false;
            trustedPort = -1;
            sessionSecret = null;
            stopPythonServerQuietly();
            showStartupError(webView);
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == AUDIO_PERMISSION_REQUEST) {
            PermissionRequest request = pendingAudioRequest;
            pendingAudioRequest = null;

            if (request == null) return;

            if (serverStarted
                    && grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED
                    && isTrustedAudioRequest(request)) {
                request.grant(new String[]{
                    PermissionRequest.RESOURCE_AUDIO_CAPTURE
                });
            } else {
                request.deny();
            }
        }
    }

    @Override
    protected void onDestroy() {
        serverStarted = false;
        trustedPort = -1;
        sessionSecret = null;

        if (pendingAudioRequest != null) {
            pendingAudioRequest.deny();
            pendingAudioRequest = null;
        }

        stopPythonServerQuietly();
        if (webView != null) {
            webView.removeJavascriptInterface("NOVA_ANDROID");
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
