package com.aladhkar.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppLocalizationTest {
    @Test fun languageTagsUseTheMatchingAppTranslation() {
        assertEquals("সেটিংস", Label.Settings.inLanguage("bn-BD"))
        assertEquals("Paramètres", Label.Settings.inLanguage("fr-CA"))
        assertEquals("ترتیبات", Label.Settings.inLanguage("ur_PK"))
        assertEquals("Settings", Label.Settings.inLanguage("nl-NL"))
    }

    @Test fun newLocalesKeepEveryFormatPlaceholder() {
        val placeholder = Regex("%[ds]")
        for (language in listOf("bn", "fr", "ur")) {
            for (label in Label.entries) {
                val text = label.inLanguage(language)
                assertTrue(text.isNotBlank(), "$language did not translate ${label.name}")
                assertEquals(
                    placeholder.findAll(label.en).map { it.value }.toList(),
                    placeholder.findAll(text).map { it.value }.toList(),
                    "$language changed the placeholders in ${label.name}",
                )
            }
        }
    }
}
