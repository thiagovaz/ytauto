package br.thiago.ytauto.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.SearchTemplate
import androidx.car.app.model.Template

/** Busca pelo teclado/voz do Android Auto (o WebView não abre teclado no carro). */
class SearchScreen(
    carContext: CarContext,
    private val onSearch: (String) -> Unit,
) : Screen(carContext) {

    override fun onGetTemplate(): Template =
        SearchTemplate.Builder(object : SearchTemplate.SearchCallback {
            override fun onSearchTextChanged(searchText: String) {}

            override fun onSearchSubmitted(searchText: String) {
                if (searchText.isNotBlank()) onSearch(searchText.trim())
                screenManager.pop()
            }
        })
            .setHeaderAction(Action.BACK)
            .setSearchHint("Buscar no YouTube")
            .setShowKeyboardByDefault(true)
            .setItemList(
                ItemList.Builder()
                    .setNoItemsMessage("Digite ou fale o que quer ver e confirme")
                    .build()
            )
            .build()
}
