package ru.bars33.diary.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import ru.bars33.diary.data.BarsApi
import ru.bars33.diary.data.SessionJar
import ru.bars33.diary.ui.AppViewModel
import ru.bars33.diary.ui.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EsiaScreen(state: UiState, viewModel: AppViewModel) {
    var webView by remember { mutableStateOf<WebView?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var pageError by remember { mutableStateOf<String?>(null) }
    var callbackSeen by remember { mutableStateOf(false) }
    var cookieSent by remember { mutableStateOf(false) }
    val busy = state.loginBusy
    val colors = MaterialTheme.colorScheme
    val diaryHost = remember { Uri.parse(BarsApi.BASE_URL).host?.lowercase().orEmpty() }

    // ВАЖНО: sessionid сервер выдаёт ещё до входа в Госуслуги (анонимная сессия),
    // поэтому забирать cookie и дергать /rest/login можно только после того,
    // как ESIA вернула пользователя на /auth/esia/receive-authn-response и сервер
    // перенаправил его на обычную страницу дневника.
    fun observeUrl(url: String?) {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return
        if (uri.host?.lowercase() != diaryHost) return
        if (uri.path?.startsWith(ESIA_CALLBACK_PATH) == true) {
            callbackSeen = true
        }
    }

    fun hasSessionCookie(cookies: String): Boolean {
        val jar = SessionJar()
        jar.putAll(cookies)
        return jar.hasSession
    }

    fun finishEsia() {
        if (cookieSent) return
        val cookieManager = CookieManager.getInstance()
        // В WebView cookie могут лежать на алиас-домене (кириллица или punycode) — собираем оба.
        val cookies = listOf(BarsApi.BASE_URL, BarsApi.HUMAN_BASE_URL)
            .mapNotNull { url -> cookieManager.getCookie(url) }
            .filter { it.isNotBlank() }
            .joinToString("; ")
        if (!hasSessionCookie(cookies)) return
        cookieSent = true
        cookieManager.flush()
        viewModel.onEsiaCookie(cookies)
    }

    fun isDiaryPageAfterCallback(url: String?): Boolean {
        if (!callbackSeen) return false
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        if (uri.host?.lowercase() != diaryHost) return false
        val path = uri.path.orEmpty()
        // Ждём, пока сервер сам обработает код и уведёт со страниц /auth/esia/*
        return !path.startsWith("/auth/esia/")
    }

    fun restartEsia() {
        viewModel.clearLoginError()
        pageError = null
        progress = 0
        callbackSeen = false
        cookieSent = false
        webView?.loadUrl(BarsApi.ESIA_START_URL)
    }

    fun goBack() {
        if (busy) return
        val current = webView
        if (current != null && current.canGoBack()) {
            current.goBack()
        } else {
            viewModel.closeEsia()
        }
    }

    BackHandler(enabled = true) { goBack() }

    DisposableEffect(Unit) {
        onDispose {
            CookieManager.getInstance().flush()
            webView?.let { view ->
                view.stopLoading()
                view.loadUrl("about:blank")
                view.clearHistory()
                view.removeAllViews()
                view.destroy()
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Госуслуги",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = when {
                                busy -> "Завершаем вход…"
                                state.loginError != null -> "Вход не выполнен"
                                else -> "Вход через ЕСИА"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { goBack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surfaceContainer
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    val created = WebView(context)
                    created.apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        settings.builtInZoomControls = false
                        settings.displayZoomControls = false
                        settings.mediaPlaybackRequiresUserGesture = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val uri = request?.url ?: return false
                                observeUrl(uri.toString())
                                val scheme = uri.scheme?.lowercase()
                                return scheme != "http" && scheme != "https"
                            }

                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                pageError = null
                                observeUrl(url)
                            }

                            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                                observeUrl(url)
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                progress = 100
                                observeUrl(url)
                                if (isDiaryPageAfterCallback(url)) {
                                    // Небольшая задержка, чтобы WebView успел применить Set-Cookie
                                    // из всей цепочки редиректов после ответа ЕСИА.
                                    view?.postDelayed({ finishEsia() }, 350L)
                                }
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    pageError = error?.description?.toString()?.ifBlank { null }
                                        ?: "Не удалось загрузить страницу"
                                }
                            }
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }
                        }

                        loadUrl(BarsApi.ESIA_START_URL)
                    }
                    webView = created
                    created
                }
            )

            if (progress in 1..99) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                )
            }

            val error = state.loginError ?: pageError
            if (error != null && !busy) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = MaterialTheme.shapes.large,
                    color = colors.errorContainer
                ) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = colors.onErrorContainer,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { restartEsia() },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = colors.onErrorContainer
                            )
                        ) {
                            Text("Повторить", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (busy) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = colors.surfaceContainerHigh,
                        contentColor = colors.onSurface
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(strokeWidth = 3.dp)
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Входим в дневник…",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val ESIA_CALLBACK_PATH = "/auth/esia/receive-authn-response"
