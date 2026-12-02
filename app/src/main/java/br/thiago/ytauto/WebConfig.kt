package br.thiago.ytauto

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature

/** Configuração comum de todos os WebViews do app (celular e carro). */
object WebConfig {
    const val HOME = "https://m.youtube.com/"
    const val LOGIN_URL =
        "https://accounts.google.com/ServiceLogin?service=youtube&hl=pt-BR" +
            "&continue=https%3A%2F%2Fm.youtube.com%2F"

    /**
     * User-Agent do WebView sem as marcas que o Google usa para barrar login:
     * remove o "; wv" e o "Version/4.0", ficando igual ao do Chrome.
     */
    fun chromeUserAgent(ctx: Context): String =
        WebSettings.getDefaultUserAgent(ctx)
            .replace("; wv", "")
            .replace(Regex("Version/[\\d.]+ "), "")

    @SuppressLint("SetJavaScriptEnabled")
    fun apply(wv: WebView, client: WebViewClient = Client()) {
        val s = wv.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.mediaPlaybackRequiresUserGesture = false
        s.useWideViewPort = true
        s.loadWithOverviewMode = true
        s.setSupportMultipleWindows(false)
        s.javaScriptCanOpenWindowsAutomatically = false
        s.userAgentString = chromeUserAgent(wv.context)

        // Remove o header X-Requested-With (outra forma de detectar WebView)
        if (WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)) {
            WebSettingsCompat.setRequestedWithHeaderOriginAllowList(s, emptySet())
        }

        val cm = CookieManager.getInstance()
        cm.setAcceptCookie(true)
        cm.setAcceptThirdPartyCookies(wv, true)

        wv.webViewClient = client
        wv.webChromeClient = WebChromeClient()
    }

    open class Client : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            // Mantém http(s) dentro do WebView; bloqueia intent://, vnd.youtube:// etc.
            // (senão o site tenta abrir o app oficial do YouTube)
            val scheme = request.url.scheme ?: return true
            return scheme != "http" && scheme != "https"
        }
    }

    fun isLoggedIn(): Boolean {
        val c = CookieManager.getInstance().getCookie("https://www.youtube.com") ?: return false
        return c.contains("SAPISID=") || c.contains("__Secure-3PSID=")
    }
}
