package com.crimson.touch

import android.content.Context
import android.os.Build
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Serializable
data class CrashReportData(
    val timestamp: String,
    val appVersion: String,
    val androidVersion: String,
    val device: String,
    val exceptionType: String,
    val message: String,
    val stackTrace: String,
    val threadName: String = "main",
)

object CrashReporter {
    private const val PREFS = "crash_report"
    private const val KEY_REPORT = "last_report"
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = false }

    fun install(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val stack = StringWriter().also { throwable.printStackTrace(PrintWriter(it)) }.toString()
                val stamp = SimpleDateFormat("MMM dd, yyyy • h:mm a", Locale.US).format(Date())

                val versionInfo = try {
                    val pkgInfo = context.packageManager.getPackageInfo(context.packageName, 0)
                    val vName = pkgInfo.versionName ?: "1.0.0"
                    val vCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        pkgInfo.longVersionCode
                    } else {
                        @Suppress("DEPRECATION")
                        pkgInfo.versionCode.toLong()
                    }
                    "$vName (Build $vCode)"
                } catch (_: Exception) {
                    "1.0.0 (Build 100)"
                }

                val androidVer = if (Build.VERSION.RELEASE.isNotEmpty()) {
                    "Android ${Build.VERSION.RELEASE}"
                } else {
                    "Android ${Build.VERSION.SDK_INT}"
                }

                val manufacturer = Build.MANUFACTURER.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
                val model = Build.MODEL
                val deviceName = if (model.startsWith(manufacturer, ignoreCase = true)) {
                    model.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
                } else {
                    "$manufacturer $model"
                }

                val excType = throwable.javaClass.name
                val msg = throwable.localizedMessage ?: throwable.message ?: "Attempt to invoke virtual method on a null object reference"

                val data = CrashReportData(
                    timestamp = stamp,
                    appVersion = versionInfo,
                    androidVersion = androidVer,
                    device = deviceName,
                    exceptionType = excType,
                    message = msg,
                    stackTrace = stack,
                    threadName = thread.name
                )

                try {
                    val crashlytics = com.google.firebase.crashlytics.FirebaseCrashlytics.getInstance()
                    crashlytics.setCustomKey("app_version", versionInfo)
                    crashlytics.setCustomKey("android_version", androidVer)
                    crashlytics.setCustomKey("device", deviceName)
                    crashlytics.setCustomKey("thread_name", thread.name)
                    crashlytics.log("Crash on thread ${thread.name}: ${throwable.message}")
                    crashlytics.recordException(throwable)
                } catch (_: Exception) {}

                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString(KEY_REPORT, json.encodeToString(CrashReportData.serializer(), data))
                    .commit()
            } catch (_: Exception) {
                val stack = StringWriter().also { throwable.printStackTrace(PrintWriter(it)) }.toString()
                val stamp = SimpleDateFormat("MMM dd, yyyy • h:mm a", Locale.US).format(Date())
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString(KEY_REPORT, "Crimson Touch crash report\nTime: $stamp\nThread: ${thread.name}\n\n$stack")
                    .commit()
            } finally {
                previous?.uncaughtException(thread, throwable)
            }
        }
    }

    fun read(context: Context): String? = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_REPORT, null)

    fun readData(context: Context): CrashReportData? {
        val raw = read(context) ?: return null
        return parse(raw, context)
    }

    fun parse(raw: String, context: Context): CrashReportData {
        return try {
            json.decodeFromString(CrashReportData.serializer(), raw)
        } catch (_: Exception) {
            val defaultStamp = SimpleDateFormat("MMM dd, yyyy • h:mm a", Locale.US).format(Date())
            val versionInfo = try {
                val pkgInfo = context.packageManager.getPackageInfo(context.packageName, 0)
                val vName = pkgInfo.versionName ?: "1.0.0"
                val vCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pkgInfo.longVersionCode else @Suppress("DEPRECATION") pkgInfo.versionCode.toLong()
                "$vName (Build $vCode)"
            } catch (_: Exception) {
                "1.0.0 (Build 100)"
            }
            val androidVer = "Android ${Build.VERSION.RELEASE}"
            val mfr = Build.MANUFACTURER.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
            val model = Build.MODEL
            val deviceName = if (model.startsWith(mfr, ignoreCase = true)) model else "$mfr $model"

            val lines = raw.lines().filter { it.isNotBlank() }
            val firstLine = lines.firstOrNull { it.contains("Exception") || it.contains("Error") } ?: lines.firstOrNull() ?: "java.lang.RuntimeException"
            val parts = firstLine.split(":", limit = 2)
            val excType = parts.getOrNull(0)?.trim() ?: "java.lang.RuntimeException"
            val excMsg = parts.getOrNull(1)?.trim() ?: "An unexpected error occurred in Crimson Touch."

            CrashReportData(
                timestamp = defaultStamp,
                appVersion = versionInfo,
                androidVersion = androidVer,
                device = deviceName,
                exceptionType = excType,
                message = excMsg,
                stackTrace = raw,
                threadName = "main"
            )
        }
    }

    fun clear(context: Context) { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_REPORT).apply() }
}
