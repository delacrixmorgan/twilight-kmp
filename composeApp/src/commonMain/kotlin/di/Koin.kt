package di

import androidx.lifecycle.SavedStateHandle
import com.delacrixmorgan.twilight.TwilightDatabase
import data.daylight.AppPresence
import data.kairos.CitySearch
import data.kairos.KairosRepository
import data.location.RemovedPerson
import data.preferences.PreferencesRepository
import data.preferences.PreferencesRepositoryImpl
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module
import platformModule
import ui.dashboard.settings.SettingsViewModel
import ui.dashboard.settings.appinfo.AppInfoViewModel
import ui.dashboard.today.TodayViewModel
import ui.person.PersonViewModel

fun initKoin(appDeclaration: KoinAppDeclaration = {}) =
    startKoin {
        appDeclaration()
        modules(
            platformModule(),
            viewModelModule(),
            serviceModule(),
            repositoryModule(),
            mapperModule()
        )
    }

fun viewModelModule() = module {
    viewModel { TodayViewModel(get(), get(), get(), get(), get(), get()) }
    viewModel { (id: String?) ->
        PersonViewModel(id, get<SavedStateHandle>(), get(), get(), get(), get(), get())
    }
    viewModel { SettingsViewModel(get(), get()) }
    viewModel { AppInfoViewModel() }
}

fun serviceModule() = module {
    single<TwilightDatabase> { TwilightDatabase(get()) }
}

fun repositoryModule() = module {
    single { AppPresence() }
    single<KairosRepository> { KairosRepository() }
    single<PreferencesRepository> { PreferencesRepositoryImpl() }
    single { CitySearch(get()) }
    single { RemovedPerson() }
}

fun mapperModule() = module {
}