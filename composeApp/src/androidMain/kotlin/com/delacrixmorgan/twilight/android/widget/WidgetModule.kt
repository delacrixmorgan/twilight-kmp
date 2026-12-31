package com.delacrixmorgan.twilight.android.widget

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

fun widgetModule() = module {
    /** For as long as the app runs. */
    single { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
    single { WidgetSource(get(), get(), get()) }
    single { WidgetRefresher(get(), get(), get()) }
    single<PickedForWidget> { SavedPickedForWidget(get()) }
    viewModel { (widgetId: Int, kind: WidgetKind) -> WidgetPeopleViewModel(widgetId, kind, get(), get(), get()) }
}
