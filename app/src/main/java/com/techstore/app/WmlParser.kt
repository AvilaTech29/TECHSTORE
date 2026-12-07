
package com.techstore.app

import android.content.Context
import android.util.Xml
import org.xmlpull.v1.XmlPullParser

class WmlParser(private val context: Context) {

    fun parse(fileName: String = "flujo_wap.wml"): List<WmlCard> {
        val cards = mutableListOf<WmlCard>()
        val parser = Xml.newPullParser()

        context.assets.open(fileName).use { input ->
            parser.setInput(input, "UTF-8")

            var eventType = parser.eventType
            var cardId = ""
            var cardTitle = ""
            var cardBody = StringBuilder()
            var nextCardId: String? = null
            var currentTag = ""

            while (eventType != XmlPullParser.END_DOCUMENT) {

                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        when (parser.name) {
                            "card" -> {
                                cardId =
                                    parser.getAttributeValue(null, "id") ?: ""
                                cardTitle =
                                    parser.getAttributeValue(null, "title") ?: ""
                                cardBody = StringBuilder()
                                nextCardId = null
                            }

                            "p" -> currentTag = "p"

                            "go" -> {
                                val href =
                                    parser.getAttributeValue(null, "href")

                                if (href != null && href.startsWith("#")) {
                                    nextCardId = href.substring(1)
                                }
                            }
                        }
                    }

                    XmlPullParser.TEXT -> {
                        if (currentTag == "p") {
                            val text = parser.text.trim()

                            if (text.isNotEmpty()) {
                                if (cardBody.isNotEmpty()) {
                                    cardBody.append("\n")
                                }
                                cardBody.append(text)
                            }
                        }
                    }

                    XmlPullParser.END_TAG -> {
                        when (parser.name) {
                            "p" -> currentTag = ""

                            "card" -> {
                                cards.add(
                                    WmlCard(
                                        id = cardId,
                                        title = cardTitle,
                                        body = cardBody.toString(),
                                        nextCardId = nextCardId
                                    )
                                )
                            }
                        }
                    }
                }

                eventType = parser.next()
            }
        }

        return cards
    }
}
