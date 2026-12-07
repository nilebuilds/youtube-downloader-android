package com.hasuna.dl.core

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import com.hasuna.dl.BuildConfig
import java.io.File
import java.util.UUID

enum class Quality(val label: String, val audio: Boolean = false, val height: Int = 0) {
    BEST("أعلى جودة"),
    P1080("1080p", height = 1080),
    P720("720p", height = 720),
    P480("480p", height = 480),
    P360("360p", height = 360),
    M4A("صوت فقط (M4A)", audio = true),
    MP3("صوت فقط (MP3)", audio = true);
    companion object {
        fun available() = values().filter { com.hasuna.dl.BuildConfig.HAS_FFMPEG || it != MP3 }
    }
}

sealed class Outcome {
    data class Saved(val name: String, val uri: Uri?, val size: Long) : Outcome()
    object Cancelled : Outcome()
    data class Failed(val kind: Kind, val detail: String) : Outcome()
    enum class Kind { LOGIN, BOT, NETWORK, OTHER }
}

object Downloader {
    @Volatile private var ready = false

    @Synchronized
    fun init(ctx: Context) {
        if (ready) return
        YoutubeDL.getInstance().init(ctx.applicationContext)
        if (BuildConfig.HAS_FFMPEG) {
            val c = Class.forName("com.yausername.ffmpeg.FFmpeg")
            val inst = c.getMethod("getInstance").invoke(null)
            c.getMethod("init", Context::class.java).invoke(inst, ctx.applicationContext)
        }
        ready = true
    }

    /** Pulls the newest stable yt-dlp so sites changing their pages doesn't break the app. */
    fun updateEngine(ctx: Context): String? = try {
        val r = YoutubeDL.getInstance().updateYoutubeDL(ctx.applicationContext, YoutubeDL.UpdateChannel.STABLE)
        YoutubeDL.getInstance().version(ctx.applicationContext) ?: r?.name
    } catch (e: Exception) { null }

    fun cancel(id: String) { YoutubeDL.getInstance().destroyProcessById(id) }

    fun run(ctx: Context, url: String, q: Quality, id: String,
            onProgress: (Int, Long) -> Unit): Outcome {
        val tmp = File(ctx.cacheDir, "dl/" + UUID.randomUUID()).apply { mkdirs() }
        try {
            val req = YoutubeDLRequest(url)
            req.addOption("--no-playlist")
            req.addOption("--no-mtime")
            req.addOption("-o", tmp.absolutePath + "/%(title).80B [%(id)s].%(ext)s")
            req.addOption("--restrict-filenames")
            val ff = BuildConfig.HAS_FFMPEG
            when {
                !ff && q.audio -> req.addOption("-f", "ba[ext=m4a]/ba")
                !ff && q == Quality.BEST -> req.addOption("-f", "b[ext=mp4]/b")
                !ff -> req.addOption("-f", "b[height<=${q.height}][ext=mp4]/b[height<=${q.height}]/b")
                q == Quality.MP3 -> { req.addOption("-f", "ba/b"); req.addOption("-x"); req.addOption("--audio-format", "mp3") }
                q == Quality.M4A -> { req.addOption("-f", "ba[ext=m4a]/ba/b"); req.addOption("-x"); req.addOption("--audio-format", "m4a") }
                q == Quality.BEST -> {
                    req.addOption("-f", "bv*[ext=mp4]+ba[ext=m4a]/bv*+ba/b")
                    req.addOption("--merge-output-format", "mp4")
                }
                else -> {
                    val h = q.height
                    req.addOption("-f", "bv*[height<=$h][ext=mp4]+ba[ext=m4a]/bv*[height<=$h]+ba/b[height<=$h]/b")
                    req.addOption("--merge-output-format", "mp4")
                }
            }
            YoutubeDL.getInstance().execute(req, id) { p, eta, _ -> onProgress(p.toInt().coerceIn(0, 100), eta) }
            val out = tmp.listFiles { f -> f.isFile && !f.name.endsWith(".part") && !f.name.endsWith(".ytdl") }
                ?.maxByOrNull { it.length() }
                ?: return Outcome.Failed(Outcome.Kind.OTHER, "no output file")
            val uri = exportToDownloads(ctx, out)
            return Outcome.Saved(out.name, uri, out.length())
        } catch (e: YoutubeDL.CanceledException) {
            return Outcome.Cancelled
        } catch (e: Exception) {
            val m = (e.message ?: e.toString())
            val l = m.lowercase()
            val kind = when {
                "not a bot" in l || "confirm you" in l -> Outcome.Kind.BOT
                "login" in l || "log in" in l || "sign in" in l || "private" in l || "cookies" in l ||
                    "cannot parse data" in l || "this video is only available" in l -> Outcome.Kind.LOGIN
                "unable to download" in l && ("resolve" in l || "timed out" in l || "network" in l) -> Outcome.Kind.NETWORK
                "name or service not known" in l || "unreachable" in l -> Outcome.Kind.NETWORK
                else -> Outcome.Kind.OTHER
            }
            return Outcome.Failed(kind, m.lines().lastOrNull { it.contains("ERROR") } ?: m.take(300))
        } finally {
            tmp.deleteRecursively()
        }
    }

    private fun mime(f: File) = when (f.extension.lowercase()) {
        "mp4" -> "video/mp4"; "mkv" -> "video/x-matroska"; "webm" -> "video/webm"
        "mp3" -> "audio/mpeg"; "m4a" -> "audio/mp4"; else -> "application/octet-stream"
    }

    private fun exportToDownloads(ctx: Context, f: File): Uri? {
        if (Build.VERSION.SDK_INT >= 29) {
            val cv = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, f.name)
                put(MediaStore.Downloads.MIME_TYPE, mime(f))
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv)!!
            ctx.contentResolver.openOutputStream(uri)!!.use { o -> f.inputStream().use { it.copyTo(o) } }
            cv.clear(); cv.put(MediaStore.Downloads.IS_PENDING, 0)
            ctx.contentResolver.update(uri, cv, null, null)
            return uri
        }
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).apply { mkdirs() }
        val dst = File(dir, f.name)
        f.copyTo(dst, overwrite = true)
        android.media.MediaScannerConnection.scanFile(ctx, arrayOf(dst.absolutePath), null, null)
        return Uri.fromFile(dst)
    }
}
