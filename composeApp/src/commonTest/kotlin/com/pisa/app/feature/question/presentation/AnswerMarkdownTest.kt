package com.pisa.app.feature.question.presentation

import kotlin.test.Test
import kotlin.test.assertEquals

/** Pins the Markdown the rich text editor reads and writes for the supported answer formatting. */
class AnswerMarkdownTest {

    @Test
    fun `keeps bold, italic and plain text`() {
        val markdown = "Der **Fliegenpilz** ist *giftig*."

        assertEquals(markdown, normalizeAnswerMarkdown(markdown))
    }

    @Test
    fun `keeps bullet and numbered lists`() {
        assertEquals("- Fliegenpilz\n- Knollenblätterpilz", normalizeAnswerMarkdown("- Fliegenpilz\n- Knollenblätterpilz"))
        assertEquals("1. Teilhülle\n2. Gesamthülle", normalizeAnswerMarkdown("1. Teilhülle\n2. Gesamthülle"))
    }

    @Test
    fun `normalizes alternative emphasis syntax`() {
        assertEquals("*Amanita*", normalizeAnswerMarkdown("_Amanita_"))
        assertEquals("**fett**", normalizeAnswerMarkdown("__fett__"))
    }

    @Test
    fun `normalizing twice changes nothing`() {
        val once = normalizeAnswerMarkdown("Liste:\n- a\n- b\n\nEnde")

        assertEquals(once, normalizeAnswerMarkdown(once))
    }

    @Test
    fun `an empty answer stays empty`() {
        assertEquals("", normalizeAnswerMarkdown(""))
    }
}
