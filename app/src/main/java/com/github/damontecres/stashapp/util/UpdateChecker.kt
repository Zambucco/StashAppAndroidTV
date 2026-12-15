package com.github.damontecres.stashapp.util

import android.Manifest
import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.ui.pages.DownloadCallback
import com.github.damontecres.stashapp.ui.pages.copyTo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request
import java.io.File
import java.util.Date
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds

class UpdateChecker {
    companion object {
        private const val ASSET_NAME = "StashAppAndroidTV.apk"
        private const val DEBUG_ASSET_NAME = "StashAppAndroidTV-debug.apk"
        private const val RELEASE_ASSET_NAME = "StashAppAndroidTV-release.apk"
        private const val SIDE_BY_SIDE_ASSET_NAME = "StashAppAndroidTV-sideBySide.apk"
        private val KNOWN_ABIS = listOf("armeabi-v7a", "arm64-v8a", "x86_64", "x86")
        private val FLAVOR_APP_NAMES = listOf("Stashoid", "GigVault")

        /**
         * The app name without the build-type suffix, e.g. "GigVault (Debug)" => "GigVault"
         */
        internal fun baseAppName(appName: String?): String? =
            appName?.substringBefore(" (")?.trim()?.takeIf { it.isNotEmpty() }

        /**
         * Keep only the APKs belonging to this flavor when the release contains flavor-prefixed assets (for example
         * Stashoid-*.apk and GigVault-*.apk in the same release). Releases with only the legacy, non-flavored
         * StashAppAndroidTV-*.apk names are left untouched.
         */
        internal fun filterAssetsByFlavor(
            apkAssets: List<ReleaseAsset>,
            appName: String?,
        ): List<ReleaseAsset> {
            val baseName = baseAppName(appName) ?: return apkAssets

            fun belongsTo(assetName: String, flavor: String): Boolean =
                assetName.startsWith("$flavor-", ignoreCase = true) ||
                    assetName.equals("$flavor.apk", ignoreCase = true)

            val own = apkAssets.filter { belongsTo(it.name, baseName) }
            if (own.isNotEmpty()) return own

            val notOtherFlavor =
                apkAssets.filterNot { asset ->
                    FLAVOR_APP_NAMES.any { flavor ->
                        !flavor.equals(baseName, ignoreCase = true) && belongsTo(asset.name, flavor)
                    }
                }
            // Empty means the release only contains the other flavor's APKs - never fall back to those
            return notOtherFlavor
        }

        internal fun selectReleaseAssetUrl(
            assets: List<ReleaseAsset>,
            supportedAbis: List<String>,
            isSideBySidePackage: Boolean,
            preferRelease: Boolean,
            appName: String? = null,
        ): String? {
            val apkAssets =
                filterAssetsByFlavor(
                    assets.filter { it.name.endsWith(".apk", ignoreCase = true) },
                    appName,
                )
            if (apkAssets.isEmpty()) return null

            fun hasAbi(name: String, abi: String): Boolean =
                name.contains("-$abi.", ignoreCase = true) || name.contains("-$abi-", ignoreCase = true)

            fun isUniversal(name: String): Boolean = KNOWN_ABIS.none { hasAbi(name, it) }

            fun firstMatchingAbi(candidates: List<ReleaseAsset>): String? {
                for (abi in supportedAbis) {
                    candidates.firstOrNull { hasAbi(it.name, abi) }?.let { return it.downloadUrl }
                }
                return null
            }

            if (isSideBySidePackage) {
                val sideBySide = apkAssets.filter { it.name.contains("sidebyside", ignoreCase = true) }
                firstMatchingAbi(sideBySide)?.let { return it }
                sideBySide.firstOrNull { isUniversal(it.name) }?.let { return it.downloadUrl }

                val debugAssets = apkAssets.filter { it.name.contains("debug", ignoreCase = true) }
                firstMatchingAbi(debugAssets)?.let { return it }
                apkAssets.firstOrNull { it.name.equals(SIDE_BY_SIDE_ASSET_NAME, ignoreCase = true) }?.let { return it.downloadUrl }
                apkAssets.firstOrNull { it.name.equals(DEBUG_ASSET_NAME, ignoreCase = true) }?.let { return it.downloadUrl }
                return apkAssets.firstOrNull { it.name.equals(ASSET_NAME, ignoreCase = true) }?.downloadUrl
            }

            val nonSideBySide = apkAssets.filterNot { it.name.contains("sidebyside", ignoreCase = true) }
            val preferredTag = if (preferRelease) "release" else "debug"
            val preferredAssets = nonSideBySide.filter { it.name.contains(preferredTag, ignoreCase = true) }
            firstMatchingAbi(preferredAssets)?.let { return it }

            val exactPreferredName = if (preferRelease) RELEASE_ASSET_NAME else DEBUG_ASSET_NAME
            nonSideBySide.firstOrNull { it.name.equals(exactPreferredName, ignoreCase = true) }?.let { return it.downloadUrl }
            nonSideBySide.firstOrNull { it.name.equals(ASSET_NAME, ignoreCase = true) }?.let { return it.downloadUrl }
            firstMatchingAbi(nonSideBySide)?.let { return it }
            return nonSideBySide.firstOrNull { isUniversal(it.name) }?.downloadUrl
        }

        private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

        private const val PERMISSION_REQUEST_CODE = 12345

        private const val TAG = "UpdateChecker"

        private val NOTE_REGEX = Regex("<!-- app-note:(.+) -->")

        /**
         * Check for an update and notify the user.
         *
         * @return the [Release] when an update is available and the notification should be shown (the caller shows
         *   the prompt), or null when there is no update or it was throttled by the last-check threshold.
         */
        suspend fun maybeShowUpdateToast(
            context: Context,
            updateUrl: String,
            showNegativeToast: Boolean = false,
            showToast: Boolean = true,
        ): Release? =
            withContext(Dispatchers.IO) {
                val pref = PreferenceManager.getDefaultSharedPreferences(context)
                val now = Date()
                val lastUpdateCheckThreshold =
                    pref
                        .getLong(context.getString(R.string.pref_key_update_last_check_threshold), 12)
                        .hours
                val lastUpdateCheck =
                    pref.getLong(
                        context.getString(R.string.pref_key_update_last_check),
                        0,
                    )
                val timeSince = (now.time - lastUpdateCheck).milliseconds
                Log.v(TAG, "Last successful update check was $timeSince ago")
                val installedVersion = getInstalledVersion(context)
                val latestRelease = getLatestRelease(context, updateUrl)
                if (latestRelease != null && latestRelease.version.isGreaterThan(installedVersion)) {
                    Log.v(TAG, "Update available $installedVersion => ${latestRelease.version}")
                    pref.edit {
                        putLong(context.getString(R.string.pref_key_update_last_check), now.time)
                    }
                    if (lastUpdateCheckThreshold >= timeSince) {
                        Log.i(
                            TAG,
                            "Skipping update notification, threshold is $lastUpdateCheckThreshold",
                        )
                        null
                    } else {
                        if (showToast) {
                            showToastOnMain(
                                context,
                                "Update available: $installedVersion => ${latestRelease.version}!",
                                Toast.LENGTH_LONG,
                            )
                        }
                        latestRelease
                    }
                } else {
                    Log.v(TAG, "No update available for $installedVersion")
                    if (showNegativeToast) {
                        showToastOnMain(
                            context,
                            "No updates available, $installedVersion is the latest!",
                            Toast.LENGTH_LONG,
                        )
                    }
                    null
                }
            }

        fun getInstalledVersion(context: Context): Version {
            val pkgInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            return Version.fromString(pkgInfo.versionName!!)
        }

        suspend fun getLatestRelease(
            context: Context,
            updateUrl: String,
        ): Release? {
            return withContext(Dispatchers.IO) {
                val preferRelease =
                    PreferenceManager
                        .getDefaultSharedPreferences(context)
                        .getBoolean("updatePreferRelease", true)
                val isSideBySidePackage = context.packageName.endsWith(".debug")

                val client = StashClient.okHttpClient
                val request =
                    Request
                        .Builder()
                        .url(updateUrl)
                        .get()
                        .build()
                client.newCall(request).execute().use {
                    if (it.isSuccessful && it.body != null) {
                        val result = Json.parseToJsonElement(it.body!!.string())
                        val name = result.jsonObject["name"]?.jsonPrimitive?.contentOrNull
                        val tagName = result.jsonObject["tag_name"]?.jsonPrimitive?.contentOrNull
                        val version = Version.tryFromString(name) ?: Version.tryFromString(tagName)
                        val publishedAt = result.jsonObject["published_at"]?.jsonPrimitive?.contentOrNull
                        val body = result.jsonObject["body"]?.jsonPrimitive?.contentOrNull
                        val assets =
                            result.jsonObject["assets"]
                                ?.jsonArray
                                ?.mapNotNull { asset ->
                                    val assetObj = asset.jsonObject
                                    val assetName = assetObj["name"]?.jsonPrimitive?.contentOrNull
                                    val assetUrl = assetObj["browser_download_url"]?.jsonPrimitive?.contentOrNull
                                    if (!assetName.isNullOrBlank() && !assetUrl.isNullOrBlank()) {
                                        ReleaseAsset(assetName, assetUrl)
                                    } else {
                                        null
                                    }
                                }.orEmpty()
                        val downloadUrl =
                            selectReleaseAssetUrl(
                                assets = assets,
                                supportedAbis = Build.SUPPORTED_ABIS.toList(),
                                isSideBySidePackage = isSideBySidePackage,
                                preferRelease = preferRelease,
                                appName = context.getString(R.string.app_name),
                            )
                        if (version != null && downloadUrl != null) {
                            val notes =
                                if (body.isNotNullOrBlank()) {
                                    NOTE_REGEX
                                        .findAll(body)
                                        .map { m ->
                                            m.groupValues[1]
                                        }.toList()
                                } else {
                                    listOf()
                                }
                            return@use Release(version, downloadUrl, publishedAt, body, notes)
                        } else if (version == null) {
                            Log.w(TAG, "Update version parsing failed. name=$name, tag=$tagName")
                        } else {
                            // No APK for this flavor/ABI in the release, so there is nothing to install
                            Log.i(
                                TAG,
                                "No installable APK for ${context.getString(R.string.app_name)} in release: $name",
                            )
                        }
                    } else {
                        Log.w(TAG, "Update check failed: ${it.message}")
                    }
                    return@use null
                }
            }
        }

        private const val UPDATE_FILE_NAME = "update.apk"

        internal fun updateFileName(appLabel: String?): String =
            "${baseAppName(appLabel) ?: "StashAppAndroidTV"}-update.apk"

        /**
         * Verify the APK targets this app's package so an update can never install the other flavor (for example
         * GigVault over Stashoid).
         */
        @Suppress("DEPRECATION")
        internal fun isApkForPackage(
            packageManager: PackageManager,
            apkPath: String,
            expectedPackageName: String,
        ): Boolean {
            val info = packageManager.getPackageArchiveInfo(apkPath, 0) ?: return false
            return info.packageName == expectedPackageName
        }

        suspend fun installRelease(
            activity: Activity,
            release: Release,
            callback: DownloadCallback,
        ) {
            withContext(Dispatchers.IO) {
                val downloadUrl = release.downloadUrl
                if (downloadUrl.isNullOrBlank()) {
                    Log.e(TAG, "Release ${release.version} has no APK to install")
                    showToastOnMain(
                        activity,
                        "This release has no installable APK for this app",
                        Toast.LENGTH_LONG,
                    )
                    return@withContext
                }
                cleanup(activity)
                val client = StashClient.okHttpClient
                val request =
                    Request
                        .Builder()
                        .url(downloadUrl)
                        .get()
                        .build()
                client.newCall(request).execute().use {
                    if (it.isSuccessful && it.body != null) {
                        Log.v(TAG, "Request successful for ${release.downloadUrl}")
                        withContext(Dispatchers.Main) {
                            callback.contentLength(it.body!!.contentLength())
                        }
                        val cacheFile = File(activity.cacheDir, UPDATE_FILE_NAME)
                        cacheFile.outputStream().use { output ->
                            copyTo(it.body!!.byteStream(), output, callback = callback)
                        }
                        val apkForThisPackage =
                            isApkForPackage(
                                activity.packageManager,
                                cacheFile.absolutePath,
                                activity.packageName,
                            )
                        if (!apkForThisPackage) {
                            cacheFile.delete()
                            Log.e(TAG, "Downloaded APK is not for ${activity.packageName}")
                            showToastOnMain(
                                activity,
                                "The downloaded update is for a different app, so it was not installed",
                                Toast.LENGTH_LONG,
                            )
                            return@use
                        }
                        installDownloadedApk(activity, cacheFile)
                    } else {
                        Log.v(TAG, "Request failed for ${release.downloadUrl}: ${it.code}")
                        showToastOnMain(
                            activity,
                            "Error downloading release: ${it.message}",
                            Toast.LENGTH_LONG,
                        )
                    }
                }
            }
        }

        private suspend fun installDownloadedApk(
            activity: Activity,
            apkFile: File,
        ) {
            try {
                val fileName = updateFileName(activity.getString(R.string.app_name))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val contentValues =
                        ContentValues().apply {
                            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                            put(MediaStore.MediaColumns.MIME_TYPE, APK_MIME_TYPE)
                            put(
                                MediaStore.MediaColumns.RELATIVE_PATH,
                                Environment.DIRECTORY_DOWNLOADS,
                            )
                        }
                    val resolver = activity.contentResolver
                    val uri =
                        resolver.insert(
                            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                            contentValues,
                        )
                    if (uri != null) {
                        apkFile.inputStream().use { input ->
                            resolver.openOutputStream(uri).use { output ->
                                input.copyTo(output!!)
                            }
                        }
                        val intent = Intent(Intent.ACTION_INSTALL_PACKAGE)
                        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        intent.data = uri
                        activity.startActivity(intent)
                    } else {
                        Log.e(TAG, "Resolver URI is null")
                        showToastOnMain(
                            activity,
                            "There was an error installing the release",
                            Toast.LENGTH_LONG,
                        )
                    }
                } else if (ContextCompat.checkSelfPermission(
                        activity,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    ) != PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        activity,
                        Manifest.permission.READ_EXTERNAL_STORAGE,
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    ActivityCompat.requestPermissions(
                        activity,
                        arrayOf(
                            Manifest.permission.WRITE_EXTERNAL_STORAGE,
                            Manifest.permission.READ_EXTERNAL_STORAGE,
                        ),
                        PERMISSION_REQUEST_CODE,
                    )
                } else {
                    val downloadDir =
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                    downloadDir.mkdirs()
                    val targetFile = File(downloadDir, fileName)
                    apkFile.inputStream().use { input ->
                        targetFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        val intent = Intent(Intent.ACTION_INSTALL_PACKAGE)
                        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        intent.data =
                            FileProvider.getUriForFile(
                                activity,
                                activity.packageName + ".provider",
                                targetFile,
                            )
                        activity.startActivity(intent)
                    } else {
                        val intent = Intent(Intent.ACTION_VIEW)
                        intent.setDataAndType(Uri.fromFile(targetFile), APK_MIME_TYPE)
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        activity.startActivity(intent)
                    }
                }
            } finally {
                apkFile.delete()
            }
        }

        /**
         * Delete previously downloaded APKs
         */
        fun cleanup(context: Context) {
            try {
                val fileName = updateFileName(context.getString(R.string.app_name))
                val prefix = fileName.removeSuffix("-update.apk") + "%"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val selection =
                        "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ? AND " +
                            "${MediaStore.MediaColumns.MIME_TYPE} = ?"
                    val deletedRows =
                        context.contentResolver.delete(
                            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                            selection,
                            arrayOf(prefix, APK_MIME_TYPE),
                        )
                    Log.i(TAG, "Deleted $deletedRows rows")
                } else {
                    val downloadDir =
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                    val targetFile = File(downloadDir, fileName)
                    if (targetFile.exists()) {
                        targetFile.delete()
                    }
                }
            } catch (ex: Exception) {
                Log.e(TAG, "Exception during cleanup", ex)
            }
        }

        fun hasPermissions(context: Context): Boolean =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ||
                (
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    ) == PackageManager.PERMISSION_GRANTED &&
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.READ_EXTERNAL_STORAGE,
                        ) == PackageManager.PERMISSION_GRANTED
                )
    }
}

@Serializable
data class Release(
    val version: Version,
    val downloadUrl: String?,
    val publishedAt: String?,
    val body: String?,
    val notes: List<String>,
)

data class ReleaseAsset(
    val name: String,
    val downloadUrl: String,
)
