package br.thiago.ytauto

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

/** Tela do celular: login, cookies e ajustes. */
class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var zoomLabel: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (16 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
        }
        fun button(label: String, onClick: () -> Unit) = Button(this).apply {
            text = label
            setOnClickListener { onClick() }
        }

        status = TextView(this).apply { textSize = 20f; setPadding(0, 0, 0, pad) }
        root.addView(status)

        root.addView(button("Entrar na conta Google") {
            startActivity(Intent(this, LoginActivity::class.java))
        })
        root.addView(button("Importar cookies (plano B)") {
            startActivity(Intent(this, CookieImportActivity::class.java))
        })
        root.addView(button("Testar YouTube no celular") {
            startActivity(Intent(this, BrowserActivity::class.java))
        })
        root.addView(button("Sair da conta (apagar cookies)") {
            WebStorage.getInstance().deleteAllData()
            CookieManager.getInstance().removeAllCookies {
                CookieManager.getInstance().flush()
                refresh()
            }
        })

        root.addView(Switch(this).apply {
            text = "Ocultar vídeo com o carro em movimento (o áudio continua)"
            isChecked = Prefs.lockWhileMoving(this@MainActivity)
            setPadding(0, pad, 0, pad)
            setOnCheckedChangeListener { _, v -> Prefs.setLockWhileMoving(this@MainActivity, v) }
        })

        val zoomRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        zoomLabel = TextView(this).apply { textSize = 16f; setPadding(pad, 0, pad, 0) }
        zoomRow.addView(button("–") { changeZoom(-10) })
        zoomRow.addView(zoomLabel)
        zoomRow.addView(button("+") { changeZoom(+10) })
        root.addView(zoomRow)

        root.addView(TextView(this).apply {
            setPadding(0, pad, 0, 0)
            text = "No carro: abra \"YT Auto\" no Android Auto. Toque na tela para clicar, " +
                "arraste para rolar (se não rolar, toque no ícone de mover/cruz e arraste). " +
                "Botões: Buscar, Voltar, Início, Recarregar.\n\n" +
                "Mudanças de zoom valem na próxima vez que abrir o app no carro."
        })

        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun changeZoom(delta: Int) {
        Prefs.setZoom(this, Prefs.zoom(this) + delta)
        refresh()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        status.text = if (WebConfig.isLoggedIn()) "✅ Logado no YouTube" else "⚠️ Não logado"
        zoomLabel.text = "Zoom no carro: ${Prefs.zoom(this)}%"
    }
}
