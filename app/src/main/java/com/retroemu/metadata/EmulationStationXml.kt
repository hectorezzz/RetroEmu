package com.retroemu.metadata

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream

/**
 * Small, Android-safe reader for EmulationStation gamelist.xml and theme.xml.
 *
 * It deliberately preserves unknown theme properties so that individual
 * theme elements can be interpreted by the Android renderer without losing
 * information from themes authored for the Linux EmulationStation frontend.
 */
data class EsGame(
    val path: String,
    val name: String = "",
    val description: String = "",
    val image: String = "",
    val thumbnail: String = "",
    val video: String = "",
    val rating: String = "",
    val releaseDate: String = "",
    val developer: String = "",
    val publisher: String = "",
    val genre: String = "",
    val players: String = "",
    val favorite: Boolean = false,
    val hidden: Boolean = false,
    val playCount: Int = 0,
    val lastPlayed: String = "",
    val extra: Map<String, String> = emptyMap()
)

data class EsThemeElement(
    val tag: String,
    val name: String,
    val attributes: Map<String, String>,
    val properties: Map<String, String>
)

data class EsThemeView(
    val name: String,
    val elements: List<EsThemeElement>
)

data class EsTheme(
    val formatVersion: String,
    val views: List<EsThemeView>
)

object EmulationStationXml {
    private val knownGameFields = setOf(
        "path", "name", "desc", "image", "thumbnail", "video", "rating",
        "releasedate", "developer", "publisher", "genre", "players",
        "favorite", "hidden", "playcount", "lastplayed"
    )

    /** Reads game and folder entries from a standard EmulationStation gamelist.xml. */
    fun readGameList(input: InputStream): List<EsGame> {
        val parser = newParser(input)
        val games = mutableListOf<EsGame>()
        var currentTag: String? = null
        var fields: LinkedHashMap<String, String>? = null
        var text = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name.lowercase()
                    if (tag == "game" || tag == "folder") {
                        fields = linkedMapOf()
                    } else if (fields != null) {
                        currentTag = tag
                        text = StringBuilder()
                    }
                }
                XmlPullParser.TEXT, XmlPullParser.CDSECT -> {
                    if (fields != null && currentTag != null) text.append(parser.text)
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.lowercase()
                    if (fields != null && currentTag == tag) {
                        fields[tag] = text.toString().trim()
                        currentTag = null
                    } else if ((tag == "game" || tag == "folder") && fields != null) {
                        val values = fields
                        val path = values["path"].orEmpty()
                        if (path.isNotBlank()) {
                            val extra = values.filterKeys { it !in knownGameFields }
                            games += EsGame(
                                path = path,
                                name = values["name"].orEmpty(),
                                description = values["desc"].orEmpty(),
                                image = values["image"].orEmpty(),
                                thumbnail = values["thumbnail"].orEmpty(),
                                video = values["video"].orEmpty(),
                                rating = values["rating"].orEmpty(),
                                releaseDate = values["releasedate"].orEmpty(),
                                developer = values["developer"].orEmpty(),
                                publisher = values["publisher"].orEmpty(),
                                genre = values["genre"].orEmpty(),
                                players = values["players"].orEmpty(),
                                favorite = values["favorite"].toBooleanValue(),
                                hidden = values["hidden"].toBooleanValue(),
                                playCount = values["playcount"]?.toIntOrNull() ?: 0,
                                lastPlayed = values["lastplayed"].orEmpty(),
                                extra = extra
                            )
                        }
                        fields = null
                        currentTag = null
                    }
                }
            }
            event = parser.next()
        }
        return games
    }

    /** Reads the view/element/property structure of an EmulationStation theme.xml. */
    fun readTheme(input: InputStream): EsTheme {
        val parser = newParser(input)
        val views = mutableListOf<EsThemeView>()
        var formatVersion = ""
        var viewName: String? = null
        var elements = mutableListOf<EsThemeElement>()
        var elementTag: String? = null
        var elementName = ""
        var attributes = emptyMap<String, String>()
        var properties = linkedMapOf<String, String>()
        var propertyName: String? = null
        var propertyText = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name
                    when {
                        tag.equals("formatVersion", true) -> {
                            formatVersion = parser.nextText().trim()
                        }
                        tag.equals("view", true) -> {
                            viewName = parser.getAttributeValue(null, "name").orEmpty()
                            elements = mutableListOf()
                        }
                        viewName != null && elementTag == null && tag != "view" -> {
                            elementTag = tag
                            elementName = parser.getAttributeValue(null, "name").orEmpty()
                            attributes = buildMap {
                                for (i in 0 until parser.attributeCount) {
                                    put(parser.getAttributeName(i), parser.getAttributeValue(i))
                                }
                            }
                            properties = linkedMapOf()
                        }
                        elementTag != null -> {
                            propertyName = tag
                            propertyText = StringBuilder()
                        }
                    }
                }
                XmlPullParser.TEXT, XmlPullParser.CDSECT -> {
                    if (propertyName != null) propertyText.append(parser.text)
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name
                    if (elementTag != null && propertyName == tag) {
                        properties[tag] = propertyText.toString().trim()
                        propertyName = null
                    } else if (elementTag == tag) {
                        elements += EsThemeElement(elementTag!!, elementName, attributes, properties.toMap())
                        elementTag = null
                        propertyName = null
                    } else if (tag.equals("view", true) && viewName != null) {
                        views += EsThemeView(viewName!!, elements.toList())
                        viewName = null
                        elementTag = null
                    }
                }
            }
            event = parser.next()
        }
        return EsTheme(formatVersion, views)
    }

    private fun newParser(input: InputStream): XmlPullParser {
        return XmlPullParserFactory.newInstance().newPullParser().apply {
            setInput(input, null)
        }
    }

    private fun String?.toBooleanValue(): Boolean =
        this.equals("true", true) || this == "1"
}
