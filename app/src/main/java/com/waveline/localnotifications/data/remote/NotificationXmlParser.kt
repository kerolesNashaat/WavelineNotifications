package com.waveline.localnotifications.data.remote

import com.waveline.localnotifications.domain.model.NotificationItem
import org.w3c.dom.Element
import java.io.InputStream
import javax.inject.Inject
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Parses the notifications XML feed into a list of [NotificationItem].
 *
 * Uses the JDK's DOM parser (available on both Android and the JVM), so the
 * parsing logic is fully unit-testable without the Android framework.
 *
 * Expected shape:
 * ```
 * <notifications>
 *   <notification>
 *     <id>1</id>
 *     <title>Schedule me after 10 seconds.</title>
 *     <timeInSeconds>10</timeInSeconds>
 *   </notification>
 *   ...
 * </notifications>
 * ```
 */
class NotificationXmlParser @Inject constructor() {

    fun parse(input: InputStream): List<NotificationItem> {
        val document = DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(input)
        document.documentElement.normalize()

        val nodes = document.getElementsByTagName(TAG_NOTIFICATION)
        val items = ArrayList<NotificationItem>(nodes.length)
        for (index in 0 until nodes.length) {
            val element = nodes.item(index) as? Element ?: continue
            val id = element.childText(TAG_ID)?.toIntOrNull()
            val title = element.childText(TAG_TITLE)
            val time = element.childText(TAG_TIME)?.toIntOrNull()
            if (id != null && title != null && time != null) {
                items += NotificationItem(id, title, time)
            }
        }
        return items
    }

    private fun Element.childText(tag: String): String? =
        getElementsByTagName(tag).item(0)
            ?.textContent
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

    private companion object {
        const val TAG_NOTIFICATION = "notification"
        const val TAG_ID = "id"
        const val TAG_TITLE = "title"
        const val TAG_TIME = "timeInSeconds"
    }
}
