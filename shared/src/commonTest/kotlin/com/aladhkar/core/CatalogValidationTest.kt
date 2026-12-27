@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
package com.aladhkar.core

import kotlinx.serialization.protobuf.ProtoBuf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CatalogValidationTest {
    private val section = Section(id = "hisn-section-001", title = "Section")
    private val entry = Supplication(id = "hisn-dua-001", sectionId = section.id, paragraphs = listOf(Paragraph("Text")))
    private val catalog = Bundle(
        schemaVersion = 1, contentVersion = 1, language = "ar", canonId = "hisnul-muslim-islamhouse-2522-v1",
        edition = Edition(itemId = "2522"), sections = listOf(section), entries = listOf(entry),
    )
    private val descriptor = PackageDescriptor(
        language = "ar", contentVersion = 1, path = "translations/ar.pb.gz", sha256 = "a".repeat(64),
        size = 100, editionId = "2522", sectionCount = 1, entryCount = 1,
    )

    @Test fun catalogRoundTripAndEditionIdentity() {
        val bytes = ProtoBuf.encodeToByteArray(Bundle.serializer(), catalog)
        val decoded = ProtoBuf.decodeFromByteArray(Bundle.serializer(), bytes)
        validateBundle(decoded, descriptor, null)
        assertEquals(catalog, decoded)
        assertFailsWith<IllegalArgumentException> { validateBundle(decoded, descriptor.copy(editionId = "9"), null) }
    }

    @Test fun translationMustKeepCanonicalRelationships() {
        val translated = catalog.copy(language = "tr", sections = listOf(section.copy(id = "other")),
            entries = listOf(entry.copy(sectionId = "other")))
        assertFailsWith<IllegalArgumentException> {
            validateBundle(translated, descriptor.copy(language = "tr"), catalog)
        }
    }

    @Test fun inventoryRejectsPathsAndCountersWithoutSourceEvidence() {
        val manifest = Inventory(1, catalog.canonId, listOf(descriptor))
        validateInventory(manifest)
        assertFailsWith<IllegalArgumentException> {
            validateInventory(manifest.copy(packages = listOf(descriptor.copy(path = "../ar.pb.gz"))))
        }
        assertFailsWith<IllegalArgumentException> {
            validateBundle(catalog.copy(entries = listOf(entry.copy(repetitionCount = 3))), descriptor, null)
        }
    }

    @Test fun removedReaderFieldsDoNotAffectOtherSettings() {
        val legacy = byteArrayOf(
            56, 0,              // Typeface preference at field 7.
            66, 1, 112,         // Pin "p" at field 8.
            82, 5, 10, 1, 99, 16, 3, // Saved count "c" = 3 at field 10.
            88, 2,              // App accent at field 11.
            96, 1,              // Horizontal reader layout at field 12.
            104, 2,             // Removed reader text display mode at field 13.
        )
        assertEquals(UserSettings(appAccent = 2, readerHorizontal = true),
            ProtoBuf.decodeFromByteArray(UserSettings.serializer(), legacy))
    }

    @Test fun persistedBookmarksCollectionsAndFavoritesKeepStableKeys() {
        val data = UserSettings(
            bookmarks = listOf(entry.id),
            bookmarkNotes = mapOf(entry.id to "Remember"),
            favoriteChapterIds = listOf("hisn-section-002", section.id),
            collections = listOf(EntryCollection("Saved", listOf(entry.id), "Favorite duas", "#003F2F", "reading", 42L)),
        )
        val updated = data.copy(contentLanguage = "ar", dynamicColor = true)
        val bytes = ProtoBuf.encodeToByteArray(UserSettings.serializer(), updated)
        assertEquals(updated, ProtoBuf.decodeFromByteArray(UserSettings.serializer(), bytes))
    }
}
