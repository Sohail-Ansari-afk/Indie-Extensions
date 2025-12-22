package eu.kanade.tachiyomi.multisrc.indianmovietheme

import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import eu.kanade.tachiyomi.animesource.model.AnimesPage
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.animesource.model.SEpisode
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.ParsedAnimeHttpSource
import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.util.asJsoup
import okhttp3.Request
import okhttp3.Response
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.text.SimpleDateFormat
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import android.app.Application
import android.content.SharedPreferences
import androidx.preference.EditTextPreference
import androidx.preference.PreferenceScreen
import eu.kanade.tachiyomi.animesource.ConfigurableAnimeSource

abstract class IndianMovieTheme(
    override val lang: String,
    override val name: String,
    val defaultBaseUrl: String,
) : ParsedAnimeHttpSource(), ConfigurableAnimeSource {

    private val preferences: SharedPreferences by lazy {
        Injekt.get<Application>().getSharedPreferences("source_$id", 0x0000)
    }

    override val baseUrl: String by lazy {
        preferences.getString(BASE_URL_PREF, defaultBaseUrl)!!
    }

    override fun setupPreferenceScreen(screen: PreferenceScreen) {
        val baseUrlPref = EditTextPreference(screen.context).apply {
            key = BASE_URL_PREF
            title = "Source URL"
            summary = baseUrl
            dialogTitle = "Source URL"
            dialogMessage = "Enter the new valid URL. Default: $defaultBaseUrl"
        }
        baseUrlPref.setOnPreferenceChangeListener { _, newValue ->
            try {
                val res = preferences.edit().putString(BASE_URL_PREF, newValue as String).commit()
                res
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
        }
        screen.addPreference(baseUrlPref)
    }

    companion object {
        private const val BASE_URL_PREF = "override_base_url"
    }

    override val supportsLatest = true

    // Popular Anime (Home Page)
    override fun popularAnimeRequest(page: Int): Request {
        return GET("$baseUrl/page/$page/")
    }

    override fun popularAnimeSelector(): String = "article.post-item"

    override fun popularAnimeFromElement(element: Element): SAnime {
        val anime = SAnime.create()
        anime.title = element.select("h2 > a").text()
        anime.thumbnail_url = element.select("img").attr("src").ifEmpty { element.select("img").attr("data-src") }
        anime.setUrlWithoutDomain(element.select("a").attr("href"))
        return anime
    }

    override fun popularAnimeNextPageSelector(): String = "a.next.page-numbers"

    // Latest Updates (Often same as popular or a specific category)
    override fun latestUpdatesRequest(page: Int): Request = popularAnimeRequest(page)
    override fun latestUpdatesSelector(): String = popularAnimeSelector()
    override fun latestUpdatesFromElement(element: Element): SAnime = popularAnimeFromElement(element)
    override fun latestUpdatesNextPageSelector(): String = popularAnimeNextPageSelector()

    // Search
    override fun searchAnimeRequest(page: Int, query: String, filters: AnimeFilterList): Request {
        return GET("$baseUrl/page/$page/?s=$query")
    }

    override fun searchAnimeSelector(): String = popularAnimeSelector()
    override fun searchAnimeFromElement(element: Element): SAnime = popularAnimeFromElement(element)
    override fun searchAnimeNextPageSelector(): String = popularAnimeNextPageSelector()

    // Details Only
    override fun animeDetailsParse(document: Document): SAnime {
        val anime = SAnime.create()
        val content = document.select("div.content, div.entry-content")
        anime.title = document.select("h1.entry-title").text().trim()
        anime.genre = content.select("a[rel=category tag], a[href*=/genre/]").joinToString { it.text() }
        anime.description = content.select("p").joinToString("\n") { it.text() }
        anime.status = SAnime.UNKNOWN
        return anime
    }

    // Episode List
    // For movies, it's usually just one "episode". Validating this assumption per site.
    override fun episodeListParse(response: Response): List<SEpisode> {
        val document = response.asJsoup()
        val episode = SEpisode.create()
        episode.name = "Movie / Full Stream"
        episode.episode_number = 1f
        episode.date_upload = System.currentTimeMillis()
        episode.url = document.location() // The page itself often contains the links
        return listOf(episode)
    }

    override fun episodeListSelector(): String = throw UnsupportedOperationException("Not used")
    override fun episodeFromElement(element: Element): SEpisode = throw UnsupportedOperationException("Not used")

    // Video Links
    override fun videoListParse(response: Response): List<Video> {
        val document = response.asJsoup()
        val videoList = mutableListOf<Video>()
        
        // This is the hardest part for these sites. They usually have:
        // 1. "Download Links" buttons leading to a wrapper/redirector.
        // 2. Embedded IFrames for streaming.
        
        // Simple extraction for IFrame streams
        document.select("iframe[src*=.php], iframe[src*=embed]").forEach { iframe ->
            val src = iframe.attr("src")
            videoList.add(Video(src, "Stream", src))
        }

        return videoList
    }

    override fun videoUrlParse(document: Document): String = throw UnsupportedOperationException("Not used")
}
