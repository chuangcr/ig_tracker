package com.visionwild.igtracker.util

import android.graphics.Bitmap
import android.util.Log
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.visionwild.igtracker.BuildConfig

class InstagramWebViewClient(
    private val onLoginSuccess: (sessionId: String) -> Unit,
    private val onPageStarted: () -> Unit,
    private val onPageFinished: () -> Unit
) : WebViewClient() {

    companion object {
        private const val TAG = "VW_WebView"

        // IG 在系統暗色模式下會自加 __fb-dark-mode 到 <html>，造成淺白色文字在白底上看不見。
        // 我們強制移除該 class、注入高優先 CSS 反制，並 MutationObserver 防止被加回去。
        private val FORCE_LIGHT_JS = """
            (function() {
                try {
                    var html = document.documentElement;
                    html.classList.remove('__fb-dark-mode');
                    html.classList.remove('_aa4d');
                    html.style.colorScheme = 'light';
                    html.style.backgroundColor = '#ffffff';
                    if (document.body) {
                        document.body.style.backgroundColor = '#ffffff';
                        document.body.style.color = '#262626';
                    }
                    var styleId = '__vw_force_light';
                    var st = document.getElementById(styleId);
                    if (!st) {
                        st = document.createElement('style');
                        st.id = styleId;
                        document.head.appendChild(st);
                    }
                    st.textContent =
                        'html, body { background-color: #ffffff !important; color: #262626 !important; color-scheme: light !important; }' +
                        '* { color-scheme: light !important; }' +
                        'input, textarea, select, button { color: #262626 !important; background-color: #fafafa !important; }' +
                        'a { color: #00376b !important; }' +
                        'label, span, div, p, h1, h2, h3, h4, h5, h6 { color: inherit; }';
                    if (!window.__vw_observer) {
                        window.__vw_observer = new MutationObserver(function() {
                            if (html.classList.contains('__fb-dark-mode')) {
                                html.classList.remove('__fb-dark-mode');
                            }
                        });
                        window.__vw_observer.observe(html, { attributes: true, attributeFilter: ['class'] });
                    }
                    return 'OK';
                } catch (e) { return 'ERR:' + e.message; }
            })();
        """.trimIndent()

        // 純診斷用，只在 DEBUG build 注入
        private val PAGE_INSPECT_JS = """
            (function() {
                try {
                    var info = {
                        title: document.title,
                        url: location.href,
                        bodyChildren: document.body ? document.body.children.length : -1,
                        bodyTextLen: document.body ? document.body.innerText.length : -1,
                        inputs: document.querySelectorAll('input').length,
                        forms: document.querySelectorAll('form').length,
                        innerSize: window.innerWidth + 'x' + window.innerHeight
                    };
                    return JSON.stringify(info);
                } catch(e) { return 'ERR:' + e.message; }
            })();
        """.trimIndent()
    }

    private var loginDetected = false

    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        Log.d(TAG, "onPageStarted: $url")
        onPageStarted()
    }

    override fun onPageFinished(view: WebView, url: String) {
        super.onPageFinished(view, url)
        Log.d(TAG, "onPageFinished: $url loginDetected=$loginDetected")
        onPageFinished()

        view.evaluateJavascript(FORCE_LIGHT_JS) { result ->
            Log.d(TAG, "force-light JS result: $result")
        }

        if (BuildConfig.DEBUG) {
            view.evaluateJavascript(PAGE_INSPECT_JS) { result ->
                Log.d(TAG, "page-inspect: $result")
            }
        }

        if (!loginDetected) {
            checkLoginSuccess(url)
        }
    }

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        Log.d(TAG, "shouldOverrideUrlLoading: ${request.url} (mainFrame=${request.isForMainFrame})")
        return false
    }

    override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
        super.onReceivedError(view, request, error)
        if (request.isForMainFrame) {
            Log.e(TAG, "onReceivedError (MAIN): code=${error.errorCode} desc=${error.description} url=${request.url}")
        } else {
            Log.w(TAG, "onReceivedError (sub): code=${error.errorCode} url=${request.url}")
        }
    }

    override fun onReceivedHttpError(
        view: WebView,
        request: WebResourceRequest,
        errorResponse: WebResourceResponse
    ) {
        super.onReceivedHttpError(view, request, errorResponse)
        if (request.isForMainFrame) {
            Log.e(TAG, "onReceivedHttpError (MAIN): ${errorResponse.statusCode} url=${request.url}")
        }
    }

    private fun checkLoginSuccess(url: String) {
        val isOnMainPage = url.startsWith("https://www.instagram.com/") &&
            !url.contains("/accounts/login") &&
            !url.contains("/accounts/signup") &&
            !url.contains("/challenge/") &&
            !url.contains("/two_factor") &&
            !url.contains("/auth_platform/") &&
            !url.contains("/accounts/onetap") &&
            !url.contains("/accounts/emailsignup")

        Log.d(TAG, "checkLoginSuccess: isOnMainPage=$isOnMainPage url=$url")
        if (!isOnMainPage) return

        val cookieString = CookieManager.getInstance().getCookie("https://www.instagram.com")
        if (cookieString == null) return
        val sessionId = extractSessionId(cookieString) ?: return

        loginDetected = true
        Log.d(TAG, "checkLoginSuccess: SUCCESS, firing onLoginSuccess")
        onLoginSuccess(sessionId)
    }

    private fun extractSessionId(cookieString: String): String? {
        return cookieString.split(";")
            .map { it.trim() }
            .firstOrNull { it.startsWith("sessionid=") }
            ?.removePrefix("sessionid=")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    }
}
