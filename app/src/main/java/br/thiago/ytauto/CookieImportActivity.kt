package br.thiago.ytauto

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.webkit.CookieManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/**
 * Plano B: cola os cookies exportados do navegador do PC.
 * Aceita o formato cookies.txt (Netscape) ou a linha "nome=valor; nome2=valor2".
 */
class CookieImportActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (16 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
        }
        root.addView(TextView(this).apply {
            text = "No PC: abra uma janela anônima, entre no youtube.com, exporte os cookies " +
                "(extensão \"Get cookies.txt LOCALLY\") e feche a janela SEM sair da conta. " +
                "Cole o conteúdo abaixo (cookies.txt inteiro, ou a linha \"Cookie:\" do DevTools)."
        })
        val edit = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            gravity = Gravity.TOP
            textSize = 12f
            hint = "Cole aqui"
        }
        root.addView(edit, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(Button(this).apply {
            text = "Importar"
            setOnClickListener {
                val n = CookieImporter.import(edit.text.toString())
                val ok = WebConfig.isLoggedIn()
                Toast.makeText(
                    this@CookieImportActivity,
                    "$n cookies importados. " + if (ok) "Logado ✅" else "Ainda não logado ⚠️",
                    Toast.LENGTH_LONG
                ).show()
                if (ok) finish()
            }
        })
        setContentView(root)
    }
}

object CookieImporter {
    private val ALLOWED = listOf("youtube.com", "google.com")

    private fun allowed(domain: String): Boolean {
        val d = domain.trimStart('.').lowercase()
        return ALLOWED.any { d == it || d.endsWith(".$it") }
    }

    fun import(raw: String): Int {
        val cm = CookieManager.getInstance()
        var count = 0
        val lines = raw.lines().map { it.trimEnd('\r') }
        val isNetscape = lines.any { it.split('\t').size >= 7 }

        if (isNetscape) {
            for (line in lines) {
                var l = line
                var httpOnly = false
                if (l.startsWith("#HttpOnly_")) {
                    l = l.removePrefix("#HttpOnly_")
                    httpOnly = true
                } else if (l.isBlank() || l.startsWith("#")) continue

                val p = l.split('\t')
                if (p.size < 7) continue
                val domain = p[0]
                val includeSub = p[1].equals("TRUE", ignoreCase = true)
                val path = p[2].ifEmpty { "/" }
                val secure = p[3].equals("TRUE", ignoreCase = true)
                val expires = p[4].toLongOrNull() ?: 0L
                val name = p[5]
                val value = p[6]
                if (name.isEmpty() || !allowed(domain)) continue

                cm.setCookie(
                    "https://" + domain.trimStart('.'),
                    build(name, value, if (includeSub) domain else null, path, secure, expires, httpOnly)
                )
                count++
            }
        } else {
            // Linha única: "SID=...; HSID=...; SAPISID=..."
            val text = raw.trim().removePrefix("Cookie:").removePrefix("cookie:")
            for (part in text.split(';')) {
                val i = part.indexOf('=')
                if (i <= 0) continue
                val name = part.substring(0, i).trim()
                val value = part.substring(i + 1).trim()
                cm.setCookie(
                    "https://www.youtube.com",
                    build(name, value, ".youtube.com", "/", true, 0L, false)
                )
                count++
            }
        }
        cm.flush()
        return count
    }

    private fun build(
        name: String, value: String, domain: String?, path: String,
        secure: Boolean, expiresEpochSec: Long, httpOnly: Boolean,
    ): String {
        val host = name.startsWith("__Host-")
        val sec = secure || host || name.startsWith("__Secure-")
        val sb = StringBuilder("$name=$value")
        if (domain != null && !host) sb.append("; Domain=").append(domain)
        sb.append("; Path=").append(if (host) "/" else path)
        if (sec) sb.append("; Secure; SameSite=None")
        if (httpOnly) sb.append("; HttpOnly")
        val now = System.currentTimeMillis() / 1000
        val maxAge = if (expiresEpochSec > now) expiresEpochSec - now else 60L * 60 * 24 * 365
        sb.append("; Max-Age=").append(maxAge)
        return sb.toString()
    }
}
