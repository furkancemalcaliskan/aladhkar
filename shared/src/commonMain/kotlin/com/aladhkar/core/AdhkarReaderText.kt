package com.aladhkar.core

const val READER_BOOK_TITLE = "حصن المسلم"

private val quranPassage =
    Regex("""(?:\{|\[)?﴿[^﴾]+﴾(?:\}|\])?(?:\s*\(\[[0-9٠-٩۰-۹]+\]\))*[،؛.,]*""")
private val nextCitedVariant =
    Regex("""(?:\}|\])\(\[[0-9٠-٩۰-۹]+\]\)[،.]?\s+(?=\{|\[)""")
private val lineBreak = Regex("""[\r\n\u2028\u2029]+""")

fun Paragraph.arabicReadingBlocks(): List<Paragraph> {
    val markers = noteMarkers.map { marker ->
        if (text.getOrNull(marker.startUtf16 - 1) == '(' && text.getOrNull(marker.endUtf16) == ')') {
            marker.copy(startUtf16 = marker.startUtf16 - 1, endUtf16 = marker.endUtf16 + 1)
        } else {
            marker
        }
    }

    // A Quran quotation gets its own block, with any directly attached source note.
    val boundaries = buildSet {
        add(0)
        add(text.length)
        quranPassage.findAll(text).forEach {
            add(it.range.first)
            add(it.range.last + 1)
        }
        nextCitedVariant.findAll(text).forEach { add(it.range.last + 1) }
        lineBreak.findAll(text).forEach { add(it.range.last + 1) }
    }.filter { boundary ->
        markers.none { boundary > it.startUtf16 && boundary < it.endUtf16 }
    }.sorted()

    return boundaries.zipWithNext().mapNotNull { (start, end) ->
        val segment = text.substring(start, end)
        val firstVisible = segment.indexOfFirst { !it.isWhitespace() }
        if (firstVisible < 0) return@mapNotNull null

        val visibleStart = start + firstVisible
        val visibleText = segment.substring(firstVisible).trimEnd()
        val visibleEnd = visibleStart + visibleText.length
        copy(
            text = visibleText,
            noteMarkers = markers
                .filter { it.startUtf16 >= visibleStart && it.endUtf16 <= visibleEnd }
                .map { it.copy(startUtf16 = it.startUtf16 - visibleStart, endUtf16 = it.endUtf16 - visibleStart) },
        )
    }
}

fun Paragraph.withoutInlineNotes(): Paragraph? {
    if (noteMarkers.isEmpty()) return this

    val visibleText = buildString {
        var cursor = 0
        for (marker in noteMarkers.sortedBy { it.startUtf16 }) {
            if (marker.endUtf16 <= cursor) continue
            val start = marker.startUtf16.coerceAtLeast(cursor)
            append(text, cursor, start)
            val next = text.getOrNull(marker.endUtf16)
            if (next != null && next in "،؛:.,!?؟") {
                while (lastOrNull()?.isWhitespace() == true) setLength(length - 1)
            } else if (lastOrNull()?.isWordCharacter() == true && next?.isWordCharacter() == true) {
                append(' ')
            }
            cursor = marker.endUtf16
        }
        append(text, cursor, text.length)
    }.trim()

    if (visibleText.none(Char::isLetterOrDigit)) return null
    return copy(text = visibleText, noteMarkers = emptyList())
}

private fun Char.isWordCharacter(): Boolean =
    isLetterOrDigit() || this in '\u064B'..'\u065F' || this == 'ٰ'

private val arabicMarks = Regex("""[\u0640\u064B-\u065F\u0670]""")
private val parentheticalText = Regex("""\(([^()\r\n]+)\)|\[([^\[\]\r\n]+)\]""")
private val repeatNumber =
    """(?:[0-9٠-٩۰-۹]+|واحد(?:ة)?|اثنتين|اثنين|ثلاث(?:ة)?|أربع(?:ة)?|خمس(?:ة)?|ست(?:ة)?|سبع(?:ة)?|ثمان(?:ية)?|تسع(?:ة)?|عشر(?:ة)?|مائة|مئة|ألف)"""
private val repetitionPhrase = Regex(
    """(?:^|\s)(?:$repeatNumber\s+(?:مرة|مرات)|مرة\s+واحدة|مرتين|مرتان)(?=\s|$)""",
)
private val standaloneRepetition = setOf(
    "مرة", "ثلاثا", "أربعا", "خمسا", "سبعا", "عشرا", "ثلاثا وثلاثين", "أربعا وثلاثين",
)

fun Paragraph.withoutRepetitionInstructions(): Paragraph {
    val quotedPassages = quranPassage.findAll(text).map { it.range }.toList()
    val instructions = parentheticalText.findAll(text).filter { match ->
        val range = match.range
        if (quotedPassages.any { range.first <= it.last && it.first <= range.last }) return@filter false
        if (noteMarkers.any { range.first < it.endUtf16 && it.startUtf16 <= range.last }) return@filter false

        val phrase = match.groupValues.drop(1).first { it.isNotEmpty() }.readingDirectionKey()
        phrase.isStandaloneReadingDirection() || repetitionPhrase.containsMatchIn(phrase)
    }.map { it.range }.toList()

    return instructions.asReversed().fold(this) { paragraph, range ->
        val removedLength = range.last - range.first + 1
        paragraph.copy(
            text = paragraph.text.removeRange(range),
            noteMarkers = paragraph.noteMarkers.map { marker ->
                if (marker.startUtf16 > range.last) marker.copy(
                    startUtf16 = marker.startUtf16 - removedLength,
                    endUtf16 = marker.endUtf16 - removedLength,
                ) else marker
            },
        )
    }
}

private val instructionSpacing = Regex("""\s+""")
private val timingInstruction = Regex(
    """و?إذا (?:أصبح|أمسى)|حين (?:يصبح|يمسي)|(?:بعد|عقب) (?:السلام|التشهد|كل صلاة|صلاة)(?: .*)?""",
)
private val quotedReading = Regex("""﴿[^﴾]+﴾|\{[^{}]+\}|«[^»]+»|\(\([^()]+\)\)|\[[^\[\]]+\]""")
private val editorialWrappers = Regex("""[{}\[\]]+|\({2,}|\){2,}""")
private val narratorAside = Regex("""[ \t]*[-–—]([^-–—\r\n]+)[-–—][ \t]*""")
private val practiceLead = Regex("""^([{\[«])([^:]+):\s*""")
private val practiceTail = Regex("""،([^،]+)([}\]»])$""")
private val introductoryDirection = Regex(
    """^(?:[وف]?(?:يقول|قال)|و?عن|ويرد عليه|وإن قال|وإذا رجع|إذا تزوج|وإذا اشترى|ومعنى|وفي زيادة|""" +
        """والاستعاذة بالله من فتنته|فبدأ بالصفا|الحديث[.،]? وفيه|وما ندم من استخار|لما دنا النبي|""" +
        """كان (?:النبي|رسول الله|الرجل إذا أسلم)|وإذا أتاه الأمر|فقلت|فسأله|جاء أعرابي)(?:\s|$)""",
)
private val shortQuotedDirections = setOf("يبدأ برجله اليمنى", "ففعل على المروة كما فعل على الصفا")

fun Paragraph.arabicDisplayBlocks(showsTranslation: Boolean): List<Paragraph> {
    val visible = if (showsTranslation) withoutRepetitionInstructions() else this
    val hasQuotation = quotedReading.findAll(visible.text).any { match -> match.value.any(Char::isLetter) }
    return visible.arabicReadingBlocks().mapNotNull { paragraph ->
        val block = paragraph.withoutInlineNotes() ?: return@mapNotNull null
        val text = if (showsTranslation) block.text.withoutReadingDirections(hasQuotation) else block.text
        val cleaned = editorialWrappers.replace(text) { match ->
            val previous = text.getOrNull(match.range.first - 1)
            val next = text.getOrNull(match.range.last + 1)
            if (previous?.isWordCharacter() == true && next?.isWordCharacter() == true) " " else ""
        }.trimStart { it.isWhitespace() || it in ".،؛:" }
            .trimEnd { it.isWhitespace() || it == '.' }

        if (cleaned.none(Char::isLetterOrDigit)) null else block.copy(text = cleaned)
    }
}

private fun String.readingDirectionKey(): String =
    replace(arabicMarks, "").trim { !it.isLetterOrDigit() }.replace(instructionSpacing, " ")

private fun String.isStandaloneReadingDirection(): Boolean =
    this in standaloneRepetition || this == "أو" || this == "فحسن" ||
        timingInstruction.matches(this) || repetitionPhrase.find(this)?.range?.first == 0 ||
        (startsWith("يفعل ذلك ") && repetitionPhrase.containsMatchIn(this))

private fun String.withoutReadingDirections(hasQuotation: Boolean): String = buildString {
    var previousEnd = 0
    for (quotation in quotedReading.findAll(this@withoutReadingDirections)) {
        val gap = this@withoutReadingDirections.substring(previousEnd, quotation.range.first)
        appendReadingGap(gap, hasQuotation, beforeQuotation = true)
        val passage = quotation.value
        if ('﴿' in passage) {
            append(passage)
        } else {
            val content = passage.readingDirectionKey()
            val callsOfTheMuezzin = gap.readingDirectionKey() == "يقول مثل ما يقول المؤذن إلا في" &&
                content == "حي على الصلاة وحي على الفلاح"
            if (content !in shortQuotedDirections && !callsOfTheMuezzin) {
                append(passage.withoutQuotedDirections())
            }
        }
        previousEnd = quotation.range.last + 1
    }
    appendReadingGap(this@withoutReadingDirections.substring(previousEnd), hasQuotation, beforeQuotation = false)
}

private fun String.withoutQuotedDirections(): String {
    val lead = practiceLead.find(this)
    val beforeDua = lead?.groupValues?.get(2)?.readingDirectionKey().orEmpty()
    val reading = if (lead != null && beforeDua.startsWith("إذا هم أحدكم ") && beforeDua.endsWith(" ثم ليقل")) {
        replaceRange(lead.range, lead.groupValues[1])
    } else {
        this
    }

    val tail = practiceTail.find(reading)
    val afterDua = tail?.groupValues?.get(1)?.readingDirectionKey().orEmpty()
    val isPracticeTail = (afterDua.startsWith("وإذا اشترى بعيرا ") && afterDua.endsWith(" وليقل مثل ذلك")) ||
        afterDua == "ثم دعا بين ذلك. قال مثل هذا ثلاث مرات"
    val withoutTail = if (tail != null && isPracticeTail) {
        reading.replaceRange(tail.range, tail.groupValues[2])
    } else {
        reading
    }
    return narratorAside.replace(withoutTail) { aside ->
        val cue = aside.groupValues[1].readingDirectionKey()
        if (cue == "ويسمي حاجته" || cue.startsWith("أو قال:")) " " else aside.value
    }
}

private fun StringBuilder.appendReadingGap(gap: String, hasQuotation: Boolean, beforeQuotation: Boolean) {
    val cue = gap.readingDirectionKey()
    val isDirection = cue.isStandaloneReadingDirection() || (hasQuotation && introductoryDirection.containsMatchIn(cue))
    if (isDirection) {
        if (beforeQuotation && isNotEmpty()) append('\n')
    } else {
        append(gap)
    }
}

private val printedNumber = Regex("""^\s*([0-9٠-٩۰-۹]+)\s*(?:[-–—.:：ـ]\s*|(?=["“«]))(?:\([0-9٠-٩۰-۹]+(?:/[0-9٠-٩۰-۹]+)?\)\s*)?""")

fun Supplication.readingParagraphs(): List<Paragraph> {
    val index = paragraphs.indexOfFirst { paragraph ->
        val match = printedNumber.find(paragraph.text) ?: return@indexOfFirst false
        match.groupValues[1].map { it.digitToInt() }.joinToString("") == sourceNumber
    }
    if (index < 0) return paragraphs
    val paragraph = paragraphs[index]
    val offset = printedNumber.find(paragraph.text)?.value?.length ?: return paragraphs
    if (offset == paragraph.text.length || paragraph.noteMarkers.any { it.startUtf16 < offset }) return paragraphs
    val trimmed = paragraph.copy(
        text = paragraph.text.substring(offset),
        noteMarkers = paragraph.noteMarkers.map { it.copy(startUtf16 = it.startUtf16 - offset, endUtf16 = it.endUtf16 - offset) },
    )
    return paragraphs.toMutableList().apply { this[index] = trimmed }
}
