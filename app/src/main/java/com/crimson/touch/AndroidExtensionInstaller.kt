package com.crimson.touch

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.crimson.touch.core.network.createHttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object AndroidExtensionInstaller {

    private const val APK_MIME = "application/vnd.android.package-archive"

    suspend fun downloadAndInstallApk(
        context: Context,
        pkgName: String,
        packageUrl: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val client = createHttpClient()
            val response = client.get(packageUrl)
            if (!response.status.isSuccess()) return@withContext false

            val bytes = response.bodyAsBytes()
            if (bytes.isEmpty()) return@withContext false

            val downloadDir = File(context.cacheDir, "extension_downloads").also { it.mkdirs() }
            val apkFile = File(downloadDir, "$pkgName.apk")
            apkFile.writeBytes(bytes)

            withContext(Dispatchers.Main) {
                installApkFile(context, apkFile)
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun installApkFile(context: Context, apkFile: File) {
        if (!apkFile.exists()) return

        // Request Install Unknown Apps permission on API 26+ if not granted
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!context.packageManager.canRequestPackageInstalls()) {
                val permissionIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(permissionIntent)
            }
        }

        val authority = "${context.packageName}.provider"
        val contentUri: Uri = FileProvider.getUriForFile(context, authority, apkFile)

        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, APK_MIME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
        }
        context.startActivity(installIntent)
    }

    fun uninstallPackage(context: Context, pkgName: String) {
        try {
            val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkgName")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
