package com.example.orng.online

import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Canonical track credit produced by [BounzeArtistChannelNormalizer].
 *
 * Separates the real performing artist from official alias channels (e.g. `BANGTANTV` -> `BTS`,
 * `dlwlrma` -> `IU`), label/broadcast umbrella channels (`HYBE LABELS`, `SMTOWN`, `1theK`,
 * `THE FIRST TAKE`, `Wish 107.5`, `Eurovision Song Contest`), VEVO handles, `- Topic` channels,
 * and YouTube video title noise while preserving legitimate version labels (Live, Acoustic, Remix,
 * Japanese Ver., etc.).
 */
data class NormalizedTrackCredit(
    val title: String,
    val artist: String,
    val primaryArtist: String,
    val primaryArtistKey: String,
    val featuredArtists: List<String> = emptyList(),
    val versionTag: String = "",
    val wasChannelRemapped: Boolean = false,
    val wasLabelExtracted: Boolean = false,
    val originalChannel: String = "",
    val originalTitle: String = "",
)

/**
 * Unified artist, channel, and title normalization engine used across YouTube catalog parsing,
 * stream playback, lyrics lookup, lossless resolution, rich metadata/logo lookup, and autoplay
 * queue affinity scoring.
 */
object BounzeArtistChannelNormalizer {

    private const val MAX_CACHE_SIZE = 2_400

    private val creditCache = ConcurrentHashMap<String, NormalizedTrackCredit>(256)
    private val artistCache = ConcurrentHashMap<String, String>(256)

    // -------------------------------------------------------------------------
    // 1. Direct Official Artist Channel / Handle -> Canonical Performing Artist
    // -------------------------------------------------------------------------
    // Keys are pre-normalized via normalizeChannelKey() (lowercased, stripped of
    // whitespace, punctuation, "official", "vevo", "- topic", "channel", "music").
    private val DIRECT_CHANNEL_ALIASES: Map<String, String> = buildMap {
        // K-Pop groups, subunits, and soloists
        put("bangtantv", "BTS")
        put("bts", "BTS")
        put("btsofficial", "BTS")
        put("방탄소년단", "BTS")
        put("防弾少年団", "BTS")
        put("btsjapan", "BTS")
        put("btsjapanofficial", "BTS")
        put("dlwlrma", "IU")
        put("이지금", "IU")
        put("이지금iu", "IU")
        put("이지금dlwlrma", "IU")
        put("iuofficial", "IU")
        put("아이유", "IU")
        put("blackpink", "BLACKPINK")
        put("블랙핑크", "BLACKPINK")
        put("jennierubyjane", "JENNIE")
        put("oddatelier", "JENNIE")
        put("oaofficial", "JENNIE")
        put("roses_are_rosie", "ROSÉ")
        put("roseofficial", "ROSÉ")
        put("lilifilm", "LISA")
        put("lloudofficial", "LISA")
        put("wearelloud", "LISA")
        put("sooyaaa", "JISOO")
        put("blissoo", "JISOO")
        put("happygisoo", "JISOO")
        put("행복지수103", "JISOO")
        put("tomorrowxtogether", "TOMORROW X TOGETHER")
        put("txtofficial", "TOMORROW X TOGETHER")
        put("투모로우바이투게더", "TOMORROW X TOGETHER")
        put("pledis17", "SEVENTEEN")
        put("seventeen", "SEVENTEEN")
        put("세븐틴", "SEVENTEEN")
        put("straykids", "Stray Kids")
        put("스트레이키즈", "Stray Kids")
        put("skz", "Stray Kids")
        put("enhypen", "ENHYPEN")
        put("엔하이픈", "ENHYPEN")
        put("lesserafim", "LE SSERAFIM")
        put("르세라핌", "LE SSERAFIM")
        put("newjeans", "NewJeans")
        put("뉴진스", "NewJeans")
        put("njz", "NewJeans")
        put("ivestarship", "IVE")
        put("ive", "IVE")
        put("아이브", "IVE")
        put("aespa", "aespa")
        put("에스파", "aespa")
        put("riize", "RIIZE")
        put("라이즈", "RIIZE")
        put("nct", "NCT")
        put("nct127", "NCT 127")
        put("nctdream", "NCT DREAM")
        put("nctwish", "NCT WISH")
        put("wayv", "WayV")
        put("威神v", "WayV")
        put("exo", "EXO")
        put("엑소", "EXO")
        put("weareoneexo", "EXO")
        put("redvelvet", "Red Velvet")
        put("레드벨벳", "Red Velvet")
        put("twice", "TWICE")
        put("트와이스", "TWICE")
        put("twicejapan", "TWICE")
        put("jypetwice", "TWICE")
        put("itzy", "ITZY")
        put("있지", "ITZY")
        put("nmixx", "NMIXX")
        put("엔믹스", "NMIXX")
        put("ateez", "ATEEZ")
        put("에이티즈", "ATEEZ")
        put("zerobaseone", "ZEROBASEONE")
        put("zb1", "ZEROBASEONE")
        put("제로베이스원", "ZEROBASEONE")
        put("tws", "TWS")
        put("투어스", "TWS")
        put("illit", "ILLIT")
        put("아일릿", "ILLIT")
        put("babymonster", "BABYMONSTER")
        put("베이비몬스터", "BABYMONSTER")
        put("katseye", "KATSEYE")
        put("treasure", "TREASURE")
        put("트레저", "TREASURE")
        put("boynextdoor", "BOYNEXTDOOR")
        put("보이넥스트도어", "BOYNEXTDOOR")
        put("cravity", "CRAVITY")
        put("monstax", "MONSTA X")
        put("몬스타엑스", "MONSTA X")
        put("theboyz", "THE BOYZ")
        put("더보이즈", "THE BOYZ")
        put("stayc", "STAYC")
        put("스테이씨", "STAYC")
        put("kissoflife", "KISS OF LIFE")
        put("키스오브라이프", "KISS OF LIFE")
        put("triples", "tripleS")
        put("triplescosmos", "tripleS")
        put("meovv", "MEOVV")
        put("hearts2hearts", "Hearts2Hearts")
        put("kiiikiii", "KiiiKiii")
        put("cortis", "CORTIS")
        put("shinee", "SHINee")
        put("샤이니", "SHINee")
        put("girlsgeneration", "Girls' Generation")
        put("소녀시대", "Girls' Generation")
        put("snsd", "Girls' Generation")
        put("superjunior", "SUPER JUNIOR")
        put("슈퍼주니어", "SUPER JUNIOR")
        put("tvxq", "TVXQ!")
        put("동방신기", "TVXQ!")
        put("bigbang", "BIGBANG")
        put("빅뱅", "BIGBANG")
        put("2ne1", "2NE1")
        put("투애니원", "2NE1")
        put("gdragon", "G-DRAGON")
        put("officialgdragon", "G-DRAGON")
        put("지드래곤", "G-DRAGON")
        put("taeyeon", "TAEYEON")
        put("태연", "TAEYEON")
        put("baekhyun", "BAEKHYUN")
        put("백현", "BAEKHYUN")
        put("taemin", "TAEMIN")
        put("태민", "TAEMIN")
        put("jungkook", "Jung Kook")
        put("정국", "Jung Kook")
        put("jimin", "Jimin")
        put("지민", "Jimin")
        put("agustd", "Agust D")
        put("suga", "SUGA")
        put("jhope", "j-hope")
        put("rm", "RM")
        put("psy", "PSY")
        put("officialpsy", "PSY")
        put("싸이", "PSY")
        put("gidle", "(G)I-DLE")
        put("idle", "(G)I-DLE")
        put("여자아이들", "(G)I-DLE")
        put("officialgidle", "(G)I-DLE")
        put("mamamoo", "MAMAMOO")
        put("마마무", "MAMAMOO")
        put("hwasa", "HWASA")
        put("화사", "HWASA")
        put("jeonsomi", "JEON SOMI")
        put("전소미", "JEON SOMI")
        put("chungha", "CHUNG HA")
        put("청하", "CHUNG HA")
        put("sunmi", "SUNMI")
        put("선미", "SUNMI")
        put("bibi", "BIBI")
        put("비비", "BIBI")
        put("leehi", "LeeHi")
        put("이하이", "LeeHi")
        put("zico", "ZICO")
        put("지코", "ZICO")
        put("dean", "DEAN")
        put("crush", "Crush")
        put("day6", "DAY6")
        put("데이식스", "DAY6")
        put("xdinaryheroes", "Xdinary Heroes")
        put("qwer", "QWER")
        put("akmu", "AKMU")
        put("악뮤", "AKMU")
        put("bol4", "BOL4")
        put("볼빨간사춘기", "BOL4")
        put("10cm", "10CM")
        put("십센치", "10CM")
        put("paulkim", "Paul Kim")
        put("폴킴", "Paul Kim")
        put("limyoungwoong", "Lim Young Woong")
        put("임영웅", "Lim Young Woong")
        put("plave", "PLAVE")
        put("플레이브", "PLAVE")
        put("nexz", "NEXZ")
        put("andteam", "&TEAM")
        put("niziu", "NiziU")
        put("xg", "XG")
        put("xgofficial", "XG")
        put("fiftyfifty", "FIFTY FIFTY")
        put("fromis9", "fromis_9")
        put("프로미스나인", "fromis_9")
        put("viviz", "VIVIZ")
        put("ohmygirl", "OH MY GIRL")
        put("오마이걸", "OH MY GIRL")
        put("btob", "BTOB")
        put("비투비", "BTOB")
        put("got7", "GOT7")
        put("갓세븐", "GOT7")
        put("winner", "WINNER")
        put("위너", "WINNER")
        put("ikon", "iKON")
        put("아이콘", "iKON")
        put("pentagon", "PENTAGON")
        put("sf9", "SF9")
        put("astro", "ASTRO")
        put("onf", "ONF")
        put("oneus", "ONEUS")
        put("p1harmony", "P1Harmony")
        put("xikers", "xikers")
        put("evnne", "EVNNE")
        put("kep1er", "Kep1er")
        put("케플러", "Kep1er")
        put("artms", "ARTMS")
        put("chuu", "CHUU")
        put("chuuofficial", "CHUU")
        put("츄", "CHUU")
        put("yena", "YENA")
        put("kwoneunbi", "KWON EUNBI")
        put("joyuri", "JO YURI")
        put("billlie", "Billlie")
        put("purplekiss", "PURPLE KISS")
        put("h1key", "H1-KEY")
        put("unis", "UNIS")
        put("izna", "izna")
        put("rescene", "RESCENE")
        put("saymyname", "SAY MY NAME")
        put("youngposse", "YOUNG POSSE")
        put("dreamcatcher", "Dreamcatcher")
        put("드림캐쳐", "Dreamcatcher")
        put("loona", "LOONA")
        put("이달의소녀", "LOONA")
        put("wjsn", "WJSN")
        put("우주소녀", "WJSN")
        put("gfriend", "GFRIEND")
        put("여자친구", "GFRIEND")
        put("apink", "Apink")
        put("에이핑크", "Apink")
        put("infinite", "INFINITE")
        put("highlight", "HIGHLIGHT")
        put("cnblue", "CNBLUE")
        put("ftisland", "FTISLAND")
        put("nflyings", "N.Flying")
        put("nflying", "N.Flying")
        put("lucy", "LUCY")
        put("therose", "The Rose")
        put("wave2earth", "wave to earth")
        put("wavetoearth", "wave to earth")
        put("hyukoh", "HYUKOH")
        put("sesoneon", "SE SO NEON")
        put("silicagel", "Silica Gel")
        put("jannabi", "JANNABI")
        put("잔나비", "JANNABI")
        put("epichigh", "Epik High")
        put("epikhigh", "Epik High")
        put("heize", "Heize")
        put("헤이즈", "Heize")
        put("baekyerin", "Yerin Baek")
        put("yerinbaek", "Yerin Baek")
        put("백예린", "Yerin Baek")
        put("doyoung", "DOYOUNG")
        put("jaehyun", "JAEHYUN")
        put("ten", "TEN")
        put("taeyong", "TAEYONG")
        put("mark", "MARK")
        put("kai", "KAI")
        put("chanyeol", "CHANYEOL")
        put("suho", "SUHO")
        put("chen", "CHEN")
        put("xiumin", "XIUMIN")
        put("dohkyungsoo", "D.O.")
        put("kyungsoo", "D.O.")
        put("wendy", "WENDY")
        put("seulgi", "SEULGI")
        put("irene", "IRENE")
        put("joy", "JOY")
        put("nayeon", "NAYEON")
        put("jihyo", "JIHYO")
        put("tzuyu", "TZUYU")
        put("misamo", "MISAMO")

        // C-Pop / Mandopop / Cantopop
        put("r1se", "R1SE")
        put("r1seofficial", "R1SE")
        put("unine", "UNINE")
        put("unineofficial", "UNINE")
        put("into1", "INTO1")
        put("into1official", "INTO1")
        put("the9", "THE9")
        put("bonbongirls303", "BonBon Girls 303")
        put("硬糖少女303", "BonBon Girls 303")
        put("rocketgirls101", "Rocket Girls 101")
        put("火箭少女101", "Rocket Girls 101")
        put("ninepercent", "NINE PERCENT")
        put("tfboys", "TFBOYS")
        put("teensintimes", "Teens in Times")
        put("时代少年团", "Teens in Times")
        put("tnt时代少年团", "Teens in Times")
        put("zhoushen", "Zhou Shen")
        put("周深", "Zhou Shen")
        put("卡布叻周深", "Zhou Shen")
        put("jaychou", "Jay Chou")
        put("周杰倫", "Jay Chou")
        put("周杰伦", "Jay Chou")
        put("jaychouofficial", "Jay Chou")
        put("jjlin", "JJ Lin")
        put("林俊傑", "JJ Lin")
        put("林俊杰", "JJ Lin")
        put("gem", "G.E.M.")
        put("gem鄧紫棋", "G.E.M.")
        put("gem邓紫棋", "G.E.M.")
        put("鄧紫棋", "G.E.M.")
        put("邓紫棋", "G.E.M.")
        put("easonchan", "Eason Chan")
        put("陳奕迅", "Eason Chan")
        put("陈奕迅", "Eason Chan")
        put("mayday", "Mayday")
        put("五月天", "Mayday")
        put("ericchou", "Eric Chou")
        put("周興哲", "Eric Chou")
        put("周兴哲", "Eric Chou")
        put("jokerxue", "Joker Xue")
        put("薛之謙", "Joker Xue")
        put("薛之谦", "Joker Xue")
        put("lironghao", "Li Ronghao")
        put("李榮浩", "Li Ronghao")
        put("李荣浩", "Li Ronghao")
        put("huachenyu", "Hua Chenyu")
        put("華晨宇", "Hua Chenyu")
        put("华晨宇", "Hua Chenyu")
        put("layzhang", "LAY")
        put("張藝興", "LAY")
        put("张艺兴", "LAY")
        put("jacksonwang", "Jackson Wang")
        put("王嘉爾", "Jackson Wang")
        put("王嘉尔", "Jackson Wang")
        put("caixukun", "KUN")
        put("蔡徐坤", "KUN")
        put("xiaozhan", "Xiao Zhan")
        put("肖戰", "Xiao Zhan")
        put("肖战", "Xiao Zhan")
        put("wangyibo", "Wang Yibo")
        put("王一博", "Wang Yibo")
        put("liuyuning", "Liu Yuning")
        put("摩登兄弟劉宇寧", "Liu Yuning")
        put("maobuyi", "Mao Buyi")
        put("毛不易", "Mao Buyi")
        put("silencewang", "Silence Wang")
        put("汪蘇瀧", "Silence Wang")
        put("汪苏泷", "Silence Wang")
        put("jolintsai", "Jolin Tsai")
        put("蔡依林", "Jolin Tsai")
        put("hebetien", "Hebe Tien")
        put("田馥甄", "Hebe Tien")
        put("cyndiwang", "Cyndi Wang")
        put("王心凌", "Cyndi Wang")
        put("rainieyang", "Rainie Yang")
        put("楊丞琳", "Rainie Yang")
        put("accusefive", "Accusefive")
        put("告五人", "Accusefive")
        put("sodagreen", "Sodagreen")
        put("蘇打綠", "Sodagreen")
        put("lexieliu", "Lexie Liu")
        put("劉柏辛", "Lexie Liu")
        put("zhouzhennan", "Vin Zhou")
        put("周震南", "Vin Zhou")
        put("heLuoluo", "He Luoluo")
        put("焉栩嘉", "Yan Xujia")
        put("夏之光", "Xia Zhiguang")
        put("姚琛", "Yao Chen")
        put("翟瀟聞", "Zhai Xiaowen")
        put("張顏齊", "Zhang Yanqi")
        put("劉也", "Liu Ye")
        put("任豪", "Ren Hao")
        put("趙磊", "Zhao Lei")
        put("趙讓", "Zhao Rang")

        // J-Pop / Japanese Rock / City Pop
        put("ayaseyoasobi", "YOASOBI")
        put("yoasobi", "YOASOBI")
        put("ado", "Ado")
        put("ado1024", "Ado")
        put("kenshiyonezu", "Kenshi Yonezu")
        put("米津玄師", "Kenshi Yonezu")
        put("kenshiyonezu米津玄師", "Kenshi Yonezu")
        put("fujiikaze", "Fujii Kaze")
        put("藤井風", "Fujii Kaze")
        put("mrsgreenapple", "Mrs. GREEN APPLE")
        put("officialhigedandism", "Official HIGE DANdism")
        put("official髭男dism", "Official HIGE DANdism")
        put("kinggnu", "King Gnu")
        put("vaundy", "Vaundy")
        put("backnumber", "back number")
        put("radwimps", "RADWIMPS")
        put("bumpofchicken", "BUMP OF CHICKEN")
        put("oneokrock", "ONE OK ROCK")
        put("lisa", "LiSA")
        put("lisaofficialyoutube", "LiSA")
        put("aimer", "Aimer")
        put("milet", "milet")
        put("yama", "yama")
        put("tuki", "tuki.")
        put("imase", "imase")
        put("creepynuts", "Creepy Nuts")
        put("sekainoowari", "SEKAI NO OWARI")
        put("perfume", "Perfume")
        put("hikaruutada", "Hikaru Utada")
        put("宇多田ヒカル", "Hikaru Utada")
        put("aimyon", "Aimyon")
        put("あいみょん", "Aimyon")
        put("yorushika", "Yorushika")
        put("ヨルシカ", "Yorushika")
        put("zutomayo", "ZUTOMAYO")
        put("ずっと真夜中でいいのに", "ZUTOMAYO")
        put("natori", "natori")
        put("なとり", "natori")
        put("kocchinokento", "Kocchi no Kento")
        put("snowman", "Snow Man")
        put("sixtones", "SixTONES")
        put("numberi", "Number_i")
        put("befirst", "BE:FIRST")
        put("jo1", "JO1")
        put("ini", "INI")
        put("mei", "ME:I")
        put("nogizaka46", "Nogizaka46")
        put("乃木坂46", "Nogizaka46")
        put("sakurazaka46", "Sakurazaka46")
        put("櫻坂46", "Sakurazaka46")
        put("hinatazaka46", "Hinatazaka46")
        put("日向坂46", "Hinatazaka46")
        put("babymetal", "BABYMETAL")
        put("atarashiigakko", "ATARASHII GAKKO!")
        put("新しい学校のリーダーズ", "ATARASHII GAKKO!")
        put("chanmina", "CHANMINA")
        put("tatsuyakitani", "Tatsuya Kitani")
        put("キタニタツヤ", "Tatsuya Kitani")
        put("fruitszipper", "FRUITS ZIPPER")

        // P-Pop / OPM
        put("sb19", "SB19")
        put("sb19official", "SB19")
        put("bini", "BINI")
        put("biniofficial", "BINI")
        put("biniph", "BINI")
        put("bgyo", "BGYO")
        put("bgyoofficial", "BGYO")
        put("alamat", "ALAMAT")
        put("g22", "G22")
        put("kaia", "KAIA")
        put("vxon", "VXON")
        put("hori7on", "HORI7ON")
        put("benandben", "Ben&Ben")
        put("benben", "Ben&Ben")
        put("cupofjoe", "Cup of Joe")
        put("tjmonterde", "TJ Monterde")
        put("kztandingan", "KZ Tandingan")
        put("moiradelatorre", "Moira Dela Torre")
        put("zacktabudlo", "Zack Tabudlo")
        put("arthurnery", "Arthur Nery")
        put("adie", "Adie")
        put("maki", "Maki")
        put("dionela", "Dionela")
        put("robdeniel", "Rob Deniel")
        put("sunkissedlola", "Sunkissed Lola")
        put("lolaamour", "Lola Amour")
        put("dilaw", "Dilaw")
        put("ivofspades", "IV OF SPADES")
        put("uniquesalonga", "Unique Salonga")
        put("juankarlos", "juan karlos")
        put("decemberavenue", "December Avenue")
        put("silentsanctuary", "Silent Sanctuary")
        put("eraserheads", "Eraserheads")
        put("parokyaniedgar", "Parokya Ni Edgar")
        put("kamikazee", "Kamikazee")
        put("rivermaya", "Rivermaya")
        put("sarahgeronimo", "Sarah Geronimo")
        put("reginevelasquez", "Regine Velasquez")
        put("morissette", "Morissette")
        put("yengconstantino", "Yeng Constantino")
        put("hevabi", "Hev Abi")
        put("aljames", "Al James")
        put("flowg", "Flow G")
        put("gloc9", "Gloc-9")
        put("shantidope", "Shanti Dope")
        put("denisejulia", "Denise Julia")
        put("updharmadown", "UDD")
        put("earlagustin", "Earl Agustin")
        put("amielsol", "Amiel Sol")

        // Global Pop, R&B, Hip-Hop, Rock, Electronic, Latin, Eurovision / JESC
        put("taylorswift", "Taylor Swift")
        put("arianagrande", "Ariana Grande")
        put("ladygaga", "Lady Gaga")
        put("adele", "Adele")
        put("theweeknd", "The Weeknd")
        put("billieeilish", "Billie Eilish")
        put("justinbieber", "Justin Bieber")
        put("oliviarodrigo", "Olivia Rodrigo")
        put("sabrinacarpenter", "Sabrina Carpenter")
        put("chappellroan", "Chappell Roan")
        put("charlixcx", "Charli xcx")
        put("dualipa", "Dua Lipa")
        put("edsheeran", "Ed Sheeran")
        put("brunomars", "Bruno Mars")
        put("coldplay", "Coldplay")
        put("rihanna", "Rihanna")
        put("beyonce", "Beyoncé")
        put("sza", "SZA")
        put("frankocean", "Frank Ocean")
        put("kendricklamar", "Kendrick Lamar")
        put("drake", "Drake")
        put("travisscott", "Travis Scott")
        put("kanyewest", "Kanye West")
        put("tylerthecreator", "Tyler, The Creator")
        put("playboicarti", "Playboi Carti")
        put("future", "Future")
        put("metroboomin", "Metro Boomin")
        put("postmalone", "Post Malone")
        put("dojacat", "Doja Cat")
        put("megantheestallion", "Megan Thee Stallion")
        put("nickiminaj", "Nicki Minaj")
        put("nickiminajat", "Nicki Minaj")
        put("cardib", "Cardi B")
        put("lanadelrey", "Lana Del Rey")
        put("lorde", "Lorde")
        put("halsey", "Halsey")
        put("selenagomez", "Selena Gomez")
        put("mileycyrus", "Miley Cyrus")
        put("katyperry", "Katy Perry")
        put("shawnmendes", "Shawn Mendes")
        put("harrystyles", "Harry Styles")
        put("onedirection", "One Direction")
        put("zayn", "ZAYN")
        put("niallhoran", "Niall Horan")
        put("louistomlinson", "Louis Tomlinson")
        put("liampayne", "Liam Payne")
        put("camilacabello", "Camila Cabello")
        put("charlieputh", "Charlie Puth")
        put("troyesivan", "Troye Sivan")
        put("conangray", "Conan Gray")
        put("gracieabrams", "Gracie Abrams")
        put("tatemcrae", "Tate McRae")
        put("bensonboone", "Benson Boone")
        put("teddyswims", "Teddy Swims")
        put("hozier", "Hozier")
        put("noahkahan", "Noah Kahan")
        put("morganwallen", "Morgan Wallen")
        put("lukecombs", "Luke Combs")
        put("zachbryan", "Zach Bryan")
        put("badbunny", "Bad Bunny")
        put("karolg", "KAROL G")
        put("pesopluma", "Peso Pluma")
        put("feid", "Feid")
        put("rauwalexandro", "Rauw Alejandro")
        put("rauwalejandro", "Rauw Alejandro")
        put("rosalia", "ROSALÍA")
        put("shakira", "Shakira")
        put("jbalvin", "J Balvin")
        put("maluma", "Maluma")
        put("ozuna", "Ozuna")
        put("daddyyankee", "Daddy Yankee")
        put("anitta", "Anitta")
        put("daftpunk", "Daft Punk")
        put("calvinharris", "Calvin Harris")
        put("avicii", "Avicii")
        put("davidguetta", "David Guetta")
        put("martingarrix", "Martin Garrix")
        put("kygo", "Kygo")
        put("zedd", "Zedd")
        put("marshmello", "Marshmello")
        put("alanwalker", "Alan Walker")
        put("thechainsmokers", "The Chainsmokers")
        put("skrillex", "Skrillex")
        put("fredagain", "Fred again..")
        put("disclosure", "Disclosure")
        put("linkinpark", "Linkin Park")
        put("queen", "Queen")
        put("thebeatles", "The Beatles")
        put("michaeljackson", "Michael Jackson")
        put("eltonjohn", "Elton John")
        put("whitneyhouston", "Whitney Houston")
        put("mariahcarey", "Mariah Carey")
        put("celinedion", "Céline Dion")
        put("madonna", "Madonna")
        put("davidbowie", "David Bowie")
        put("arcticmonkeys", "Arctic Monkeys")
        put("the1975", "The 1975")
        put("tameimpala", "Tame Impala")
        put("radiohead", "Radiohead")
        put("nirvana", "Nirvana")
        put("greenday", "Green Day")
        put("paramore", "Paramore")
        put("mychemicalromance", "My Chemical Romance")
        put("falloutboy", "Fall Out Boy")
        put("panicatthedisco", "Panic! At The Disco")
        put("imaginedragons", "Imagine Dragons")
        put("onerepublic", "OneRepublic")
        put("maroon5", "Maroon 5")
        put("twentyonepilots", "Twenty One Pilots")
        put("laufey", "Laufey")
        put("clairo", "Clairo")
        put("beabadoobee", "beabadoobee")
        put("mitski", "Mitski")
        put("phoebebridgers", "Phoebe Bridgers")
        put("cigarettesaftersex", "Cigarettes After Sex")
        put("theneighbourhood", "The Neighbourhood")
        put("macdemarco", "Mac DeMarco")
        put("d4vd", "d4vd")
        put("sombr", "sombr")
        put("addisonrae", "Addison Rae")
        put("pinkpantheress", "PinkPantheress")
        put("raye", "RAYE")
        put("tems", "Tems")
        put("tyla", "Tyla")
        put("burnaboy", "Burna Boy")
        put("wizkid", "Wizkid")
        put("rema", "Rema")
        put("ayrastarr", "Ayra Starr")
        put("freyaskye", "Freya Skye")
        put("loreen", "Loreen")
        put("maneskin", "Måneskin")
        put("duncanlaurence", "Duncan Laurence")
        put("kaarija", "Käärijä")
        put("babylasagna", "Baby Lasagna")
        put("vincenzocantiello", "Vincenzo Cantiello")
        put("destinychukunyere", "Destiny")
        put("roksanawegiel", "Roksana Węgiel")
        put("vikigabor", "Viki Gabor")
        put("malena", "Maléna")
        put("lissandro", "Lissandro")
        put("zoeclauzure", "Zoé Clauzure")
        put("andriaputkaradze", "Andria Putkaradze")
        put("niki", "NIKI")
        put("richbrian", "Rich Brian")
        put("joji", "Joji")
        put("keshi", "keshi")
        put("dprlive", "DPR LIVE")
        put("dprian", "DPR IAN")
    }

    // -------------------------------------------------------------------------
    // 2. Umbrella Label, Distributor, Broadcast & Contest Channels
    // -------------------------------------------------------------------------
    // Whenever a track's channel belongs here, the channel name is NEVER the
    // performing artist — we aggressively parse the real artist out of the title.
    private val UMBRELLA_LABEL_CHANNELS: Set<String> = setOf(
        // K-Pop labels & media channels
        "hybelabels", "hybe", "bighit", "bighitlabels", "bighitentertainment",
        "smtown", "smentertainment", "jypentertainment", "jyp", "ygentertainment",
        "starship", "starshiptv", "1thek", "1thek원더케이", "원더케이",
        "stonemusic", "stonemusicentertainment", "geniemusic", "supersoundbugs",
        "kakaoentertainment", "pledis", "pledisentertainment", "sourcemusic",
        "ador", "beliftlab", "kozentertainment", "kqentertainment", "wakeone",
        "cubeentertainment", "unitedcube", "fncent", "woollim", "woollimentertainment",
        "rbw", "istentertainment", "modhaus", "theblacklabel", "edamentertainment",
        "aomg", "h1ghrmusic", "pnation", "bpmentertainment", "highupentertainment",
        "s2entertainment", "yuehuaentertainment", "wmentertainment", "dspmedia",
        "topmedia", "marooentertainment", "brandnewmusic", "starempire", "jellyfish",
        "mnetkpop", "mnet", "m2", "studiochoom", "kbskpop", "kbsworldtv", "kbsworld",
        "mbckpop", "sbskpop", "sbskpopxinkigayo", "allthekpop", "itslive",
        "dingomusic", "dingofreestyle", "thekpop", "arirangkpop", "1milliondancestudio",
        "kpop", "kbsenter", "mbcentertainment", "sbsentertainment", "jtbc",
        "vlending", "danalentertainment", "nhnbugs", "ogamentertainment",
        "mostcontents", "yamajet", "superbell", "attrakt", "blackmade",
        // C-Pop labels & networks
        "wajijiwa", "哇唧唧哇", "tencentmusic", "腾讯音乐", "tencentvideo", "wetv",
        "tf家族", "时代峰峻", "binmusic", "相信音樂", "相信音乐", "himinternational",
        "華研國際", "华研国际", "warnermusictaiwan", "sonymusictaiwan",
        "rockrecords", "滾石唱片", "滚石唱片", "avextaiwan", "universaltaiwan",
        "seedmusic", "種子音樂", "linfairrecords", "福茂唱片", "taihemusic",
        "太合音樂", "iqiyi", "youku", "mangotv", "芒果tv", "zhejiangtv",
        // J-Pop labels & networks
        "avex", "sonymusicjapan", "universalmusicjapan", "toysfactory",
        "ponycanyon", "kingrecords", "lantis", "aniplex", "victor", "victorentertainment",
        "columbiamusicjp", "warnermusicjapan", "nipponcolumbia", "sacramusic",
        "being", "ldh", "ldhjapan", "bmsg", "lapone", "stardust", "amuse",
        "thefirsttake", "firsttake", "nhk", "musicstation",
        // P-Pop / OPM labels & live buses
        "abscbnstarmusic", "starmusic", "starmusicph", "wish1075", "wishfm1075",
        "vivarecords", "viva", "gmamusic", "polyeastrecords",
        "universalrecordsphilippines", "sonymusicphilippines", "warnermusicphilippines",
        "islandrecordsphilippines", "offtherecord", "ocrecords", "towerofdoom",
        "cozycove", "ninedegreesnorth", "rapplerlivejam", "myxglobal", "myxphilippines",
        "gmanetwork", "abscbnentertainment", "tarsierrecords", "caretakers",
        // Global major labels, distributors & live platforms
        "vevo", "vevodscvr", "colors", "acolorsshow", "colorsxstudios",
        "nprmusic", "tinydesk", "bbcradio1", "bbcradio1xtra", "capitalfm",
        "siriusxm", "genius", "lyricallemonade", "worldstarhiphop",
        "proximity", "trapnation", "bassnation", "chillnation", "cloudkid",
        "ncs", "nocopyrightsounds", "monstercat", "monstercatuncaged", "monstercatinstinct",
        "spinninrecords", "ultrarecords", "ultramusic", "armadamusic", "revealedmusic",
        "atlanticrecords", "republicrecords", "interscoperecords", "columbiarecords",
        "rcarecords", "capitolrecords", "islandrecords", "defjam", "defjamrecordings",
        "warnerrecords", "warnermusic", "sonymusic", "sonymusicentertainment",
        "universalmusic", "universalmusicgroup", "emi", "virginmusic", "bmg",
        "subpop", "4ad", "matadorrecords", "dominorecordingco", "xlrecordings",
        "ninjatune", "warprecords", "fueledbyramen", "epitaphrecords", "hopelessrecords",
        "fearlessrecords", "riserecords", "roadrunnerrecords", "nuclearblast",
        "napalmrecords", "centuryMedia", "centurymedia", "88rising", "empire",
        "distrokid", "tunecore", "cdbaby", "awal", "unitedmasters", "symphonic",
        "amuseio", "stem", "believe", "orchard", "theorchard",
        // Contests & broadcasts
        "eurovisionsongcontest", "eurovision", "junioreurovisionsongcontest",
        "junioreurovision", "jesc", "esc", "melodifestivalen", "sanremo", "rai",
        "bbc", "mtv", "billboard", "rollingstone", "pitchfork", "kexp", "audiotree",
        "mahogany", "sofarecords", "sofarsounds", "boilerroom", "cercle",
        // Generic YouTube placeholders
        "topic", "release", "variousartists", "youtubemusic", "youtube",
        "autogeneratedbyyoutube", "unknownartist", "unknown"
    )

    // -------------------------------------------------------------------------
    // 3. Regex Suite for Multi-Script Title & Channel Extraction
    // -------------------------------------------------------------------------

    private val topicSuffixRx = Regex("""(?i)\s*[-–—]\s*topic\s*$""")
    private val vevoSuffixRx = Regex("""(?i)(?:official)?vevo\s*$""")
    private val channelTailNoiseRx = Regex(
        """(?i)\s*(?:[-–—|]\s*)?(?:official\s*(?:youtube\s*)?(?:channel|music|artist\s*channel|tv|page)?|youtube\s*channel|music\s*channel|vevo)\s*$"""
    )

    // Leading tags on MV uploads: [MV], [M/V], [Official MV], [STATION], [ENG SUB], [4K], (LIVE)
    private val leadingBracketPrefixRx = Regex(
        """^(?:\s*[\[\(【「](?:m/?v|official\s*m/?v|official\s*(?:music\s*)?video|official\s*audio|lyric(?:s)?\s*video|visuali[sz]er|live|performance(?:\s*video)?|stage|station|teaser|special\s*clip|track\s*video|4k|8k|hd|hq|eng\s*sub|cc|sub\s*esp|ost|part\.?\s*\d+|colde|1thek|studio\s*choom|it'?s\s*live|relay\s*dance|dance\s*practice|choreography)[^\]\)】」]*[\]\)】」]\s*)+""",
        RegexOption.IGNORE_CASE
    )

    // Inline / trailing official noise brackets
    private val noiseBracketRx = Regex(
        """(?i)\s*[\(\[\{【]\s*(?:official\s*(?:music\s*)?(?:video|audio|lyric(?:s)?\s*video|visuali[sz]er|m/?v|performance(?:\s*video)?|stage|clip|film|hd\s*video|4k\s*video)|music\s*video|m/?v|mv|audio\s*only|official\s*soundtrack|lyric(?:s)?\s*video|visuali[sz]er|color\s*coded(?:\s*lyrics)?|eng(?:lish)?\s*sub(?:s)?|han/?rom/?eng|cc|hd|4k|8k|uhd|hq|remastered(?:\s*in\s*4k)?|full\s*ver\.?|audio|topic|eurovision(?:\s*song\s*contest)?[^)\]\}]*|junior\s*eurovision(?:\s*song\s*contest)?[^)\]\}]*|national\s*final[^)\]\}]*|official\s*entry[^)\]\}]*)\s*[\)\]\}】]"""
    )

    // Trailing pipe / slash / dash metadata: "| Official MV", "/ THE FIRST TAKE", "| A COLORS SHOW"
    private val trailingBroadcastNoiseRx = Regex(
        """(?i)\s*(?:\||//|／|/)\s*(?:official\s*(?:music\s*)?(?:video|audio|m/?v|lyric(?:s)?|performance|visuali[sz]er)|m/?v|mv|the\s*first\s*take|a\s*colors\s*show|colors\s*show|colors|tiny\s*desk|live\s*at.*|live\s*from.*|eurovision.*|junior\s*eurovision.*|wish\s*107\.5.*|studio\s*choom.*|it'?s\s*live.*|m\s*countdown.*|inkigayo.*|music\s*bank.*|show!\s*music\s*core.*|kbs.*|mbc.*|sbs.*|mnet.*|4k|hd).*$"""
    )

    private val trailingUnbracketedMvRx = Regex(
        """(?i)\s+(?:official\s*(?:music\s*)?(?:video|audio|lyric(?:s)?\s*video|visuali[sz]er|m/?v|performance\s*video|live\s*video|hd\s*video|4k\s*video)|music\s*video|m/?v|mv|official\s*audio|lyric\s*video|audio\s*only)\s*$"""
    )

    private val trailingEurovisionYearCountryRx = Regex(
        """(?i)\s*(?:[-–—|]\s*)?(?:[A-Za-z\s]+\s*)?\b(?:19|20)\d{2}\s*(?:junior\s*)?eurovision(?:\s*song\s*contest)?.*$"""
    )

    // Pattern: HYBE / SM / JYP / STARSHIP single-quoted MV:
    //   `BTS (방탄소년단) 'Dynamite' Official MV`
    //   `IVE 아이브 'I AM' MV`
    //   `SEVENTEEN (세븐틴) '손오공' Official MV`
    private val quotedSongTitleRx = Regex(
        """^(.{1,64}?)\s+['‘’"“”]([^'‘’"“”]{1,96})['‘’"“”](.*)$"""
    )

    // Pattern: CJK corner brackets or book-title brackets:
    //   `R1SE《谁都别吝啬》Official MV`
    //   `YOASOBI「アイドル」 Official Music Video`
    //   `周深『大鱼』`
    private val cjkBracketSongRx = Regex(
        """^(.{1,48}?)\s*[《「『]([^》」』]{1,80})[》」』](.*)$"""
    )

    // Pattern: 1theK / Stone Music underscore separator:
    //   `IU(아이유) _ Blueming(블루밍)`
    //   `SEVENTEEN(세븐틴) _ SUPER(손오공)`
    private val underscoreArtistTitleRx = Regex(
        """^(.{1,56}?)\s+_\s+(.{1,120})$"""
    )

    // Pattern: Wish 107.5 / live session format:
    //   `SB19 performs "GENTO" LIVE on Wish 107.5 Bus`
    private val wishPerformsRx = Regex(
        """(?i)^(.{1,56}?)\s+performs?\s+['‘’"“”]([^'‘’"“”]{1,96})['‘’"“”](.*)$"""
    )

    // Pattern: Standard Artist - Title (with ASCII hyphen, en-dash, em-dash)
    private val dashArtistTitleRx = Regex("""^(.{1,64}?)\s+[-–—]\s+(.{1,140})$""")

    // Pattern: Featured artist credits
    private val featExtractRx = Regex(
        """(?i)[\(\[\s]+(?:feat\.?|ft\.?|featuring)\s+([^)\]\n]+?)[\)\]]?(?=\s*[\(\[]|$)"""
    )

    // Pattern: Bilingual duplicate parenthetical in artist names, e.g. `BTS (방탄소년단)` or `IU(아이유)`
    private val bilingualLatinPlusNonLatinParenRx = Regex(
        """^([A-Za-z0-9&.!?'+\-\s]{2,42}?)\s*[\(（]\s*[^\x00-\x7F]+?\s*[\)）]$"""
    )

    // Pattern: Bilingual space-separated Latin + Hangul/CJK duplicate, e.g. `IVE 아이브`, `BTS 방탄소년단`, `aespa 에스파`
    private val bilingualLatinSpaceNonLatinRx = Regex(
        """^([A-Za-z0-9&.!?'+\-]{2,24}(?:\s+[A-Za-z0-9&.!?'+\-]{1,18}){0,3})\s+([\uAC00-\uD7AF\u3040-\u30FF\u4E00-\u9FFF]{1,16})$"""
    )

    // Pattern: CamelCase VEVO channel auto-split (`TaylorSwift` -> `Taylor Swift`)
    private val camelSplitRx = Regex("""(?<=[a-z])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])""")

    // Preserve explicit versions/remixes/covers so we don't lose useful identity
    private val versionTagMatchers: List<Pair<Regex, String>> = listOf(
        Regex("""(?i)\bthe\s*first\s*take\b""") to "THE FIRST TAKE",
        Regex("""(?i)\ba\s*colors\s*show\b""") to "A COLORS SHOW",
        Regex("""(?i)\btiny\s*desk\b""") to "Tiny Desk",
        Regex("""(?i)\bwish\s*107\.5\b""") to "Wish 107.5 Live",
        Regex("""(?i)\bacoustic(?:\s*ver\.?)?\b""") to "Acoustic",
        Regex("""(?i)\bunplugged\b""") to "Unplugged",
        Regex("""(?i)\binstrumental\b""") to "Instrumental",
        Regex("""(?i)\bsped\s*up\b""") to "Sped Up",
        Regex("""(?i)\bslowed(?:\s*\+?\s*reverb)?\b""") to "Slowed",
        Regex("""(?i)\bnightcore\b""") to "Nightcore",
        Regex("""(?i)\bremix\b""") to "Remix",
        Regex("""(?i)\bcover\b""") to "Cover",
        Regex("""(?i)\blive\b""") to "Live",
        Regex("""(?i)\bjapanese\s*ver\.?\b|\bjpn\.?\s*ver\.?\b""") to "Japanese Ver.",
        Regex("""(?i)\benglish\s*ver\.?\b|\beng\.?\s*ver\.?\b""") to "English Ver.",
        Regex("""(?i)\bkorean\s*ver\.?\b|\bkor\.?\s*ver\.?\b""") to "Korean Ver.",
        Regex("""(?i)\bchinese\s*ver\.?\b|\bchn\.?\s*ver\.?\b""") to "Chinese Ver.",
    )

    private val keepCoverChannelRx = Regex(
        """(?i)\b(?:cover|covered\s+by|fancam|mashup|tribute|piano\s+cover|guitar\s+cover|violin\s+cover)\b"""
    )

    // -------------------------------------------------------------------------
    // 4. Public API
    // -------------------------------------------------------------------------

    fun clearCache() {
        creditCache.clear()
        artistCache.clear()
    }

    /**
     * Normalizes a channel or artist label directly (e.g. `BANGTANTV` -> `BTS`,
     * `BTS - Topic` -> `BTS`, `TaylorSwiftVEVO` -> `Taylor Swift`, `IU(아이유)` -> `IU`).
     */
    fun normalizeArtistName(rawArtistOrChannel: String): String {
        val raw = rawArtistOrChannel.trim()
        if (raw.isBlank()) return ""
        artistCache[raw]?.let { return it }

        val resolved = resolveArtistNameInternal(raw)
        if (artistCache.size >= MAX_CACHE_SIZE) artistCache.clear()
        artistCache[raw] = resolved
        return resolved
    }

    /**
     * Canonical comparison key for artist identity across autoplay, hub, search deduplication,
     * logo/signature lookup, and library grouping.
     *
     * Guarantees `BANGTANTV`, `BTS - Topic`, `BTS (방탄소년단)`, and `BTS` all return `"bts"`.
     */
    fun canonicalArtistKey(rawArtistOrChannel: String): String {
        val canonical = primaryArtistName(rawArtistOrChannel)
        return asciiFold(canonical)
            .lowercase(Locale.US)
            .replace(Regex("""[^\p{L}\p{N}]"""), "")
            .trim()
    }

    /**
     * Extracts the canonical primary performing artist from a possibly multi-artist credit
     * (e.g. `"BANGTANTV feat. Halsey"` -> `"BTS"`, `"BTS, Coldplay"` -> `"BTS"`).
     */
    fun primaryArtistName(rawArtistOrChannel: String): String {
        val raw = rawArtistOrChannel.trim()
        if (raw.isBlank()) return ""
        val firstChunk = raw
            .split(Regex("""(?i)\s*(?:,|&|\bfeat\.?\b|\bft\.?\b|\bfeaturing\b|\bx\b|·|•|\+|/)\s*"""))
            .firstOrNull { it.isNotBlank() }
            ?: raw
        return normalizeArtistName(firstChunk)
    }

    /**
     * Returns true when [rawChannel] is a label, distributor, TV network, contest, or
     * compilation channel rather than a performing artist.
     */
    fun isUmbrellaLabelChannel(rawChannel: String): Boolean {
        val key = normalizeChannelKey(rawChannel)
        if (key.isBlank()) return false
        if (key in UMBRELLA_LABEL_CHANNELS) return true
        val lower = rawChannel.lowercase(Locale.US)
        return lower.contains("entertainment") ||
            lower.contains("records") ||
            lower.contains("music group") ||
            lower.contains("song contest") ||
            lower.contains("labels") ||
            lower.endsWith(" tv") ||
            lower.contains("k-pop") ||
            lower.contains("kpop") && key !in DIRECT_CHANNEL_ALIASES
    }

    /**
     * Full normalization pass for any online track/video item.
     *
     * Examples:
     * - `("BTS (방탄소년단) 'Dynamite' Official MV", "HYBE LABELS")` -> `artist="BTS", title="Dynamite"`
     * - `("Butter (Official MV)", "BANGTANTV")` -> `artist="BTS", title="Butter"`
     * - `("[MV] IU(아이유) _ Blueming(블루밍)", "1theK (원더케이)")` -> `artist="IU", title="Blueming"`
     * - `("Vincenzo Cantiello - Tu primo grande amore (Italy) 2014 Junior Eurovision Song Contest", "Junior Eurovision Song Contest")`
     *     -> `artist="Vincenzo Cantiello", title="Tu primo grande amore"`
     * - `("R1SE《谁都别吝啬》Official MV", "Wajijiwa")` -> `artist="R1SE", title="谁都别吝啬"`
     * - `("YOASOBI - アイドル / THE FIRST TAKE", "THE FIRST TAKE")` -> `artist="YOASOBI", title="アイドル", versionTag="THE FIRST TAKE"`
     * - `("SB19 performs \"GENTO\" LIVE on Wish 107.5 Bus", "Wish 107.5")` -> `artist="SB19", title="GENTO", versionTag="Wish 107.5 Live"`
     */
    fun normalizeTrack(rawTitle: String, rawChannel: String): NormalizedTrackCredit {
        val titleTrim = rawTitle.trim()
        val channelTrim = rawChannel.trim()
        val cacheKey = "$titleTrim\u0001$channelTrim"
        creditCache[cacheKey]?.let { return it }

        val computed = normalizeTrackInternal(titleTrim, channelTrim)
        if (creditCache.size >= MAX_CACHE_SIZE) creditCache.clear()
        creditCache[cacheKey] = computed
        return computed
    }

    /**
     * Convenience helper that normalizes a [YtMusicItem] in place without mutating its videoId,
     * thumbnail, duration, or video/audio flags.
     */
    fun normalizeItem(item: YtMusicItem): YtMusicItem {
        val credit = normalizeTrack(item.title, item.artist)
        val finalTitle = credit.title.ifBlank { item.title }
        val finalArtist = credit.artist.ifBlank { item.artist }
        if (finalTitle == item.title && finalArtist == item.artist) return item
        return item.copy(
            title = finalTitle,
            artist = finalArtist,
        )
    }

    /**
     * Batch normalizer for catalog/search/hub lists.
     */
    fun normalizeItems(items: List<YtMusicItem>): List<YtMusicItem> {
        if (items.isEmpty()) return items
        return items.map { normalizeItem(it) }
    }

    /**
     * Normalizes an artist card returned by search/home (e.g., `BANGTANTV` -> `BTS`).
     */
    fun normalizeArtistItem(item: YtArtistItem): YtArtistItem {
        val clean = normalizeArtistName(item.name)
        return if (clean.isNotBlank() && clean != item.name) item.copy(name = clean) else item
    }

    /**
     * Normalizes an album card's artist credit cleanly.
     */
    fun normalizeAlbumItem(item: YtAlbumItem): YtAlbumItem {
        val cleanArtist = normalizeArtistName(item.artist)
        return if (cleanArtist.isNotBlank() && cleanArtist != item.artist) item.copy(artist = cleanArtist) else item
    }

    // -------------------------------------------------------------------------
    // 5. Internal Normalization Engine
    // -------------------------------------------------------------------------

    private fun normalizeTrackInternal(rawTitle: String, rawChannel: String): NormalizedTrackCredit {
        val versionTag = detectVersionTag(rawTitle, rawChannel)
        val directChannelAlias = lookupDirectChannelAlias(rawChannel)
        val isUmbrella = directChannelAlias == null && isUmbrellaLabelChannel(rawChannel)
        val cleanedChannel = directChannelAlias ?: resolveArtistNameInternal(rawChannel)

        // Preserve creator credit on genuine fan covers/mashups unless it's an umbrella channel
        if (keepCoverChannelRx.containsMatchIn(rawTitle) && !isUmbrella) {
            val tidyTitle = rawTitle.replace(Regex("""\s+"""), " ").trim()
            val artistOut = cleanedChannel.ifBlank { rawChannel.ifBlank { "YouTube" } }
            val primary = primaryArtistName(artistOut).ifBlank { artistOut }
            return NormalizedTrackCredit(
                title = tidyTitle,
                artist = artistOut,
                primaryArtist = primary,
                primaryArtistKey = canonicalArtistKey(primary),
                versionTag = versionTag,
                wasChannelRemapped = directChannelAlias != null && !directChannelAlias.equals(rawChannel, ignoreCase = true),
                wasLabelExtracted = false,
                originalChannel = rawChannel,
                originalTitle = rawTitle,
            )
        }

        // Step A: strip leading upload tags ([MV], [Official MV], [4K], etc.)
        var workingTitle = rawTitle
            .replace(leadingBracketPrefixRx, "")
            .replace(trailingBroadcastNoiseRx, "")
            .replace(trailingEurovisionYearCountryRx, "")
            .trim()

        // Extract featured artists before stripping brackets
        val featured = extractFeaturedArtists(workingTitle)

        // Step B: try structured multi-script patterns in descending specificity
        var extractedArtist = ""
        var extractedTitle = ""
        var extractedFromTitle = false

        // 1) Wish 107.5 / live performance sentences: `SB19 performs "GENTO" LIVE on Wish 107.5 Bus`
        wishPerformsRx.find(workingTitle)?.let { m ->
            val candArtist = cleanExtractedArtistChunk(m.groupValues[1])
            val candTitle = cleanExtractedTitleChunk(m.groupValues[2])
            if (candArtist.isNotBlank() && candTitle.isNotBlank()) {
                extractedArtist = candArtist
                extractedTitle = candTitle
                extractedFromTitle = true
            }
        }

        // 2) K-Pop single/double quoted MV format: `BTS (방탄소년단) 'Dynamite' Official MV`
        if (!extractedFromTitle) {
            quotedSongTitleRx.find(workingTitle)?.let { m ->
                val prefix = m.groupValues[1].trim()
                val quoted = m.groupValues[2].trim()
                val suffix = m.groupValues[3].trim()
                val looksLikeArtistSong = prefix.length in 1..56 &&
                    quoted.length in 1..90 &&
                    !prefix.contains(" - ") &&
                    (isUmbrella || directChannelAlias != null || suffix.contains("mv", ignoreCase = true) ||
                        suffix.contains("video", ignoreCase = true) || suffix.contains("audio", ignoreCase = true) ||
                        suffix.contains("clip", ignoreCase = true) || suffix.contains("live", ignoreCase = true) ||
                        suffix.contains("teaser", ignoreCase = true) || suffix.isBlank())
                if (looksLikeArtistSong) {
                    val candArtist = cleanExtractedArtistChunk(prefix)
                    val candTitle = cleanExtractedTitleChunk(quoted)
                    if (candArtist.isNotBlank() && candTitle.isNotBlank()) {
                        extractedArtist = candArtist
                        extractedTitle = candTitle
                        extractedFromTitle = true
                    }
                }
            }
        }

        // 3) CJK guillemet / corner brackets: `R1SE《谁都别吝啬》Official MV`, `YOASOBI「アイドル」`
        if (!extractedFromTitle) {
            cjkBracketSongRx.find(workingTitle)?.let { m ->
                val candArtist = cleanExtractedArtistChunk(m.groupValues[1])
                val candTitle = cleanExtractedTitleChunk(m.groupValues[2])
                if (candArtist.isNotBlank() && candTitle.isNotBlank()) {
                    extractedArtist = candArtist
                    extractedTitle = candTitle
                    extractedFromTitle = true
                }
            }
        }

        // 4) 1theK / Stone Music underscore format: `IU(아이유) _ Blueming(블루밍)`
        if (!extractedFromTitle) {
            underscoreArtistTitleRx.find(workingTitle)?.let { m ->
                val candArtist = cleanExtractedArtistChunk(m.groupValues[1])
                val candTitle = cleanExtractedTitleChunk(m.groupValues[2])
                if (candArtist.isNotBlank() && candTitle.isNotBlank()) {
                    extractedArtist = candArtist
                    extractedTitle = candTitle
                    extractedFromTitle = true
                }
            }
        }

        // 5) Standard `Artist - Song Title` dash format
        if (!extractedFromTitle) {
            val cleanedForDash = workingTitle
                .replace(noiseBracketRx, " ")
                .replace(trailingUnbracketedMvRx, "")
                .replace(Regex("""\s+"""), " ")
                .trim()
            dashArtistTitleRx.find(cleanedForDash)?.let { m ->
                val left = m.groupValues[1].trim()
                val right = m.groupValues[2].trim()
                val leftValid = left.length in 2..56 && !isNoiseSegment(left)
                val rightValid = right.length >= 1 && !isNoiseSegment(right)
                if (leftValid && rightValid) {
                    val leftArtist = cleanExtractedArtistChunk(left)
                    val rightTitle = cleanExtractedTitleChunk(right)
                    // Avoid splitting when the left side is clearly a song subtitle on a known solo channel
                    // unless it matches the channel artist or the channel is an umbrella label.
                    val leftMatchesChannel = directChannelAlias != null &&
                        canonicalArtistKey(leftArtist) == canonicalArtistKey(directChannelAlias)
                    val shouldUseSplit = isUmbrella ||
                        leftMatchesChannel ||
                        directChannelAlias == null ||
                        !cleanedChannel.equals(right, ignoreCase = true)
                    if (shouldUseSplit && leftArtist.isNotBlank() && rightTitle.isNotBlank()) {
                        extractedArtist = leftArtist
                        extractedTitle = rightTitle
                        extractedFromTitle = true
                    }
                }
            }
        }

        // Step C: reconcile extracted title/artist with channel alias
        val finalTitle = if (extractedFromTitle && extractedTitle.isNotBlank()) {
            extractedTitle
        } else {
            cleanExtractedTitleChunk(workingTitle)
                .ifBlank { rawTitle }
        }

        val finalArtist = when {
            extractedFromTitle && extractedArtist.isNotBlank() -> {
                // If extracted artist is itself an alias (e.g. "BANGTANTV"), resolve it cleanly
                normalizeArtistName(extractedArtist).ifBlank { extractedArtist }
            }
            directChannelAlias != null -> directChannelAlias
            !isUmbrella && cleanedChannel.isNotBlank() -> cleanedChannel
            cleanedChannel.isNotBlank() -> cleanedChannel
            else -> rawChannel.ifBlank { "YouTube Music" }
        }

        val primary = primaryArtistName(finalArtist).ifBlank { finalArtist }
        val wasRemapped = !finalArtist.equals(rawChannel, ignoreCase = true)

        return NormalizedTrackCredit(
            title = finalTitle,
            artist = finalArtist,
            primaryArtist = primary,
            primaryArtistKey = canonicalArtistKey(primary),
            featuredArtists = featured,
            versionTag = versionTag,
            wasChannelRemapped = wasRemapped,
            wasLabelExtracted = isUmbrella && extractedFromTitle,
            originalChannel = rawChannel,
            originalTitle = rawTitle,
        )
    }

    private fun resolveArtistNameInternal(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""

        // 1. Direct alias match first (handles `BANGTANTV`, `dlwlrma`, `TaylorSwiftVEVO`, `방탄소년단`, etc.)
        lookupDirectChannelAlias(trimmed)?.let { return it }

        // 2. Strip `- Topic`, `VEVO`, `Official` tails
        var cleaned = trimmed
            .replace(topicSuffixRx, "")
            .replace(Regex("""(?i)\s*\(official(?:\s*artist)?(?:\s*channel)?\)\s*$"""), "")
            .replace(channelTailNoiseRx, "")
            .trim()

        // 3. Re-check alias table after tail stripping
        lookupDirectChannelAlias(cleaned)?.let { return it }

        // 4. Strip bilingual duplicate suffix in artist labels: `BTS (방탄소년단)` -> `BTS`, `IVE 아이브` -> `IVE`
        bilingualLatinPlusNonLatinParenRx.find(cleaned)?.let { m ->
            val latin = m.groupValues[1].trim()
            if (latin.length >= 2) {
                cleaned = lookupDirectChannelAlias(latin) ?: latin
            }
        }
        bilingualLatinSpaceNonLatinRx.find(cleaned)?.let { m ->
            val latin = m.groupValues[1].trim()
            if (latin.length >= 2) {
                cleaned = lookupDirectChannelAlias(latin) ?: latin
            }
        }

        // 5. Auto-split CamelCase VEVO channel handles not in the static table
        //    e.g. `FreyaSkyeVEVO` -> `Freya Skye`, `VincenzoCantielloVEVO` -> `Vincenzo Cantiello`
        if (vevoSuffixRx.containsMatchIn(trimmed)) {
            val base = trimmed.replace(vevoSuffixRx, "").trim()
            lookupDirectChannelAlias(base)?.let { return it }
            if (base.isNotBlank() && !base.contains(' ')) {
                val split = base.replace(camelSplitRx, " ").trim()
                if (split.length >= 2) {
                    return lookupDirectChannelAlias(split) ?: split
                }
            }
            if (base.isNotBlank()) return base
        }

        // 6. Collapse repeated whitespace
        cleaned = cleaned.replace(Regex("""\s+"""), " ").trim()
        return cleaned.ifBlank { trimmed }
    }

    private fun lookupDirectChannelAlias(raw: String): String? {
        if (raw.isBlank()) return null
        val exactLower = raw.trim().lowercase(Locale.US)
        DIRECT_CHANNEL_ALIASES[exactLower]?.let { return it }

        val key = normalizeChannelKey(raw)
        if (key.isBlank()) return null
        DIRECT_CHANNEL_ALIASES[key]?.let { return it }

        // Also try stripping trailing "official", "tv", "music", "channel", "vevo" from compact key
        val trimmedKey = key
            .removeSuffix("officialyoutubechannel")
            .removeSuffix("officialchannel")
            .removeSuffix("officialmusic")
            .removeSuffix("officialvevo")
            .removeSuffix("official")
            .removeSuffix("vevo")
            .removeSuffix("topic")
            .removeSuffix("channel")
            .trim()
        if (trimmedKey.isNotBlank() && trimmedKey != key) {
            DIRECT_CHANNEL_ALIASES[trimmedKey]?.let { return it }
        }
        return null
    }

    private fun normalizeChannelKey(raw: String): String {
        val stripped = raw
            .replace(topicSuffixRx, "")
            .replace(Regex("""(?i)\b(?:official|vevo|channel)\b"""), "")
        return asciiFold(stripped)
            .lowercase(Locale.US)
            .replace(Regex("""[^\p{L}\p{N}]"""), "")
            .trim()
    }

    private fun cleanExtractedArtistChunk(rawArtist: String): String {
        var chunk = rawArtist
            .replace(leadingBracketPrefixRx, "")
            .replace(Regex("""^\s*[-–—|•:]+\s*"""), "")
            .replace(Regex("""\s*[-–—|•:]+\s*$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()

        if (chunk.isBlank()) return ""

        // Strip trailing channel/series words sometimes attached before artist: e.g. "[STATION] TAEYEON"
        chunk = chunk
            .replace(Regex("""(?i)^(?:official\s*)?(?:m/?v|mv|teaser|live|clip)\s*[:|\-–—]?\s*"""), "")
            .trim()

        // Check direct alias before bilingual splitting
        lookupDirectChannelAlias(chunk)?.let { return it }

        // Handle multi-artist separators cleanly: normalize each collaborator
        val sepRx = Regex("""\s*(?:,|&|\bwith\b|\bX\b|\bx\b)\s*""")
        if (sepRx.containsMatchIn(chunk) && !chunk.equals("Ben&Ben", ignoreCase = true) &&
            !chunk.equals("Simon & Garfunkel", ignoreCase = true) &&
            !chunk.equals("Above & Beyond", ignoreCase = true) &&
            !chunk.equals("Hall & Oates", ignoreCase = true) &&
            !chunk.equals("Mumford & Sons", ignoreCase = true) &&
            !chunk.equals("Florence + The Machine", ignoreCase = true) &&
            !chunk.equals("King & Prince", ignoreCase = true) &&
            !chunk.equals("Tegan and Sara", ignoreCase = true) &&
            !chunk.equals("Earth, Wind & Fire", ignoreCase = true) &&
            !chunk.equals("Tyler, The Creator", ignoreCase = true)
        ) {
            val parts = chunk.split(sepRx).mapNotNull { part ->
                val p = resolveArtistNameInternal(part)
                p.takeIf { it.isNotBlank() }
            }.distinctBy { canonicalArtistKey(it) }
            if (parts.isNotEmpty()) return parts.joinToString(", ")
        }

        return resolveArtistNameInternal(chunk)
    }

    private fun cleanExtractedTitleChunk(rawTitle: String): String {
        var title = rawTitle
            .replace(leadingBracketPrefixRx, "")
            .replace(noiseBracketRx, " ")
            .replace(trailingBroadcastNoiseRx, "")
            .replace(trailingEurovisionYearCountryRx, "")
            .replace(trailingUnbracketedMvRx, "")
            .replace(Regex("""^\s*['‘’"“”《「『]\s*"""), "")
            .replace(Regex("""\s*['‘’"“”》」』]\s*$"""), "")
            .replace(Regex("""\s*[-–—|]\s*$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()

        // Strip trailing country-only Eurovision tag like `(Italy)` when it follows a clean title
        title = title.replace(
            Regex("""(?i)\s*\((?:italy|france|spain|armenia|georgia|poland|netherlands|ukraine|sweden|norway|finland|switzerland|austria|germany|united\s*kingdom|uk|ireland|portugal|greece|cyprus|malta|albania|serbia|croatia|estonia|latvia|lithuania|belgium|denmark|iceland|australia|israel|azerbaijan|moldova|romania|bulgaria|czechia|slovenia|north\s*macedonia|montenegro|san\s*marino|kazakhstan|belarus|russia)\)\s*$"""),
            ""
        ).trim()

        // Clean redundant Hangul/CJK duplicate parenthetical on English track title: `Blueming(블루밍)` -> `Blueming`
        bilingualLatinPlusNonLatinParenRx.find(title)?.let { m ->
            val latin = m.groupValues[1].trim()
            if (latin.length >= 2) {
                title = latin
            }
        }

        return title.replace(Regex("""\s+"""), " ").trim()
    }

    private fun extractFeaturedArtists(text: String): List<String> {
        val found = mutableListOf<String>()
        featExtractRx.findAll(text).forEach { m ->
            val rawList = m.groupValues[1]
            rawList.split(Regex("""\s*(?:,|&|\band\b)\s*""", RegexOption.IGNORE_CASE))
                .map { resolveArtistNameInternal(it) }
                .filter { it.isNotBlank() && it.length <= 48 }
                .forEach { feat ->
                    if (found.none { canonicalArtistKey(it) == canonicalArtistKey(feat) }) {
                        found += feat
                    }
                }
        }
        return found
    }

    private fun detectVersionTag(rawTitle: String, rawChannel: String): String {
        val combined = "$rawTitle $rawChannel"
        for ((rx, label) in versionTagMatchers) {
            if (rx.containsMatchIn(combined)) return label
        }
        return ""
    }

    private fun isNoiseSegment(segment: String): Boolean {
        val lower = segment.lowercase(Locale.US).trim()
        return lower == "official video" ||
            lower == "official music video" ||
            lower == "official audio" ||
            lower == "official mv" ||
            lower == "official lyric video" ||
            lower == "lyric video" ||
            lower == "lyrics" ||
            lower == "audio" ||
            lower == "mv" ||
            lower == "m/v" ||
            lower == "hd" ||
            lower == "4k" ||
            lower == "full version" ||
            lower == "live"
    }

    private fun asciiFold(input: String): String {
        if (input.isEmpty()) return ""
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFKD)
        return buildString(decomposed.length) {
            for (ch in decomposed) {
                val type = Character.getType(ch)
                if (type != Character.NON_SPACING_MARK.toInt() &&
                    type != Character.ENCLOSING_MARK.toInt() &&
                    type != Character.COMBINING_SPACING_MARK.toInt()
                ) {
                    append(ch)
                }
            }
        }
    }
}
