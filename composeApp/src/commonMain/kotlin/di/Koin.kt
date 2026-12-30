package di

import com.delacrixmorgan.twilight.TwilightDatabase
import data.daylight.AppPresence
import data.kairos.KairosRepository
import data.locationform.LocationFormRepository
import data.locationform.LocationFormRepositoryImpl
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
import ui.form.name.SetupNameViewModel
import ui.form.summary.SummaryViewModel
import ui.form.zone.SelectZoneViewModel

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
    viewModel { SettingsViewModel(get(), get()) }
    viewModel { AppInfoViewModel() }
    viewModel { SetupNameViewModel(get(), get()) }
    viewModel { SelectZoneViewModel(get(), get()) }
    viewModel { SummaryViewModel(get(), get()) }
}

fun serviceModule() = module {
    single<TwilightDatabase> { TwilightDatabase(get()) }
}

fun repositoryModule() = module {
    single { AppPresence() }
    single<KairosRepository> { KairosRepository() }
    single<PreferencesRepository> { PreferencesRepositoryImpl() }
    single<LocationFormRepository> { LocationFormRepositoryImpl() }
}

fun mapperModule() = module {
}