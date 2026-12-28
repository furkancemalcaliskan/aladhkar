package com.aladhkar.ui

import com.aladhkar.android.R
import com.aladhkar.android.AndroidPlatform

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.aladhkar.core.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.time.Clock

private val rtlLanguages = setOf("ar", "fa", "ur", "ps", "sd", "ug", "he", "dv", "ckb")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AdhkarApp(
    platform: AndroidPlatform,
    onThemeChanged: (dark: Boolean, mode: Int, accent: Int) -> Unit = { _, _, _ -> },
    onStartupReady: () -> Unit = {},
    systemBack: @Composable (Boolean, () -> Unit) -> Unit = { _, _ -> },
) {
    val store = remember(platform) { CatalogStore(platform, platform::readPackagedResource) }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var settings by remember { mutableStateOf(UserSettings()) }
    var translations by remember { mutableStateOf<TranslationCatalog?>(null) }
    var checkingTranslations by remember { mutableStateOf(false) }
    var completingSetup by remember { mutableStateOf(false) }
    var downloadingLanguage by remember { mutableStateOf<String?>(null) }
    var downloadProgress by remember { mutableStateOf<Int?>(null) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }
    var failedDownloads by remember { mutableStateOf(emptySet<String>()) }
    var content by remember { mutableStateOf<Pair<Bundle, Bundle>?>(null) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var expandedLibrary by rememberSaveable { mutableStateOf<String?>(null) }
    var settingsPageName by rememberSaveable { mutableStateOf<String?>(null) }
    var readerSettings by rememberSaveable { mutableStateOf(false) }
    var readerContentOnly by rememberSaveable { mutableStateOf(false) }
    var sectionId by rememberSaveable { mutableStateOf<String?>(null) }
    var oneEntry by rememberSaveable { mutableStateOf<String?>(null) }
    var resumeEntry by rememberSaveable { mutableStateOf<String?>(null) }
    val screens = rememberSaveableStateHolder()
    var collectionIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var source by rememberSaveable { mutableStateOf(false) }
    var collectionEntry by rememberSaveable { mutableStateOf<String?>(null) }
    var createCollection by rememberSaveable { mutableStateOf(false) }
    var editCollection by rememberSaveable { mutableStateOf(false) }
    var libraryDelete by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedBookmarks by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var bookmarkEntry by rememberSaveable { mutableStateOf<String?>(null) }
    var bookmarkEditing by rememberSaveable { mutableStateOf(false) }
    var bookmarkFromLibrary by rememberSaveable { mutableStateOf(false) }
    var selectedNote by remember { mutableStateOf<Footnote?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var articleName by rememberSaveable { mutableStateOf<String?>(null) }

    val focusManager = LocalFocusManager.current
    val language = appLanguageCode(settings.language.ifEmpty { platform.locale })
    val t: (Label) -> String = { it.inLanguage(language) }
    val dark = androidx.compose.foundation.isSystemInDarkTheme()

    fun save(next: UserSettings) {
        settings = next
        scope.launch { store.save(next) }
    }

    fun checkTranslations() {
        if (!platform.canDownload || checkingTranslations || loading || downloadingLanguage != null) return
        val known = translations?.available
        checkingTranslations = true
        scope.launch {
            try {
                translations = store.translationCatalog(known, refresh = true)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                snackbar.showSnackbar(t(Label.LoadError))
            } finally {
                checkingTranslations = false
            }
        }
    }

    suspend fun selectTranslation(catalog: TranslationCatalog, code: String) {
        val newContent = store.load(catalog.installed, code)
        content = newContent
        save(settings.copy(contentLanguage = newContent.second.language))
    }

    fun loadLanguage(code: String) {
        val catalog = translations ?: return
        if (loading || checkingTranslations || downloadingLanguage != null || code == settings.contentLanguage) return
        loading = true
        scope.launch {
            try {
                selectTranslation(catalog, code)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                snackbar.showSnackbar(t(Label.LoadError))
            } finally {
                loading = false
            }
        }
    }

    fun installTranslation(pack: PackageDescriptor, selectAfterDownload: Boolean = false) {
        if (loading || checkingTranslations || downloadingLanguage != null) return
        downloadingLanguage = pack.language
        failedDownloads -= pack.language
        downloadProgress = null
        downloadJob = scope.launch {
            try {
                store.installTranslation(pack) { downloadProgress = it }
                val updated = store.translationCatalog(translations?.available)
                translations = updated
                if (selectAfterDownload || settings.contentLanguage == pack.language) selectTranslation(updated, pack.language)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                failedDownloads += pack.language
            } finally {
                downloadingLanguage = null
                downloadProgress = null
                downloadJob = null
            }
        }
    }

    fun deleteTranslation(code: String) {
        if (loading || checkingTranslations || downloadingLanguage != null) return
        loading = true
        scope.launch {
            try {
                store.deleteTranslation(code)
                val updated = store.translationCatalog(translations?.available)
                translations = updated
                if (settings.contentLanguage == code) selectTranslation(updated, code)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                snackbar.showSnackbar(t(Label.LoadError))
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(store, attempt) {
        loading = true
        failed = false
        try {
            val startup = store.startup()
            translations = startup.catalog
            settings = startup.preferences
            content = startup.arabic to startup.selected
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            failed = true
        } finally {
            loading = false
        }
    }


    val canonical = content?.first
    val selected = content?.second
    val catalogIndex = remember(canonical) { canonical?.let(::DuaCatalogIndex) }
    val localNotes = remember(selected) { selected?.footnotes.orEmpty().associateBy { it.id } }
    val canonNotes = remember(canonical) { canonical?.footnotes.orEmpty().associateBy { it.id } }
    val localSections = remember(selected) { selected?.sections.orEmpty().associateBy { it.id } }
    val savedDua = oneEntry?.let { catalogIndex?.savedDua(it) }
    val destinationSectionId = when (sectionId) {
        DAILY_SECTION_ID -> savedDua?.route ?: DailyPeriod.Morning.route
        null -> savedDua?.route
        else -> sectionId
    }
    val article = articleName?.let(OpeningArticle::valueOf) ?: OpeningArticle.fromSectionId(sectionId)
    val chapter = if (article == null) catalogIndex?.chapter(destinationSectionId) else null
    val readerCounts = remember(chapter?.route) { mutableStateMapOf<String, Int>() }

    fun localizedSection(chapter: IndexedDuaChapter): Section {
        val source = localSections[chapter.source.id] ?: chapter.source
        return chapter.period?.let { it.section(source, t(it.title)) } ?: source
    }
    val collection = collectionIndex?.let { settings.collections.getOrNull(it) }
    val expanded = Label.entries.firstOrNull { it.name == expandedLibrary }
    val settingsPage = settingsPageName?.let(SettingsPage::valueOf)
    val screen = when {
        failed -> AdhkarScreen.Error
        selected == null || canonical == null -> AdhkarScreen.Loading
        readerSettings || tab == 2 -> AdhkarScreen.Settings(settingsPage, readerSettings)
        chapter != null -> AdhkarScreen.Reader(chapter.route, oneEntry)
        article != null -> AdhkarScreen.Article(article)
        tab == 1 -> AdhkarScreen.Library(collectionIndex?.takeIf { collection != null }, expanded)
        searchOpen -> AdhkarScreen.Search
        else -> AdhkarScreen.Home
    }
    val activeScreen by rememberUpdatedState(screen)
    val chapterOrder = remember(catalogIndex) {
        catalogIndex?.chapters.orEmpty().mapIndexed { index, chapter -> chapter.route to index }.toMap()
    }
    val appDark = appIsDark(settings, dark)
    val accent = appAccent(settings)
    val dynamicColors = platformDynamicColors(appDark)
    val appScheme = dynamicColors?.takeIf { settings.dynamicColor } ?: appPalette(accent, appDark)
    SideEffect {
        if (content != null || failed) {
            onThemeChanged(appDark, appThemeMode(settings), accent)
            onStartupReady()
        }
    }

    fun closeReader() {
        sectionId = null
        oneEntry = null
        resumeEntry = null
    }

    fun back() {
        when {
            readerContentOnly -> {
                settingsPageName = null
                readerContentOnly = false
                readerSettings = false
            }
            settingsPage != null -> {
                focusManager.clearFocus()
                settingsPageName = null
            }
            readerSettings -> readerSettings = false
            article != null -> {
                articleName = null
                closeReader()
            }
            chapter != null -> closeReader()
            collectionIndex != null -> collectionIndex = null
            selectedBookmarks.isNotEmpty() -> selectedBookmarks = emptyList()
            expandedLibrary != null -> expandedLibrary = null
            searchOpen -> {
                focusManager.clearFocus()
                searchOpen = false
            }
            else -> tab = 0
        }
    }

    fun toggleBookmarkSelection(key: String) {
        selectedBookmarks = if (key in selectedBookmarks) selectedBookmarks - key else selectedBookmarks + key
    }

    fun openChapter(id: String) {
        if (searchOpen) focusManager.clearFocus()
        sectionId = id
        oneEntry = null
        resumeEntry = null
    }

    fun openDua(dua: IndexedDua) {
        if (searchOpen) focusManager.clearFocus()
        sectionId = dua.route
        oneEntry = dua.entry.id
        resumeEntry = dua.entry.id
    }

    fun openEntry(key: String) {
        catalogIndex?.savedDua(key)?.let(::openDua)
    }

    fun openReference(ref: SourceReference) {
        if (!platform.openQuran(ref.surah, ref.firstAyah, ref.lastAyah)) {
            scope.launch { snackbar.showSnackbar(t(Label.QuranUnavailable)) }
        }
    }

    val needsSetup = !failed && canonical != null && selected != null && settings.setupComplete == false
    if (!needsSetup) systemBack(screen.depth > 0 || tab != 0, ::back)
    CompositionLocalProvider(LocalLayoutDirection provides if (language in rtlLanguages) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        AdhkarTheme(appScheme, language) {
            if (needsSetup) {
                AdhkarOnboarding(
                    t, snackbar, busy = loading || downloadingLanguage != null || completingSetup,
                    onComplete = {
                        if (!completingSetup) {
                            completingSetup = true
                            scope.launch {
                                try {
                                    val completed = settings.copy(setupComplete = true)
                                    store.save(completed)
                                    settings = completed
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (_: Exception) {
                                    snackbar.showSnackbar(t(Label.LoadError))
                                } finally {
                                    completingSetup = false
                                }
                            }
                        }
                    },
                    systemBack = systemBack,
                ) { step ->
                    when (step) {
                        SetupStep.Language -> AppLanguageSettings(settings.language, t) { save(settings.copy(language = it)) }
                        SetupStep.Translation -> {
                            LaunchedEffect(store) { checkTranslations() }
                            TranslationSettingsScreen(
                                translations, settings.contentLanguage, t, platform::languageName,
                                loading || checkingTranslations, platform.canDownload,
                                downloadingLanguage, downloadProgress, failedDownloads,
                                onSelect = ::loadLanguage, onDownload = { installTranslation(it, selectAfterDownload = true) },
                                onCancel = { downloadJob?.cancel() }, onDelete = ::deleteTranslation,
                            )
                        }
                        SetupStep.Theme -> SettingsScreen(
                            SettingsPage.Themes, settings, t, canonical, selected,
                            dynamicColors != null, platform::languageName, ::save,
                            open = {}, onNote = {},
                        )
                    }
                }
                return@AdhkarTheme
            }
            ScreenTransitions(screen, chapterOrder = { id -> chapterOrder[id] ?: 0 }) { destination ->
                val isReader = destination is AdhkarScreen.Reader
                val isNested = destination.depth > 0
                val title = when (destination) {
                    is AdhkarScreen.Settings -> t(destination.page?.title ?: Label.Settings)
                    is AdhkarScreen.Article -> t(destination.article.title)
                    is AdhkarScreen.Library -> destination.collectionIndex?.let { settings.collections.getOrNull(it)?.name }
                        ?: when (destination.expanded) {
                            Label.Collections -> t(Label.MyCollections)
                            Label.Bookmarks -> if (selectedBookmarks.isEmpty()) t(Label.Bookmarks)
                                else t(Label.SelectedBookmarks).replace("%d", selectedBookmarks.size.toString())
                            else -> destination.expanded?.let(t) ?: t(Label.Library)
                        }
                    AdhkarScreen.Search -> t(Label.GlobalSearch)
                    else -> null
                }
                val goBack = { if (destination == activeScreen) back() }
                Scaffold(
                    contentWindowInsets = if (isReader) WindowInsets(0) else WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                    ),
                    containerColor = appScheme.background,
                    snackbarHost = { if (destination == activeScreen) SnackbarHost(snackbar) },
                    topBar = {
                        val activeCollection = (destination as? AdhkarScreen.Library)?.collectionIndex
                            ?.let(settings.collections::getOrNull)
                        if (activeCollection != null) {
                            CollectionAppBar(activeCollection, t, goBack,
                                edit = { if (destination == activeScreen) editCollection = true },
                                delete = { if (destination == activeScreen) libraryDelete = Label.DeleteCollection.name },
                            )
                        } else if (title != null) {
                            AppBar(title, if (isNested) goBack else null, t(Label.Back),
                                readingTitle = destination is AdhkarScreen.Article) {
                                if (destination is AdhkarScreen.Settings && destination.page == SettingsPage.Content && platform.canDownload) {
                                    IconButton(
                                        onClick = ::checkTranslations,
                                        enabled = !loading && !checkingTranslations && downloadingLanguage == null,
                                    ) { DesignIcon(R.drawable.ic_download, t(Label.Update)) }
                                }
                                val delete = when ((destination as? AdhkarScreen.Library)?.expanded) {
                                    Label.History -> Label.ClearHistory.takeIf { settings.history.isNotEmpty() }
                                    Label.Bookmarks -> when {
                                        selectedBookmarks.isNotEmpty() -> Label.DeleteSelectedBookmarks
                                        settings.bookmarks.isNotEmpty() -> Label.ClearBookmarks
                                        else -> null
                                    }
                                    else -> null
                                }
                                if (delete != null) {
                                    IconButton(onClick = { if (destination == activeScreen) libraryDelete = delete.name }) {
                                        Icon(androidx.compose.ui.res.painterResource(R.drawable.ic_delete),
                                            t(delete), tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    },
                    bottomBar = {
                        val destinationTab = when (destination) {
                            AdhkarScreen.Home -> 0
                            is AdhkarScreen.Library -> 1
                            is AdhkarScreen.Settings -> if (destination.page == null) 2 else null
                            else -> null
                        }
                        if (destinationTab != null && (!isNested || destination is AdhkarScreen.Settings)) {
                            MainBottomBar(destinationTab, t) { next ->
                                if (destination == activeScreen && next != destinationTab) {
                                    if (destination is AdhkarScreen.Settings && destination.fromReader) {
                                        readerSettings = false
                                        closeReader()
                                        searchOpen = false
                                        collectionIndex = null
                                        expandedLibrary = null
                                    }
                                    tab = next
                                }
                            }
                        }
                    },
                ) { padding ->
                    Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
                        when (destination) {
                            AdhkarScreen.Error -> Column(
                                Modifier.align(Alignment.Center).padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(t(Label.LoadError))
                                TextButton(onClick = { attempt++ }) { Text(t(Label.Retry)) }
                            }
                            AdhkarScreen.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                            else -> if (selected != null && canonical != null && catalogIndex != null) {
                                when (destination) {
                                    is AdhkarScreen.Settings -> if (destination.page == SettingsPage.Content) {
                                        LaunchedEffect(store) { if (destination == activeScreen) checkTranslations() }
                                        TranslationSettingsScreen(
                                            translations, settings.contentLanguage, t, platform::languageName,
                                            loading || checkingTranslations, platform.canDownload, downloadingLanguage, downloadProgress, failedDownloads,
                                            onSelect = ::loadLanguage, onDownload = { installTranslation(it) },
                                            onCancel = { downloadJob?.cancel() }, onDelete = ::deleteTranslation,
                                        )
                                    } else if (destination.page == SettingsPage.About) {
                                        AboutScreen(platform.appVersion, t) { scope.launch { snackbar.showSnackbar(t(Label.VersionCopied)) } }
                                    } else {
                                        SettingsScreen(
                                            destination.page, settings, t, canonical, selected,
                                            dynamicColors != null, platform::languageName, ::save,
                                            open = { if (destination == activeScreen) settingsPageName = it.name },
                                            onNote = { selectedNote = it },
                                        )
                                    }
                                    is AdhkarScreen.Reader -> catalogIndex.chapter(destination.id)?.let { readerChapter ->
                                        val targetEntry = remember(destination) { resumeEntry ?: destination.entryId }
                                        ReaderScreen(
                                            localizedSection(readerChapter), readerChapter, catalogIndex, targetEntry,
                                            selected, settings, readerCounts, t,
                                            onBack = goBack, onTranslation = {
                                                if (destination == activeScreen) {
                                                    readerSettings = true
                                                    readerContentOnly = true
                                                    settingsPageName = SettingsPage.Content.name
                                                }
                                            },
                                            onSettings = { if (destination == activeScreen) readerSettings = true },
                                            onLayout = { save(settings.copy(readerHorizontal = !settings.readerHorizontal)) },
                                            onChapter = { if (destination == activeScreen) openChapter(it) },
                                            onDua = { if (destination == activeScreen) openDua(it) },
                                            onPosition = { id ->
                                                if (destination == activeScreen) {
                                                    resumeEntry = id
                                                    readerChapter.duas.firstOrNull { it.entry.id == id }?.readingKey?.let { key ->
                                                        if (settings.history.firstOrNull() != key) {
                                                            save(settings.recordReading(key))
                                                        }
                                                    }
                                                }
                                            },
                                            onNote = { selectedNote = it }, onReference = ::openReference,
                                            onBookmark = { id ->
                                                bookmarkEditing = id !in settings.bookmarks
                                                if (bookmarkEditing) save(settings.copy(bookmarks = listOf(id) + settings.bookmarks))
                                                bookmarkFromLibrary = false
                                                bookmarkEntry = id
                                            },
                                            onCollection = { collectionEntry = it },
                                            onCount = { id, count ->
                                                if (destination == activeScreen) readerCounts[id] = count
                                            },
                                        )
                                    }
                                    is AdhkarScreen.Article -> OpeningArticleScreen(canonical, selected, destination.article, settings) {
                                        selectedNote = it
                                    }
                                    is AdhkarScreen.Library -> {
                                        val index = destination.collectionIndex
                                        val collectionKey = index?.let { "collection-$it" } ?: destination.expanded?.name ?: "library"
                                        screens.SaveableStateProvider(collectionKey) {
                                            LibraryScreen(
                                                settings, index?.let(settings.collections::getOrNull), destination.expanded,
                                                catalogIndex, selected, t, platform::shortDateTime,
                                                open = { if (destination == activeScreen) openEntry(it) },
                                                openBookmark = {
                                                    if (destination == activeScreen) {
                                                        if (selectedBookmarks.isNotEmpty()) toggleBookmarkSelection(it)
                                                        else {
                                                            bookmarkEditing = false
                                                            bookmarkFromLibrary = true
                                                            bookmarkEntry = it
                                                        }
                                                    }
                                                },
                                                selectedBookmarks = selectedBookmarks,
                                                selectBookmark = { if (destination == activeScreen) toggleBookmarkSelection(it) },
                                                removeHistory = {
                                                    if (destination == activeScreen) save(settings.copy(history = settings.history - it))
                                                },
                                                openCollection = { if (destination == activeScreen) collectionIndex = it },
                                                expand = { if (destination == activeScreen) expandedLibrary = it.name },
                                                create = { createCollection = true },
                                                removeEntry = { id ->
                                                    if (index != null && destination == activeScreen) {
                                                        save(settings.copy(collections = settings.collections.mapIndexed { i, value ->
                                                            if (i == index) value.copy(entries = value.entries - id,
                                                                updatedAt = Clock.System.now().toEpochMilliseconds()) else value
                                                        }))
                                                    }
                                                },
                                            )
                                        }
                                    }
                                    AdhkarScreen.Search -> DuaSearch(
                                        selected, catalogIndex, query, t, { query = it },
                                        { if (destination == activeScreen) openChapter(it) },
                                        { if (destination == activeScreen) openDua(it) },
                                    )
                                    AdhkarScreen.Home -> screens.SaveableStateProvider("catalog") {
                                        DuaCatalog(selected, catalogIndex, t, settings.favoriteChapterIds,
                                            onFavoriteChange = { id, favorite ->
                                                if (destination == activeScreen) {
                                                    val ids = settings.favoriteChapterIds
                                                    if (favorite != (id in ids)) {
                                                        save(settings.setFavorite(id, favorite))
                                                    }
                                                }
                                            },
                                            openSection = { if (destination == activeScreen) openChapter(it) },
                                            openArticle = { if (destination == activeScreen) articleName = it.name },
                                            openSearch = {
                                                if (destination == activeScreen) {
                                                    query = ""
                                                    searchOpen = true
                                                }
                                            },
                                            about = { source = true },
                                        )
                                    }
                                    AdhkarScreen.Loading, AdhkarScreen.Error -> Unit
                                }
                            }
                        }
                        if (loading && content != null && destination == activeScreen) LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                }
            }
            if (source && selected != null) EditionDialog(selected, t) { source = false }
            val note = selectedNote
            if (note != null) {
                val references = (canonical?.entries.orEmpty().flatMap { it.references }.filter { canonNotes[it.noteId] == note } +
                    selected?.entries.orEmpty().flatMap { it.references }.filter { localNotes[it.noteId] == note }).distinct()
                AlertDialog(
                    onDismissRequest = { selectedNote = null },
                    title = { Text(t(Label.Notes)) },
                    text = {
                        Column {
                            val noteLanguage = selected?.language?.takeIf { localNotes[note.id] == note } ?: canonical?.language.orEmpty()
                            ReadingText(note.text, Modifier.fillMaxWidth(), language = noteLanguage,
                                style = MaterialTheme.typography.bodyLarge, rtl = note.direction == "rtl")
                            references.verifiedQuranReferences().forEach { ref ->
                                TextButton(onClick = {
                                    selectedNote = null
                                    openReference(ref)
                                }) { Text("${t(Label.Quran)} · ${ref.quranLocation()}") }
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = { selectedNote = null }) { Text(t(Label.Close)) } },
                )
            }
            val pending = collectionEntry
            if (pending != null) {
                AddToCollectionSheet(pending, settings.collections, t, dismiss = { collectionEntry = null },
                    create = { createCollection = true }) { indices ->
                    val now = Clock.System.now().toEpochMilliseconds()
                    save(settings.copy(collections = settings.collections.mapIndexed { index, item ->
                        val contains = pending in item.entries
                        val keep = index in indices
                        if (contains == keep) item else item.copy(
                            entries = if (keep) item.entries + pending else item.entries - pending,
                            updatedAt = now,
                        )
                    }))
                    collectionEntry = null
                }
            }
            if (editCollection && collection != null && collectionIndex != null) {
                val index = collectionIndex
                val otherNames = settings.collections.filterIndexed { i, _ -> i != index }.map { it.name }
                CollectionEditorSheet(collection, otherNames, t, dismiss = { editCollection = false }) { updated ->
                    val now = Clock.System.now().toEpochMilliseconds()
                    save(settings.copy(collections = settings.collections.mapIndexed { i, item ->
                        if (i == index) updated.copy(updatedAt = now) else item
                    }))
                    editCollection = false
                }
            }
            if (createCollection) {
                CollectionEditorSheet(null, settings.collections.map { it.name }, t, dismiss = { createCollection = false }) { created ->
                    save(settings.copy(collections = settings.collections + created.copy(
                        updatedAt = Clock.System.now().toEpochMilliseconds(),
                    )))
                    createCollection = false
                }
            }
            val bookmark = catalogIndex?.savedDua(bookmarkEntry.orEmpty())
            if (bookmark != null) {
                val key = bookmark.readingKey
                val bookmarkChapter = catalogIndex.chapter(bookmark.route)
                val title = bookmarkChapter?.localizedTitle(localSections[bookmarkChapter.source.id], selected?.language.orEmpty(), t)
                    ?: t(Label.Dua)
                BookmarkSheet(bookmark, title, settings.bookmarkNotes[key].orEmpty(), bookmarkEditing, bookmarkFromLibrary, t,
                    dismiss = { bookmarkEntry = null },
                    saveNote = { text ->
                        save(settings.setBookmarkNote(key, text))
                    },
                    remove = {
                        save(settings.setBookmark(key, false))
                        bookmarkEntry = null
                    },
                    open = { bookmarkEntry = null; openDua(bookmark) },
                )
            }
            val deletion = Label.entries.firstOrNull { it.name == libraryDelete }
            if (deletion != null) {
                AlertDialog(
                    onDismissRequest = { libraryDelete = null },
                    title = { Text(t(deletion)) },
                    text = { Text(t(if (deletion == Label.DeleteCollection) Label.DeleteCollectionMessage else Label.CannotUndo)) },
                    confirmButton = {
                        TextButton(onClick = {
                            when (deletion) {
                                Label.ClearHistory -> save(settings.copy(history = emptyList()))
                                Label.ClearBookmarks -> save(settings.copy(bookmarks = emptyList(), bookmarkNotes = emptyMap()))
                                Label.DeleteSelectedBookmarks -> {
                                    val keys = selectedBookmarks.toSet()
                                    save(settings.copy(
                                        bookmarks = settings.bookmarks.filterNot { it in keys },
                                        bookmarkNotes = settings.bookmarkNotes - keys,
                                    ))
                                    selectedBookmarks = emptyList()
                                }
                                Label.DeleteCollection -> {
                                    val index = collectionIndex
                                    save(settings.copy(collections = settings.collections.filterIndexed { i, _ -> i != index }))
                                    collectionIndex = null
                                }
                                else -> Unit
                            }
                            libraryDelete = null
                        }) { Text(t(Label.Delete), color = MaterialTheme.colorScheme.error) }
                    },
                    dismissButton = { TextButton(onClick = { libraryDelete = null }) { Text(t(Label.Cancel)) } },
                )
            }
        }
    }
}

@Composable
private fun OpeningArticleScreen(
    canonical: Bundle, selected: Bundle, article: OpeningArticle, settings: UserSettings, onNote: (Footnote) -> Unit,
) {
    val (bundle, paragraphs) = remember(canonical, selected, article) {
        val localized = selected.openingParagraphs(article)
        if (localized.isNotEmpty()) selected to localized else canonical to canonical.openingParagraphs(article)
    }
    val notes = remember(bundle) { bundle.footnotes.associateBy { it.id } }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(paragraphs) { paragraph ->
                ParagraphText(paragraph, settings, notes, onNote, language = bundle.language)
            }
        }
    }
}

@Composable
private fun EditionDialog(selected: Bundle, t: (Label) -> String, dismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(t(Label.Source)) },
        text = {
            LazyColumn(Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                selected.edition?.let { edition ->
                    val title = selected.frontMatter.firstOrNull()?.text
                        ?.lineSequence()?.map(String::trim)?.filter(String::isNotEmpty)?.joinToString(" ")
                        ?: edition.title
                    item { Text(title, style = MaterialTheme.typography.titleMedium) }
                    items(edition.credits) { credit -> Text(credit.name) }
                    item {
                        TextButton(onClick = { uriHandler.openUri(edition.sourceUrl) }, contentPadding = PaddingValues(0.dp)) {
                            Text(t(Label.SourceProvider))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = dismiss) { Text(t(Label.Close)) } },
    )
}
