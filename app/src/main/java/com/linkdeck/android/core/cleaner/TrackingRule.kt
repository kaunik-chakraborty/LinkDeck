package com.linkdeck.android.core.cleaner

internal data class TrackingRule(
    val id: String,
    val parameters: Set<String>,
    val prefixes: List<String> = emptyList(),
    val hosts: Set<String> = emptySet(),
    val domains: Set<String> = emptySet(),
    val paths: Set<String> = emptySet(),
    val pathPrefixes: List<String> = emptyList(),
    val pathPatterns: List<String> = emptyList(),
    val excludedHosts: Set<String> = emptySet(),
    val excludedPaths: Set<String> = emptySet()
) {
    private val compiledPaths = pathPatterns.map(::Regex)

    fun appliesTo(host: String, path: String): Boolean {
        if (host in excludedHosts || path in excludedPaths) return false
        if ((hosts.isNotEmpty() || domains.isNotEmpty()) && host !in hosts &&
            domains.none { onDomain(host, it) }) return false
        return (paths.isEmpty() && pathPrefixes.isEmpty() && compiledPaths.isEmpty()) ||
            path in paths || pathPrefixes.any(path::startsWith) || compiledPaths.any { it.matches(path) }
    }

    companion object {
        fun onDomain(host: String, domain: String): Boolean =
            host == domain || host.endsWith(".$domain")
    }
}
