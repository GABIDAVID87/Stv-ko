package com.segovia.tv.playback

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast

/**
 * Segovia TV -> Kodi nativo integrado en el MISMO APK.
 * Kodi no se instala ni se abre como una app externa: su Main NativeActivity
 * recibe ACTION_VIEW y el código C++ original de Kodi procesa la URL.
 */
class ExternalPlayerLauncher(private val activity: Activity) {

    companion object {
        private const val TAG = "SegoviaKodi"
        private const val WORKER = "https://segovia-tv-proxy.guadianesgalaxi.workers.dev"

        const val REQUEST_RCTV_PROGRESS = 7401 // Conservado por compatibilidad con MainActivity.
        const val EXTRA_BANNER_URL = "segovia_banner_url"
        const val EXTRA_NEXT_URL = "segovia_next_episode_url"
        const val EXTRA_NEXT_TITLE = "segovia_next_episode_title"
        const val EXTRA_NEXT_SEASON = "segovia_next_episode_season"
        const val EXTRA_NEXT_EPISODE = "segovia_next_episode_number"
        const val EXTRA_CONTENT_TYPE = "content_type"
        const val EXTRA_FROM_EXTERNAL = "from_external"
        const val EXTRA_SERIES_TITLE = "series_title"
        const val EXTRA_SEASON = "season"
        const val EXTRA_EPISODE = "episode"
        const val EXTRA_SEGOVIA_URLS = "segovia_direct_urls"
        const val EXTRA_SEGOVIA_TITLES = "segovia_direct_titles"
        const val EXTRA_SEGOVIA_POSTERS = "segovia_direct_posters"
        const val EXTRA_SEGOVIA_START_INDEX = "segovia_direct_start_index"
        const val EXTRA_SEGOVIA_SERIES_TITLE = "segovia_series_title"
        const val EXTRA_SEGOVIA_SEASON = "segovia_season"
        const val EXTRA_SEGOVIA_EPISODE = "segovia_episode"
        const val EXTRA_SEGOVIA_PROGRESS_JSON = "segovia_progress_json"
        const val EXTRA_START_POSITION_MS = "position"
    }

    fun preferredPackage(): String = activity.packageName
    fun preferredName(): String = "Kodi integrado"
    fun save(packageName: String, label: String) { /* Kodi es el reproductor integrado fijo. */ }
    fun players(): List<android.content.pm.ResolveInfo> = emptyList()

    private fun normalizeUrl(raw: String): String {
        val url = raw.trim()
        if (url.isBlank()) return ""
        if (url.startsWith("/video?")) return WORKER + url
        if (url.startsWith("video?")) return "$WORKER/$url"
        if (url.startsWith("undefined/video?", true)) return "$WORKER/${url.substringAfter("undefined/")}"
        if (url.startsWith("null/video?", true)) return "$WORKER/${url.substringAfter("null/")}"
        if (!url.startsWith("http://") && !url.startsWith("https://") && !url.contains("/")) {
            return "$WORKER/video?id=$url"
        }
        return url
    }

    private fun openKodi(url: String, title: String, extras: Intent.() -> Unit = {}) {
        if (url.isBlank()) {
            Toast.makeText(activity, "No hay URL de reproducción", Toast.LENGTH_LONG).show()
            return
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                component = ComponentName(activity.packageName, "${activity.packageName}.Main")
                setDataAndType(Uri.parse(url), "video/*")
                putExtra(Intent.EXTRA_TITLE, title)
                putExtra("title", title)
                putExtra(EXTRA_FROM_EXTERNAL, true)
                extras()
            }
            Log.i(TAG, "Enviando URL al reproductor nativo de Kodi: $url")
            activity.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "No se pudo iniciar Main de Kodi", e)
            Toast.makeText(activity, "No se pudo abrir el reproductor Kodi: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    /** Kodi recibe una URL por ACTION_VIEW. En esta primera integración se inicia el capítulo elegido. */
    fun playM3U(
        urls: List<String>,
        titles: List<String>,
        posters: List<String>,
        seriesTitle: String? = null,
        season: Int? = null,
        episode: Int? = null,
        bannerUrl: String? = null,
        startPositionMs: Long = 0L
    ) {
        val index = urls.indices.firstOrNull { normalizeUrl(urls[it]).isNotBlank() }
        if (index == null) {
            Toast.makeText(activity, "No hay capítulos para reproducir", Toast.LENGTH_LONG).show()
            return
        }
        val title = titles.getOrNull(index).orEmpty().ifBlank { seriesTitle.orEmpty() }
        openKodi(normalizeUrl(urls[index]), title) {
            putExtra(EXTRA_CONTENT_TYPE, "series")
            putExtra(EXTRA_SERIES_TITLE, seriesTitle)
            putExtra(EXTRA_SEGOVIA_SERIES_TITLE, seriesTitle)
            season?.let { putExtra(EXTRA_SEASON, it.toString()); putExtra(EXTRA_SEGOVIA_SEASON, it) }
            episode?.let { putExtra(EXTRA_EPISODE, it.toString()); putExtra(EXTRA_SEGOVIA_EPISODE, it) }
            bannerUrl?.let { putExtra(EXTRA_BANNER_URL, it) }
            putStringArrayListExtra(EXTRA_SEGOVIA_URLS, ArrayList(urls.map(::normalizeUrl)))
            putStringArrayListExtra(EXTRA_SEGOVIA_TITLES, ArrayList(titles))
            putStringArrayListExtra(EXTRA_SEGOVIA_POSTERS, ArrayList(posters))
            putExtra(EXTRA_SEGOVIA_START_INDEX, index)
            if (startPositionMs > 0) putExtra(EXTRA_START_POSITION_MS, startPositionMs)
        }
    }

    fun play(
        url: String,
        title: String,
        bannerUrl: String? = null,
        nextUrl: String? = null,
        nextTitle: String? = null,
        nextSeason: Int? = null,
        nextEpisode: Int? = null,
        startPositionMs: Long = 0L
    ) {
        openKodi(normalizeUrl(url), title) {
            putExtra(EXTRA_CONTENT_TYPE, "movie")
            bannerUrl?.let { putExtra(EXTRA_BANNER_URL, it) }
            nextUrl?.let { putExtra(EXTRA_NEXT_URL, normalizeUrl(it)) }
            nextTitle?.let { putExtra(EXTRA_NEXT_TITLE, it) }
            nextSeason?.let { putExtra(EXTRA_NEXT_SEASON, it) }
            nextEpisode?.let { putExtra(EXTRA_NEXT_EPISODE, it) }
            if (startPositionMs > 0) putExtra(EXTRA_START_POSITION_MS, startPositionMs)
        }
    }
}
