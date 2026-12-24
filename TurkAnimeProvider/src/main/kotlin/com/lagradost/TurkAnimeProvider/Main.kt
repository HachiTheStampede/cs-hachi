package com.lagradost.TurkAnimeProvider

import android.content.Context
import com.lagradost.cloudstream3.*
import com.lagradost.cloudstream3.LoadResponse.Companion.getSingleLoadResponse
import com.lagradost.cloudstream3.mvvm.suspendSafeApiCall
import com.lagradost.cloudstream3.utils.ExtractorLink
import org.jsoup.nodes.Element

class TurkAnimeProvider : MainAPI() {
    override var mainUrl = "https://turkanime.to"
    override var name = "TurkAnime"
    override val hasMainPage = true
    override val hasQuickSearch = false
    override val hasDownloadSupport = true
    override val supportedTypes = setOf(TvType.Anime, TvType.AnimeMovie)

    companion object {
        fun getStatus(text: String): ShowStatus? {
            return when {
                text.contains("Tamamlandı") || text.contains("Bitti") -> ShowStatus.Completed
                text.contains("Devam Ediyor") || text.contains("Yayında") -> ShowStatus.Ongoing
                else -> null
            }
        }
    }

    override val lang = "tr"

    // Main page sections
    override val mainPage = mainPageOf(
        "$mainUrl/anime-izle/" to "Son Eklenen",
        "$mainUrl/anime-izle/?sira=popular" to "En Popüler",
        "$mainUrl/anime-izle/?sira=a_z" to "Alfabetik (A-Z)",
    )

    override suspend fun getMainPage(pageData: MainPageRequest): HomePageResponse {
        val document = app.get("${pageData.data}&sayfa=${(pageData.num - 1)}").document
        val items = document.select("div.kart-col > div.col-6.col-sm-4.col-md-3")

        val list = items.mapNotNull { item ->
            val link = item.selectFirst("a[href]")?.attr("href") ?: return@mapNotNull null
            val title = item.selectFirst("h3 a")?.text() ?: item.selectFirst("a")?.text() ?: ""
            val posterUrl = item.selectFirst("img")?.attr("data-src")
                ?: item.selectFirst("img")?.attr("src")
                ?: ""

            newAnimeSearchResponse(title, link, TvType.Anime) {
                this.posterUrl = posterUrl
            }
        }

        return newHomePageResponse(pageData.name, list)
    }

    override suspend fun search(query: String): List<SearchResponse> {
        val url = "$mainUrl/arama?q=${query.replace(" ", "+")}"
        val document = app.get(url).document
        val items = document.select("div.kart-col > div.col-6.col-sm-4.col-md-3")

        return items.mapNotNull { item ->
            val link = item.selectFirst("a[href]")?.attr("href") ?: return@mapNotNull null
            val title = item.selectFirst("h3 a")?.text() ?: item.selectFirst("a")?.text() ?: ""
            val posterUrl = item.selectFirst("img")?.attr("data-src")
                ?: item.selectFirst("img")?.attr("src")
                ?: ""

            newAnimeSearchResponse(title, link, TvType.Anime) {
                this.posterUrl = posterUrl
            }
        }
    }

    override suspend fun load(url: String): LoadResponse {
        val document = app.get(url).document

        // Extract anime info from detail page
        val title = document.selectFirst("h1")?.text()
            ?: document.selectFirst(".anime-title h1")?.text()
            ?: ""

        val posterUrl = document.selectFirst(".anime-poster img, .detail-poster img, [data-src]")
            ?.attr("data-src")
            ?: document.selectFirst(".anime-poster img, .detail-poster img, img[src]")
                ?.attr("src")

        // Get description
        val description = document.selectFirst(".anime-description p, .detail-desc p, .summary")?.text()
            ?.trim()

        // Extract year (if available)
        var year: Int? = null
        document.select("span.year, div.detail-info li:contains(Yil), div.detail-info li:contains(Year)")
            .forEach { element ->
                val text = element.text().trim()
                val match = Regex("\d{4}").find(text)
                if (match != null) {
                    year = match.value.toIntOrNull()
                }
            }

        // Extract episodes from episode list
        val episodes = mutableListOf<Episode>()
        document.select("ul.episode-list li, div#episodeList a, div.episodes a").forEach { element ->
            val epLink = element.attr("href")
            val epTitle = element.text().trim()
            if (epLink.isNotEmpty()) {
                episodes.add(Episode(epLink, EpisodeType.Video))
            }
        }

        // If no episodes found in the list, try to extract from page URL structure
        if (episodes.isEmpty()) {
            document.select("div.episode-item a, div.bolum-listesi a, ul.episodes li a").forEach { element ->
                val epHref = element.attr("href")
                if (epHref.isNotEmpty()) {
                    episodes.add(Episode(epHref, EpisodeType.Video))
                }
            }
        }

        return newAnimeLoadResponse(title, url, TvType.Anime) {
            this.posterUrl = posterUrl
            this.year = year
            this.plot = description
            addEpisodes(DubStatus.Subbed, episodes)
        }
    }

    override suspend fun loadEpisode(
        isCasting: Boolean,
        episode: Episode,
        data: LoadDataParams
    ): ExpandList {
        val url = if (episode.data.startsWith("http")) episode.data else "$mainUrl${episode.data}"
        return ExpandList(url)
    }

    override suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit
    ): Boolean {
        val document = app.get(data).document

        // Find all available video sources/players on the page
        val sourceButtons = document.select("div.player-source a[data-url], div.kaynaklar a[data-url], .player-sources a")

        sourceButtons.forEach { button ->
            val urlAttr = button.attr("data-url") ?: ""
            if (urlAttr.isNotEmpty()) {
                try {
                    val embedDoc = app.get(urlAttr).document
                    extractVideoFromEmbed(embedDoc, data, callback)
                } catch (e: Exception) {
                    // Skip this source if it fails
                }
            }
        }

        // Also check for direct video elements
        document.select("video source[src], iframe[src*=embed]").forEach { element ->
            val src = element.attr("src") ?: ""
            if (src.isNotEmpty()) {
                try {
                    val embedDoc = app.get(src).document
                    extractVideoFromEmbed(embedDoc, data, callback)
                } catch (e: Exception) {
                    // Skip this source if it fails
                }
            }
        }

        // Fallback: try to extract from page-level video player
        document.select("video[src], #player video").forEach { element ->
            val src = element.attr("src") ?: ""
            if (src.isNotEmpty()) {
                callback.invoke(
                    ExtractorLink(
                        "TurkAnime",
                        "TurkAnime",
                        src,
                        referer = "$mainUrl/",
                        quality = null
                    )
                )
            }
        }

        return true
    }

    private fun extractVideoFromEmbed(
        embedDoc: org.jsoup.nodes.Document,
        referer: String,
        callback: (ExtractorLink) -> Unit
    ) {
        val sourceElement = embedDoc.selectFirst("video source[src], iframe[src*=player], iframe[src*=stream]")

        if (sourceElement != null) {
            val iframeSrc = sourceElement.attr("src") ?: ""
            if (iframeSrc.isNotEmpty()) {
                try {
                    val nestedDoc = app.get(iframeSrc).document
                    findVideoUrl(nestedDoc, callback)
                } catch (e: Exception) {
                    callback.invoke(
                        ExtractorLink(
                            "TurkAnime",
                            "TurkAnime",
                            iframeSrc,
                            referer = "$mainUrl/",
                            quality = null
                        )
                    )
                }
            }
        }

        embedDoc.select("script").forEach { script ->
            val text = (script.data ?: "") + (script.toString())
            findVideoUrlFromScript(text, callback)
        }
    }

    private fun findVideoUrl(
        doc: org.jsoup.nodes.Document,
        callback: (ExtractorLink) -> Unit
    ) {
        doc.select("video source[src], audio source[src]").forEach { element ->
            val src = element.attr("src") ?: ""
            if (src.isNotEmpty() && !src.startsWith("//")) {
                callback.invoke(
                    ExtractorLink(
                        "TurkAnime",
                        "TurkAnime",
                        src,
                        referer = "$mainUrl/",
                        quality = null
                    )
                )
            }
        }
    }

    private fun findVideoUrlFromScript(
        scriptText: String,
        callback: (ExtractorLink) -> Unit
    ) {
        val urlPatterns = listOf(
            Regex("""https?://[^\s"']+[\.](?:mp4|m3u8|webm)[\w&;=-]*"""),
            Regex("""https?://[^\s"']+[/]stream/[^\s"']+"""),
            Regex("""https?://[^\s"']+[/]play/[^\s"']+"""),
        )

        urlPatterns.forEach { pattern ->
            val matches = pattern.findAll(scriptText)
            matches.forEach { match ->
                val url = match.value
                if (!url.contains("ads") && !url.contains("analytics")) {
                    callback.invoke(
                        ExtractorLink(
                            "TurkAnime",
                            "TurkAnime",
                            url,
                            referer = "$mainUrl/",
                            quality = null
                        )
                    )
                }
            }
        }
    }

    override suspend fun loadSearch(url: String): List<SearchResponse> {
        val document = app.get(url).document
        return document.select("div.kart-col > div.col-6.col-sm-4.col-md-3").mapNotNull { item ->
            val link = item.selectFirst("a[href]")?.attr("href") ?: return@mapNotNull null
            val title = item.selectFirst("h3 a")?.text() ?: item.selectFirst("a")?.text() ?: ""
            val posterUrl = item.selectFirst("img")?.attr("data-src")
                ?: item.selectFirst("img")?.attr("src")
                ?: ""

            newAnimeSearchResponse(title, link, TvType.Anime) {
                this.posterUrl = posterUrl
            }
        }
    }
}
