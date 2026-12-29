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

    private data class Release(val tag: String, val notes: String, val hasApk: Boolean)

    fun check(activity: Activity, manual: Boolean) {
        Thread {
            var release: Release? = null
            var failed = false
            try {
                val connection = (URL(RELEASE_API).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 7000
                    readTimeout = 9000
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
                        if (asset.optString("name").endsWith(".apk", ignoreCase = true) && asset.optString("state") == "uploaded") apkFound = true
                    }
                    release = Release(json.optString("tag_name"), json.optString("body"), apkFound)
                } finally {
                    connection.disconnect()
                }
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
                    val message = "Installed: $installed\nAvailable: ${latest.tag}\n\nWhat's new:\n• " +
                        (preview.ifBlank { "Release notes are available on GitHub." }) +
                        "\n\nAndroid will ask you to confirm installation."
                    AlertDialog.Builder(activity)
                        .setTitle("J.A.R.V.I.S. MAX update available")
                        .setMessage(message)
                        .setNegativeButton("LATER", null)
                        .setNeutralButton("RELEASE PAGE") { _, _ ->
                            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/akshat982/Jarvis-tv/releases/latest")))
                        }
                        .setPositiveButton("DOWNLOAD UPDATE") { _, _ ->
                            try { activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(APK_URL))) }
                            catch (_: Exception) { Toast.makeText(activity, "No compatible browser is available.", Toast.LENGTH_LONG).show() }
                        }.show()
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
