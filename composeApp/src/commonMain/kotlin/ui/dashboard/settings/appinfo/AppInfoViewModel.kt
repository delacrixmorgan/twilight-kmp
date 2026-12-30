package ui.dashboard.settings.appinfo

import androidx.lifecycle.ViewModel
import nav.EffectEmitter
import nav.NavEffect

class AppInfoViewModel : ViewModel() {
    private val emitter = EffectEmitter<NavEffect>()
    val effects = emitter.effects

    fun onAction(action: AppInfoAction) {
        when (action) {
            is AppInfoAction.OpenDeveloper -> emitter.send(NavEffect.OpenUri("https://github.com/delacrixmorgan"))
            is AppInfoAction.OpenSourceCode -> emitter.send(NavEffect.OpenUri("https://github.com/delacrixmorgan/twilight-kmp"))
        }
    }
}

sealed interface AppInfoAction {
    data object OpenDeveloper : AppInfoAction
    data object OpenSourceCode : AppInfoAction
}