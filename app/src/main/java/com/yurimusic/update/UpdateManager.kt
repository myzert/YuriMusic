/*
 * YuriMusic - an Android music player for YouTube Music
 * Copyright (C) 2026 myzert
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.yurimusic.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.FileProvider
import com.yurimusic.MainActivity
import com.yurimusic.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/** A newer release found on GitHub. */
data class UpdateInfo(
    val version: String,        // "1.2.0"
    val tag: String,            // "v1.2.0"
    val title: String,
    val notes: List<String>,    // cleaned-up bullet points
    val apkUrl: String,
    val apkName: String,
    val apkSize: Long,
    val pageUrl: String,
    val publishedAt: String
)

/**
 * In-app updater backed by GitHub Releases (myzert/YuriMusic):
 * check → notify (poster notification + in-app popup) → download with progress → install.
 */
object UpdateManager {
    private const val REPO = "myzert/YuriMusic"
    private const val API_LATEST = "https://api.github.com/repos/$REPO/releases/latest"
    const val RELEASES_PAGE = "https://github.com/$REPO/releases"
    private const val CHANNEL_ID = "yuri_updates"
    private const val NOTIF_ID = 4201
    const val EXTRA_OPEN_UPDATE = "yuri_open_update"

    private const val PREFS = "yuri_updates"
    private const val KEY_LAST_CHECK = "last_check"
    private const val KEY_SKIPPED = "skipped_version"
    private const val KEY_AUTO = "auto_check"
    private const val KEY_NOTIFY = "notify"
    private const val KEY_NOTIFIED = "notified_version"
    private const val KEY_POPUP_SHOWN = "popup_shown_at"

    /** Automatic checks run at most this often (GitHub allows 60 anonymous calls per hour). */
    private const val AUTO_INTERVAL_MS = 3 * 60 * 60 * 1000L

    private val http by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // ---------------- Settings ----------------
    fun isAutoCheck(c: Context) = prefs(c).getBoolean(KEY_AUTO, true)
    fun setAutoCheck(c: Context, v: Boolean) = prefs(c).edit().putBoolean(KEY_AUTO, v).apply()
    fun isNotifyEnabled(c: Context) = prefs(c).getBoolean(KEY_NOTIFY, true)
    fun setNotifyEnabled(c: Context, v: Boolean) = prefs(c).edit().putBoolean(KEY_NOTIFY, v).apply()
    fun lastCheck(c: Context) = prefs(c).getLong(KEY_LAST_CHECK, 0L)
    fun skipVersion(c: Context, version: String) = prefs(c).edit().putString(KEY_SKIPPED, version).apply()
    fun isSkipped(c: Context, version: String) = prefs(c).getString(KEY_SKIPPED, null) == version
    fun shouldAutoCheck(c: Context) =
        isAutoCheck(c) && System.currentTimeMillis() - lastCheck(c) > AUTO_INTERVAL_MS

    /** Show the popup at most once a day per version, like a Spotify promo. */
    fun shouldShowPopup(c: Context, version: String): Boolean {
        val key = "$KEY_POPUP_SHOWN:$version"
        return System.currentTimeMillis() - prefs(c).getLong(key, 0L) > 24 * 60 * 60 * 1000L
    }

    fun markPopupShown(c: Context, version: String) =
        prefs(c).edit().putLong("$KEY_POPUP_SHOWN:$version", System.currentTimeMillis()).apply()

    fun installedVersion(c: Context): String = runCatching {
        c.packageManager.getPackageInfo(c.packageName, 0).versionName ?: "0"
    }.getOrDefault("0")

    private fun isDebugBuild(c: Context) = (c.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    // ---------------- Check ----------------
    /** Returns the latest release if it is newer than this app, otherwise null. Throws on network errors. */
    suspend fun fetchUpdate(c: Context): UpdateInfo? = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(API_LATEST)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "YuriMusic-Updater")
            .build()
        val body = http.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IllegalStateException("GitHub returned ${res.code}")
            res.body?.string().orEmpty()
        }
        prefs(c).edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply()

        val json = JSONObject(body)
        val tag = json.optString("tag_name")
        val version = tag.removePrefix("v").removePrefix("V")
        if (version.isBlank() || !isNewer(version, installedVersion(c))) return@withContext null

        // Debug builds can only be updated by debug APKs (same signing key), release by release.
        val assets = json.optJSONArray("assets")
        val apks = (0 until (assets?.length() ?: 0)).mapNotNull { assets?.optJSONObject(it) }
            .filter { it.optString("name").endsWith(".apk", ignoreCase = true) }
        val preferred = if (isDebugBuild(c)) "-debug.apk" else "-release.apk"
        val apk = apks.firstOrNull { it.optString("name").endsWith(preferred, ignoreCase = true) }
            ?: apks.firstOrNull { !it.optString("name").contains("unsigned", ignoreCase = true) }
            ?: return@withContext null

        UpdateInfo(
            version = version,
            tag = tag,
            title = json.optString("name").ifBlank { "YuriMusic $tag" },
            notes = cleanNotes(json.optString("body")),
            apkUrl = apk.optString("browser_download_url"),
            apkName = apk.optString("name"),
            apkSize = apk.optLong("size"),
            pageUrl = json.optString("html_url").ifBlank { RELEASES_PAGE },
            publishedAt = json.optString("published_at").take(10)
        )
    }

    /** "1.10.0" > "1.9.2"; missing parts count as 0. */
    fun isNewer(remote: String, local: String): Boolean {
        fun parts(v: String) = v.split('.', '-', '+').map { p -> p.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
        val a = parts(remote)
        val b = parts(local)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    /** Turn GitHub's markdown release notes into short readable bullet points. */
    private fun cleanNotes(md: String): List<String> =
        md.lines()
            .map { it.trim() }
            .filter { it.startsWith("* ") || it.startsWith("- ") }
            .map { line ->
                line.drop(2)
                    .replace(Regex("\\s+by @\\S+ in https?://\\S+"), "")   // "by @user in <PR link>"
                    .replace(Regex("\\[([^\\]]+)]\\([^)]*\\)"), "$1")       // [text](link) -> text
                    .replace("**", "").replace("`", "")
                    .trim()
            }
            .filter { it.isNotBlank() && !it.startsWith("Full Changelog", ignoreCase = true) }
            .take(8)

    // ---------------- Download & install ----------------
    private fun updateDir(c: Context) = File(c.cacheDir, "updates").apply { mkdirs() }

    fun downloadedFile(c: Context, info: UpdateInfo): File? =
        File(updateDir(c), info.apkName).takeIf { it.exists() && (info.apkSize <= 0 || it.length() == info.apkSize) }

    /** Downloads the APK; [onProgress] gets 0f..1f (or -1f if the size is unknown). */
    suspend fun download(c: Context, info: UpdateInfo, onProgress: (Float, Long, Long) -> Unit): File =
        withContext(Dispatchers.IO) {
            downloadedFile(c, info)?.let { return@withContext it }
            // Remove older downloads
            updateDir(c).listFiles()?.forEach { it.delete() }
            val target = File(updateDir(c), info.apkName)
            val part = File(updateDir(c), info.apkName + ".part")
            val req = Request.Builder().url(info.apkUrl).header("User-Agent", "YuriMusic-Updater").build()
            http.newCall(req).execute().use { res ->
                if (!res.isSuccessful) throw IllegalStateException("Download failed (${res.code})")
                val body = res.body ?: throw IllegalStateException("Empty download")
                val total = body.contentLength().takeIf { it > 0 } ?: info.apkSize
                body.byteStream().use { input ->
                    part.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        var done = 0L
                        var lastReport = 0L
                        while (true) {
                            ensureActive()
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            done += n
                            if (done - lastReport > 128 * 1024 || done == total) {
                                lastReport = done
                                onProgress(if (total > 0) done.toFloat() / total else -1f, done, total)
                            }
                        }
                    }
                }
            }
            if (!part.renameTo(target)) throw IllegalStateException("Could not save the update")
            target
        }

    /** Android 8+: the user must allow YuriMusic to install apps once. */
    fun canInstall(c: Context): Boolean = c.packageManager.canRequestPackageInstalls()

    fun openInstallPermission(c: Context) {
        c.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${c.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun install(c: Context, apk: File) {
        val uri = FileProvider.getUriForFile(c, "${c.packageName}.updates", apk)
        c.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openReleasePage(c: Context, url: String = RELEASES_PAGE) {
        runCatching {
            c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    // ---------------- Notification with a poster ----------------
    /** Posts the "update available" notification once per version. */
    fun notifyIfNeeded(c: Context, info: UpdateInfo) {
        if (!isNotifyEnabled(c) || isSkipped(c, info.version)) return
        if (prefs(c).getString(KEY_NOTIFIED, null) == info.version) return
        if (!NotificationManagerCompat.from(c).areNotificationsEnabled()) return

        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "App updates", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "New versions of YuriMusic"
            }
        )
        val open = PendingIntent.getActivity(
            c, 77,
            Intent(c, MainActivity::class.java)
                .putExtra(EXTRA_OPEN_UPDATE, true)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val poster = runCatching { buildPoster(c, info) }.getOrNull()
        val summary = info.notes.firstOrNull() ?: "New features and fixes are ready."
        val builder = NotificationCompat.Builder(c, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_small)
            .setContentTitle("YuriMusic ${info.version} is here")
            .setContentText(summary)
            .setColor(0xFFA6FA04.toInt())
            .setContentIntent(open)
            .setAutoCancel(true)
            .addAction(0, "Update now", open)
        if (poster != null) {
            builder.setLargeIcon(poster)
                .setStyle(NotificationCompat.BigPictureStyle().bigPicture(poster).bigLargeIcon(null as Bitmap?).setSummaryText(summary))
        }
        runCatching { NotificationManagerCompat.from(c).notify(NOTIF_ID, builder.build()) }
        prefs(c).edit().putString(KEY_NOTIFIED, info.version).apply()
    }

    fun cancelNotification(c: Context) = NotificationManagerCompat.from(c).cancel(NOTIF_ID)

    /** 2:1 promo poster: lime gradient, the manga duo on the right, version text on the left. */
    fun buildPoster(c: Context, info: UpdateInfo): Bitmap {
        val w = 1024
        val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val bg = Paint().apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), 0xFFA6FA04.toInt(), 0xFF5BBF00.toInt(), Shader.TileMode.CLAMP)
        }
        cv.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)
        // Manga speed lines
        val lines = Paint().apply { color = 0x22000000; strokeWidth = 6f }
        for (i in 0 until 14) {
            val x = 560f + i * 40f
            cv.drawLine(x, 0f, x - 220f, h.toFloat(), lines)
        }
        BitmapFactory.decodeResource(c.resources, R.drawable.art_manga_duo_cutout)?.let { art ->
            val size = h * 1.05f
            cv.drawBitmap(art, null, RectF(w - size + 40f, h - size + 20f, w + 40f, h + 20f), Paint(Paint.FILTER_BITMAP_FLAG))
        }
        val ink = 0xFF111111.toInt()
        val pill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink }
        cv.drawRoundRect(RectF(56f, 64f, 296f, 124f), 30f, 30f, pill)
        cv.drawText("NEW UPDATE", 82f, 106f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFA6FA04.toInt(); textSize = 30f; typeface = Typeface.DEFAULT_BOLD
        })
        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 84f; typeface = Typeface.DEFAULT_BOLD }
        cv.drawText("YuriMusic", 56f, 236f, title)
        cv.drawText("v${info.version}", 56f, 330f, title)
        cv.drawText("Tap to update", 58f, 420f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCC111111.toInt(); textSize = 36f; typeface = Typeface.DEFAULT_BOLD
        })
        return bmp
    }
}
