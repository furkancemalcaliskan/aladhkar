package com.aladhkar.ui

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
import com.aladhkar.resources.Res
import com.aladhkar.resources.ic_download
import com.aladhkar.resources.ic_delete
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.time.Clock

internal enum class Label(val en: String, val tr: String, val ar: String) {
    Dua("Supplications", "Dualar", "الأدعية"),
    DuaOrdinal("Supplication %d", "%d. Dua", "الدعاء %d"),
    NavigatorCategory("Category", "Kategori", "الفئة"),
    NavigatorNumber("Number", "Numara", "الرقم"),
    SearchCategories("Search categories", "Kategorilerde ara", "البحث في الفئات"),
    SearchDuaNumber("Search by number", "Numarayla ara", "البحث بالرقم"),
    DuaTab("Supplications", "Ezkar", "الأدعية"),
    Library("Library", "Kütüphane", "المكتبة"),
    Settings("Settings", "Ayarlar", "الإعدادات"),
    Search("Search sections and supplications", "Bölüm ve dualarda ara", "البحث في الأبواب والأدعية"),
    Back("Back", "Geri", "رجوع"),
    Collections("Collections", "Koleksiyonlar", "المجموعات"),
    MyCollections("My collections", "Koleksiyonlarım", "مجموعاتي"),
    ContinueReading("Continue reading", "Okumaya devam et", "متابعة القراءة"),
    NoReadingHistory("No reading history yet.", "Henüz okuma geçmişi yok.", "لا يوجد سجل قراءة بعد."),
    NoBookmarks("No bookmarks yet.", "Henüz yer işareti yok.", "لا توجد إشارات مرجعية بعد."),
    NoCollections("No collections yet.", "Henüz koleksiyon yok.", "لا توجد مجموعات بعد."),
    NoCollectionItems("No supplications in this collection.", "Bu koleksiyonda henüz dua yok.", "لا توجد أدعية في هذه المجموعة."),
    ClearHistory("Clear reading history?", "Okuma geçmişi temizlensin mi?", "هل تريد مسح سجل القراءة؟"),
    ClearBookmarks("Delete all bookmarks?", "Tüm yer işaretleri silinsin mi?", "هل تريد حذف كل الإشارات المرجعية؟"),
    DeleteSelectedBookmarks("Delete selected bookmarks?", "Seçili yer işaretleri silinsin mi?", "هل تريد حذف الإشارات المحددة؟"),
    SelectedBookmarks("%d selected", "%d seçili", "%d محددة"),
    DeleteCollection("Delete collection?", "Koleksiyon silinsin mi?", "هل تريد حذف المجموعة؟"),
    DeleteCollectionMessage("The collection and its list of supplications will be removed.",
        "Koleksiyon ve içindeki dua listesi silinecek.", "ستُحذف المجموعة وقائمة أدعيتها."),
    CannotUndo("This action cannot be undone.", "Bu işlem geri alınamaz.", "لا يمكن التراجع عن هذا الإجراء."),
    EditCollection("Edit collection", "Koleksiyonu düzenle", "تحرير المجموعة"),
    RemoveFromCollection("Remove from collection", "Koleksiyondan kaldır", "إزالة من المجموعة"),
    AddToCollection("Add to collection", "Koleksiyona ekle", "إضافة إلى مجموعة"),
    SelectCollections("Select collections", "Koleksiyon seç", "اختر المجموعات"),
    SelectIcon("Select icon", "Simge seç", "اختر أيقونة"),
    SelectColor("Select color", "Renk seç", "اختر لونًا"),
    DefaultStyle("Default", "Varsayılan", "افتراضي"),
    Description("Description", "Açıklama", "الوصف"),
    Create("Create", "Oluştur", "إنشاء"),
    DuaCount("%d supplication(s)", "%d dua", "%d دعاء"),
    BookmarkNote("Note", "Not", "ملاحظة"),
    NoteHint("Add a note", "Not ekle", "أضف ملاحظة"),
    NoBookmarkNote("No note yet.", "Henüz not yok.", "لا توجد ملاحظة بعد."),
    ViewBookmark("View bookmark", "Yer işaretini görüntüle", "عرض الإشارة المرجعية"),
    Done("Done", "Bitti", "تم"),
    OpenInReader("Open in reader", "Okuyucuda aç", "فتح في القارئ"),
    NewCollection("New collection", "Yeni koleksiyon", "مجموعة جديدة"),
    CollectionName("Collection name", "Koleksiyon adı", "اسم المجموعة"),
    Add("Add", "Ekle", "إضافة"),
    Remove("Remove", "Kaldır", "إزالة"),
    Save("Save", "Kaydet", "حفظ"),
    Close("Close", "Kapat", "إغلاق"),
    Cancel("Cancel", "İptal", "إلغاء"),
    Notes("Notes and references", "Dipnotlar ve kaynaklar", "الحواشي والمراجع"),
    Source("About the source", "Kaynak hakkında", "عن المصدر"),
    About("About Us", "Hakkımızda", "حول التطبيق"),
    AppVersion("App version", "Uygulama sürümü", "إصدار التطبيق"),
    SourceCode("Source code", "Kaynak kodu", "الكود المصدري"),
    PrivacyPolicy("Privacy policy", "Gizlilik politikası", "سياسة الخصوصية"),
    VersionCopied("Version copied", "Sürüm kopyalandı", "تم نسخ الإصدار"),
    SourceProvider("Provided by IslamHouse", "IslamHouse tarafından sağlanmıştır", "المحتوى مقدّم من دار الإسلام"),
    Edition("Edition", "Nüsha", "الطبعة"),
    Quran("Open in Al-Kitab", "Al-Kitab'da aç", "فتح في الكتاب"),
    QuranUnavailable("Al-Kitab is unavailable", "Al-Kitab açılamadı", "تطبيق الكتاب غير متاح"),
    Repeat("Repetitions", "Tekrar", "التكرار"),
    DecreaseRepetitions("Decrease repetition count", "Tekrar sayısını azalt", "إنقاص عدد التكرارات"),
    RepetitionTarget("%d times", "%d kere", "%d مرة"),
    Tasbih("Tasbih", "Tesbih", "التسبيح"),
    Tahmid("Tahmid", "Tahmid", "التحميد"),
    Takbir("Takbir", "Tekbir", "التكبير"),
    Tahlil("Tahlil", "Tehlil", "التهليل"),
    Basmala("Basmala", "Besmele", "البسملة"),
    SeekingForgiveness("Seeking forgiveness", "İstiğfar", "الاستغفار"),
    RepentanceCount("Repentance", "Tevbe", "التوبة"),
    SeekingRefuge("Seeking refuge", "İstiâze", "الاستعاذة"),
    SpitLeft("Spit lightly to the left", "Sola hafifçe tükür", "التفل عن اليسار"),
    SafaAndMarwaDhikr("Remembrance at Safa and Marwa", "Safâ ve Merve zikri", "الذكر على الصفا والمروة"),
    TasbihWithPraise("Tasbih with praise", "Hamd ile tesbih", "التسبيح مع الحمد"),
    Reset("Reset", "Sıfırla", "إعادة الضبط"),
    ConfirmCounterReset("Reset the counter?", "Sayaç sıfırlansın mı?", "هل تريد تصفير العداد؟"),
    CurrentRepetitionCount("The current count is %d.", "Mevcut tekrar sayısı %d.", "عدد التكرارات الحالي %d."),
    Arabic("Arabic text", "Arapça metin", "النص العربي"),
    Translation("Translation", "Tercüme", "الترجمة"),
    ReaderTheme("Reader theme", "Okuyucu teması", "مظهر القراءة"),
    Theme("App theme", "Uygulama teması", "مظهر التطبيق"),
    System("System", "Sistem", "النظام"),
    Light("Light", "Açık", "فاتح"),
    Dark("Dark", "Koyu", "داكن"),
    Green("Green", "Yeşil", "أخضر"),
    Emerald("Emerald", "Zümrüt", "زمردي"),
    Paper("Paper", "Kâğıt", "ورقي"),
    AppLanguage("App language", "Uygulama dili", "لغة التطبيق"),
    SetupLanguage("Choose the language used in the app.", "Uygulamada kullanacağın dili seç.", "اختر لغة واجهة التطبيق."),
    SetupTheme("Choose an appearance that's comfortable for you.", "Sana uygun bir uygulama teması seç.", "اختر مظهر التطبيق الذي يناسبك."),
    SetupTranslation("Read the original Arabic with a translation of your choice.",
        "Arapça aslıyla birlikte okumak istediğin çeviriyi seç.", "اختر ترجمة لقراءتها بجانب النص العربي الأصلي."),
    SetupSkip("Skip", "Atla", "تخطّ"),
    SetupNext("Next", "İleri", "التالي"),
    SetupStart("Start", "Başla", "ابدأ"),
    ContentLanguage("Content language", "İçerik dili", "لغة المحتوى"),
    Update("Check for content updates", "İçerik güncellemelerini denetle", "التحقق من تحديث المحتوى"),
    Updating("Checking content", "İçerik kontrol ediliyor", "جارٍ التحقق من المحتوى"),
    Updated("Content is up to date", "İçerik güncel", "المحتوى محدّث"),
    LoadError("The content could not be loaded", "İçerik yüklenemedi", "تعذر تحميل المحتوى"),
    Retry("Retry", "Tekrar dene", "إعادة المحاولة"),
    Empty("Nothing here yet", "Henüz kayıt yok", "لا توجد عناصر بعد"),
    NoResults("No results", "Sonuç bulunamadı", "لا توجد نتائج"),
    HomeSubtitle("A Muslim’s refuge in supplications and remembrances from the Qur’an and Sunnah",
        "Müslümanın sığınağı olan Kur’an ve sünnetten dualar ve zikirler", "حصن المسلم من أدعية وأذكار الكتاب والسنة"),
    Introduction("Introduction", "Başlangıç", "المقدمة"),
    SystemDefault("System Default", "Sistem varsayılanı", "حسب النظام"),
    ThemeSystemDescription("Adjust according to the system settings", "Sistem ayarlarına göre değişir.", "يتغيّر تلقائياً حسب إعدادات النظام"),
    ThemeDarkDescription("Dark theme reduces power consumption and is more comfortable for the eyes.", "Koyu tema güç tüketimini azaltır ve gözleri daha az yorar.", "الوضع الداكن مريح للعين ويوفّر استهلاك البطارية"),
    DynamicColor("Dynamic Color", "Dinamik renk", "ألوان ديناميكية"),
    DynamicColorDescription("Change theme color based on the wallpaper", "Tema renkleri duvar kâğıdına göre değişir.", "تغيير لون المظهر حسب خلفية الشاشة"),
    LanguageSearch("Search", "Ara", "بحث"),
    EnglishLanguage("English", "İngilizce", "الإنجليزية"),
    ArabicLanguage("Arabic", "Arapça", "العربية"),
    TurkishLanguage("Turkish", "Türkçe", "التركية"),
    BengaliLanguage("Bangla", "Bangla", "البنغالية"),
    FrenchLanguage("French", "Fransızca", "الفرنسية"),
    UrduLanguage("Urdu", "Urduca", "الأردية"),
    ChooseTranslation("Select translation", "Çeviri seç", "اختر الترجمة"),
    NoTranslation("No translation", "Çeviri yok", "بلا ترجمة"),
    Download("Download", "İndir", "تنزيل"),
    Downloading("Downloading", "İndiriliyor", "جارٍ التنزيل"),
    Downloaded("Downloaded", "İndirildi", "تم التنزيل"),
    DownloadFailed("Download failed. Try again.", "İndirme başarısız oldu. Yeniden deneyin.", "فشل التنزيل. حاول مجددًا."),
    UpdateAvailable("Update available", "Güncelleme var", "تحديث متاح"),
    DeleteTranslation("Delete translation?", "Çeviri silinsin mi?", "حذف الترجمة؟"),
    Delete("Delete", "Sil", "حذف"),
    DailyAdhkar("Daily Adhkar", "Günlük Virdler", "الأوراد اليومية"),
    Topics("Topics", "Konular", "المواضيع"),
    Favorites("Favorites", "Favoriler", "المفضلة"),
    AddToFavorites("Add to favorites", "Favorilere ekle", "إضافة إلى المفضلة"),
    RemoveFromFavorites("Remove from favorites", "Favorilerden kaldır", "إزالة من المفضلة"),
    NoFavoriteChapters("Add a chapter to favorites to see it here.",
        "Burada görünmesi için bir bölümü favorilere ekleyin.", "أضف بابًا إلى المفضلة ليظهر هنا."),
    Preface("Preface", "Önsöz", "مقدمة المؤلف"),
    Repentance("Repentance and Seeking Forgiveness", "Tevbe ve İstiğfar Hakkında", "الاستغفار والتوبة"),
    DhikrFormsMerit("The Virtue of Tasbih, Tahmid, Tahlil and Takbir",
        "Tesbih, Tahmid, Tehlil ve Tekbir Getirmenin Fazileti", "فضل التسبيح والتحميد والتهليل والتكبير"),
    ProphetsTasbih("How Did the Prophet ﷺ Make Tasbih?", "Nebi ﷺ Nasıl Tesbih Çekerdi?", "كيف كان النبي ﷺ يسبّح؟"),
    GoodManners("Examples of Goodness and Manners", "Bazı Hayır ve Âdâb Örnekleri", "من أنواع الخير والآداب الجامعة"),
    DhikrMerit("The Virtue of Dhikr", "Zikrin Fazileti", "فضل الذكر"),
    Morning("Morning Supplications", "Sabah Yapılan Dualar", "أذكار الصباح"),
    Evening("Evening Supplications", "Akşam Yapılan Dualar", "أذكار المساء"),
    GlobalSearch("Search", "Ara", "البحث"),
    EveningTranslationUnavailable("The evening wording is available in Arabic in this edition.",
        "Bu nüshada akşam lafzı Arapça olarak yer alıyor.", "صيغة المساء في هذه الطبعة متاحة بالعربية."),
    Chapter("Chapter", "Bölüm", "الباب"),
    Chapters("Chapters", "Bölüm", "الأبواب"),
    Clear("Clear search", "Aramayı temizle", "مسح البحث"),
    Expand("Show more", "Devamını göster", "عرض المزيد"),
    Collapse("Show less", "Daha az göster", "عرض أقل"),
    Edit("Edit", "Düzenle", "تحرير"),
    History("Reading history", "Okuma geçmişi", "سجل القراءة"),
    Bookmarks("Bookmarks", "Yer işaretleri", "الإشارات المرجعية"),
    ViewAll("View all", "Tümünü gör", "عرض الكل"),
    Bookmark("Add bookmark", "Yer işareti ekle", "إضافة إشارة مرجعية"),
    RemoveBookmark("Remove bookmark", "Yer işaretini kaldır", "إزالة الإشارة المرجعية"),
    Options("Supplication options", "Dua seçenekleri", "خيارات الدعاء"),
    Copy("Copy", "Kopyala", "نسخ"),
    PreviousDua("Previous supplication", "Önceki dua", "الدعاء السابق"),
    NextDua("Next supplication", "Sonraki dua", "الدعاء التالي"),
    PreviousSection("Previous chapter", "Önceki bölüm", "الباب السابق"),
    NextSection("Next chapter", "Sonraki bölüm", "الباب التالي"),
    Top("Back to top", "Başa dön", "العودة إلى الأعلى"),
    AppSettings("App settings", "Uygulama ayarları", "إعدادات التطبيق"),
    ReaderSettings("Reader settings", "Okuyucu ayarları", "إعدادات القراءة"),
    Vertical("Vertical", "Dikey", "عمودي"),
    Horizontal("Horizontal", "Yatay", "أفقي"),
    TextSizes("Text sizes", "Metin boyutları", "أحجام النص"),
    ThemeMode("Theme mode", "Tema modu", "وضع المظهر"),
    ThemeColors("Theme colors", "Tema renkleri", "ألوان المظهر"),
    FollowApp("Default", "Varsayılan", "الافتراضي"),
    Red("Red", "Kırmızı", "أحمر"),
    Purple("Purple", "Mor", "أرجواني"),
    Violet("Violet", "Menekşe", "بنفسجي"),
    Yellow("Yellow", "Sarı", "أصفر"),
    Mono("Monochrome", "Tek renk", "أحادي اللون"),
    SoftLight("Soft light", "Yumuşak açık", "فاتح ناعم"),
    PureLight("Pure light", "Beyaz", "أبيض"),
    Sepia("Sepia", "Sepya", "بني داكن"),
    SageGreen("Sage green", "Adaçayı yeşili", "أخضر هادئ"),
    Galaxy("Galaxy", "Galaksi", "المجرة"),
    Sunset("Sunset", "Gün batımı", "الغروب"),
    AmberNight("Amber night", "Kehribar gece", "ليلة كهرمانية"),
    ReverseSepia("Reverse sepia", "Koyu sepya", "بني داكن معكوس"),
    AmoledBlack("AMOLED black", "AMOLED siyah", "أسود AMOLED"),
    SelectTranslation("Choose a translation to preview it", "Önizlemek için tercüme seçin", "اختر ترجمة لمعاينتها"),
}

private val rtlLanguages = setOf("ar", "fa", "ur", "ps", "sd", "ug", "he", "dv", "ckb")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdhkarApp(
    platform: AdhkarPlatform,
    onThemeChanged: (dark: Boolean, mode: Int, accent: Int) -> Unit = { _, _, _ -> },
    onStartupReady: () -> Unit = {},
    systemBack: @Composable (Boolean, () -> Unit) -> Unit = { _, _ -> },
) {
    val store = remember(platform) { CatalogStore(platform) }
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
            val stored = store.settings()
            val catalog = store.translationCatalog()
            val bundles = try { store.load(catalog.installed, stored.contentLanguage) }
            catch (error: CancellationException) { throw error }
            catch (_: Exception) { store.load(catalog.installed, "ar") }
            translations = catalog
            settings = DuaCatalogIndex(bundles.first).numberSavedEntries(stored)
                .copy(contentLanguage = bundles.second.language)
            content = bundles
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
                        SetupStep.Theme -> SettingsScreen(
                            SettingsPage.Themes, settings, t, canonical, selected,
                            dynamicColors != null, platform::languageName, ::save,
                            open = {}, onNote = {},
                        )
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
                                    ) { DesignIcon(Res.drawable.ic_download, t(Label.Update)) }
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
                                        Icon(org.jetbrains.compose.resources.painterResource(Res.drawable.ic_delete),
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
                                                            save(settings.copy(history = listOf(key) + settings.history.filter { it != key }))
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
                                                        val updated = if (favorite) listOf(id) + ids else ids - id
                                                        save(settings.copy(favoriteChapterIds = updated))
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
                        save(settings.copy(bookmarkNotes = if (text.isBlank()) settings.bookmarkNotes - key
                        else settings.bookmarkNotes + (key to text)))
                    },
                    remove = {
                        save(settings.copy(bookmarks = settings.bookmarks - key, bookmarkNotes = settings.bookmarkNotes - key))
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
    val colors = readerPalette(settings.readerTheme).colors ?: MaterialTheme.colorScheme
    MaterialTheme(colorScheme = colors) {
        Surface(Modifier.fillMaxSize(), color = colors.background) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(paragraphs) { paragraph ->
                    ParagraphText(paragraph, settings, notes, onNote, language = bundle.language)
                }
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
