package br.thiago.ytauto

import android.app.Activity
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebView
import android.widget.Toast

/** Login no Google dentro do app. Os cookies ficam salvos e o carro reaproveita. */
class LoginActivity : Activity() {
    private lateinit var wv: WebView
    private var done = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        wv = WebView(this)
        setContentView(wv)
        WebConfig.apply(wv, object : WebConfig.Client() {
            override fun onPageFinished(view: WebView, url: String) {
                if (!done && url.contains("youtube.com") && WebConfig.isLoggedIn()) {
                    done = true
                    CookieManager.getInstance().flush()
                    Toast.makeText(
                        this@LoginActivity,
                        "Login feito! Já pode usar no carro.",
                        Toast.LENGTH_LONG
                    ).show()
                    finish()
                }
            }
        })
        wv.loadUrl(WebConfig.LOGIN_URL)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (wv.canGoBack()) wv.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        CookieManager.getInstance().flush()
        wv.destroy()
        super.onDestroy()
    }
}
