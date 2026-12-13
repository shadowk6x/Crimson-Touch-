package com.crimson.touch

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.network.ktor3.KtorNetworkFetcherFactory
import com.crimson.touch.core.network.createHttpClient
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.ExtensionRuntimeContext
import kotlinx.serialization.json.Json
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.addSingleton
import uy.kohesive.injekt.api.addSingletonFactory
import uy.kohesive.injekt.api.get
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class CrimsonTouchApp : Application(), SingletonImageLoader.Factory {
    override fun onCreate() {
        super.onCreate()
        CrashReporter.install(this)
        AndroidDownloadNotifications.createChannels(this)
        val networkConstraint = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val notificationChecks = PeriodicWorkRequestBuilder<AndroidNotificationWorker>(12, TimeUnit.HOURS)
            .setConstraints(networkConstraint)
            .build()
        val workManager = WorkManager.getInstance(this)
        workManager.enqueueUniqueWork(
            "${AndroidNotificationWorker.UNIQUE_WORK}_first_run",
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<AndroidNotificationWorker>().setConstraints(networkConstraint).build()
        )
        workManager.enqueueUniquePeriodicWork(
            AndroidNotificationWorker.UNIQUE_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            notificationChecks
        )

        // Installed Aniyomi extensions use Injekt for their application,
        // context, and shared network client. Register the runtime objects
        // before Crimson loads any extension classes.
        ExtensionRuntimeContext.context = applicationContext
        Injekt.addSingleton(this)
        Injekt.addSingleton<Application>(this)
        Injekt.addSingleton<Context>(this)
        Injekt.addSingletonFactory { NetworkHelper(this) }
        Injekt.addSingletonFactory { Injekt.get<NetworkHelper>().client }
        Injekt.addSingletonFactory {
            Json {
                ignoreUnknownKeys = true
                explicitNulls = false
            }
        }
    }

    override fun newImageLoader(context: Context): ImageLoader {
        val httpClient = createHttpClient()
        return ImageLoader.Builder(context)
            .components { add(KtorNetworkFetcherFactory(httpClient)) }
            .build()
    }
}
