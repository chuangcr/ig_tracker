package com.visionwild.igtracker.ui.screens

import android.os.Build
import android.util.Log
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import android.graphics.Color as AndroidColor
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import android.view.View
import android.view.ViewGroup
import com.visionwild.igtracker.BuildConfig
import com.visionwild.igtracker.R
import com.visionwild.igtracker.ui.theme.*
import com.visionwild.igtracker.util.InstagramWebViewClient
import com.visionwild.igtracker.viewmodel.FetchState
import com.visionwild.igtracker.viewmodel.MainViewModel

@Composable
fun LoginScreen(viewModel: MainViewModel) {
    val c = LocalAppColors.current
    val fetchState by viewModel.fetchState.collectAsState()
    var showWebView by remember { mutableStateOf(false) }
    var isPageLoading by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            // WebView 顯示時用白背景 — 避免深色背景蓋住 WebView 的硬體層
            .background(if (showWebView) Color.White else c.surface)
    ) {
        if (!showWebView) {
            WelcomeContent(
                onLoginClick = {
                    viewModel.clearWebViewSession()
                    showWebView = true
                },
                fetchState = fetchState
            )
        } else {
            LoginWebView(
                onLoginSuccess = { sessionId ->
                    Log.d("VW_Login", "WebView reported login success, hiding WebView")
                    viewModel.onLoginSuccess(sessionId)
                    showWebView = false
                },
                onPageLoading = { isPageLoading = it }
            )

            if (isPageLoading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    color = AccentPurple,
                    trackColor = Color.Transparent
                )
            }
        }
    }
}

@Composable
private fun WelcomeContent(
    onLoginClick: () -> Unit,
    fetchState: FetchState
) {
    val c = LocalAppColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.linearGradient(
                        listOf(IgGradientStart, IgGradientMid, IgGradientEnd)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.brand_logo_initials),
                fontSize = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(R.string.brand_name),
            style = MaterialTheme.typography.headlineLarge.copy(
                color = c.textPrimary,
                fontWeight = FontWeight.ExtraBold
            )
        )

        Text(
            text = stringResource(R.string.brand_product_name),
            style = MaterialTheme.typography.titleMedium.copy(
                color = AccentPurple
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.login_tagline),
            style = MaterialTheme.typography.bodyMedium.copy(
                color = c.textSecondary,
                textAlign = TextAlign.Center
            )
        )

        Spacer(modifier = Modifier.height(48.dp))

        if (fetchState is FetchState.Fetching) {
            CircularProgressIndicator(color = AccentPurple)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = (fetchState as FetchState.Fetching).message,
                style = MaterialTheme.typography.bodySmall.copy(color = c.textSecondary)
            )
        } else {
            Button(
                onClick = onLoginClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent
                ),
                contentPadding = PaddingValues(0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(IgGradientStart, IgGradientMid)
                            ),
                            RoundedCornerShape(16.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.login_button),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }

        if (fetchState is FetchState.Error) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = (fetchState as FetchState.Error).message,
                style = MaterialTheme.typography.bodySmall.copy(color = AccentRed),
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(R.string.login_disclaimer),
            style = MaterialTheme.typography.labelSmall.copy(
                color = c.textDisabled,
                textAlign = TextAlign.Center
            )
        )
    }
}

@Composable
private fun LoginWebView(
    onLoginSuccess: (String) -> Unit,
    onPageLoading: (Boolean) -> Unit
) {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            // Chrome remote debugging — DEBUG builds only. 在 release 開啟會讓 USB-attached
            // attacker 透過 chrome://inspect 讀到 sessionid cookie。
            if (BuildConfig.DEBUG) {
                WebView.setWebContentsDebuggingEnabled(true)
            }

            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )

                setLayerType(View.LAYER_TYPE_HARDWARE, null)
                setBackgroundColor(AndroidColor.WHITE)

                CookieManager.getInstance().setAcceptCookie(true)
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    databaseEnabled = true
                    cacheMode = WebSettings.LOAD_DEFAULT
                    loadWithOverviewMode = false
                    useWideViewPort = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    userAgentString =
                        "Mozilla/5.0 (Linux; Android 13; SM-S918B) AppleWebKit/537.36 " +
                        "(KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36"

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                    ) {
                        @Suppress("DEPRECATION")
                        forceDark = WebSettings.FORCE_DARK_OFF
                    }
                    val darkSupported = WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)
                    if (darkSupported) {
                        WebSettingsCompat.setAlgorithmicDarkeningAllowed(this, false)
                    }
                }

                webViewClient = InstagramWebViewClient(
                    onLoginSuccess = onLoginSuccess,
                    onPageStarted = { onPageLoading(true) },
                    onPageFinished = { onPageLoading(false) }
                )

                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(message: ConsoleMessage): Boolean {
                        Log.d(
                            "VW_WebViewJS",
                            "[${message.messageLevel()}] ${message.message()}  (${message.sourceId()}:${message.lineNumber()})"
                        )
                        return true
                    }

                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        if (newProgress == 100 || newProgress % 25 == 0) {
                            Log.d("VW_WebView", "progress=$newProgress%")
                        }
                    }
                }

                Log.d("VW_Login", "WebView created. Android SDK=${Build.VERSION.SDK_INT}, model=${Build.MODEL}")
                loadUrl("https://www.instagram.com/accounts/login/")
            }
        },
        update = { webView ->
            webView.requestLayout()
        }
    )
}
