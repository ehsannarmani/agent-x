package io.github.ehsannarmani.agentx

import android.app.Application
import io.github.ehsannarmani.agentx.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level
import timber.log.Timber

class AiAgentApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }

        startKoin {
            androidLogger(if (BuildConfig.DEBUG) Level.DEBUG else Level.NONE)
            androidContext(this@AiAgentApplication)
            modules(appModule)
        }

        io.github.ehsannarmani.agentx.core.linux.browser.LinuxBrowserBridge.start(this)
    }
}
