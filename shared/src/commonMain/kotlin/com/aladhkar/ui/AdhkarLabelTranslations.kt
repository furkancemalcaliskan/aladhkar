package com.aladhkar.ui

private data class LocalizedLabel(val bn: String, val fr: String, val ur: String)

internal fun appLanguageCode(language: String): String =
    language.substringBefore('-').substringBefore('_').lowercase()

internal fun Label.inLanguage(language: String): String = when (appLanguageCode(language)) {
    "tr" -> tr
    "ar" -> ar
    "bn" -> additionalLabels[this]?.bn ?: en
    "fr" -> additionalLabels[this]?.fr ?: en
    "ur" -> additionalLabels[this]?.ur ?: en
    else -> en
}

private val additionalLabels = mapOf(
    Label.Dua to LocalizedLabel(
        "দোয়া",
        "Invocations",
        "دعائیں",
    ),
    Label.DuaOrdinal to LocalizedLabel(
        "দোয়া %d",
        "Invocation %d",
        "دعا %d",
    ),
    Label.NavigatorCategory to LocalizedLabel(
        "বিভাগ",
        "Catégorie",
        "زمرہ",
    ),
    Label.NavigatorNumber to LocalizedLabel(
        "নম্বর",
        "Numéro",
        "نمبر",
    ),
    Label.SearchCategories to LocalizedLabel(
        "বিভাগ খুঁজুন",
        "Rechercher une catégorie",
        "زمرے تلاش کریں",
    ),
    Label.SearchDuaNumber to LocalizedLabel(
        "নম্বর দিয়ে খুঁজুন",
        "Rechercher par numéro",
        "نمبر سے تلاش کریں",
    ),
    Label.DuaTab to LocalizedLabel(
        "দোয়া ও যিকির",
        "Invocations",
        "اذکار",
    ),
    Label.Library to LocalizedLabel(
        "গ্রন্থাগার",
        "Bibliothèque",
        "کتب خانہ",
    ),
    Label.Settings to LocalizedLabel(
        "সেটিংস",
        "Paramètres",
        "ترتیبات",
    ),
    Label.Search to LocalizedLabel(
        "অধ্যায় ও দোয়া খুঁজুন",
        "Rechercher dans les chapitres et les invocations",
        "ابواب اور دعائیں تلاش کریں",
    ),
    Label.Back to LocalizedLabel(
        "ফিরে যান",
        "Retour",
        "واپس",
    ),
    Label.Collections to LocalizedLabel(
        "সংকলন",
        "Collections",
        "مجموعے",
    ),
    Label.MyCollections to LocalizedLabel(
        "আমার সংকলন",
        "Mes collections",
        "میرے مجموعے",
    ),
    Label.ContinueReading to LocalizedLabel(
        "পড়া চালিয়ে যান",
        "Reprendre la lecture",
        "مطالعہ جاری رکھیں",
    ),
    Label.NoReadingHistory to LocalizedLabel(
        "পড়ার ইতিহাস এখনো খালি।",
        "Aucun historique de lecture pour le moment.",
        "مطالعے کی کوئی سابقہ سرگرمی نہیں۔",
    ),
    Label.NoBookmarks to LocalizedLabel(
        "এখনো কোনো বুকমার্ক নেই।",
        "Aucun marque-page pour le moment.",
        "ابھی کوئی نشانِ مطالعہ نہیں ہے۔",
    ),
    Label.NoCollections to LocalizedLabel(
        "এখনো কোনো সংকলন নেই।",
        "Aucune collection pour le moment.",
        "ابھی کوئی مجموعہ نہیں ہے۔",
    ),
    Label.NoCollectionItems to LocalizedLabel(
        "এই সংকলনে এখনো কোনো দোয়া নেই।",
        "Cette collection ne contient encore aucune invocation.",
        "اس مجموعے میں ابھی کوئی دعا نہیں ہے۔",
    ),
    Label.ClearHistory to LocalizedLabel(
        "পড়ার ইতিহাস মুছবেন?",
        "Effacer l’historique de lecture ?",
        "مطالعے کی سرگزشت مٹا دیں؟",
    ),
    Label.ClearBookmarks to LocalizedLabel(
        "সব বুকমার্ক মুছবেন?",
        "Supprimer tous les marque-pages ?",
        "تمام نشاناتِ مطالعہ حذف کریں؟",
    ),
    Label.DeleteSelectedBookmarks to LocalizedLabel(
        "নির্বাচিত বুকমার্কগুলো মুছবেন?",
        "Supprimer les marque-pages sélectionnés ?",
        "منتخب نشاناتِ مطالعہ حذف کریں؟",
    ),
    Label.SelectedBookmarks to LocalizedLabel(
        "নির্বাচিত %dটি",
        "%d sélectionné(s)",
        "%d منتخب",
    ),
    Label.DeleteCollection to LocalizedLabel(
        "সংকলনটি মুছবেন?",
        "Supprimer la collection ?",
        "مجموعہ حذف کریں؟",
    ),
    Label.DeleteCollectionMessage to LocalizedLabel(
        "সংকলনটি ও এর দোয়ার তালিকা মুছে যাবে।",
        "La collection et sa liste d’invocations seront supprimées.",
        "مجموعہ اور اس میں شامل دعاؤں کی فہرست حذف ہو جائے گی۔",
    ),
    Label.CannotUndo to LocalizedLabel(
        "এই কাজটি ফেরানো যাবে না।",
        "Cette action est irréversible.",
        "یہ عمل واپس نہیں لیا جا سکتا۔",
    ),
    Label.EditCollection to LocalizedLabel(
        "সংকলন সম্পাদনা করুন",
        "Modifier la collection",
        "مجموعے میں ترمیم کریں",
    ),
    Label.RemoveFromCollection to LocalizedLabel(
        "সংকলন থেকে সরান",
        "Retirer de la collection",
        "مجموعے سے ہٹائیں",
    ),
    Label.AddToCollection to LocalizedLabel(
        "সংকলনে যোগ করুন",
        "Ajouter à une collection",
        "مجموعے میں شامل کریں",
    ),
    Label.SelectCollections to LocalizedLabel(
        "সংকলন বেছে নিন",
        "Choisir des collections",
        "مجموعے منتخب کریں",
    ),
    Label.SelectIcon to LocalizedLabel(
        "আইকন বেছে নিন",
        "Choisir une icône",
        "علامت منتخب کریں",
    ),
    Label.SelectColor to LocalizedLabel(
        "রং বেছে নিন",
        "Choisir une couleur",
        "رنگ منتخب کریں",
    ),
    Label.DefaultStyle to LocalizedLabel(
        "ডিফল্ট",
        "Par défaut",
        "طے شدہ",
    ),
    Label.Description to LocalizedLabel(
        "বিবরণ",
        "Description",
        "تفصیل",
    ),
    Label.Create to LocalizedLabel(
        "তৈরি করুন",
        "Créer",
        "بنائیں",
    ),
    Label.DuaCount to LocalizedLabel(
        "%dটি দোয়া",
        "%d invocation(s)",
        "دعاؤں کی تعداد %d",
    ),
    Label.BookmarkNote to LocalizedLabel(
        "নোট",
        "Note",
        "نوٹ",
    ),
    Label.NoteHint to LocalizedLabel(
        "নোট যোগ করুন",
        "Ajouter une note",
        "نوٹ شامل کریں",
    ),
    Label.NoBookmarkNote to LocalizedLabel(
        "এখনো কোনো নোট নেই।",
        "Aucune note pour le moment.",
        "ابھی کوئی نوٹ نہیں ہے۔",
    ),
    Label.ViewBookmark to LocalizedLabel(
        "বুকমার্ক দেখুন",
        "Afficher le marque-page",
        "نشانِ مطالعہ دیکھیں",
    ),
    Label.Done to LocalizedLabel(
        "সম্পন্ন",
        "Terminé",
        "مکمل",
    ),
    Label.OpenInReader to LocalizedLabel(
        "পাঠের পর্দায় খুলুন",
        "Ouvrir dans le lecteur",
        "مطالعے کے لیے کھولیں",
    ),
    Label.NewCollection to LocalizedLabel(
        "নতুন সংকলন",
        "Nouvelle collection",
        "نیا مجموعہ",
    ),
    Label.CollectionName to LocalizedLabel(
        "সংকলনের নাম",
        "Nom de la collection",
        "مجموعے کا نام",
    ),
    Label.Add to LocalizedLabel(
        "যোগ করুন",
        "Ajouter",
        "شامل کریں",
    ),
    Label.Remove to LocalizedLabel(
        "সরান",
        "Retirer",
        "ہٹائیں",
    ),
    Label.Save to LocalizedLabel(
        "সংরক্ষণ করুন",
        "Enregistrer",
        "محفوظ کریں",
    ),
    Label.Close to LocalizedLabel(
        "বন্ধ করুন",
        "Fermer",
        "بند کریں",
    ),
    Label.Cancel to LocalizedLabel(
        "বাতিল করুন",
        "Annuler",
        "منسوخ کریں",
    ),
    Label.Notes to LocalizedLabel(
        "টীকা ও সূত্র",
        "Notes et références",
        "حواشی اور حوالہ جات",
    ),
    Label.Source to LocalizedLabel(
        "উৎস সম্পর্কে",
        "À propos de la source",
        "ماخذ کے بارے میں",
    ),
    Label.About to LocalizedLabel(
        "অ্যাপ সম্পর্কে",
        "À propos de l’application",
        "ایپ کے بارے میں",
    ),
    Label.AppVersion to LocalizedLabel(
        "অ্যাপের সংস্করণ",
        "Version de l’application",
        "ایپ کا ورژن",
    ),
    Label.SourceCode to LocalizedLabel(
        "সোর্স কোড",
        "Code source",
        "سورس کوڈ",
    ),
    Label.PrivacyPolicy to LocalizedLabel(
        "গোপনীয়তা নীতি",
        "Politique de confidentialité",
        "رازداری کی پالیسی",
    ),
    Label.VersionCopied to LocalizedLabel(
        "সংস্করণ কপি হয়েছে",
        "Version copiée",
        "ورژن نقل ہو گیا",
    ),
    Label.SourceProvider to LocalizedLabel(
        "IslamHouse থেকে প্রাপ্ত",
        "Fourni par IslamHouse",
        "اسلام ہاؤس کی جانب سے فراہم کردہ",
    ),
    Label.Edition to LocalizedLabel(
        "সংস্করণ",
        "Édition",
        "اشاعت",
    ),
    Label.Quran to LocalizedLabel(
        "Al-Kitab-এ খুলুন",
        "Ouvrir dans Al-Kitab",
        "Al-Kitab میں کھولیں",
    ),
    Label.QuranUnavailable to LocalizedLabel(
        "Al-Kitab উপলব্ধ নয়",
        "Al-Kitab est indisponible",
        "Al-Kitab دستیاب نہیں ہے",
    ),
    Label.Repeat to LocalizedLabel(
        "পুনরাবৃত্তি",
        "Répétitions",
        "تکرار",
    ),
    Label.DecreaseRepetitions to LocalizedLabel(
        "পুনরাবৃত্তির সংখ্যা কমান",
        "Diminuer le nombre de répétitions",
        "تکرار کی تعداد کم کریں",
    ),
    Label.RepetitionTarget to LocalizedLabel(
        "%d বার",
        "%d fois",
        "%d مرتبہ",
    ),
    Label.Tasbih to LocalizedLabel(
        "তাসবিহ",
        "Tasbih",
        "تسبیح",
    ),
    Label.Tahmid to LocalizedLabel(
        "তাহমিদ",
        "Tahmid",
        "تحمید",
    ),
    Label.Takbir to LocalizedLabel(
        "তাকবির",
        "Takbir",
        "تکبیر",
    ),
    Label.Tahlil to LocalizedLabel(
        "তাহলিল",
        "Tahlil",
        "تہلیل",
    ),
    Label.Basmala to LocalizedLabel(
        "বিসমিল্লাহ",
        "Basmala",
        "بسم اللہ",
    ),
    Label.SeekingForgiveness to LocalizedLabel(
        "ক্ষমা প্রার্থনা",
        "Demande de pardon",
        "استغفار",
    ),
    Label.RepentanceCount to LocalizedLabel(
        "তওবা",
        "Repentir",
        "توبہ",
    ),
    Label.SeekingRefuge to LocalizedLabel(
        "আশ্রয় প্রার্থনা",
        "Demande de protection",
        "پناہ مانگنا",
    ),
    Label.SpitLeft to LocalizedLabel(
        "বাঁ দিকে হালকা থুতু ফেলুন",
        "Crachoter légèrement à gauche",
        "بائیں طرف ہلکا سا تھوکیں",
    ),
    Label.SafaAndMarwaDhikr to LocalizedLabel(
        "সাফা ও মারওয়ায় যিকির",
        "Rappel à Safa et Marwa",
        "صفا اور مروہ پر ذکر",
    ),
    Label.TasbihWithPraise to LocalizedLabel(
        "প্রশংসাসহ তাসবিহ",
        "Tasbih avec louange",
        "حمد کے ساتھ تسبیح",
    ),
    Label.Reset to LocalizedLabel(
        "শূন্য করুন",
        "Réinitialiser",
        "صفر کریں",
    ),
    Label.ConfirmCounterReset to LocalizedLabel(
        "গণনা শূন্য করবেন?",
        "Réinitialiser le compteur ?",
        "شمار صفر کر دیں؟",
    ),
    Label.CurrentRepetitionCount to LocalizedLabel(
        "বর্তমান গণনা %d।",
        "Le compteur est à %d.",
        "موجودہ شمار %d ہے۔",
    ),
    Label.Arabic to LocalizedLabel(
        "আরবি মূলপাঠ",
        "Texte arabe",
        "عربی متن",
    ),
    Label.Translation to LocalizedLabel(
        "অনুবাদ",
        "Traduction",
        "ترجمہ",
    ),
    Label.ReaderTheme to LocalizedLabel(
        "পাঠের থিম",
        "Thème de lecture",
        "مطالعے کا تھیم",
    ),
    Label.Theme to LocalizedLabel(
        "অ্যাপের থিম",
        "Thème de l’application",
        "ایپ کا تھیم",
    ),
    Label.System to LocalizedLabel(
        "সিস্টেম",
        "Système",
        "سسٹم",
    ),
    Label.Light to LocalizedLabel(
        "হালকা",
        "Clair",
        "روشن",
    ),
    Label.Dark to LocalizedLabel(
        "গাঢ়",
        "Sombre",
        "گہرا",
    ),
    Label.Green to LocalizedLabel(
        "সবুজ",
        "Vert",
        "سبز",
    ),
    Label.Emerald to LocalizedLabel(
        "পান্না",
        "Émeraude",
        "زمردی",
    ),
    Label.Paper to LocalizedLabel(
        "কাগজ",
        "Papier",
        "کاغذ",
    ),
    Label.AppLanguage to LocalizedLabel(
        "অ্যাপের ভাষা",
        "Langue de l’application",
        "ایپ کی زبان",
    ),
    Label.SetupLanguage to LocalizedLabel(
        "অ্যাপে যে ভাষা ব্যবহার করতে চান তা বেছে নিন।",
        "Choisissez la langue de l’application.",
        "ایپ کے لیے اپنی زبان منتخب کریں۔",
    ),
    Label.SetupTheme to LocalizedLabel(
        "আপনার জন্য আরামদায়ক থিম বেছে নিন।",
        "Choisissez un thème agréable à utiliser.",
        "اپنی پسند کا تھیم منتخب کریں۔",
    ),
    Label.SetupTranslation to LocalizedLabel(
        "আরবি মূলপাঠের সঙ্গে পছন্দের অনুবাদ পড়ুন।",
        "Lisez le texte arabe avec la traduction de votre choix.",
        "عربی متن کے ساتھ اپنی پسند کا ترجمہ پڑھیں۔",
    ),
    Label.SetupSkip to LocalizedLabel(
        "এড়িয়ে যান",
        "Passer",
        "چھوڑ دیں",
    ),
    Label.SetupNext to LocalizedLabel(
        "পরবর্তী",
        "Suivant",
        "آگے",
    ),
    Label.SetupStart to LocalizedLabel(
        "শুরু করুন",
        "Commencer",
        "شروع کریں",
    ),
    Label.ContentLanguage to LocalizedLabel(
        "পাঠ্যের ভাষা",
        "Langue du contenu",
        "متن کی زبان",
    ),
    Label.Update to LocalizedLabel(
        "পাঠ্যের আপডেট দেখুন",
        "Rechercher des mises à jour du contenu",
        "متن کی تازہ کاری تلاش کریں",
    ),
    Label.Updating to LocalizedLabel(
        "পাঠ্য পরীক্ষা করা হচ্ছে",
        "Vérification du contenu",
        "متن کی جانچ جاری ہے",
    ),
    Label.Updated to LocalizedLabel(
        "পাঠ্য হালনাগাদ আছে",
        "Le contenu est à jour",
        "متن تازہ ترین ہے",
    ),
    Label.LoadError to LocalizedLabel(
        "পাঠ্য লোড করা যায়নি",
        "Impossible de charger le contenu",
        "متن لوڈ نہیں ہو سکا",
    ),
    Label.Retry to LocalizedLabel(
        "আবার চেষ্টা করুন",
        "Réessayer",
        "دوبارہ کوشش کریں",
    ),
    Label.Empty to LocalizedLabel(
        "এখনো কিছু নেই",
        "Rien à afficher pour le moment",
        "ابھی یہاں کچھ نہیں ہے",
    ),
    Label.NoResults to LocalizedLabel(
        "কোনো ফল পাওয়া যায়নি",
        "Aucun résultat",
        "کوئی نتیجہ نہیں ملا",
    ),
    Label.HomeSubtitle to LocalizedLabel(
        "কুরআন ও সুন্নাহর দোয়া ও যিকিরে মুসলিমের আশ্রয়",
        "Le refuge du musulman dans les invocations et rappels du Coran et de la Sunna",
        "قرآن و سنت کی دعاؤں اور اذکار میں مسلمان کی پناہ",
    ),
    Label.Introduction to LocalizedLabel(
        "ভূমিকা",
        "Introduction",
        "تعارف",
    ),
    Label.SystemDefault to LocalizedLabel(
        "সিস্টেমের ডিফল্ট",
        "Paramètre du système",
        "سسٹم کی طے شدہ ترتیب",
    ),
    Label.ThemeSystemDescription to LocalizedLabel(
        "সিস্টেমের সেটিংস অনুসরণ করে",
        "Suit les paramètres du système",
        "سسٹم کی ترتیبات کے مطابق",
    ),
    Label.ThemeDarkDescription to LocalizedLabel(
        "গাঢ় থিমে বিদ্যুৎ কম খরচ হয় এবং চোখে আরাম লাগে।",
        "Le thème sombre consomme moins d’énergie et fatigue moins les yeux.",
        "گہرا تھیم توانائی کی کھپت کم کرتا ہے اور آنکھوں کے لیے آرام دہ ہے۔",
    ),
    Label.DynamicColor to LocalizedLabel(
        "পরিবর্তনশীল রং",
        "Couleurs dynamiques",
        "متحرک رنگ",
    ),
    Label.DynamicColorDescription to LocalizedLabel(
        "ওয়ালপেপারের সঙ্গে থিমের রং মেলান",
        "Adapte les couleurs du thème au fond d’écran",
        "وال پیپر کے مطابق تھیم کے رنگ بدلیں",
    ),
    Label.LanguageSearch to LocalizedLabel(
        "খুঁজুন",
        "Rechercher",
        "تلاش کریں",
    ),
    Label.EnglishLanguage to LocalizedLabel(
        "ইংরেজি",
        "Anglais",
        "انگریزی",
    ),
    Label.ArabicLanguage to LocalizedLabel(
        "আরবি",
        "Arabe",
        "عربی",
    ),
    Label.TurkishLanguage to LocalizedLabel(
        "তুর্কি",
        "Turc",
        "ترکی",
    ),
    Label.BengaliLanguage to LocalizedLabel(
        "বাংলা",
        "Bengali",
        "بنگالی",
    ),
    Label.FrenchLanguage to LocalizedLabel(
        "ফরাসি",
        "Français",
        "فرانسیسی",
    ),
    Label.UrduLanguage to LocalizedLabel(
        "উর্দু",
        "Ourdou",
        "اردو",
    ),
    Label.ChooseTranslation to LocalizedLabel(
        "অনুবাদ বেছে নিন",
        "Choisir une traduction",
        "ترجمہ منتخب کریں",
    ),
    Label.NoTranslation to LocalizedLabel(
        "অনুবাদ ছাড়া",
        "Sans traduction",
        "بغیر ترجمے کے",
    ),
    Label.Download to LocalizedLabel(
        "ডাউনলোড করুন",
        "Télécharger",
        "ڈاؤن لوڈ کریں",
    ),
    Label.Downloading to LocalizedLabel(
        "ডাউনলোড হচ্ছে",
        "Téléchargement en cours",
        "ڈاؤن لوڈ جاری ہے",
    ),
    Label.Downloaded to LocalizedLabel(
        "ডাউনলোড হয়েছে",
        "Téléchargé",
        "ڈاؤن لوڈ ہو گیا",
    ),
    Label.DownloadFailed to LocalizedLabel(
        "ডাউনলোড হয়নি। আবার চেষ্টা করুন।",
        "Échec du téléchargement. Réessayez.",
        "ڈاؤن لوڈ نہیں ہو سکا۔ دوبارہ کوشش کریں۔",
    ),
    Label.UpdateAvailable to LocalizedLabel(
        "আপডেট পাওয়া যাচ্ছে",
        "Mise à jour disponible",
        "تازہ کاری دستیاب ہے",
    ),
    Label.DeleteTranslation to LocalizedLabel(
        "অনুবাদটি মুছবেন?",
        "Supprimer la traduction ?",
        "ترجمہ حذف کریں؟",
    ),
    Label.Delete to LocalizedLabel(
        "মুছুন",
        "Supprimer",
        "حذف کریں",
    ),
    Label.DailyAdhkar to LocalizedLabel(
        "প্রতিদিনের যিকির",
        "Rappels quotidiens",
        "روزانہ کے اذکار",
    ),
    Label.Topics to LocalizedLabel(
        "বিষয়সমূহ",
        "Thèmes",
        "موضوعات",
    ),
    Label.Favorites to LocalizedLabel(
        "প্রিয়",
        "Favoris",
        "پسندیدہ",
    ),
    Label.AddToFavorites to LocalizedLabel(
        "প্রিয় তালিকায় যোগ করুন",
        "Ajouter aux favoris",
        "پسندیدہ میں شامل کریں",
    ),
    Label.RemoveFromFavorites to LocalizedLabel(
        "প্রিয় তালিকা থেকে সরান",
        "Retirer des favoris",
        "پسندیدہ سے ہٹائیں",
    ),
    Label.NoFavoriteChapters to LocalizedLabel(
        "এখানে দেখতে কোনো অধ্যায় প্রিয় তালিকায় যোগ করুন।",
        "Ajoutez un chapitre à vos favoris pour le retrouver ici.",
        "کوئی باب پسندیدہ میں شامل کریں تاکہ وہ یہاں دکھائی دے۔",
    ),
    Label.Preface to LocalizedLabel(
        "মুখবন্ধ",
        "Préface",
        "دیباچہ",
    ),
    Label.Repentance to LocalizedLabel(
        "তওবা ও ক্ষমা প্রার্থনা",
        "Le repentir et la demande de pardon",
        "توبہ اور استغفار",
    ),
    Label.DhikrFormsMerit to LocalizedLabel(
        "তাসবিহ, তাহমিদ, তাহলিল ও তাকবিরের ফজিলত",
        "Le mérite du tasbih, du tahmid, du tahlil et du takbir",
        "تسبیح، تحمید، تہلیل اور تکبیر کی فضیلت",
    ),
    Label.ProphetsTasbih to LocalizedLabel(
        "নবী ﷺ কীভাবে তাসবিহ পড়তেন?",
        "Comment le Prophète ﷺ faisait-il le tasbih ?",
        "نبی ﷺ تسبیح کیسے کرتے تھے؟",
    ),
    Label.GoodManners to LocalizedLabel(
        "ভালো কাজ ও উত্তম আচরণের উদাহরণ",
        "Exemples de bonnes actions et de bonnes manières",
        "نیکی اور حسنِ اخلاق کی مثالیں",
    ),
    Label.DhikrMerit to LocalizedLabel(
        "যিকিরের ফজিলত",
        "Le mérite du rappel d’Allah",
        "ذکر کی فضیلت",
    ),
    Label.Morning to LocalizedLabel(
        "সকালের দোয়া",
        "Invocations du matin",
        "صبح کے اذکار",
    ),
    Label.Evening to LocalizedLabel(
        "সন্ধ্যার দোয়া",
        "Invocations du soir",
        "شام کے اذکار",
    ),
    Label.GlobalSearch to LocalizedLabel(
        "খুঁজুন",
        "Rechercher",
        "تلاش کریں",
    ),
    Label.EveningTranslationUnavailable to LocalizedLabel(
        "এই সংস্করণে সন্ধ্যার পাঠটি আরবিতে দেওয়া আছে।",
        "Dans cette édition, la formule du soir est disponible en arabe.",
        "اس اشاعت میں شام کے الفاظ عربی میں دستیاب ہیں۔",
    ),
    Label.Chapter to LocalizedLabel(
        "অধ্যায়",
        "Chapitre",
        "باب",
    ),
    Label.Chapters to LocalizedLabel(
        "অধ্যায়সমূহ",
        "Chapitres",
        "ابواب",
    ),
    Label.Clear to LocalizedLabel(
        "খোঁজ মুছুন",
        "Effacer la recherche",
        "تلاش صاف کریں",
    ),
    Label.Expand to LocalizedLabel(
        "আরও দেখুন",
        "Afficher plus",
        "مزید دکھائیں",
    ),
    Label.Collapse to LocalizedLabel(
        "কম দেখুন",
        "Afficher moins",
        "کم دکھائیں",
    ),
    Label.Edit to LocalizedLabel(
        "সম্পাদনা করুন",
        "Modifier",
        "ترمیم کریں",
    ),
    Label.History to LocalizedLabel(
        "পড়ার ইতিহাস",
        "Historique de lecture",
        "مطالعے کی سرگزشت",
    ),
    Label.Bookmarks to LocalizedLabel(
        "বুকমার্ক",
        "Marque-pages",
        "نشاناتِ مطالعہ",
    ),
    Label.ViewAll to LocalizedLabel(
        "সব দেখুন",
        "Tout afficher",
        "سب دیکھیں",
    ),
    Label.Bookmark to LocalizedLabel(
        "বুকমার্ক যোগ করুন",
        "Ajouter un marque-page",
        "نشانِ مطالعہ شامل کریں",
    ),
    Label.RemoveBookmark to LocalizedLabel(
        "বুকমার্ক সরান",
        "Retirer le marque-page",
        "نشانِ مطالعہ ہٹائیں",
    ),
    Label.Options to LocalizedLabel(
        "দোয়ার বিকল্প",
        "Options de l’invocation",
        "دعا کے اختیارات",
    ),
    Label.Copy to LocalizedLabel(
        "কপি করুন",
        "Copier",
        "نقل کریں",
    ),
    Label.PreviousDua to LocalizedLabel(
        "আগের দোয়া",
        "Invocation précédente",
        "پچھلی دعا",
    ),
    Label.NextDua to LocalizedLabel(
        "পরের দোয়া",
        "Invocation suivante",
        "اگلی دعا",
    ),
    Label.PreviousSection to LocalizedLabel(
        "আগের অধ্যায়",
        "Chapitre précédent",
        "پچھلا باب",
    ),
    Label.NextSection to LocalizedLabel(
        "পরের অধ্যায়",
        "Chapitre suivant",
        "اگلا باب",
    ),
    Label.Top to LocalizedLabel(
        "শুরুতে ফিরুন",
        "Revenir en haut",
        "اوپر جائیں",
    ),
    Label.AppSettings to LocalizedLabel(
        "অ্যাপ সেটিংস",
        "Paramètres de l’application",
        "ایپ کی ترتیبات",
    ),
    Label.ReaderSettings to LocalizedLabel(
        "পাঠের সেটিংস",
        "Paramètres de lecture",
        "مطالعے کی ترتیبات",
    ),
    Label.Vertical to LocalizedLabel(
        "উল্লম্ব",
        "Vertical",
        "عمودی",
    ),
    Label.Horizontal to LocalizedLabel(
        "অনুভূমিক",
        "Horizontal",
        "افقی",
    ),
    Label.TextSizes to LocalizedLabel(
        "লেখার আকার",
        "Taille des textes",
        "متن کا سائز",
    ),
    Label.ThemeMode to LocalizedLabel(
        "থিম মোড",
        "Mode d’affichage",
        "تھیم کا انداز",
    ),
    Label.ThemeColors to LocalizedLabel(
        "থিমের রং",
        "Couleurs du thème",
        "تھیم کے رنگ",
    ),
    Label.FollowApp to LocalizedLabel(
        "ডিফল্ট",
        "Par défaut",
        "طے شدہ",
    ),
    Label.Red to LocalizedLabel(
        "লাল",
        "Rouge",
        "سرخ",
    ),
    Label.Purple to LocalizedLabel(
        "বেগুনি",
        "Pourpre",
        "جامنی",
    ),
    Label.Violet to LocalizedLabel(
        "হালকা বেগুনি",
        "Violet",
        "بنفشی",
    ),
    Label.Yellow to LocalizedLabel(
        "হলুদ",
        "Jaune",
        "پیلا",
    ),
    Label.Mono to LocalizedLabel(
        "একরঙা",
        "Monochrome",
        "یک رنگ",
    ),
    Label.SoftLight to LocalizedLabel(
        "মৃদু আলো",
        "Clair doux",
        "ملائم روشن",
    ),
    Label.PureLight to LocalizedLabel(
        "সাদা",
        "Blanc",
        "سفید",
    ),
    Label.Sepia to LocalizedLabel(
        "সেপিয়া",
        "Sépia",
        "سیپیا",
    ),
    Label.SageGreen to LocalizedLabel(
        "মৃদু সবুজ",
        "Vert sauge",
        "ملائم سبز",
    ),
    Label.Galaxy to LocalizedLabel(
        "ছায়াপথ",
        "Galaxie",
        "کہکشاں",
    ),
    Label.Sunset to LocalizedLabel(
        "সূর্যাস্ত",
        "Coucher de soleil",
        "غروبِ آفتاب",
    ),
    Label.AmberNight to LocalizedLabel(
        "অ্যাম্বার রাত",
        "Nuit ambrée",
        "عنبر رنگ رات",
    ),
    Label.ReverseSepia to LocalizedLabel(
        "গাঢ় সেপিয়া",
        "Sépia sombre",
        "گہرا سیپیا",
    ),
    Label.AmoledBlack to LocalizedLabel(
        "অ্যামোলেড কালো",
        "Noir AMOLED",
        "AMOLED سیاہ",
    ),
    Label.SelectTranslation to LocalizedLabel(
        "প্রাক্‌দর্শনের জন্য অনুবাদ বেছে নিন",
        "Choisissez une traduction pour l’aperçu",
        "پیش منظر کے لیے ترجمہ منتخب کریں",
    ),
)
