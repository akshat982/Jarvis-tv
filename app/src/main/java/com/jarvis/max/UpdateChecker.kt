package com.jarvis.max

import android.app.Activity
import android.app.AlertDialog
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.widget.Toast
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

internal object UpdateChecker {
    private const val RELEASE_API = "https://api.github.com/repos/akshat982/Jarvis-tv/releases/latest"
    private const val APK_URL = "https://github.com/akshat982/Jarvis-tv/releases/latest/download/JARVIS-MAX-latest.apk"
    private const val APK_NAME = "JARVIS-MAX-V28.0.0.apk"
    private data class Release(val tag: String, val notes: String, val hasApk: Boolean)

    fun check(activity: Activity, manual: Boolean) {
        Thread {
            var release: Release? = null
            var failed = false
            try {
                val connection = (URL(RELEASE_API).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 7000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "JARVIS-MAX-UpdateChecker")
                }
                try {
                    if (connection.responseCode !in 200..299) throw java.io.IOException("Release lookup failed")
                    val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                    val assets = json.optJSONArray("assets")
                    var apkFound = false
                    if (assets != null) for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        if (asset.optString("name").endsWith(".apk", true) && asset.optString("state") == "uploaded") apkFound = true
                    }
                    release = Release(json.optString("tag_name"), json.optString("body"), apkFound)
                } finally { connection.disconnect() }
            } catch (_: Exception) { failed = true }

            activity.runOnUiThread {
                if (activity.isFinishing || activity.isDestroyed) return@runOnUiThread
                val installed = try { activity.packageManager.getPackageInfo(activity.packageName, 0).versionName ?: "0.0.0" } catch (_: Exception) { "0.0.0" }
                val latest = release
                if (failed || latest == null || latest.tag.isBlank()) {
                    if (manual) Toast.makeText(activity, "Could not check GitHub Releases. Check your internet connection.", Toast.LENGTH_LONG).show()
                    return@runOnUiThread
                }
                val available = latest.tag.removePrefix("v").substringBefore("-")
                val newer = compareVersions(available, installed.removeSuffix("-debug")) > 0
                if (newer && latest.hasApk) {
                    val preview = latest.notes.lineSequence().map { it.trim().removePrefix("-").removePrefix("*").trim() }
                        .filter { it.isNotBlank() && !it.startsWith("#") && !it.startsWith("http") }
                        .take(4).joinToString("\n• ") { it }.take(520)
                    AlertDialog.Builder(activity)
                        .setTitle("J.A.R.V.I.S. MAX update available")
                        .setMessage("Installed: $installed\nAvailable: ${latest.tag}\n\nWhat's new:\n• " +
                            (preview.ifBlank { "Release notes are available on GitHub." }) +
                            "\n\nThe APK will download using Android Download Manager. You will confirm installation.")
                        .setNegativeButton("LATER", null)
                        .setNeutralButton("RELEASE PAGE") { _, _ ->
                            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/akshat982/Jarvis-tv/releases/latest")))
                        }
                        .setPositiveButton("DOWNLOAD UPDATE") { _, _ -> download(activity) }
                        .show()
                } else if (newer && !latest.hasApk) {
                    if (manual) AlertDialog.Builder(activity).setTitle("Release found, APK not ready")
                        .setMessage("${latest.tag} is published, but no uploaded APK was found yet. Try again later.")
                        .setPositiveButton("OK", null).show()
                } else if (manual) {
                    AlertDialog.Builder(activity).setTitle("J.A.R.V.I.S. MAX is up to date")
                        .setMessage("Installed version: $installed\nLatest published release: ${latest.tag}")
                        .setPositiveButton("OK", null).show()
                }
            }
        }.start()
    }

    fun downloadLatest(activity: Activity) = download(activity)

    private fun download(activity: Activity) {
        try {
            val manager = activity.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val request = DownloadManager.Request(Uri.parse(APK_URL))
                .setTitle("J.A.R.V.I.S. MAX V28 update")
                .setDescription("Downloading the latest J.A.R.V.I.S. MAX TV APK")
                .setMimeType("application/vnd.android.package-archive")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(false)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, APK_NAME)

            var queuedDownloadId = -1L
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    if (intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) != queuedDownloadId) return
                    try { activity.unregisterReceiver(this) } catch (_: Exception) {}
                    val query = DownloadManager.Query().setFilterById(queuedDownloadId)
                    manager.query(query).use { cursor ->
                        if (cursor != null && cursor.moveToFirst() &&
                            cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) == DownloadManager.STATUS_SUCCESSFUL) {
                            val uri = manager.getUriForDownloadedFile(queuedDownloadId)
                            if (uri != null) openInstaller(activity, uri)
                            else Toast.makeText(activity, "Download finished. Open Downloads to install the APK.", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(activity, "APK download failed. Check your internet and try again.", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
            if (Build.VERSION.SDK_INT >= 33) activity.registerReceiver(receiver, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE), Context.RECEIVER_NOT_EXPORTED)
            else { activity.registerReceiver(receiver, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)) }
            queuedDownloadId = manager.enqueue(request)
            Toast.makeText(activity, "Download started. Check Android notifications for progress.", Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            Toast.makeText(activity, "Android Download Manager is unavailable. Open the release page to download the APK.", Toast.LENGTH_LONG).show()
            try { activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/akshat982/Jarvis-tv/releases/latest"))) } catch (_: Exception) {}
        }
    }


    private fun openInstaller(activity: Activity, uri: Uri) {
        if (Build.VERSION.SDK_INT >= 26 && !activity.packageManager.canRequestPackageInstalls()) {
            try {
                val settings = Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${activity.packageName}"))
                activity.startActivity(settings)
                Toast.makeText(activity, "Allow installs for J.A.R.V.I.S. MAX, then open the downloaded APK from Downloads.", Toast.LENGTH_LONG).show()
            } catch (_: Exception) {
                Toast.makeText(activity, "Allow this app to install unknown apps in Android Settings, then open the APK from Downloads.", Toast.LENGTH_LONG).show()
            }
            return
        }
        try {
            val install = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            activity.startActivity(install)
        } catch (_: Exception) {
            Toast.makeText(activity, "APK downloaded. Open Downloads and select the J.A.R.V.I.S. MAX APK to install.", Toast.LENGTH_LONG).show()
        }
    }

    private fun compareVersions(a: String, b: String): Int {
        val left = a.split(".").map { it.toIntOrNull() ?: 0 }
        val right = b.split(".").map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(left.size, right.size)) {
            val x = left.getOrElse(i) { 0 }; val y = right.getOrElse(i) { 0 }
            if (x != y) return x.compareTo(y)
        }
        return 0
    }
}
