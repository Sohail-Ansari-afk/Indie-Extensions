package eu.kanade.tachiyomi.multisrc.indianmovietheme

import generator.ThemeSourceData.SingleLang
import generator.ThemeSourceGenerator

class IndianMovieThemeGenerator : ThemeSourceGenerator {

    override val themePkg = "indianmovietheme"

    override val themeClass = "IndianMovieTheme"

    override val baseVersionCode = 1

    override val sources = listOf(
        SingleLang("KatMovieHD", "https://katmoviehd.pk", "hi", className = "KatMovieHD"),
        SingleLang("WorldFree4U", "https://worldfree4u.pk", "hi", className = "WorldFree4U"),
        SingleLang("Vegamovies", "https://vegamovies.to", "hi", className = "Vegamovies")
    )

    companion object {
        @JvmStatic
        fun main(args: Array<String>) {
            IndianMovieThemeGenerator().createAll()
        }
    }
}
