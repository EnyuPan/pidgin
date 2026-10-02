package ca.uwaterloo.cs346.pidgin

import android.app.Application
import ca.uwaterloo.cs346.pidgin.di.initKoin
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger

/** Starts Koin once, before any screen is created. */
class PidginApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidLogger()
            androidContext(this@PidginApplication)
        }
    }
}
