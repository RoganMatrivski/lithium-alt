package id.my.rgmtrv.lithium_alt.fonts

import android.content.Context
import android.graphics.Typeface
import java.util.concurrent.ConcurrentHashMap

object Fonts {
    private const val ASSET_FONT_PATH = "fonts"
    const val SCRIPT_LATIN = 1
    const val SCRIPT_CYRILLIC = 2
    const val SCRIPT_GREEK = 4

    private val GREEK_LANGS = setOf("el", "ell", "gre")
    private val CYRILLIC_LANGS = setOf("ru", "rus")
    private val LATIN_LANGS = setOf(
        "af", "cr", "cs", "de", "en", "es", "et", "fi", "fr", "ga", "gd", "hr",
        "ht", "id", "is", "it", "la", "lb", "lv", "ms", "nl", "pl", "pt", "ro",
        "sl", "sq", "sv", "sw", "tr", "vi", "zu", "afr", "alb", "ces", "cre",
        "cze", "deu", "dut", "eng", "est", "fin", "fra", "fre", "ger", "gla",
        "gle", "hat", "hrv", "ice", "ind", "isl", "ita", "lat", "lav", "ltz",
        "may", "msa", "nld", "pol", "por", "ron", "rum", "slv", "spa", "sqi",
        "swa", "swe", "tur", "vie", "zul"
    )

    private val FONTS: List<Font> = listOf(
        fontWithWeights("Open Sans", "OpenSans", 7),
        fontWithWeights("PT Serif", "PT_Serif", 3),
        Font("Domine", "Domine-Regular.ttf", "Domine-Bold.ttf", null, null, 1),
        fontWithWeights("Lato", "Lato", 1),
        Font("Arbutus Slab", "ArbutusSlab-Regular.ttf", null, null, null, 1)
    )

    private val typefaces = ConcurrentHashMap<String, Typeface>()

    @JvmStatic
    fun getFonts(): List<Font> = FONTS

    @JvmStatic
    fun getTypeface(context: Context, str: String): Typeface {
        return typefaces.getOrPut(str) {
            Typeface.createFromAsset(context.assets, "fonts/$str")
        }
    }

    @JvmStatic
    fun getCompatibleFonts(str: String?): List<Font> {
        if (str == null) return emptyList()
        val lang = str.split("-")[0].lowercase()
        val script = when {
            GREEK_LANGS.contains(lang) -> SCRIPT_GREEK
            CYRILLIC_LANGS.contains(lang) -> SCRIPT_CYRILLIC
            LATIN_LANGS.contains(lang) -> SCRIPT_LATIN
            else -> return emptyList()
        }
        return FONTS.filter { (it.scripts and script) == script }
    }

    @JvmStatic
    fun getFontByName(str: String?): Font? {
        if (str == null) return null
        return FONTS.firstOrNull { it.name == str }
    }

    private fun fontWithWeights(name: String, prefix: String, scripts: Int): Font {
        return Font(
            name,
            "$prefix-Regular.ttf",
            "$prefix-Bold.ttf",
            "$prefix-Italic.ttf",
            "$prefix-BoldItalic.ttf",
            scripts
        )
    }
}
