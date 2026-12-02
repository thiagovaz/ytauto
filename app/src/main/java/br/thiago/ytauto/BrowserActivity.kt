package br.thiago.ytauto

import android.app.Activity
import android.os.Bundle
import android.webkit.WebView

/** Abre o mesmo YouTube do carro no celular, para conferir login/Premium. */
class BrowserActivity : Activity() {
    private lateinit var wv: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        wv = WebView(this)
        setContentView(wv)
        WebConfig.apply(wv)
        wv.loadUrl(WebConfig.HOME)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (wv.canGoBack()) wv.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        wv.destroy()
        super.onDestroy()
    }
}
