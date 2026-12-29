package com.example.orng.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

@Immutable
data class BounzeLocalizedStrings(
    val langCode: String,
    val navLibrary: String,
    val navHub: String,
    val navEqualizer: String,
    val navSearch: String,
    val navExplore: String,
    val settingsTitle: String,
    val eqTabMain: String,
    val eqTabEffects: String,
    val eqTabFocus: String,
    val nowPlayingQueue: String,
    val nowPlayingLyrics: String,
    val nowPlayingUpNext: String,
    val queueFamiliar: String,
    val queueDiscovery: String,
    val queueMix: String,
    val queueAutoplay: String,
    val actionPlay: String,
    val actionPause: String,
    val actionShuffle: String,
    val actionRepeat: String,
    val actionSave: String,
    val actionCancel: String,
    val actionDone: String,
    val actionSearchHint: String,
    val sectionRecentlyPlayed: String,
    val sectionFavorites: String,
    val sectionPlaylists: String,
    val sectionAlbums: String,
    val sectionArtists: String,
    val sectionTracks: String,
    val sectionFolders: String,
    val hubQuickPicks: String,
    val hubListenAgain: String,
    val hubForgottenFavorites: String,
    val hubNewReleases: String,
    val exploreTitle: String,
    val exploreSubtitle: String,
    val widgetsStudioTitle: String,
    val oneUiPreviewTitle: String,
    val appLanguageLabel: String,
    val startScreenLabel: String,
    val startLibraryFirst: String,
    val startOnlineFirst: String,
    val madeByCredit: String
)

val bounzeAppLanguageChoices: List<Pair<String, String>> = listOf(
    "system" to "System",
    "en" to "English",
    "tl" to "Tagalog",
    "ceb" to "Cebuano",
    "ilo" to "Ilocano",
    "es" to "Español",
    "fr" to "Français",
    "pt" to "Português",
    "ko" to "한국어",
    "ja" to "日本語",
    "zh-CN" to "简体中文",
    "zh-TW" to "繁體中文",
    "de" to "Deutsch",
    "it" to "Italiano",
    "id" to "Bahasa Indonesia",
    "ms" to "Bahasa Melayu",
    "vi" to "Tiếng Việt",
    "th" to "ไทย",
    "ru" to "Русский",
    "uk" to "Українська",
    "ar" to "العربية",
    "hi" to "हिन्दी",
    "bn" to "বাংলা",
    "tr" to "Türkçe",
    "pl" to "Polski",
    "nl" to "Nederlands",
    "sv" to "Svenska",
    "el" to "Ελληνικά",
    "he" to "עברית"
)

private val EN_STRINGS = BounzeLocalizedStrings(
    langCode = "en",
    navLibrary = "Library",
    navHub = "Hub",
    navEqualizer = "Equalizer",
    navSearch = "Search",
    navExplore = "Explore",
    settingsTitle = "Settings",
    eqTabMain = "EQ",
    eqTabEffects = "Effects",
    eqTabFocus = "Focus",
    nowPlayingQueue = "Queue",
    nowPlayingLyrics = "Lyrics",
    nowPlayingUpNext = "Up Next",
    queueFamiliar = "Familiar",
    queueDiscovery = "Discovery",
    queueMix = "Mix",
    queueAutoplay = "Autoplay",
    actionPlay = "Play",
    actionPause = "Pause",
    actionShuffle = "Shuffle",
    actionRepeat = "Repeat",
    actionSave = "Save",
    actionCancel = "Cancel",
    actionDone = "Done",
    actionSearchHint = "Songs, albums, artists, lyrics...",
    sectionRecentlyPlayed = "Recently Played",
    sectionFavorites = "Favorites",
    sectionPlaylists = "Playlists",
    sectionAlbums = "Albums",
    sectionArtists = "Artists",
    sectionTracks = "Songs",
    sectionFolders = "Folders",
    hubQuickPicks = "Quick Picks",
    hubListenAgain = "Listen Again",
    hubForgottenFavorites = "Forgotten Favorites",
    hubNewReleases = "New Releases",
    exploreTitle = "Explore",
    exploreSubtitle = "Studio, radio, sessions & arcades",
    widgetsStudioTitle = "Widget Studio",
    oneUiPreviewTitle = "One UI Home & Lock Preview",
    appLanguageLabel = "App Language",
    startScreenLabel = "Starting Experience",
    startLibraryFirst = "Local Library First",
    startOnlineFirst = "Online Hub First",
    madeByCredit = "Made by Matthew Corpuz"
)

private val TL_STRINGS = EN_STRINGS.copy(
    langCode = "tl",
    navLibrary = "Aklatan",
    navHub = "Hub",
    navEqualizer = "Equalizer",
    navSearch = "Hanap",
    navExplore = "Tuklasin",
    settingsTitle = "Mga Setting",
    eqTabMain = "EQ",
    eqTabEffects = "Epekto",
    eqTabFocus = "Pokus",
    nowPlayingQueue = "Pila",
    nowPlayingLyrics = "Liriko",
    nowPlayingUpNext = "Susunod",
    queueFamiliar = "Pamilyar",
    queueDiscovery = "Tuklas",
    queueMix = "Halo",
    queueAutoplay = "Autoplay",
    actionPlay = "Patugtugin",
    actionPause = "I-pause",
    actionShuffle = "Balasahin",
    actionRepeat = "Ulitin",
    actionSave = "I-save",
    actionCancel = "Kanselahin",
    actionDone = "Tapos",
    actionSearchHint = "Kanta, album, artista, liriko...",
    sectionRecentlyPlayed = "Kamakailang Pinatugtog",
    sectionFavorites = "Mga Paborito",
    sectionPlaylists = "Mga Playlist",
    sectionAlbums = "Mga Album",
    sectionArtists = "Mga Artista",
    sectionTracks = "Mga Kanta",
    sectionFolders = "Mga Folder",
    hubQuickPicks = "Mabilisang Pili",
    hubListenAgain = "Pakinggan Muli",
    hubForgottenFavorites = "Nakalimutang Paborito",
    hubNewReleases = "Bagong Labas",
    exploreTitle = "Tuklasin",
    exploreSubtitle = "Studio, radyo, sesyon at laro",
    widgetsStudioTitle = "Studio ng Widget",
    oneUiPreviewTitle = "One UI Home at Lock Preview",
    appLanguageLabel = "Wika ng App",
    startScreenLabel = "Unang Screen",
    startLibraryFirst = "Lokal na Aklatan Muna",
    startOnlineFirst = "Online Hub Muna"
)

private val CEB_STRINGS = TL_STRINGS.copy(
    langCode = "ceb",
    navLibrary = "Koleksyon",
    navSearch = "Pangita",
    navExplore = "Suhira",
    settingsTitle = "Mga Setting",
    nowPlayingQueue = "Linya",
    nowPlayingUpNext = "Sunod",
    actionPlay = "Patokar",
    actionSave = "Tipigi",
    actionCancel = "Kanselahon",
    actionDone = "Nahuman",
    appLanguageLabel = "Pinulongan sa App",
    startScreenLabel = "Unang Screen",
    startLibraryFirst = "Lokal nga Koleksyon Una",
    startOnlineFirst = "Online Hub Una"
)

private val ILO_STRINGS = TL_STRINGS.copy(
    langCode = "ilo",
    navLibrary = "Libraria",
    navSearch = "Biroken",
    navExplore = "Sukisoken",
    actionPlay = "Patokaren",
    actionDone = "Nalpas",
    appLanguageLabel = "Pagsasao ti App",
    startLibraryFirst = "Lokal a Libraria Umuna",
    startOnlineFirst = "Online Hub Umuna"
)

private val ES_STRINGS = EN_STRINGS.copy(
    langCode = "es",
    navLibrary = "Biblioteca",
    navHub = "Inicio",
    navEqualizer = "Ecualizador",
    navSearch = "Buscar",
    navExplore = "Explorar",
    settingsTitle = "Ajustes",
    eqTabMain = "EQ",
    eqTabEffects = "Efectos",
    eqTabFocus = "Enfoque",
    nowPlayingQueue = "Cola",
    nowPlayingLyrics = "Letras",
    nowPlayingUpNext = "A continuación",
    queueFamiliar = "Familiar",
    queueDiscovery = "Descubrir",
    queueMix = "Mezcla",
    actionPlay = "Reproducir",
    actionPause = "Pausar",
    actionSave = "Guardar",
    actionCancel = "Cancelar",
    actionDone = "Listo",
    sectionFavorites = "Favoritos",
    sectionAlbums = "Álbumes",
    sectionArtists = "Artistas",
    sectionTracks = "Canciones",
    appLanguageLabel = "Idioma de la app",
    startScreenLabel = "Pantalla inicial",
    startLibraryFirst = "Biblioteca local primero",
    startOnlineFirst = "Hub online primero"
)

private val FR_STRINGS = EN_STRINGS.copy(
    langCode = "fr",
    navLibrary = "Bibliothèque",
    navHub = "Accueil",
    navEqualizer = "Égaliseur",
    navSearch = "Rechercher",
    navExplore = "Explorer",
    settingsTitle = "Paramètres",
    eqTabEffects = "Effets",
    nowPlayingQueue = "File",
    nowPlayingLyrics = "Paroles",
    nowPlayingUpNext = "À suivre",
    queueFamiliar = "Familier",
    queueDiscovery = "Découverte",
    actionPlay = "Lire",
    actionSave = "Enregistrer",
    actionCancel = "Annuler",
    actionDone = "Terminé",
    appLanguageLabel = "Langue de l'app",
    startScreenLabel = "Écran de démarrage",
    startLibraryFirst = "Bibliothèque locale d'abord",
    startOnlineFirst = "Hub en ligne d'abord"
)

private val PT_STRINGS = EN_STRINGS.copy(
    langCode = "pt",
    navLibrary = "Biblioteca",
    navHub = "Início",
    navEqualizer = "Equalizador",
    navSearch = "Buscar",
    navExplore = "Explorar",
    settingsTitle = "Configurações",
    eqTabEffects = "Efeitos",
    eqTabFocus = "Foco",
    nowPlayingQueue = "Fila",
    nowPlayingLyrics = "Letras",
    nowPlayingUpNext = "A seguir",
    queueDiscovery = "Descoberta",
    actionPlay = "Tocar",
    actionSave = "Salvar",
    actionCancel = "Cancelar",
    actionDone = "Concluído",
    appLanguageLabel = "Idioma do app",
    startScreenLabel = "Tela inicial",
    startLibraryFirst = "Biblioteca local primeiro",
    startOnlineFirst = "Hub online primeiro"
)

private val KO_STRINGS = EN_STRINGS.copy(
    langCode = "ko",
    navLibrary = "보관함",
    navHub = "허브",
    navEqualizer = "이퀄라이저",
    navSearch = "검색",
    navExplore = "탐색",
    settingsTitle = "설정",
    eqTabEffects = "이펙트",
    eqTabFocus = "포커스",
    nowPlayingQueue = "재생목록",
    nowPlayingLyrics = "가사",
    nowPlayingUpNext = "다음 재생",
    queueFamiliar = "익숙한 곡",
    queueDiscovery = "새로운 발견",
    queueMix = "믹스",
    actionPlay = "재생",
    actionPause = "일시정지",
    actionSave = "저장",
    actionCancel = "취소",
    actionDone = "완료",
    appLanguageLabel = "앱 언어",
    startScreenLabel = "시작 화면",
    startLibraryFirst = "로컬 보관함 먼저",
    startOnlineFirst = "온라인 허브 먼저"
)

private val JA_STRINGS = EN_STRINGS.copy(
    langCode = "ja",
    navLibrary = "ライブラリ",
    navHub = "ハブ",
    navEqualizer = "イコライザー",
    navSearch = "検索",
    navExplore = "探索",
    settingsTitle = "設定",
    eqTabEffects = "エフェクト",
    eqTabFocus = "フォーカス",
    nowPlayingQueue = "キュー",
    nowPlayingLyrics = "歌詞",
    nowPlayingUpNext = "次に再生",
    queueFamiliar = "おなじみ",
    queueDiscovery = "ディスカバリー",
    queueMix = "ミックス",
    actionPlay = "再生",
    actionPause = "一時停止",
    actionSave = "保存",
    actionCancel = "キャンセル",
    actionDone = "完了",
    appLanguageLabel = "アプリの言語",
    startScreenLabel = "起動画面",
    startLibraryFirst = "ローカルライブラリ優先",
    startOnlineFirst = "オンラインハブ優先"
)

private val ZH_CN_STRINGS = EN_STRINGS.copy(
    langCode = "zh-CN",
    navLibrary = "音乐库",
    navHub = "发现中心",
    navEqualizer = "均衡器",
    navSearch = "搜索",
    navExplore = "探索",
    settingsTitle = "设置",
    eqTabMain = "均衡",
    eqTabEffects = "音效",
    eqTabFocus = "专注",
    nowPlayingQueue = "播放队列",
    nowPlayingLyrics = "歌词",
    nowPlayingUpNext = "即将播放",
    queueFamiliar = "常听熟悉",
    queueDiscovery = "发现新歌",
    queueMix = "智能混排",
    actionPlay = "播放",
    actionPause = "暂停",
    actionSave = "保存",
    actionCancel = "取消",
    actionDone = "完成",
    appLanguageLabel = "应用语言",
    startScreenLabel = "启动主页",
    startLibraryFirst = "本地音乐库优先",
    startOnlineFirst = "在线发现中心优先"
)

private val ZH_TW_STRINGS = EN_STRINGS.copy(
    langCode = "zh-TW",
    navLibrary = "音樂庫",
    navHub = "探索中心",
    navEqualizer = "等化器",
    navSearch = "搜尋",
    navExplore = "探索",
    settingsTitle = "設定",
    eqTabMain = "等化",
    eqTabEffects = "音效",
    eqTabFocus = "專注",
    nowPlayingQueue = "播放佇列",
    nowPlayingLyrics = "歌詞",
    nowPlayingUpNext = "即將播放",
    queueFamiliar = "常聽熟悉",
    queueDiscovery = "發掘新曲",
    queueMix = "智慧混排",
    actionPlay = "播放",
    actionPause = "暫停",
    actionSave = "儲存",
    actionCancel = "取消",
    actionDone = "完成",
    appLanguageLabel = "應用程式語言",
    startScreenLabel = "啟動首頁",
    startLibraryFirst = "本地音樂庫優先",
    startOnlineFirst = "線上探索中心優先"
)

private val DE_STRINGS = EN_STRINGS.copy(
    langCode = "de",
    navLibrary = "Mediathek",
    navEqualizer = "Equalizer",
    navSearch = "Suche",
    navExplore = "Entdecken",
    settingsTitle = "Einstellungen",
    eqTabEffects = "Effekte",
    eqTabFocus = "Fokus",
    nowPlayingQueue = "Warteschlange",
    nowPlayingLyrics = "Songtext",
    nowPlayingUpNext = "Als Nächstes",
    queueFamiliar = "Vertraut",
    queueDiscovery = "Entdecken",
    actionPlay = "Abspielen",
    actionSave = "Speichern",
    actionCancel = "Abbrechen",
    actionDone = "Fertig",
    appLanguageLabel = "App-Sprache",
    startScreenLabel = "Startansicht",
    startLibraryFirst = "Lokale Mediathek zuerst",
    startOnlineFirst = "Online-Hub zuerst"
)

private val IT_STRINGS = EN_STRINGS.copy(
    langCode = "it",
    navLibrary = "Libreria",
    navEqualizer = "Equalizzatore",
    navSearch = "Cerca",
    navExplore = "Esplora",
    settingsTitle = "Impostazioni",
    eqTabEffects = "Effetti",
    nowPlayingQueue = "Coda",
    nowPlayingLyrics = "Testi",
    nowPlayingUpNext = "In coda",
    queueFamiliar = "Familiare",
    queueDiscovery = "Scoperta",
    actionPlay = "Riproduci",
    actionSave = "Salva",
    actionCancel = "Annulla",
    actionDone = "Fatto",
    appLanguageLabel = "Lingua dell'app",
    startScreenLabel = "Schermata iniziale",
    startLibraryFirst = "Libreria locale prima",
    startOnlineFirst = "Hub online prima"
)

private val ID_STRINGS = EN_STRINGS.copy(
    langCode = "id",
    navLibrary = "Koleksi",
    navSearch = "Cari",
    navExplore = "Jelajah",
    settingsTitle = "Pengaturan",
    eqTabEffects = "Efek",
    eqTabFocus = "Fokus",
    nowPlayingQueue = "Antrean",
    nowPlayingLyrics = "Lirik",
    nowPlayingUpNext = "Berikutnya",
    actionPlay = "Putar",
    actionPause = "Jeda",
    actionSave = "Simpan",
    actionCancel = "Batal",
    actionDone = "Selesai",
    appLanguageLabel = "Bahasa Aplikasi",
    startScreenLabel = "Layar Awal",
    startLibraryFirst = "Koleksi Lokal Dulu",
    startOnlineFirst = "Hub Online Dulu"
)

private val MS_STRINGS = ID_STRINGS.copy(
    langCode = "ms",
    navLibrary = "Pustaka",
    settingsTitle = "Tetapan",
    eqTabEffects = "Kesan",
    nowPlayingQueue = "Baris Gilir",
    actionPlay = "Main",
    actionDone = "Selesai",
    appLanguageLabel = "Bahasa Aplikasi"
)

private val VI_STRINGS = EN_STRINGS.copy(
    langCode = "vi",
    navLibrary = "Thư viện",
    navHub = "Khám phá",
    navEqualizer = "Bộ chỉnh âm",
    navSearch = "Tìm kiếm",
    navExplore = "Tiện ích",
    settingsTitle = "Cài đặt",
    eqTabEffects = "Hiệu ứng",
    eqTabFocus = "Tập trung",
    nowPlayingQueue = "Danh sách phát",
    nowPlayingLyrics = "Lời bài hát",
    nowPlayingUpNext = "Tiếp theo",
    actionPlay = "Phát",
    actionPause = "Tạm dừng",
    actionSave = "Lưu",
    actionCancel = "Hủy",
    actionDone = "Xong",
    appLanguageLabel = "Ngôn ngữ ứng dụng",
    startLibraryFirst = "Thư viện cục bộ trước",
    startOnlineFirst = "Trung tâm trực tuyến trước"
)

private val TH_STRINGS = EN_STRINGS.copy(
    langCode = "th",
    navLibrary = "คลังเพลง",
    navHub = "ฮับ",
    navEqualizer = "อีควอไลเซอร์",
    navSearch = "ค้นหา",
    navExplore = "สำรวจ",
    settingsTitle = "การตั้งค่า",
    eqTabEffects = "เอฟเฟกต์",
    eqTabFocus = "โฟกัส",
    nowPlayingQueue = "คิวเพลง",
    nowPlayingLyrics = "เนื้อเพลง",
    nowPlayingUpNext = "ถัดไป",
    actionPlay = "เล่น",
    actionPause = "หยุดชั่วคราว",
    actionSave = "บันทึก",
    actionCancel = "ยกเลิก",
    actionDone = "เสร็จสิ้น",
    appLanguageLabel = "ภาษาของแอป"
)

private val RU_STRINGS = EN_STRINGS.copy(
    langCode = "ru",
    navLibrary = "Медиатека",
    navHub = "Хаб",
    navEqualizer = "Эквалайзер",
    navSearch = "Поиск",
    navExplore = "Обзор",
    settingsTitle = "Настройки",
    eqTabEffects = "Эффекты",
    eqTabFocus = "Фокус",
    nowPlayingQueue = "Очередь",
    nowPlayingLyrics = "Текст",
    nowPlayingUpNext = "Далее",
    actionPlay = "Играть",
    actionPause = "Пауза",
    actionSave = "Сохранить",
    actionCancel = "Отмена",
    actionDone = "Готово",
    appLanguageLabel = "Язык приложения"
)

private val UK_STRINGS = RU_STRINGS.copy(
    langCode = "uk",
    navSearch = "Пошук",
    navExplore = "Огляд",
    settingsTitle = "Налаштування",
    eqTabEffects = "Ефекти",
    nowPlayingQueue = "Черга",
    nowPlayingUpNext = "Далі",
    actionSave = "Зберегти",
    actionCancel = "Скасувати",
    appLanguageLabel = "Мова додатку"
)

private val AR_STRINGS = EN_STRINGS.copy(
    langCode = "ar",
    navLibrary = "المكتبة",
    navHub = "المركز",
    navEqualizer = "المعادل",
    navSearch = "بحث",
    navExplore = "استكشاف",
    settingsTitle = "الإعدادات",
    eqTabEffects = "المؤثرات",
    eqTabFocus = "التركيز",
    nowPlayingQueue = "القائمة",
    nowPlayingLyrics = "الكلمات",
    nowPlayingUpNext = "التالي",
    actionPlay = "تشغيل",
    actionPause = "إيقاف مؤقت",
    actionSave = "حفظ",
    actionCancel = "إلغاء",
    actionDone = "تم",
    appLanguageLabel = "لغة التطبيق"
)

private val HI_STRINGS = EN_STRINGS.copy(
    langCode = "hi",
    navLibrary = "लाइब्रेरी",
    navHub = "हब",
    navEqualizer = "इक्वलाइज़र",
    navSearch = "खोजें",
    navExplore = "एक्सप्लोर",
    settingsTitle = "सेटिंग्स",
    eqTabEffects = "इफेक्ट्स",
    eqTabFocus = "फोकस",
    nowPlayingQueue = "कतार",
    nowPlayingLyrics = "बोल",
    nowPlayingUpNext = "अगला",
    actionPlay = "चलाएं",
    actionPause = "रोकें",
    actionSave = "सहेजें",
    actionCancel = "रद्द करें",
    actionDone = "पूर्ण",
    appLanguageLabel = "ऐप की भाषा"
)

private val BN_STRINGS = EN_STRINGS.copy(
    langCode = "bn",
    navLibrary = "লাইব্রেরি",
    navSearch = "অনুসন্ধান",
    navExplore = "অন্বেষণ",
    settingsTitle = "সেটিংস",
    nowPlayingLyrics = "গানের কথা",
    actionPlay = "চালান",
    actionSave = "সংরক্ষণ",
    actionDone = "সম্পন্ন",
    appLanguageLabel = "অ্যাপের ভাষা"
)

private val TR_STRINGS = EN_STRINGS.copy(
    langCode = "tr",
    navLibrary = "Kitaplık",
    navEqualizer = "Ekolayzer",
    navSearch = "Ara",
    navExplore = "Keşfet",
    settingsTitle = "Ayarlar",
    eqTabEffects = "Efektler",
    eqTabFocus = "Odak",
    nowPlayingQueue = "Sıra",
    nowPlayingLyrics = "Şarkı Sözleri",
    nowPlayingUpNext = "Sıradaki",
    actionPlay = "Oynat",
    actionPause = "Duraklat",
    actionSave = "Kaydet",
    actionCancel = "İptal",
    actionDone = "Bitti",
    appLanguageLabel = "Uygulama Dili"
)

private val PL_STRINGS = EN_STRINGS.copy(
    langCode = "pl",
    navLibrary = "Biblioteka",
    navEqualizer = "Korektor",
    navSearch = "Szukaj",
    navExplore = "Odkrywaj",
    settingsTitle = "Ustawienia",
    eqTabEffects = "Efekty",
    eqTabFocus = "Skupienie",
    nowPlayingQueue = "Kolejka",
    nowPlayingLyrics = "Tekst",
    nowPlayingUpNext = "Następne",
    actionPlay = "Odtwórz",
    actionPause = "Pauza",
    actionSave = "Zapisz",
    actionCancel = "Anuluj",
    actionDone = "Gotowe",
    appLanguageLabel = "Język aplikacji"
)

private val NL_STRINGS = EN_STRINGS.copy(
    langCode = "nl",
    navLibrary = "Bibliotheek",
    navSearch = "Zoeken",
    navExplore = "Ontdekken",
    settingsTitle = "Instellingen",
    eqTabEffects = "Effecten",
    nowPlayingQueue = "Wachtrij",
    nowPlayingLyrics = "Songtekst",
    nowPlayingUpNext = "Hierna",
    actionPlay = "Afspelen",
    actionSave = "Opslaan",
    actionCancel = "Annuleren",
    actionDone = "Klaar",
    appLanguageLabel = "App-taal"
)

private val SV_STRINGS = EN_STRINGS.copy(
    langCode = "sv",
    navLibrary = "Bibliotek",
    navSearch = "Sök",
    navExplore = "Utforska",
    settingsTitle = "Inställningar",
    eqTabEffects = "Effekter",
    eqTabFocus = "Fokus",
    nowPlayingQueue = "Kö",
    nowPlayingLyrics = "Låttext",
    nowPlayingUpNext = "Nästa",
    actionPlay = "Spela",
    actionSave = "Spara",
    actionCancel = "Avbryt",
    actionDone = "Klar",
    appLanguageLabel = "Appspråk"
)

private val EL_STRINGS = EN_STRINGS.copy(
    langCode = "el",
    navLibrary = "Βιβλιοθήκη",
    navSearch = "Αναζήτηση",
    navExplore = "Εξερεύνηση",
    settingsTitle = "Ρυθμίσεις",
    eqTabEffects = "Εφέ",
    nowPlayingQueue = "Ουρά",
    nowPlayingLyrics = "Στίχοι",
    actionPlay = "Αναπαραγωγή",
    actionSave = "Αποθήκευση",
    actionDone = "Τέλος",
    appLanguageLabel = "Γλώσσα εφαρμογής"
)

private val HE_STRINGS = EN_STRINGS.copy(
    langCode = "he",
    navLibrary = "ספרייה",
    navSearch = "חיפוש",
    navExplore = "גילוי",
    settingsTitle = "הגדרות",
    eqTabEffects = "אפקטים",
    nowPlayingQueue = "תור",
    nowPlayingLyrics = "מילים",
    actionPlay = "נגן",
    actionSave = "שמור",
    actionDone = "סיום",
    appLanguageLabel = "שפת האפליקציה"
)

fun resolveBounzeLocalizedStrings(preferredLangCode: String): BounzeLocalizedStrings {
    val raw = if (preferredLangCode.isBlank() || preferredLangCode.equals("system", ignoreCase = true)) {
        Locale.getDefault().toLanguageTag()
    } else {
        preferredLangCode
    }.trim().lowercase(Locale.ROOT)

    return when {
        raw.startsWith("tl") || raw.startsWith("fil") -> TL_STRINGS
        raw.startsWith("ceb") -> CEB_STRINGS
        raw.startsWith("ilo") -> ILO_STRINGS
        raw.startsWith("es") -> ES_STRINGS
        raw.startsWith("fr") -> FR_STRINGS
        raw.startsWith("pt") -> PT_STRINGS
        raw.startsWith("ko") -> KO_STRINGS
        raw.startsWith("ja") -> JA_STRINGS
        raw.contains("zh-tw") || raw.contains("zh-hk") || raw.contains("hant") -> ZH_TW_STRINGS
        raw.startsWith("zh") -> ZH_CN_STRINGS
        raw.startsWith("de") -> DE_STRINGS
        raw.startsWith("it") -> IT_STRINGS
        raw.startsWith("id") || raw.startsWith("in") -> ID_STRINGS
        raw.startsWith("ms") -> MS_STRINGS
        raw.startsWith("vi") -> VI_STRINGS
        raw.startsWith("th") -> TH_STRINGS
        raw.startsWith("ru") -> RU_STRINGS
        raw.startsWith("uk") -> UK_STRINGS
        raw.startsWith("ar") -> AR_STRINGS
        raw.startsWith("hi") -> HI_STRINGS
        raw.startsWith("bn") -> BN_STRINGS
        raw.startsWith("tr") -> TR_STRINGS
        raw.startsWith("pl") -> PL_STRINGS
        raw.startsWith("nl") -> NL_STRINGS
        raw.startsWith("sv") -> SV_STRINGS
        raw.startsWith("el") -> EL_STRINGS
        raw.startsWith("he") || raw.startsWith("iw") -> HE_STRINGS
        else -> EN_STRINGS
    }
}

val LocalBounzeStrings = staticCompositionLocalOf { EN_STRINGS }
