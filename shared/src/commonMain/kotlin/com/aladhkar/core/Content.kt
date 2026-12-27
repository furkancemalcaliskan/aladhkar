@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
package com.aladhkar.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
data class Credit(
    @ProtoNumber(1) val role: String = "",
    @ProtoNumber(2) val name: String = "",
    @ProtoNumber(3) val sourceUrl: String = "",
)

@Serializable
data class Edition(
    @ProtoNumber(1) val itemId: String = "",
    @ProtoNumber(2) val title: String = "",
    @ProtoNumber(3) val sourceUrl: String = "",
    @ProtoNumber(4) val sourceFormat: String = "",
    @ProtoNumber(5) val sourceSha256: String = "",
    @ProtoNumber(6) val updatedAt: String = "",
    @ProtoNumber(7) val credits: List<Credit> = emptyList(),
    @ProtoNumber(8) val rightsUrl: String = "",
    @ProtoNumber(9) val rightsText: String = "",
    @ProtoNumber(10) val editionStatement: String = "",
    @ProtoNumber(11) val sourceAsset: String = "",
)

@Serializable
data class NoteMarker(
    @ProtoNumber(1) val noteId: String = "",
    @ProtoNumber(2) val startUtf16: Int = 0,
    @ProtoNumber(3) val endUtf16: Int = 0,
)

@Serializable
data class Paragraph(
    @ProtoNumber(1) val text: String = "",
    @ProtoNumber(2) val direction: String = "",
    @ProtoNumber(3) val noteMarkers: List<NoteMarker> = emptyList(),
    @ProtoNumber(4) val role: String = "",
    @ProtoNumber(5) val sourceAnchor: String = "",
)

@Serializable
data class Footnote(
    @ProtoNumber(1) val id: String = "",
    @ProtoNumber(2) val text: String = "",
    @ProtoNumber(3) val label: String = "",
    @ProtoNumber(4) val direction: String = "",
)

@Serializable
data class SourceReference(
    @ProtoNumber(1) val originalText: String = "",
    @ProtoNumber(2) val noteId: String = "",
    @ProtoNumber(3) val kind: String = "",
    @ProtoNumber(4) val surah: Int = 0,
    @ProtoNumber(5) val firstAyah: Int = 0,
    @ProtoNumber(6) val lastAyah: Int = 0,
    @ProtoNumber(7) val hadithId: String = "",
    @ProtoNumber(8) val verification: String = "",
)

internal fun Iterable<SourceReference>.verifiedQuranReferences(): List<SourceReference> =
    filter {
        it.kind == "quran" && it.verification.isNotBlank() &&
            it.surah in 1..114 && it.firstAyah in 1..286 && it.lastAyah in it.firstAyah..286
    }.distinctBy { Triple(it.surah, it.firstAyah, it.lastAyah) }

internal fun SourceReference.quranLocation(): String =
    if (firstAyah == lastAyah) "$surah:$firstAyah" else "$surah:$firstAyah–$lastAyah"

@Serializable
data class Section(
    @ProtoNumber(1) val id: String = "",
    @ProtoNumber(2) val sourceNumber: String = "",
    @ProtoNumber(3) val title: String = "",
    @ProtoNumber(4) val introduction: List<Paragraph> = emptyList(),
    @ProtoNumber(5) val sourceAnchor: String = "",
    @ProtoNumber(6) val headingNoteMarkers: List<NoteMarker> = emptyList(),
)

@Serializable
data class Supplication(
    @ProtoNumber(1) val id: String = "",
    @ProtoNumber(2) val sectionId: String = "",
    @ProtoNumber(3) val sourceNumber: String = "",
    @ProtoNumber(4) val paragraphs: List<Paragraph> = emptyList(),
    @ProtoNumber(5) val repetitionCount: Int = 0,
    @ProtoNumber(6) val references: List<SourceReference> = emptyList(),
    @ProtoNumber(7) val repetitionEvidence: String = "",
    @ProtoNumber(8) val sharedTranslationEntryId: String = "",
)

@Serializable
data class Bundle(
    @ProtoNumber(1) val schemaVersion: Int = 0,
    @ProtoNumber(2) val contentVersion: Int = 0,
    @ProtoNumber(3) val language: String = "",
    @ProtoNumber(4) val canonId: String = "",
    @ProtoNumber(5) val edition: Edition? = null,
    @ProtoNumber(6) val sections: List<Section> = emptyList(),
    @ProtoNumber(7) val entries: List<Supplication> = emptyList(),
    @ProtoNumber(8) val footnotes: List<Footnote> = emptyList(),
    @ProtoNumber(9) val frontMatter: List<Paragraph> = emptyList(),
    @ProtoNumber(10) val backMatter: List<Paragraph> = emptyList(),
)

@Serializable
data class PackageDescriptor(
    @ProtoNumber(1) val language: String = "",
    @ProtoNumber(2) val contentVersion: Int = 0,
    @ProtoNumber(3) val path: String = "",
    @ProtoNumber(4) val sha256: String = "",
    @ProtoNumber(5) val size: Int = 0,
    @ProtoNumber(6) val editionId: String = "",
    @ProtoNumber(7) val sectionCount: Int = 0,
    @ProtoNumber(8) val entryCount: Int = 0,
)

@Serializable
data class Inventory(
    @ProtoNumber(1) val schemaVersion: Int = 0,
    @ProtoNumber(2) val canonId: String = "",
    @ProtoNumber(3) val packages: List<PackageDescriptor> = emptyList(),
)
