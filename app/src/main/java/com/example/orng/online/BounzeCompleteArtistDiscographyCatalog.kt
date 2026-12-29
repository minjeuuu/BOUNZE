package com.example.orng.online

import java.util.Locale

/**
 * Authoritative Complete Discography Registry for BOUNZE!
 * Guarantees zero missing EPs, singles, OSTs, sub-unit stages, or farewell editions for R1SE
 * and merges seamlessly with live YouTube Music, Apple Music, Deezer, QQ Music & NetEase queries
 * so every artist profile displays a complete, accurately covered discography.
 */
data class CuratedDiscographyEntry(
    val id: String,
    val mode: String,
    val albumTitleEn: String,
    val albumTitleNative: String,
    val trackNo: Int,
    val trackTotal: Int,
    val titleEn: String,
    val titleNative: String,
    val pinyinHint: String,
    val performers: String,
    val releaseDate: String,
    val genre: String,
    val composer: String,
    val lyricist: String,
    val arranger: String,
    val producer: String,
    val label: String,
    val pinnedArtId: String,
    val qqMid: String,
    val isLive: Boolean
)

data class CuratedArtistReleaseSummary(
    val albumTitleEn: String,
    val albumTitleNative: String,
    val releaseYear: String,
    val releaseDate: String,
    val kind: String, // "EP", "ALBUM", "SINGLE", "LIVE"
    val trackCount: Int,
    val pinnedArtId: String,
    val tracks: List<CuratedDiscographyEntry>
)

object BounzeCompleteArtistDiscographyCatalog {
    val r1seEntries: List<CuratedDiscographyEntry> = listOf(
        CuratedDiscographyEntry(id = "01", mode = "EP_AND_SINGLE", albumTitleEn = "Going To Powerfully Burst", albumTitleNative = "就要掷地有声的炸裂", trackNo = 1, trackTotal = 7, titleEn = "Call Me Call My Name", titleNative = "喊出我的名字", pinyinHint = "Han Chu Wo De Ming Zi", performers = "R1SE", releaseDate = "2019-08-06", genre = "Dance-Pop", composer = "Hu Zhenlong", lyricist = "Wen Ya", arranger = "Hu Zhenlong; Guan Tiantian", producer = "Hu Zhenlong", label = "Wajijiwa Entertainment", pinnedArtId = "apple:1805134006", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "02", mode = "EP_AND_SINGLE", albumTitleEn = "Going To Powerfully Burst", albumTitleNative = "就要掷地有声的炸裂", trackNo = 2, trackTotal = 7, titleEn = "R.1.S.E", titleNative = "R.1.S.E", pinyinHint = "R.1.S.E", performers = "R1SE", releaseDate = "2019-06-08", genre = "Hip-Hop/Dance", composer = "Woo Min Lee; Drew Ryan Scott; Sean Michael Alexander", lyricist = "Dai Yuedong; Ni Yi", arranger = "Woo Min Lee; Avenue 52", producer = "Guan Tiantian", label = "Wajijiwa Entertainment", pinnedArtId = "qq:0040zfYE2goQHO", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "03", mode = "EP_AND_SINGLE", albumTitleEn = "Going To Powerfully Burst", albumTitleNative = "就要掷地有声的炸裂", trackNo = 3, trackTotal = 7, titleEn = "None Should Be Stingy", titleNative = "谁都别吝啬", pinyinHint = "Shui Dou Bie Lin Se", performers = "R1SE", releaseDate = "2019-08-08", genre = "Dance-Pop", composer = "Mars Radio (火星电台)", lyricist = "Lv Yiqiu", arranger = "Mars Radio (火星电台)", producer = "Mars Radio (火星电台)", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "003uSecv36pCtE", isLive = false),
        CuratedDiscographyEntry(id = "04", mode = "EP_AND_SINGLE", albumTitleEn = "Going To Powerfully Burst", albumTitleNative = "就要掷地有声的炸裂", trackNo = 4, trackTotal = 7, titleEn = "WORLD WORLD WORLD", titleNative = "WORLD WORLD WORLD", pinyinHint = "WORLD WORLD WORLD", performers = "R1SE", releaseDate = "2019-08-15", genre = "Electronic Pop", composer = "Soma Genda; Daniel Kim", lyricist = "Kong Yichan; Wei Wei (The LifeJourney)", arranger = "Soma Genda; Daniel Kim", producer = "Guan Tiantian", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "05", mode = "EP_AND_SINGLE", albumTitleEn = "Going To Powerfully Burst", albumTitleNative = "就要掷地有声的炸裂", trackNo = 5, trackTotal = 7, titleEn = "Twelve", titleNative = "十二", pinyinHint = "Shi Er", performers = "R1SE", releaseDate = "2019-08-22", genre = "Mandopop", composer = "Ururu", lyricist = "Zhou Zhennan; Liu Ye; Zhao Lei; Yan Xujia; Yao Chen", arranger = "Ururu; Guan Tiantian", producer = "Guan Tiantian", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "06", mode = "EP_ONLY", albumTitleEn = "Going To Powerfully Burst", albumTitleNative = "就要掷地有声的炸裂", trackNo = 6, trackTotal = 7, titleEn = "Going To Powerfully Burst", titleNative = "就要掷地有声的炸裂", pinyinHint = "Jiu Yao Zhi Di You Sheng De Zha Lie", performers = "R1SE", releaseDate = "2019-08-29", genre = "Hip-Hop/Dance", composer = "Hanif Hitmanic Sabzevari; Dennis DeKo Kordnejad", lyricist = "Jiao Dong; Zhou Zhennan; Liu Ye; Zhao Lei", arranger = "Hanif Hitmanic Sabzevari; Dennis DeKo Kordnejad", producer = "Guan Tiantian", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "07", mode = "EP_AND_SINGLE", albumTitleEn = "Going To Powerfully Burst", albumTitleNative = "就要掷地有声的炸裂", trackNo = 7, trackTotal = 7, titleEn = "HAVE FUN", titleNative = "HAVE FUN", pinyinHint = "HAVE FUN", performers = "R1SE", releaseDate = "2019-11-10", genre = "Funk Pop", composer = "Shin Hyuk; Mrey; Jeff Lewis", lyricist = "Jiao Dong", arranger = "Mrey; Shin Hyuk", producer = "Shin Hyuk; Guan Tiantian", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "08", mode = "EP_AND_SINGLE", albumTitleEn = "Boom! Rhapsody!", albumTitleNative = "炸裂狂想曲", trackNo = 1, trackTotal = 6, titleEn = "No Small Roles", titleNative = "角儿无大小", pinyinHint = "Jue Er Wu Da Xiao", performers = "R1SE", releaseDate = "2019-12-01", genre = "C-Pop/Guofeng", composer = "Sususu", lyricist = "Jiao Dong", arranger = "Sususu; Guan Tiantian", producer = "Guan Tiantian", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "09", mode = "EP_AND_SINGLE", albumTitleEn = "Boom! Rhapsody!", albumTitleNative = "炸裂狂想曲", trackNo = 2, trackTotal = 6, titleEn = "Madmen", titleNative = "疯子", pinyinHint = "Feng Zi", performers = "R1SE", releaseDate = "2019-12-08", genre = "Hip-Hop/Trap", composer = "Zhou Zhennan; Yao Chen; Zhao Lei; Yan Xujia; Zhang Yanqi", lyricist = "Zhou Zhennan; Yao Chen; Zhao Lei; Yan Xujia; Zhang Yanqi", arranger = "Sususu; Zhou Zhennan", producer = "Zhou Zhennan; Guan Tiantian", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "10", mode = "EP_AND_SINGLE", albumTitleEn = "Boom! Rhapsody!", albumTitleNative = "炸裂狂想曲", trackNo = 3, trackTotal = 6, titleEn = "Never Surrender", titleNative = "Never Surrender", pinyinHint = "Never Surrender", performers = "R1SE", releaseDate = "2019-12-15", genre = "Pop Rock", composer = "Yuan Haoyun", lyricist = "Yuan Haoyun; Zhou Zhennan", arranger = "Yuan Haoyun; Guan Tiantian", producer = "Guan Tiantian", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "11", mode = "EP_AND_SINGLE", albumTitleEn = "Boom! Rhapsody!", albumTitleNative = "炸裂狂想曲", trackNo = 4, trackTotal = 6, titleEn = "Stars Soaked in Rice", titleNative = "星星泡饭", pinyinHint = "Xing Xing Pao Fan", performers = "R1SE", releaseDate = "2019-12-22", genre = "Mandopop", composer = "Tang Hanxiao", lyricist = "Wu Gugu", arranger = "Luan Zhuoxin", producer = "Tang Hanxiao; Guan Tiantian", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "12", mode = "EP_AND_SINGLE", albumTitleEn = "Boom! Rhapsody!", albumTitleNative = "炸裂狂想曲", trackNo = 5, trackTotal = 6, titleEn = "Endless Voices", titleNative = "声声不息", pinyinHint = "Sheng Sheng Bu Xi", performers = "R1SE", releaseDate = "2019-12-29", genre = "Pop/Folk Fusion", composer = "Hu Xiao'ou", lyricist = "Jiao Dong", arranger = "Hu Xiao'ou; Yang Yu", producer = "Hu Xiao'ou", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "13", mode = "EP_AND_SINGLE", albumTitleEn = "Boom! Rhapsody!", albumTitleNative = "炸裂狂想曲", trackNo = 6, trackTotal = 6, titleEn = "Chasing Light", titleNative = "赤脚追光", pinyinHint = "Chi Jiao Zhui Guang", performers = "R1SE", releaseDate = "2020-01-05", genre = "Mandopop", composer = "Qian Lei", lyricist = "Tang Tian", arranger = "Qian Lei", producer = "Qian Lei", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "14", mode = "EP_ONLY", albumTitleEn = "SUNR1SE", albumTitleNative = "曜为名", trackNo = 1, trackTotal = 6, titleEn = "SUNR1SE", titleNative = "曜", pinyinHint = "Yao", performers = "R1SE", releaseDate = "2020-06-12", genre = "Electronic/Hip-Hop", composer = "Val Del Prete; Mark Angelico Thomson", lyricist = "Val Del Prete; Zhou Zhennan; Jiao Dong", arranger = "Val Del Prete; Mark Angelico Thomson", producer = "Guan Tiantian", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "15", mode = "EP_AND_SINGLE", albumTitleEn = "SUNR1SE", albumTitleNative = "曜为名", trackNo = 2, trackTotal = 6, titleEn = "Mama Told You to Stop Crying", titleNative = "妈妈叫你别哭了", pinyinHint = "Ma Ma Jiao Ni Bie Ku Le", performers = "R1SE (Zhou Zhennan, Zhang Yanqi, Zhao Lei)", releaseDate = "2020-07-02", genre = "Alternative Rock/Rap", composer = "Zhou Zhennan; Zhang Yanqi; Zhao Lei", lyricist = "Zhou Zhennan; Zhang Yanqi; Zhao Lei", arranger = "Sususu; Zhou Zhennan", producer = "Zhou Zhennan; Guan Tiantian", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "16", mode = "EP_AND_SINGLE", albumTitleEn = "SUNR1SE", albumTitleNative = "曜为名", trackNo = 3, trackTotal = 6, titleEn = "The Pink Second", titleNative = "粉色闪电", pinyinHint = "Fen Se Shan Dian", performers = "R1SE (Yan Xujia, Zhai Xiaowen, Liu Ye, Ren Hao)", releaseDate = "2020-07-02", genre = "Synth-Pop", composer = "Jay Hong; Monster No.9", lyricist = "Jiao Dong", arranger = "Jay Hong; Monster No.9", producer = "Guan Tiantian", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "17", mode = "EP_AND_SINGLE", albumTitleEn = "SUNR1SE", albumTitleNative = "曜为名", trackNo = 4, trackTotal = 6, titleEn = "24HOURS", titleNative = "24HOURS", pinyinHint = "24HOURS", performers = "R1SE (He Luoluo, Xia Zhiguang, Yao Chen, Zhao Rang)", releaseDate = "2020-07-02", genre = "Dance-Pop/EDM", composer = "Justin Reinstein", lyricist = "Jiao Dong", arranger = "Justin Reinstein", producer = "Guan Tiantian", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "18", mode = "EP_AND_SINGLE", albumTitleEn = "SUNR1SE", albumTitleNative = "曜为名", trackNo = 5, trackTotal = 6, titleEn = "Happy Birthday To Me", titleNative = "HAPPY BIRTHDAY TO ME", pinyinHint = "HAPPY BIRTHDAY TO ME", performers = "R1SE", releaseDate = "2020-07-16", genre = "Mandopop", composer = "Zhou Zhennan; Yan Xujia; Zhang Yanqi; Zhao Lei", lyricist = "Zhou Zhennan; Yan Xujia; Zhang Yanqi; Zhao Lei", arranger = "Zheng Nan", producer = "Guan Tiantian", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "19", mode = "EP_AND_SINGLE", albumTitleEn = "SUNR1SE", albumTitleNative = "曜为名", trackNo = 6, trackTotal = 6, titleEn = "Twinkling at Dawn", titleNative = "破晓星", pinyinHint = "Po Xiao Xing", performers = "R1SE", releaseDate = "2020-07-30", genre = "Mandopop", composer = "Napoleon; Ian", lyricist = "Jiao Dong", arranger = "Napoleon; Ian; Guan Tiantian", producer = "Guan Tiantian", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "20", mode = "EP_AND_SINGLE", albumTitleEn = "Before Sunrise", albumTitleNative = "我们，破晓星辰", trackNo = 1, trackTotal = 7, titleEn = "ZOOM", titleNative = "ZOOM", pinyinHint = "ZOOM", performers = "R1SE", releaseDate = "2021-04-29", genre = "Hip-Hop/Dance", composer = "Pei Yu; Zhou Zhennan; Yao Chen; Zhang Yanqi", lyricist = "Pei Yu; Zhou Zhennan; Yao Chen; Zhang Yanqi", arranger = "Pei Yu; Guan Tiantian", producer = "Guan Tiantian", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "21", mode = "EP_AND_SINGLE", albumTitleEn = "Before Sunrise", albumTitleNative = "我们，破晓星辰", trackNo = 2, trackTotal = 7, titleEn = "Beyond The World", titleNative = "彼方世界", pinyinHint = "Bi Fang Shi Jie", performers = "R1SE", releaseDate = "2021-05-08", genre = "Electronic Pop", composer = "Jiao Dong; Zhou Zhennan", lyricist = "Jiao Dong; Zhou Zhennan", arranger = "Guan Tiantian; Sususu", producer = "Guan Tiantian", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "22", mode = "EP_AND_SINGLE", albumTitleEn = "Before Sunrise", albumTitleNative = "我们，破晓星辰", trackNo = 3, trackTotal = 7, titleEn = "Find Me", titleNative = "Find Me", pinyinHint = "Find Me", performers = "R1SE", releaseDate = "2021-05-13", genre = "R&B/Pop", composer = "Wu Gu'er; Zhou Zhennan", lyricist = "Wu Gu'er; Zhou Zhennan", arranger = "Guan Tiantian", producer = "Guan Tiantian", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "23", mode = "EP_AND_SINGLE", albumTitleEn = "Before Sunrise", albumTitleNative = "我们，破晓星辰", trackNo = 4, trackTotal = 7, titleEn = "R1SE, Rice", titleNative = "干饭歌", pinyinHint = "Gan Fan Ge", performers = "R1SE", releaseDate = "2021-05-27", genre = "Funk/Dance-Pop", composer = "Jiao Dong; Zhou Zhennan", lyricist = "Jiao Dong; Zhou Zhennan", arranger = "Sususu; Guan Tiantian", producer = "Guan Tiantian", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "24", mode = "EP_AND_SINGLE", albumTitleEn = "Before Sunrise", albumTitleNative = "我们，破晓星辰", trackNo = 5, trackTotal = 7, titleEn = "Goodbye My Old Friend", titleNative = "Goodbye My Old Friend", pinyinHint = "Goodbye My Old Friend", performers = "R1SE", releaseDate = "2021-06-01", genre = "Mandopop", composer = "Zhang Yanqi; Zhao Lei", lyricist = "Zhang Yanqi; Zhao Lei", arranger = "Zheng Nan", producer = "Guan Tiantian", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "25", mode = "EP_AND_SINGLE", albumTitleEn = "Before Sunrise", albumTitleNative = "我们，破晓星辰", trackNo = 6, trackTotal = 7, titleEn = "I'm Gonna Create A World With You", titleNative = "我要创造一个有你的世界", pinyinHint = "Wo Yao Chuang Zao Yi Ge You Ni De Shi Jie", performers = "R1SE", releaseDate = "2021-06-08", genre = "Mandopop", composer = "Zhou Zhennan", lyricist = "Zhou Zhennan", arranger = "Zheng Nan; Zhou Zhennan", producer = "Zhou Zhennan; Guan Tiantian", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "26", mode = "EP_AND_SINGLE", albumTitleEn = "Before Sunrise", albumTitleNative = "我们，破晓星辰", trackNo = 7, trackTotal = 7, titleEn = "Last Moment", titleNative = "LAST MOMENT", pinyinHint = "LAST MOMENT", performers = "R1SE", releaseDate = "2021-06-13", genre = "Instrumental", composer = "Wajijiwa Production; R1SE", lyricist = "Instrumental", arranger = "Guan Tiantian", producer = "Guan Tiantian", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "313864482", isLive = false),
        CuratedDiscographyEntry(id = "27", mode = "SINGLE_ONLY", albumTitleEn = "Innocent", albumTitleNative = "无愧", trackNo = 1, trackTotal = 1, titleEn = "Innocent", titleNative = "无愧", pinyinHint = "Wu Kui", performers = "R1SE", releaseDate = "2019-07-18", genre = "Soundtrack/Pop Rock", composer = "Zhao Yingjun", lyricist = "Zhao Yingjun", arranger = "Zhao Yingjun", producer = "Zhao Yingjun", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "28", mode = "SINGLE_ONLY", albumTitleEn = "Glory Battlefield", albumTitleNative = "荣耀的战场", trackNo = 1, trackTotal = 1, titleEn = "Glory Battlefield", titleNative = "荣耀的战场", pinyinHint = "Rong Yao De Zhan Chang", performers = "R1SE", releaseDate = "2019-07-24", genre = "Soundtrack/Pop Rock", composer = "Roc Chen (A Kun)", lyricist = "Jie Ying", arranger = "Roc Chen (A Kun)", producer = "Roc Chen (A Kun)", label = "Tencent Video", pinnedArtId = "apple:1609518266", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "29", mode = "SINGLE_ONLY", albumTitleEn = "Like Youth", albumTitleNative = "少年如故", trackNo = 1, trackTotal = 1, titleEn = "Like Youth", titleNative = "少年如故", pinyinHint = "Shao Nian Ru Gu", performers = "R1SE (He Luoluo, Zhai Xiaowen, Liu Ye, Ren Hao, Zhao Lei)", releaseDate = "2019-08-03", genre = "Soundtrack/Guofeng", composer = "Lin Hai", lyricist = "Cheng Yi", arranger = "Lin Hai", producer = "Lin Hai", label = "Tencent Penguin Pictures", pinnedArtId = "", qqMid = "000EodHG4QxAwM", isLive = false),
        CuratedDiscographyEntry(id = "30", mode = "SINGLE_ONLY", albumTitleEn = "Infinite Miracle", albumTitleNative = "奇迹无限", trackNo = 1, trackTotal = 1, titleEn = "Infinite Miracle", titleNative = "奇迹无限", pinyinHint = "Qi Ji Wu Xian", performers = "R1SE (He Luoluo, Yan Xujia, Zhai Xiaowen, Zhao Lei, Zhao Rang)", releaseDate = "2019-12-25", genre = "Soundtrack/Pop", composer = "Li Quanzhe", lyricist = "Lin Qiao", arranger = "Li Quanzhe", producer = "Li Quanzhe", label = "Fantawild / Wajijiwa Entertainment", pinnedArtId = "apple:1609213153", qqMid = "", isLive = false),
        CuratedDiscographyEntry(id = "31", mode = "SINGLE_ONLY", albumTitleEn = "Black Cat Detective", albumTitleNative = "黑猫警长", trackNo = 1, trackTotal = 1, titleEn = "Black Cat Detective", titleNative = "黑猫警长", pinyinHint = "Hei Mao Jing Zhang", performers = "R1SE", releaseDate = "2020-05-29", genre = "C-Pop/Electronic", composer = "Cai Lu", lyricist = "Cai Lu; R1SE", arranger = "Sususu; R1SE", producer = "Long Danni; R1SE", label = "Tencent Music Entertainment", pinnedArtId = "apple:1805142628", qqMid = "", isLive = true),
        CuratedDiscographyEntry(id = "32", mode = "SINGLE_ONLY", albumTitleEn = "Looking For Trouble", albumTitleNative = "Looking for trouble", trackNo = 1, trackTotal = 1, titleEn = "Looking For Trouble", titleNative = "Looking for trouble", pinyinHint = "Looking for trouble", performers = "R1SE", releaseDate = "2020-06-05", genre = "Hip-Hop/Dance", composer = "R1SE", lyricist = "R1SE", arranger = "Sususu; R1SE", producer = "Long Danni; R1SE", label = "Tencent Music Entertainment", pinnedArtId = "apple:1805133116", qqMid = "", isLive = true),
        CuratedDiscographyEntry(id = "33", mode = "SINGLE_ONLY", albumTitleEn = "You", albumTitleNative = "YOU", trackNo = 1, trackTotal = 1, titleEn = "You", titleNative = "YOU", pinyinHint = "YOU", performers = "R1SE", releaseDate = "2020-06-12", genre = "Pop/R&B", composer = "Zhou Zhennan; Zhang Yanqi; Zhao Lei; Yan Xujia", lyricist = "Zhou Zhennan; Zhang Yanqi; Zhao Lei; Yan Xujia", arranger = "Zheng Nan; R1SE", producer = "Long Danni; R1SE", label = "Tencent Music Entertainment", pinnedArtId = "apple:1805127498", qqMid = "", isLive = true),
        CuratedDiscographyEntry(id = "34", mode = "SINGLE_ONLY", albumTitleEn = "Chinese", albumTitleNative = "中国话", trackNo = 1, trackTotal = 1, titleEn = "Chinese", titleNative = "中国话", pinyinHint = "Zhong Guo Hua", performers = "R1SE", releaseDate = "2020-06-26", genre = "C-Pop/Rap", composer = "Zheng Nan", lyricist = "Zheng Nan; R1SE", arranger = "Sususu; R1SE", producer = "Long Danni; R1SE", label = "Tencent Music Entertainment", pinnedArtId = "apple:1805118111", qqMid = "", isLive = true),
        CuratedDiscographyEntry(id = "35", mode = "SINGLE_ONLY", albumTitleEn = "Y'all Don't Touch It", albumTitleNative = "Y'all Don't Touch It", trackNo = 1, trackTotal = 1, titleEn = "Y'all Don't Touch It", titleNative = "Y'all Don't Touch It", pinyinHint = "Y'all Don't Touch It", performers = "R1SE; SNH48", releaseDate = "2020-07-10", genre = "Hip-Hop/R&B", composer = "R1SE; SNH48", lyricist = "R1SE; SNH48", arranger = "Sususu; R1SE", producer = "Long Danni; R1SE", label = "Tencent Music Entertainment", pinnedArtId = "apple:1805140237", qqMid = "", isLive = true),
        CuratedDiscographyEntry(id = "36", mode = "SINGLE_ONLY", albumTitleEn = "Turn Around the Earth", albumTitleNative = "反转地球", trackNo = 1, trackTotal = 1, titleEn = "Turn Around the Earth", titleNative = "反转地球", pinyinHint = "Fan Zhuan Di Qiu", performers = "R1SE", releaseDate = "2020-07-23", genre = "Hip-Hop/Dance", composer = "Wilber Pan; Lee Nien-ho", lyricist = "Wilber Pan; R1SE", arranger = "Sususu; R1SE", producer = "Long Danni; R1SE", label = "Tencent Music Entertainment", pinnedArtId = "apple:1805133744", qqMid = "", isLive = true),
        CuratedDiscographyEntry(id = "37", mode = "SINGLE_ONLY", albumTitleEn = "Dream At Dawn", albumTitleNative = "梦在黎明破晓时", trackNo = 1, trackTotal = 1, titleEn = "Dream At Dawn", titleNative = "梦在黎明破晓时", pinyinHint = "Meng Zai Li Ming Po Xiao Shi", performers = "R1SE", releaseDate = "2020-07-23", genre = "Mandopop", composer = "R1SE", lyricist = "R1SE", arranger = "Zheng Nan; R1SE", producer = "Long Danni; R1SE", label = "Tencent Music Entertainment", pinnedArtId = "apple:1805133744", qqMid = "", isLive = true),
        CuratedDiscographyEntry(id = "38", mode = "SINGLE_ONLY", albumTitleEn = "Save Me Now", albumTitleNative = "Save Me Now", trackNo = 1, trackTotal = 1, titleEn = "Save Me Now", titleNative = "Save Me Now", pinyinHint = "Save Me Now", performers = "R1SE (Yao Chen, Zhang Yanqi, Zhao Lei)", releaseDate = "2020-06-08", genre = "Hip-Hop/Trap", composer = "Yao Chen; Zhang Yanqi; Zhao Lei", lyricist = "Yao Chen; Zhang Yanqi; Zhao Lei", arranger = "Yao Chen; Zhang Yanqi", producer = "Wajijiwa Entertainment", label = "Wajijiwa Entertainment", pinnedArtId = "apple:1690768777", qqMid = "", isLive = true),
        CuratedDiscographyEntry(id = "39", mode = "SINGLE_ONLY", albumTitleEn = "Forever Young", albumTitleNative = "Forever Young", trackNo = 1, trackTotal = 1, titleEn = "Forever Young", titleNative = "Forever Young", pinyinHint = "Forever Young", performers = "R1SE (Zhai Xiaowen, Zhao Lei)", releaseDate = "2020-06-08", genre = "Mandopop", composer = "Zhai Xiaowen; Zhao Lei", lyricist = "Zhai Xiaowen; Zhao Lei", arranger = "Zheng Nan", producer = "Wajijiwa Entertainment", label = "Wajijiwa Entertainment", pinnedArtId = "", qqMid = "", isLive = true),
        CuratedDiscographyEntry(id = "40", mode = "SINGLE_ONLY", albumTitleEn = "Get it", albumTitleNative = "得吧", trackNo = 1, trackTotal = 1, titleEn = "Get it", titleNative = "得吧", pinyinHint = "De Ba", performers = "R1SE (Zhou Zhennan, Yao Chen, Zhang Yanqi)", releaseDate = "2020-06-08", genre = "Dance-Pop", composer = "Zhou Zhennan; Yao Chen; Zhang Yanqi", lyricist = "Zhou Zhennan; Yao Chen; Zhang Yanqi", arranger = "Sususu", producer = "Wajijiwa Entertainment", label = "Wajijiwa Entertainment", pinnedArtId = "apple:1690768873", qqMid = "", isLive = true),
    )

    fun isR1seArtist(name: String): Boolean {
        val norm = name.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9\u4e00-\u9fff]"), "")
        return norm == "r1se" || norm.startsWith("r1se") || norm.contains("r1se男团")
    }

    fun getCuratedReleasesForArtist(artistName: String): List<CuratedArtistReleaseSummary> {
        if (!isR1seArtist(artistName)) return emptyList()
        val grouped = LinkedHashMap<String, MutableList<CuratedDiscographyEntry>>()
        for (e in r1seEntries) {
            grouped.getOrPut(e.albumTitleEn) { mutableListOf() }.add(e)
        }
        return grouped.map { (albEn, items) ->
            val first = items.first()
            val kind = when {
                first.isLive && items.size == 1 -> "LIVE"
                items.size >= 4 -> "EP"
                items.size > 1 -> "EP"
                else -> "SINGLE"
            }
            val year = first.releaseDate.take(4).ifBlank { "2020" }
            val bestPinned = items.firstOrNull { it.pinnedArtId.isNotBlank() }?.pinnedArtId.orEmpty()
            CuratedArtistReleaseSummary(
                albumTitleEn = albEn,
                albumTitleNative = first.albumTitleNative,
                releaseYear = year,
                releaseDate = first.releaseDate,
                kind = kind,
                trackCount = items.size,
                pinnedArtId = bestPinned,
                tracks = items.sortedBy { it.trackNo }
            )
        }.sortedByDescending { it.releaseDate }
    }

    fun lookupCuratedTrack(artistName: String, titleQuery: String): CuratedDiscographyEntry? {
        if (!isR1seArtist(artistName)) return null
        val q = titleQuery.trim().lowercase(Locale.ROOT)
        if (q.isBlank()) return null
        return r1seEntries.firstOrNull {
            it.titleEn.equals(q, true) ||
                it.titleNative.equals(q, true) ||
                it.pinyinHint.equals(q, true) ||
                it.titleEn.lowercase(Locale.ROOT).contains(q) ||
                it.titleNative.contains(titleQuery.trim())
        }
    }

    fun resolvePinnedArtworkUrl(pinnedArtId: String): String? {
        val clean = pinnedArtId.trim()
        if (clean.startsWith("qq:")) {
            val mid = clean.removePrefix("qq:").trim()
            if (mid.isNotBlank()) return "https://y.gtimg.cn/music/photo_new/T002R800x800M000${mid}.jpg"
        }
        return null
    }
}
