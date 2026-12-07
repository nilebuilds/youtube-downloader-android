package com.hasuna.dl

import android.net.Uri
import com.hasuna.dl.core.VideoSource

object SourceConfig : VideoSource {
    override val displayName = "يوتيوب"
    override fun accepts(url: String): Boolean {
        val u = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        val host = (u.host ?: return false).lowercase().removePrefix("www.").removePrefix("m.")
        val path = u.path ?: ""
        return when {
            host == "youtu.be" -> path.length > 1
            host == "youtube.com" || host == "music.youtube.com" ->
                (path == "/watch" && u.getQueryParameter("v") != null) ||
                path.startsWith("/shorts/") || path.startsWith("/live/") || path.startsWith("/embed/")
            else -> false
        }
    }
}
