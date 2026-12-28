package com.aladhkar.core


enum class DuaCategory(val number: Int, val title: Label) {
    Daily(1, Label.DailyAdhkar),
    General(2, Label.Topics),
}

data class IndexedDua(
    val route: String,
    val category: DuaCategory,
    val chapterNumber: String,
    val number: Int,
    val entry: Supplication,
) {
    val reference: String get() = "${category.number}:$chapterNumber:$number"
    val readingKey: String get() = if (category == DuaCategory.Daily) "$route/${entry.id}" else entry.id
}

class IndexedDuaChapter(
    val source: Section,
    val category: DuaCategory,
    val number: String,
    entries: List<Supplication>,
    val period: DailyPeriod? = null,
) {
    val route = period?.route ?: source.id
    val reference: String get() = "${category.number}:$number"
    val arabicTitle: String get() = period?.arabicTitle ?: source.displayTitle()
    val duas = entries.mapIndexed { index, entry -> IndexedDua(route, category, number, index + 1, entry) }

    fun localizedTitle(localized: Section?, language: String, t: (Label) -> String): String =
        period?.let { t(it.title) } ?: (localized ?: source).localizedCatalogTitle(language)
}

class DuaCatalogIndex(canonical: Bundle) {
    private val entriesBySection = canonical.entries.groupBy { it.sectionId }

    val chapters = buildList {
        canonical.sections.firstOrNull { it.id == DAILY_SECTION_ID }?.let { source ->
            DailyPeriod.entries.forEachIndexed { index, period ->
                add(IndexedDuaChapter(source, DuaCategory.Daily, (index + 1).toString(),
                    canonical.dailyEntries(period), period))
            }
        }
        canonical.generalSections().forEach { section ->
            val entries = entriesBySection[section.id].orEmpty()
            if (entries.isNotEmpty()) {
                val number = section.sourceNumber.ifBlank { (canonical.sections.indexOf(section) + 1).toString() }
                add(IndexedDuaChapter(section, DuaCategory.General, number, entries))
            }
        }
    }
    private val chaptersByRoute = chapters.associateBy { it.route }
    private val duas = chapters.flatMap { it.duas }
    private val duasByReadingKey = duas.associateBy { it.readingKey }
    // Older saved vird entries carry only the source ID. Prefer the first section containing it.
    private val defaultDuaById = duas.groupBy { it.entry.id }.mapValues { (_, occurrences) -> occurrences.first() }

    fun chapter(route: String?): IndexedDuaChapter? = chaptersByRoute[route]

    fun savedDua(key: String): IndexedDua? = duasByReadingKey[key] ?: defaultDuaById[key]

    fun numberSavedEntries(settings: UserSettings): UserSettings {
        fun resolve(keys: List<String>) = keys.map { savedDua(it)?.readingKey ?: it }.distinct()
        return settings.copy(
            history = resolve(settings.history),
            bookmarks = resolve(settings.bookmarks),
            bookmarkNotes = settings.bookmarkNotes.mapKeys { (key, _) -> savedDua(key)?.readingKey ?: key },
            collections = settings.collections.map { it.copy(entries = resolve(it.entries)) },
        )
    }
}

fun catalogSearchKey(value: String) = value.lowercase().filterNot {
    it in '\u064b'..'\u065f' || it == 'ـ' || it == 'ٰ' || it == '\u0307'
}

data class DuaChapterMatch(
    val chapter: IndexedDuaChapter,
    val title: String,
    val duas: List<IndexedDua>,
)

class DuaIndexSearch(
    private val catalog: DuaCatalogIndex,
    selected: Bundle,
    t: (Label) -> String,
) {
    private val entries = selected.entries.associateBy { it.id }
    private val dailyEntries = DailyPeriod.entries.associateWith { period ->
        selected.dailyEntries(period).associateBy { it.id }
    }
    private val titles = selected.sections.associateBy { it.id }.let { sections ->
        catalog.chapters.associateWith { chapter ->
            chapter.localizedTitle(sections[chapter.source.id], selected.language, t)
        }
    }

    fun title(chapter: IndexedDuaChapter): String = titles.getValue(chapter)

    fun title(dua: IndexedDua): String = catalog.chapter(dua.route)?.let(::title).orEmpty()

    fun translation(dua: IndexedDua): Supplication? {
        val period = catalog.chapter(dua.route)?.period
        return if (period == null) entries[dua.entry.id] else dailyEntries[period]?.get(dua.entry.id)
    }

    fun linkedTranslation(dua: IndexedDua, entry: Supplication?): Supplication? {
        val period = catalog.chapter(dua.route)?.period
        val candidates = if (period == null) entries else dailyEntries[period].orEmpty()
        return candidates[entry?.sharedTranslationEntryId]
    }

    fun find(query: String, currentChapter: IndexedDuaChapter? = null): List<DuaChapterMatch> {
        val needle = catalogSearchKey(query.trim())
        if (needle.isBlank()) return emptyList()
        val reference = needle.map { it.digitToIntOrNull()?.digitToChar() ?: it }.joinToString("")
            .split(':').joinToString(":") { it.trim() }
        val numeric = reference.split(':').all { part -> part.isNotEmpty() && part.all { it in '0'..'9' } }

        return catalog.chapters.mapNotNull { chapter ->
            val title = title(chapter)
            val chapterMatches = if (numeric) {
                reference == chapter.reference || (currentChapter == null && reference == chapter.number)
            } else {
                catalogSearchKey(title).contains(needle) || catalogSearchKey(chapter.arabicTitle).contains(needle)
            }
            val matchingDuas = chapter.duas.filter { dua ->
                if (numeric) {
                    dua.reference == reference || (chapter == currentChapter && dua.number.toString() == reference)
                } else {
                    val translated = translation(dua)
                    val shared = entries[translated?.sharedTranslationEntryId]
                    (dua.entry.readingParagraphs() + translated?.readingParagraphs().orEmpty() +
                        shared?.readingParagraphs().orEmpty()).any { catalogSearchKey(it.text).contains(needle) }
                }
            }
            if (chapterMatches || matchingDuas.isNotEmpty()) DuaChapterMatch(chapter, title, matchingDuas) else null
        }
    }
}
