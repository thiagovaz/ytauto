package br.thiago.ytauto

import android.content.Context

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("cfg", Context.MODE_PRIVATE)

    /** Oculta o vídeo (mantendo o áudio) quando o carro está em movimento. */
    fun lockWhileMoving(c: Context) = sp(c).getBoolean("lock", true)
    fun setLockWhileMoving(c: Context, v: Boolean) = sp(c).edit().putBoolean("lock", v).apply()

    /** Escala da página na tela do carro, em % (aumenta/diminui tudo). */
    fun zoom(c: Context) = sp(c).getInt("zoom", 100)
    fun setZoom(c: Context, v: Int) = sp(c).edit().putInt("zoom", v.coerceIn(50, 250)).apply()
}
