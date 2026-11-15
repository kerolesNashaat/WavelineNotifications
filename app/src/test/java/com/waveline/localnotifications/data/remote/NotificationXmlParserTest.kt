package com.waveline.localnotifications.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationXmlParserTest {

    private val parser = NotificationXmlParser()

    @Test
    fun `parses all notifications with correct fields`() {
        val xml = """
            <xml encoding='UTF-8'>
              <notifications>
                <notification><id>1</id><title>Schedule me after 10 seconds.</title><timeInSeconds>10</timeInSeconds></notification>
                <notification><id>7</id><title>Schedule me after 3 minutes.</title><timeInSeconds>180</timeInSeconds></notification>
              </notifications>
            </xml>
        """.trimIndent()

        val result = parser.parse(xml.byteInputStream())

        assertEquals(2, result.size)
        assertEquals(1, result[0].id)
        assertEquals("Schedule me after 10 seconds.", result[0].title)
        assertEquals(10, result[0].timeInSeconds)
        assertEquals(7, result[1].id)
        assertEquals(180, result[1].timeInSeconds)
    }

    @Test
    fun `skips notifications with missing fields`() {
        val xml = """
            <notifications>
              <notification><id>1</id><timeInSeconds>10</timeInSeconds></notification>
              <notification><id>2</id><title>Valid</title><timeInSeconds>20</timeInSeconds></notification>
            </notifications>
        """.trimIndent()

        val result = parser.parse(xml.byteInputStream())

        assertEquals(1, result.size)
        assertEquals(2, result[0].id)
    }

    @Test
    fun `returns empty list for empty feed`() {
        val result = parser.parse("<notifications></notifications>".byteInputStream())
        assertTrue(result.isEmpty())
    }
}
