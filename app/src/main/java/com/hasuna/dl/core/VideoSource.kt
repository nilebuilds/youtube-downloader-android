package com.hasuna.dl.core

/** A supported site. The UI knows nothing about specific sites; each app flavor supplies one. */
interface VideoSource {
    val displayName: String      // used in Arabic messages
    fun accepts(url: String): Boolean
}

fun extractUrl(text: String): String? =
    Regex("""https?://[^\s<>"']+""").find(text)?.value?.trimEnd('.', ',', ')', '،')
