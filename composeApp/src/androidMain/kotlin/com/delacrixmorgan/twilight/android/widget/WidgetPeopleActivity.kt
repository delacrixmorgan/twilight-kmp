package com.delacrixmorgan.twilight.android.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.delacrixmorgan.twilight.android.styleSystemBars
import org.koin.android.ext.android.inject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import rememberThemePreference
import ui.theme.AppTheme
import ui.theme.LocalTwilightColors
import ui.theme.isDark
import ui.theme.rememberTwilightColors

/**
 * The home screen opens this for a widget that's already there and, before Android 12, for one that's
 * being added. Then leaving without Done doesn't add it.
 */
class WidgetPeopleActivity : ComponentActivity() {
    private val picked: PickedForWidget by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        setResult(RESULT_CANCELED, result)
        val kind = picked.kindOf(widgetId) ?: return finish()

        styleSystemBars(darkIcons = false)
        setContent {
            AppTheme(rememberTwilightColors(rememberThemePreference().isDark())) {
                val hasDarkText = LocalTwilightColors.current.hasDarkText
                LaunchedEffect(hasDarkText) { styleSystemBars(darkIcons = hasDarkText) }
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val viewModel = koinViewModel<WidgetPeopleViewModel> { parametersOf(widgetId, kind) }
                    val state by viewModel.uiState.collectAsStateWithLifecycle()
                    WidgetPeopleScreen(
                        state = state,
                        onAction = viewModel::onAction,
                        onBack = ::finish,
                        onSaved = {
                            setResult(RESULT_OK, result)
                            finish()
                        },
                    )
                }
            }
        }
    }
}
