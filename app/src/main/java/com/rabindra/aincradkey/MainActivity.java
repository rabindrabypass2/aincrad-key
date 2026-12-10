package com.rabindra.aincradkey;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.webkit.WebSettingsCompat;
import androidx.webkit.WebViewFeature;

import java.util.Collections;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String TARGET_URL = "https://aincradmod.com/getkey";
    private static final String CHROME_MOBILE_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/131.0.6778.135 Mobile Safari/537.36";

    private static final String WEBDRIVER_SPOOF_JS =
            "(function(){try{Object.defineProperty(navigator,'webdriver',{get:function(){return false;},configurable:true});}catch(e){}})();";

    private static final String BOOKMARKLET_LOADER =
            "(()=>{var s=document.createElement('script');" +
            "s.src='https://aincrad-key.rabindradasx2x.workers.dev/?host='+encodeURIComponent(location.hostname);" +
            "(document.head||document.documentElement).appendChild(s);})();";

    private WebView webView;
    private Button btnReload;
    private Button btnBookmark;
    private TextView tvStatus;
    private ProgressBar progressBar;
    private boolean mainFrameError = false;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable pendingInjectRunnable;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        btnReload = findViewById(R.id.btn_reload);
        btnBookmark = findViewById(R.id.btn_bookmark);
        tvStatus = findViewById(R.id.tv_status);
        progressBar = findViewById(R.id.progress_bar);
        webView = findViewById(R.id.webview);

        webView.setBackgroundColor(Color.WHITE);

        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        cookieManager.setAcceptThirdPartyCookies(webView, true);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setSupportZoom(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setAllowContentAccess(true);
        settings.setAllowFileAccess(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setSupportMultipleWindows(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        settings.setUserAgentString(CHROME_MOBILE_UA);

        if (WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)) {
            WebSettingsCompat.setRequestedWithHeaderOriginAllowList(settings, Collections.emptySet());
        }

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, android.os.Message resultMsg) {
                if (resultMsg == null || view == null) return false;
                final WebView tempWebView = new WebView(view.getContext());
                final boolean[] handled = new boolean[]{false};
                tempWebView.setWebViewClient(new WebViewClient() {
                    private void routeOnce(String u) {
                        if (handled[0] || u == null || u.isEmpty() || "about:blank".equals(u)) return;
                        handled[0] = true;
                        handlePopupUrl(u);
                        tempWebView.stopLoading();
                        tempWebView.destroy();
                    }

                    @Override
                    public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                        String u = req != null && req.getUrl() != null ? req.getUrl().toString() : "";
                        routeOnce(u);
                        return true;
                    }

                    @Override
                    public boolean shouldOverrideUrlLoading(WebView v, String u) {
                        routeOnce(u);
                        return true;
                    }

                    @Override
                    public void onPageStarted(WebView v, String u, Bitmap favicon) {
                        routeOnce(u);
                    }
                });
                WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
                transport.setWebView(tempWebView);
                resultMsg.sendToTarget();
                return true;
            }

            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (newProgress < 100) {
                    progressBar.setVisibility(View.VISIBLE);
                    progressBar.setProgress(newProgress);
                } else {
                    progressBar.setVisibility(View.GONE);
                }
            }

            @Override
            public boolean onJsAlert(WebView view, String url, String message, JsResult result) {
                result.confirm();
                return true;
            }

            @Override
            public boolean onJsConfirm(WebView view, String url, String message, JsResult result) {
                result.confirm();
                return true;
            }

            @Override
            public boolean onJsPrompt(WebView view, String url, String message, String defaultValue, JsPromptResult result) {
                result.confirm();
                return true;
            }
        });

        webView.setWebViewClient(new WebViewClient() {
            @SuppressLint("WebViewClientOnReceivedSslError")
            @Override
            public void onReceivedSslError(WebView view, SslErrorHandler sslHandler, SslError error) {
                sslHandler.proceed();
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request != null && request.getUrl() != null ? request.getUrl().toString() : "";
                return handleUrl(view, url);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleUrl(view, url);
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                cancelPendingInject();
                if (url != null && !"about:blank".equals(url)) {
                    mainFrameError = false;
                    setStatus("#FFA500", "Loading " + extractHost(url));
                }
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                super.onReceivedError(view, request, error);
                if (request != null && request.isForMainFrame()) {
                    mainFrameError = true;
                    cancelPendingInject();
                    String failing = request.getUrl() != null ? request.getUrl().toString() : "";
                    setStatus("#FF5252", "Error: " + extractHost(failing));
                }
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                progressBar.setVisibility(View.GONE);
                cancelPendingInject();
                if (url == null || "about:blank".equals(url) || mainFrameError) {
                    return;
                }
                String host = extractHost(url);
                if (isVplinkHost(host)) {
                    setStatus("#B0BEC5", "Loading " + host);
                    return;
                }
                setStatus("#00E676", host + " (2s...)");
                final String targetAtFinish = url;
                pendingInjectRunnable = () -> {
                    if (webView == null || mainFrameError) return;
                    String currentUrl = webView.getUrl();
                    if (currentUrl == null || !currentUrl.equals(targetAtFinish)) return;
                    view.evaluateJavascript(WEBDRIVER_SPOOF_JS, null);
                    runBookmarkScript(false);
                    setStatus("#00E676", extractHost(currentUrl));
                };
                handler.postDelayed(pendingInjectRunnable, 2000);
            }
        });

        btnReload.setOnClickListener(v -> {
            if (webView != null) {
                String current = webView.getUrl();
                if (current == null || current.isEmpty() || "about:blank".equals(current)) {
                    webView.loadUrl(TARGET_URL);
                } else {
                    webView.reload();
                }
            }
        });

        btnReload.setOnLongClickListener(v -> {
            if (webView != null) {
                setStatus("#FFA500", "Home...");
                webView.loadUrl(TARGET_URL);
                Toast.makeText(this, "Loading " + TARGET_URL, Toast.LENGTH_SHORT).show();
            }
            return true;
        });

        btnBookmark.setOnClickListener(v -> {
            runBookmarkScript(true);
            Toast.makeText(this, "Script executed", Toast.LENGTH_SHORT).show();
        });

        setStatus("#FFA500", "Loading...");
        webView.loadUrl(TARGET_URL);
    }

    private boolean isKnownRogueAdUrl(String url) {
        if (url == null) return false;
        String l = url.toLowerCase(Locale.ROOT);
        return l.contains("omg10.com") || l.contains("popads")
                || l.contains("adsterra") || l.contains("monetag")
                || l.contains("exoclick") || l.contains("hilltopads")
                || l.contains("propellerads") || l.contains("clickadu")
                || l.contains("trafficjunky");
    }

    private boolean handleUrl(WebView view, String url) {
        if (url == null || url.isEmpty()) {
            return true;
        }
        if (isKnownRogueAdUrl(url)) {
            return true;
        }
        String lower = url.toLowerCase(Locale.ROOT);
        if (lower.startsWith("https://t.me/") || lower.startsWith("http://t.me/") || lower.startsWith("tg://")) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                return true;
            } catch (Exception ignored) {
                return true;
            }
        }
        if (lower.startsWith("intent://")) {
            try {
                Intent intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);
                String fallbackUrl = intent.getStringExtra("browser_fallback_url");
                if (fallbackUrl != null && !fallbackUrl.isEmpty()) {
                    view.loadUrl(fallbackUrl);
                    return true;
                }
            } catch (Exception ignored) {}
            try {
                String raw = url.substring("intent://".length());
                int hashIdx = raw.indexOf("#Intent;");
                if (hashIdx != -1) {
                    raw = raw.substring(0, hashIdx);
                }
                String scheme = lower.contains("scheme=http;") ? "http" : "https";
                if (!raw.isEmpty()) {
                    view.loadUrl(scheme + "://" + raw);
                    return true;
                }
            } catch (Exception ignored) {}
            return true;
        }
        return !(lower.startsWith("http://") || lower.startsWith("https://"));
    }

    private void handlePopupUrl(String url) {
        if (webView == null || url == null || url.isEmpty()) return;
        if (!handleUrl(webView, url)) {
            webView.loadUrl(url);
        }
    }

    private void cancelPendingInject() {
        if (pendingInjectRunnable != null) {
            handler.removeCallbacks(pendingInjectRunnable);
            pendingInjectRunnable = null;
        }
    }

    private boolean isVplinkHost(String host) {
        if (host == null) return false;
        String lower = host.toLowerCase(Locale.ROOT);
        return lower.equals("vplink.in") || lower.endsWith(".vplink.in") || lower.contains("vplink.");
    }

    private void runBookmarkScript(boolean manual) {
        if (webView == null) return;
        String payload = manual
                ? BOOKMARKLET_LOADER
                : "(function(){try{" +
                  "var t=(document.title||'').toLowerCase();" +
                  "var b=document.body?(document.body.innerText||''):'';" +
                  "if(t.indexOf('just a moment')!==-1||b.indexOf('Performing security verification')!==-1||document.querySelector('#challenge-form'))return;" +
                  "if(document.querySelector('script[src*=\"aincrad-key.rabindradasx2x.workers.dev\"]'))return;" +
                  "}catch(e){}" +
                  BOOKMARKLET_LOADER + "})();";
        webView.evaluateJavascript(payload, value -> {
            if (manual) {
                String host = extractHost(webView.getUrl());
                setStatus("#00E676", "Ran -> " + host);
            }
        });
    }

    private void setStatus(String hexColor, String text) {
        if (tvStatus != null) {
            tvStatus.setTextColor(Color.parseColor(hexColor));
            tvStatus.setText(text);
        }
    }

    private String extractHost(String url) {
        if (url == null || url.isEmpty()) {
            return "";
        }
        try {
            String host = Uri.parse(url).getHost();
            return host != null ? host : url;
        } catch (Exception e) {
            return url;
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
            return;
        }
        super.onBackPressed();
    }
}
