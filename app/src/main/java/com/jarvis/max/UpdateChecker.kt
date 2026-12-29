package com.jarvis.max

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

internal object UpdateChecker {
    private const val RELEASE_API = "https://api.github.com/repos/akshat982/Jarvis-tv/releases/latest"
    private const val APK_URL = "https://github.com/akshat982/Jarvis-tv/releases/latest/download/JARVIS-MAX-latest.apk"

    fun check(activity: Activity, manual: Boolean) {
        Thread {
            var latest = ""
            var error = false
            try {
                val connection = (URL(RELEASE_API).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 7000
                    readTimeout = 9000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "JARVIS-MAX-UpdateChecker")
                }
                try {
                    if (connection.responseCode !in 200..299) throw java.io.IOException("Release lookup failed")
                    latest = JSONObject(connection.inputStream.bufferedReader().use { it.readText() }).optString("tag_name")
                } finally {
                    connection.disconnect()
                }
            } catch (_: Exception) { error = true }

            activity.runOnUiThread {
                if (activity.isFinishing || activity.isDestroyed) return@runOnUiThread
                val installed = try { activity.packageManager.getPackageInfo(activity.packageName, 0).versionName ?: "0.0.0" } catch (_: Exception) { "0.0.0" }
                if (error || latest.isBlank()) {
                    if (manual) Toast.makeText(activity, "Could not check GitHub Releases. Check your internet connection.", Toast.LENGTH_LONG).show()
                    return@runOnUiThread
                }
                val available = latest.removePrefix("v").substringBefore("-")
                if (compareVersions(available, installed.removeSuffix("-debug")) > 0) {
                    AlertDialog.Builder(activity)
                        .setTitle("J.A.R.V.I.S. MAX update available")
                        .setMessage("Installed: $installed\nAvailable: $latest\n\nDownload the latest APK? Android will ask you to confirm installation.")
                        .setNegativeButton("LATER", null)
                        .setPositiveButton("DOWNLOAD UPDATE") { _, _ ->
                            try { activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(APK_URL))) }
                            catch (_: Exception) { Toast.makeText(activity, "No compatible browser is available.", Toast.LENGTH_LONG).show() }
                        }.show()
                } else if (manual) {
                    AlertDialog.Builder(activity).setTitle("J.A.R.V.I.S. MAX is up to date")
                        .setMessage("Installed version: $installed\nLatest published release: $latest")
                        .setPositiveButton("OK", null).show()
                }
            }
        }.start()
    }

    private fun compareVersions(a: String, b: String): Int {
        val left = a.split(".").map { it.toIntOrNull() ?: 0 }
        val right = b.split(".").map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(left.size, right.size)) {
            val x = left.getOrElse(i) { 0 }
            val y = right.getOrElse(i) { 0 }
            if (x != y) return x.compareTo(y)
        }
        return 0
    }
}
