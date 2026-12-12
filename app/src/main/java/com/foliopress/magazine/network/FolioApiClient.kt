package com.foliopress.magazine.network

import android.content.Context
import com.foliopress.magazine.data.IssueDto
import com.foliopress.magazine.model.Issue
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import com.google.gson.reflect.TypeToken
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.URL
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference

data class SyncSignalEvent(
    val version: Long,
    val event: String,
    val issueId: String? = null,
    val title: String = "",
    val timestamp: Long = 0L
)

/**
 * Lightweight zero-dependency HTTP client with automatic LAN, Emulator, and USB auto-discovery.
 * Connects seamlessly on both physical Android phones over Wi-Fi and Android Emulators.
 */
class FolioApiClient(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson: Gson = GsonBuilder().create()

    fun getServerUrl(): String {
        val raw = prefs.getString(KEY_SERVER_URL, DEFAULT_LAN_URL) ?: DEFAULT_LAN_URL
        return raw.trim().trimEnd('/')
    }

    fun setServerUrl(url: String) {
        val cleaned = normalizeUrl(url)
        if (cleaned.isNotEmpty()) {
            prefs.edit().putString(KEY_SERVER_URL, cleaned).apply()
        }
    }

    private fun normalizeUrl(raw: String): String {
        var s = raw.trim().trimEnd('/')
        if (s.isBlank()) return ""
        if (!s.startsWith("http://") && !s.startsWith("https://")) {
            s = "http://$s"
        }
        val afterProto = s.substringAfter("://")
        if (!afterProto.contains(':') && !afterProto.contains('/')) {
            s = "$s:$DEFAULT_PORT"
        }
        return s
    }

    fun checkHealth(overrideUrl: String? = null, timeoutMs: Int = 900): Boolean {
        val base = (overrideUrl ?: getServerUrl()).trim().trimEnd('/')
        if (base.isBlank()) return false
        return runCatching {
            val conn = (URL("$base/api/health").openConnection() as HttpURLConnection).apply {
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                requestMethod = "GET"
            }
            val code = conn.responseCode
            val body = if (code == 200) conn.inputStream.bufferedReader().use { it.readText() } else ""
            conn.disconnect()
            code == 200 && body.contains("folio-press-backend")
        }.getOrDefault(false)
    }

    /**
     * Automatically finds a reachable FOLIO backend:
     * 1. Saved server URL
     * 2. Known fast candidates (Emulator 10.0.2.2, USB 127.0.0.1, default LAN IP)
     * 3. Parallel /24 Wi-Fi subnet scan across all active IPv4 interfaces on the phone
     */
    fun discoverWorkingServerUrl(): String? {
        val saved = getServerUrl()
        val fastCandidates = listOf(
            saved,
            DEFAULT_LAN_URL,
            EMULATOR_URL,
            LOCALHOST_URL
        ).filter { it.isNotBlank() }.distinct()

        // Try saved first synchronously (~10ms on same LAN)
        if (saved.isNotBlank() && checkHealth(saved, timeoutMs = 850)) {
            return saved
        }

        // Probe fast known candidates in parallel
        probeInParallel(fastCandidates.filter { it != saved }, timeoutMs = 950)?.let { found ->
            setServerUrl(found)
            return found
        }

        // Fallback: scan local Wi-Fi /24 subnets (e.g. 192.168.1.1..254) concurrently
        val subnetHosts = collectLocalSubnetCandidates()
        if (subnetHosts.isNotEmpty()) {
            probeInParallel(subnetHosts, timeoutMs = 380, poolSize = 48)?.let { found ->
                setServerUrl(found)
                return found
            }
        }
        return null
    }

    private fun probeInParallel(
        urls: List<String>,
        timeoutMs: Int,
        poolSize: Int = 8
    ): String? {
        if (urls.isEmpty()) return null
        val pool = Executors.newFixedThreadPool(minOf(poolSize, urls.size))
        val winner = AtomicReference<String?>(null)
        return try {
            val tasks = urls.map { candidate ->
                Callable<String?> {
                    if (winner.get() != null) return@Callable null
                    if (checkHealth(candidate, timeoutMs)) {
                        winner.compareAndSet(null, candidate)
                        candidate
                    } else {
                        null
                    }
                }
            }
            val futures = pool.invokeAll(tasks)
            winner.get() ?: futures.firstNotNullOfOrNull { runCatching { it.get() }.getOrNull() }
        } catch (_: Exception) {
            null
        } finally {
            pool.shutdownNow()
        }
    }

    private fun collectLocalSubnetCandidates(): List<String> {
        val out = LinkedHashSet<String>()
        runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
            for (iface in ifaces) {
                if (!iface.isUp || iface.isLoopback) continue
                for (addr in iface.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        val ip = addr.hostAddress ?: continue
                        val parts = ip.split('.')
                        if (parts.size == 4) {
                            val prefix = "${parts[0]}.${parts[1]}.${parts[2]}"
                            val selfLast = parts[3].toIntOrNull()
                            for (host in 1..254) {
                                if (host != selfLast) {
                                    out.add("http://$prefix.$host:$DEFAULT_PORT")
                                }
                            }
                        }
                    }
                }
            }
        }
        return out.toList()
    }

    fun fetchSyncStatus(autoDiscover: Boolean = false): SyncSignalEvent? {
        val current = getServerUrl()
        fetchSyncStatusFromBase(current)?.let { return it }
        if (!autoDiscover) return null
        val discovered = discoverWorkingServerUrl() ?: return null
        return fetchSyncStatusFromBase(discovered)
    }

    private fun fetchSyncStatusFromBase(base: String): SyncSignalEvent? {
        if (base.isBlank()) return null
        return runCatching {
            val conn = (URL("$base/api/sync-status").openConnection() as HttpURLConnection).apply {
                connectTimeout = 1800
                readTimeout = 2500
                requestMethod = "GET"
            }
            if (conn.responseCode != 200) {
                conn.disconnect()
                return null
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            gson.fromJson(body, SyncSignalEvent::class.java)
        }.getOrNull()
    }

    /**
     * Subscribes to Server-Sent Events (/api/sync-stream) so the backend immediately pushes a signal
     * whenever Web Studio publishes, updates, or deletes a magazine.
     */
    fun listenForSyncSignals(
        shouldContinue: () -> Boolean,
        onConnected: (Boolean) -> Unit,
        onSignal: (SyncSignalEvent) -> Unit
    ) {
        val saved = getServerUrl()
        val base = when {
            saved.isNotBlank() && checkHealth(saved, timeoutMs = 900) -> saved
            else -> discoverWorkingServerUrl()
        }
        if (base.isNullOrBlank()) {
            onConnected(false)
            return
        }

        var conn: HttpURLConnection? = null
        try {
            conn = (URL("$base/api/sync-stream").openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 45000 // Server sends ": ping" keepalive every 25s
                requestMethod = "GET"
                setRequestProperty("Accept", "text/event-stream")
                setRequestProperty("Cache-Control", "no-cache")
            }
            if (conn.responseCode != 200) {
                onConnected(false)
                return
            }

            onConnected(true)
            val reader = BufferedReader(InputStreamReader(conn.inputStream))
            var currentEvent = "message"
            val dataLines = StringBuilder()

            while (shouldContinue()) {
                val line = reader.readLine() ?: break
                if (line.startsWith(":")) {
                    // Heartbeat comment keeps socket alive
                    continue
                }
                if (line.isEmpty()) {
                    if (dataLines.isNotEmpty()) {
                        val json = dataLines.toString().trim()
                        dataLines.clear()
                        val parsed = runCatching { gson.fromJson(json, SyncSignalEvent::class.java) }.getOrNull()
                        if (parsed != null) {
                            onSignal(parsed.copy(event = currentEvent))
                        }
                    }
                    currentEvent = "message"
                } else if (line.startsWith("event:")) {
                    currentEvent = line.removePrefix("event:").trim()
                } else if (line.startsWith("data:")) {
                    if (dataLines.isNotEmpty()) dataLines.append('\n')
                    dataLines.append(line.removePrefix("data:").trim())
                }
            }
        } catch (_: Exception) {
            onConnected(false)
        } finally {
            runCatching { conn?.disconnect() }
        }
    }

    fun fetchIssues(autoDiscover: Boolean = true): List<Issue>? {
        val direct = fetchIssuesFromBase(getServerUrl())
        if (direct != null) return direct
        if (!autoDiscover) return null
        val discovered = discoverWorkingServerUrl() ?: return null
        return fetchIssuesFromBase(discovered)
    }

    private fun fetchIssuesFromBase(base: String): List<Issue>? {
        if (base.isBlank()) return null
        return runCatching {
            val conn = (URL("$base/api/issues").openConnection() as HttpURLConnection).apply {
                connectTimeout = 2500
                readTimeout = 6000
                requestMethod = "GET"
            }
            val code = conn.responseCode
            if (code != 200) {
                conn.disconnect()
                return null
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val root = gson.fromJson(body, JsonObject::class.java)
            val arr = root.getAsJsonArray("issues") ?: return null
            val listType = object : TypeToken<List<IssueDto>>() {}.type
            val dtos: List<IssueDto> = gson.fromJson(arr, listType)
            dtos.map { it.toModel() }
        }.getOrNull()
    }

    fun downloadFile(urlStr: String, destFile: File): Boolean {
        return runCatching {
            val tmp = File(destFile.parentFile, "${destFile.name}.part")
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 60000
                instanceFollowRedirects = true
                requestMethod = "GET"
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return false
            }
            conn.inputStream.use { input ->
                FileOutputStream(tmp).use { output ->
                    input.copyTo(output)
                }
            }
            conn.disconnect()
            if (tmp.exists() && tmp.length() > 0) {
                if (destFile.exists()) destFile.delete()
                tmp.renameTo(destFile)
                true
            } else {
                tmp.delete()
                false
            }
        }.getOrDefault(false)
    }

    companion object {
        private const val PREFS_NAME = "folio_backend_prefs"
        private const val KEY_SERVER_URL = "server_url"
        private const val DEFAULT_PORT = 8787
        const val DEFAULT_LAN_URL = "http://192.168.1.109:8787"
        const val EMULATOR_URL = "http://10.0.2.2:8787"
        const val LOCALHOST_URL = "http://127.0.0.1:8787"
    }
}
