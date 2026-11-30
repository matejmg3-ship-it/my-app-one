package com.example.ui.components

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView

private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

@Stable
class WebViewController {
    internal var webView: WebView? = null
    private var lastLoadedNonce: Long = -1L
    private var lastDesktopMode: Boolean? = null

    fun goBack() {
        webView?.takeIf { it.canGoBack() }?.goBack()
    }

    fun goForward() {
        webView?.takeIf { it.canGoForward() }?.goForward()
    }

    fun reload() {
        webView?.reload()
    }

    fun loadIfNeeded(url: String, nonce: Long) {
        val view = webView ?: return
        if (nonce != lastLoadedNonce) {
            lastLoadedNonce = nonce
            view.loadUrl(url)
        }
    }

    fun applyDesktopMode(desktopMode: Boolean, defaultUserAgent: String) {
        val view = webView ?: return
        if (lastDesktopMode == desktopMode) return
        val wasInitialized = lastDesktopMode != null
        lastDesktopMode = desktopMode
        view.settings.userAgentString = if (desktopMode) DESKTOP_USER_AGENT else defaultUserAgent
        view.settings.useWideViewPort = true
        view.settings.loadWithOverviewMode = true
        if (wasInitialized) {
            view.reload()
        }
    }

    fun clearBrowsingData() {
        webView?.apply {
            clearCache(true)
            clearFormData()
            clearHistory()
        }
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebPortalView(
    controller: WebViewController,
    targetUrl: String,
    navigationNonce: Long,
    desktopMode: Boolean,
    isVisible: Boolean,
    modifier: Modifier = Modifier,
    onPageStarted: (String) -> Unit,
    onProgressChanged: (Int) -> Unit,
    onTitleChanged: (String) -> Unit,
    onNavigationUpdated: (url: String, title: String, canGoBack: Boolean, canGoForward: Boolean) -> Unit,
    onError: (String) -> Unit,
) {
    val context = LocalContext.current
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        pendingFileCallback?.onReceiveValue(uris.toTypedArray())
        pendingFileCallback = null
    }

    val webView = remember(context) {
        WebView(context).apply {
            val defaultUa = WebSettings.getDefaultUserAgent(context)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                useWideViewPort = true
                loadWithOverviewMode = true
                allowFileAccess = false
                allowContentAccess = true
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                userAgentString = if (desktopMode) DESKTOP_USER_AGENT else defaultUa
            }
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean {
                    val uri = request?.url ?: return false
                    val scheme = uri.scheme?.lowercase().orEmpty()
                    if (scheme == "http" || scheme == "https") {
                        return false
                    }
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    }
                    return true
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    if (!url.isNullOrBlank()) {
                        onPageStarted(url)
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    val resolvedUrl = url ?: view?.url.orEmpty()
                    val resolvedTitle = view?.title.orEmpty()
                    onNavigationUpdated(
                        resolvedUrl,
                        resolvedTitle,
                        view?.canGoBack() ?: false,
                        view?.canGoForward() ?: false,
                    )
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?,
                ) {
                    super.onReceivedError(view, request, error)
                    if (request?.isForMainFrame == true) {
                        val description = error?.description?.toString()
                            ?: "Unable to reach ${request.url.host ?: "server"}"
                        onError(description)
                    }
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    onProgressChanged(newProgress)
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    if (!title.isNullOrBlank()) {
                        onTitleChanged(title)
                    }
                }

                override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?,
                ): Boolean {
                    pendingFileCallback?.onReceiveValue(null)
                    pendingFileCallback = filePathCallback
                    val acceptTypes = fileChooserParams?.acceptTypes
                        ?.filter { it.isNotBlank() }
                        ?.takeIf { it.isNotEmpty() }
                        ?.toTypedArray()
                        ?: arrayOf("*/*")
                    return runCatching {
                        filePickerLauncher.launch(acceptTypes)
                        true
                    }.getOrElse {
                        pendingFileCallback?.onReceiveValue(null)
                        pendingFileCallback = null
                        false
                    }
                }
            }

            setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                runCatching {
                    val fileName = URLUtil.guessFileName(url, contentDisposition, mimetype)
                    val dmRequest = DownloadManager.Request(Uri.parse(url)).apply {
                        setMimeType(mimetype)
                        addRequestHeader("User-Agent", userAgent)
                        val cookies = CookieManager.getInstance().getCookie(url)
                        if (!cookies.isNullOrBlank()) {
                            addRequestHeader("Cookie", cookies)
                        }
                        setTitle(fileName)
                        setNotificationVisibility(
                            DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED,
                        )
                        setDestinationInExternalPublicDir(
                            Environment.DIRECTORY_DOWNLOADS,
                            fileName,
                        )
                    }
                    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                    manager.enqueue(dmRequest)
                }.onFailure {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                }
            }
        }
    }

    val defaultUserAgent = remember(context) { WebSettings.getDefaultUserAgent(context) }

    DisposableEffect(webView, controller) {
        controller.webView = webView
        onDispose {
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = null
            if (controller.webView === webView) {
                controller.webView = null
            }
            webView.destroy()
        }
    }

    LaunchedEffect(targetUrl, navigationNonce, webView) {
        controller.loadIfNeeded(targetUrl, navigationNonce)
    }

    LaunchedEffect(desktopMode, webView) {
        controller.applyDesktopMode(desktopMode, defaultUserAgent)
    }

    AndroidView(
        factory = { webView },
        update = { view ->
            val targetVisibility = if (isVisible) android.view.View.VISIBLE else android.view.View.GONE
            if (view.visibility != targetVisibility) {
                view.visibility = targetVisibility
            }
        },
        modifier = modifier,
    )
}
