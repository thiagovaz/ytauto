package br.thiago.ytauto.car

import android.content.Intent
import androidx.car.app.CarAppService
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.validation.HostValidator

class YtCarAppService : CarAppService() {
    // Uso pessoal / sideload: aceita qualquer host (Android Auto).
    override fun createHostValidator(): HostValidator = HostValidator.ALLOW_ALL_HOSTS_VALIDATOR

    override fun onCreateSession(): Session = YtSession()
}

class YtSession : Session() {
    override fun onCreateScreen(intent: Intent): Screen = YtScreen(carContext)
}
