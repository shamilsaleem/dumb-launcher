package com.dumpphone.launcher.data

import android.net.Uri

object UrlBuilder {
    fun buildUrl(endpoint: String, query: String): String =
        endpoint.replace("%s", Uri.encode(query.trim()))

    fun endpointProblem(endpoint: String): String? {
        val value = endpoint.trim()
        if (value.isEmpty()) return "BAD URL"
        if (!value.contains("%s")) return "ENDPOINT NEEDS %s"
        if (!value.startsWith("https://") && !value.startsWith("http://")) return "BAD URL"
        val parsed = runCatching { Uri.parse(value) }.getOrNull() ?: return "BAD URL"
        if (parsed.host.isNullOrBlank()) return "BAD URL"
        return null
    }

    fun isInsecure(endpoint: String): Boolean =
        endpoint.trim().startsWith("http://")
}
