package com.aladhkar.core


const val DAILY_SECTION_ID = "hisn-section-027"
enum class OpeningArticle(val title: Label, val sectionId: String? = null) {
    Preface(Label.Preface),
    DhikrMerit(Label.DhikrMerit),
    Repentance(Label.Repentance, "hisn-section-129"),
    DhikrFormsMerit(Label.DhikrFormsMerit, "hisn-section-130"),
    ProphetsTasbih(Label.ProphetsTasbih, "hisn-section-131"),
    GoodManners(Label.GoodManners, "hisn-section-132");

    companion object {
        fun fromSectionId(id: String?): OpeningArticle? =
            id?.let { entries.firstOrNull { article -> article.sectionId == it } }
    }
}

fun Bundle.openingParagraphs(article: OpeningArticle): List<Paragraph> {
    val sectionId = article.sectionId
    if (sectionId != null) {
        val section = sections.firstOrNull { it.id == sectionId } ?: return emptyList()
        val paragraphs = entries.filter { it.sectionId == sectionId }.flatMap { entry ->
            entry.paragraphs.ifEmpty {
                entries.firstOrNull { it.id == entry.sharedTranslationEntryId }?.paragraphs.orEmpty()
            }
        }
        val heading = section.takeIf { it.headingNoteMarkers.isNotEmpty() }?.let {
            Paragraph(text = it.title, noteMarkers = it.headingNoteMarkers, role = "heading", sourceAnchor = it.sourceAnchor)
        }
        return listOfNotNull(heading) + section.introduction + paragraphs
    }

    val heading = when (edition?.itemId) {
        "2522" -> "p3"
        "861" -> "p2"
        "39062" -> "en-p9-t5"
        else -> return emptyList()
    }
    val boundary = frontMatter.indexOfFirst { it.role == "heading" && it.sourceAnchor == heading }
    if (boundary < 0) return emptyList()
    return if (article == OpeningArticle.Preface) frontMatter.take(boundary) else frontMatter.drop(boundary)
}

fun Bundle.generalSections(): List<Section> =
    sections.filter { it.id != DAILY_SECTION_ID && OpeningArticle.fromSectionId(it.id) == null }

enum class DailyPeriod(val route: String, val title: Label, val arabicTitle: String) {
    Morning("daily-morning", Label.Morning, "أَذْكَارُ الصَّبَاحِ"),
    Evening("daily-evening", Label.Evening, "أَذْكَارُ الْمَسَاءِ");

    fun includes(entry: Supplication): Boolean {
        if (entry.sectionId != DAILY_SECTION_ID) return false
        return when (this) {
            Morning -> entry.sourceNumber != "97"
            Evening -> entry.sourceNumber !in setOf("93", "94", "95")
        }
    }

    fun section(combined: Section, title: String): Section =
        combined.copy(id = route, title = title, sourceNumber = "", introduction = emptyList(), headingNoteMarkers = emptyList())

    companion object {
        fun fromRoute(id: String?): DailyPeriod? = entries.firstOrNull { it.route == id }
    }
}

// The reviewed text in these two editions puts the evening variants in the notes.
private data class EveningNote(
    val number: String, val anchor: String, val noteId: String, val start: String, val end: String = start,
    val firstWordOnly: Boolean = false, val trimPeriod: Boolean = false,
)

private val arabicEveningNotes = listOf(
    EveningNote("77", "p227", "note_103", "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ", trimPeriod = true),
    EveningNote("77", "p227", "note_104", "رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذَا الْيَوْمِ", "وَشَرِّ مَا بَعْدَهُ", trimPeriod = true),
    EveningNote("78", "p228", "note_106", "اللَّهُمَّ بِكَ أَصْبَحْنَا", "وَإِلَيْكَ النُّشُورُ", trimPeriod = true),
    EveningNote("80", "p230", "note_110", "اللَّهُمَّ إِنِّي أَصْبَحْتُ", trimPeriod = true),
    EveningNote("81", "p231", "note_112", "اللَّهُمَّ مَا أَصْبَحَ بِي", trimPeriod = true),
    EveningNote("89", "p239", "note_121", "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ رَبِّ الْعَالَمِينَ", trimPeriod = true),
    EveningNote("89", "p239", "note_122", "اللَّهُـمَّ إِنِّي أَسْأَلُكَ", "وَشَرِّ مَا بَعْدَهُ", trimPeriod = true),
    EveningNote("90", "p240", "note_124", "أَصْبَحْنا عَلَى فِطْرَةِ الْإِسْلاَمِ", trimPeriod = true),
)

private val turkishEveningNotes = listOf(
    EveningNote("77", "p375", "note_108", "Mülk, devamlı Allah'a âit bir halde sabahladık."),
    EveningNote("77", "p375", "note_109", "Rabbim! Senden bu günde", "şerden de sana sığınırım."),
    EveningNote("78", "p377", "note_111", "Allahım! Senin", "yalnızca sanadır."),
    EveningNote("80", "p381", "note_115", "sabahladım"),
    EveningNote("81", "p383", "note_117", "sabaha", firstWordOnly = true),
    EveningNote("89", "p399", "note_126", "Mülk, Âlemlerin Rabbi Allah'a devamlı âit bir halde sabahladık."),
    EveningNote("89", "p399", "note_127", "Allahım! Senden bu günün", "şerden de sana sığınırım."),
)

fun Bundle.dailyEntries(period: DailyPeriod): List<Supplication> {
    val included = entries.filter(period::includes)
    if (period == DailyPeriod.Morning) return included
    val rules = when (edition?.sourceSha256) {
        "48568459fc79e6131535abe4f681834a5c24a1188ab4bd3e7b1769bd9704c4cc" -> arabicEveningNotes
        "58cb3f45f441765706802d1acf70d1ccfde55ddee5d96a5b9eab1c30fbae77de" -> turkishEveningNotes
        else -> emptyList()
    }
    val notes = footnotes.associateBy { it.id }

    return included.map { entry ->
        val entryRules = rules.filter { it.number == entry.sourceNumber }
        if (entryRules.isEmpty() && entry.sourceNumber !in eveningVariantNumbers) return@map entry
        val paragraphs = entry.paragraphs.mapNotNull { paragraph ->
            if (paragraph.role == "original" && language != "ar") return@mapNotNull null
            val paragraphRules = entryRules.filter { it.anchor == paragraph.sourceAnchor }
            if (paragraphRules.isEmpty()) return@mapNotNull null
            var result = paragraph
            for (rule in paragraphRules) {
                val note = notes[rule.noteId]?.text ?: return@mapNotNull null
                val phrase = if (language == "ar") note.substringAfter("قال: ", "")
                else note.substringAfter('“', "").substringBefore('"')
                val replacement = when {
                    rule.firstWordOnly -> phrase.substringBefore(' ')
                    rule.trimPeriod -> phrase.trimEnd('.')
                    else -> phrase
                }
                result = result.replaceWording(rule, replacement) ?: return@mapNotNull null
            }
            result
        }
        entry.copy(paragraphs = paragraphs)
    }
}

private val eveningVariantNumbers = setOf("77", "78", "80", "81", "89", "90")

private fun Paragraph.replaceWording(rule: EveningNote, replacement: String): Paragraph? {
    if (replacement.isBlank()) return null
    val start = text.indexOf(rule.start)
    if (start < 0) return null
    val last = text.indexOf(rule.end, start)
    if (last < 0) return null
    val end = last + rule.end.length
    val movedMarkers = noteMarkers.filter { it.startUtf16 >= start && it.endUtf16 <= end }
    if (noteMarkers.any { it.startUtf16 < end && it.endUtf16 > start && it !in movedMarkers }) return null
    var insert = replacement
    val relocated = movedMarkers.map { marker ->
        val newStart = start + insert.length
        insert += text.substring(marker.startUtf16, marker.endUtf16)
        marker.copy(startUtf16 = newStart, endUtf16 = start + insert.length)
    }
    val shift = insert.length - (end - start)
    return copy(
        text = text.replaceRange(start, end, insert),
        noteMarkers = (noteMarkers.filterNot { it in movedMarkers }.map {
            if (it.startUtf16 >= end) it.copy(startUtf16 = it.startUtf16 + shift, endUtf16 = it.endUtf16 + shift) else it
        } + relocated).sortedBy { it.startUtf16 },
    )
}

private val printedSectionNumber = Regex("""^\s*[0-9٠-٩۰-۹]+\s*[-–—.:：ـ]\s*""")

fun Section.displayTitle(): String =
    if (sourceNumber.isEmpty()) title else title.replaceFirst(printedSectionNumber, "").ifBlank { title }

private val titleWord = Regex("""\p{L}[\p{L}\p{M}'’]*""")

fun Section.localizedCatalogTitle(language: String): String {
    val heading = displayTitle().trimEnd().trimEnd(':', '：').trimEnd()
    val turkishCasing = language == "tr" || language == "az"
    return titleWord.replace(heading) { word ->
        val lowercase = if (turkishCasing) word.value.replace('I', 'ı').replace('İ', 'i').lowercase()
        else word.value.lowercase()
        lowercase.replaceFirstChar { if (turkishCasing && it == 'i') "İ" else it.titlecase() }
    }
}
