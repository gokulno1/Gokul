package com.example.model

import androidx.compose.ui.geometry.Rect

data class Language(
    val code: String,
    val name: String,
    val flagEmoji: String,
    val nativeName: String = ""
) {
    companion object {
        val AUTO = Language("auto", "Auto Detect", "🌐", "Auto")

        // Popular / Frequently Used Languages
        val ENGLISH = Language("en", "English", "🇺🇸", "English")
        val SPANISH = Language("es", "Spanish", "🇪🇸", "Español")
        val FRENCH = Language("fr", "French", "🇫🇷", "Français")
        val GERMAN = Language("de", "German", "🇩🇪", "Deutsch")
        val CHINESE_SIMPLIFIED = Language("zh-CN", "Chinese (Simplified)", "🇨🇳", "简体中文")
        val CHINESE_TRADITIONAL = Language("zh-TW", "Chinese (Traditional)", "🇹🇼", "繁體中文")
        val JAPANESE = Language("ja", "Japanese", "🇯🇵", "日本語")
        val KOREAN = Language("ko", "Korean", "🇰🇷", "한국어")
        val ITALIAN = Language("it", "Italian", "🇮🇹", "Italiano")
        val PORTUGUESE = Language("pt", "Portuguese", "🇧🇷", "Português")
        val RUSSIAN = Language("ru", "Russian", "🇷🇺", "Русский")
        val ARABIC = Language("ar", "Arabic", "🇸🇦", "العربية")
        val HINDI = Language("hi", "Hindi", "🇮🇳", "हिन्दी")
        val BENGALI = Language("bn", "Bengali", "🇧🇩", "বাংলা")
        val TELUGU = Language("te", "Telugu", "🇮🇳", "తెలుగు")
        val MARATHI = Language("mr", "Marathi", "🇮🇳", "मराठी")
        val TAMIL = Language("ta", "Tamil", "🇮🇳", "தமிழ்")
        val URDU = Language("ur", "Urdu", "🇵🇰", "اردو")
        val GUJARATI = Language("gu", "Gujarati", "🇮🇳", "ગુજરાતી")
        val KANNADA = Language("kn", "Kannada", "🇮🇳", "ಕನ್ನಡ")
        val MALAYALAM = Language("ml", "Malayalam", "🇮🇳", "മലയാളം")
        val PUNJABI = Language("pa", "Punjabi", "🇮🇳", "ਪੰਜਾਬੀ")
        val DUTCH = Language("nl", "Dutch", "🇳🇱", "Nederlands")
        val TURKISH = Language("tr", "Turkish", "🇹🇷", "Türkçe")
        val VIETNAMESE = Language("vi", "Vietnamese", "🇻🇳", "Tiếng Việt")
        val THAI = Language("th", "Thai", "🇹🇭", "ไทย")
        val INDONESIAN = Language("id", "Indonesian", "🇮🇩", "Bahasa Indonesia")
        val MALAY = Language("ms", "Malay", "🇲🇾", "Bahasa Melayu")
        val POLISH = Language("pl", "Polish", "🇵🇱", "Polski")
        val UKRAINIAN = Language("uk", "Ukrainian", "🇺🇦", "Українська")
        val PERSIAN = Language("fa", "Persian (Farsi)", "🇮🇷", "فارسی")
        val SWEDISH = Language("sv", "Swedish", "🇸🇪", "Svenska")
        val GREEK = Language("el", "Greek", "🇬🇷", "Ελληνικά")
        val HEBREW = Language("he", "Hebrew", "🇮🇱", "עברית")
        val CZECH = Language("cs", "Czech", "🇨🇿", "Čeština")
        val ROMANIAN = Language("ro", "Romanian", "🇷🇴", "Română")
        val HUNGARIAN = Language("hu", "Hungarian", "🇭🇺", "Magyar")
        val DANISH = Language("da", "Danish", "🇩🇰", "Dansk")
        val FINNISH = Language("fi", "Finnish", "🇫🇮", "Suomi")
        val NORWEGIAN = Language("no", "Norwegian", "🇳🇴", "Norsk")
        val FILIPINO = Language("fil", "Filipino (Tagalog)", "🇵🇭", "Tagalog")

        // Comprehensive Global Languages
        val AFRIKAANS = Language("af", "Afrikaans", "🇿🇦", "Afrikaans")
        val ALBANIAN = Language("sq", "Albanian", "🇦🇱", "Shqip")
        val AMHARIC = Language("am", "Amharic", "🇪🇹", "አማርኛ")
        val ARMENIAN = Language("hy", "Armenian", "🇦🇲", "Հայերեն")
        val ASSAMESE = Language("as", "Assamese", "🇮🇳", "অসমীয়া")
        val AZERBAIJANI = Language("az", "Azerbaijani", "🇦🇿", "Azərbaycan")
        val BASQUE = Language("eu", "Basque", "🇪🇸", "Euskara")
        val BELARUSIAN = Language("be", "Belarusian", "🇧🇾", "Беларуская")
        val BOSNIAN = Language("bs", "Bosnian", "🇧🇦", "Bosanski")
        val BULGARIAN = Language("bg", "Bulgarian", "🇧🇬", "Български")
        val BURMESE = Language("my", "Burmese (Myanmar)", "🇲🇲", "မြန်မာ")
        val CATALAN = Language("ca", "Catalan", "🇪🇸", "Català")
        val CEBUANO = Language("ceb", "Cebuano", "🇵🇭", "Sinugboanon")
        val CHICHEWA = Language("ny", "Chichewa", "🇲🇼", "Chichewa")
        val CORSICAN = Language("co", "Corsican", "🇫🇷", "Corsu")
        val CROATIAN = Language("hr", "Croatian", "🇭🇷", "Hrvatski")
        val ESPERANTO = Language("eo", "Esperanto", "🌐", "Esperanto")
        val ESTONIAN = Language("et", "Estonian", "🇪🇪", "Eesti")
        val EWE = Language("ee", "Ewe", "🇬🇭", "Eʋegbe")
        val FAROESE = Language("fo", "Faroese", "🇫🇴", "Føroyskt")
        val FIJIAN = Language("fj", "Fijian", "🇫🇯", "Na Vosa Vakaviti")
        val FRISIAN = Language("fy", "Frisian", "🇳🇱", "Frysk")
        val GALICIAN = Language("gl", "Galician", "🇪🇸", "Galego")
        val GEORGIAN = Language("ka", "Georgian", "🇬🇪", "ქართული")
        val GUARANI = Language("gn", "Guarani", "🇵🇾", "Avañe'ẽ")
        val HAITIAN_CREOLE = Language("ht", "Haitian Creole", "🇭🇹", "Kreyòl Ayisyen")
        val HAUSA = Language("ha", "Hausa", "🇳🇬", "Hausa")
        val HAWAIIAN = Language("haw", "Hawaiian", "🇺🇸", "ʻŌlelo Hawaiʻi")
        val HMONG = Language("hmn", "Hmong", "🌐", "Hmoob")
        val ICELANDIC = Language("is", "Icelandic", "🇮🇸", "Íslenska")
        val IGBO = Language("ig", "Igbo", "🇳🇬", "Igbo")
        val IRISH = Language("ga", "Irish", "🇮🇪", "Gaeilge")
        val JAVANESE = Language("jv", "Javanese", "🇮🇩", "Basa Jawa")
        val KAZAKH = Language("kk", "Kazakh", "🇰🇿", "Қазақша")
        val KHMER = Language("km", "Khmer", "🇰🇭", "ភាសាខ្មែរ")
        val KINYARWANDA = Language("rw", "Kinyarwanda", "🇷🇼", "Ikinyarwanda")
        val KURDISH = Language("ku", "Kurdish (Kurmanji)", "🇮🇶", "Kurdî")
        val KYRGYZ = Language("ky", "Kyrgyz", "🇰🇬", "Кыргызча")
        val LAO = Language("lo", "Lao", "🇱🇦", "ພາສາລາວ")
        val LATIN = Language("la", "Latin", "🇻🇦", "Latina")
        val LATVIAN = Language("lv", "Latvian", "🇱🇻", "Latviešu")
        val LINGALA = Language("ln", "Lingala", "🇨🇩", "Lingála")
        val LITHUANIAN = Language("lt", "Lithuanian", "🇱🇹", "Lietuvių")
        val LUXEMBOURGISH = Language("lb", "Luxembourgish", "🇱🇺", "Lëtzebuergesch")
        val MACEDONIAN = Language("mk", "Macedonian", "🇲🇰", "Македонски")
        val MALAGASY = Language("mg", "Malagasy", "🇲🇬", "Malagasy")
        val MALTESE = Language("mt", "Maltese", "🇲🇹", "Malti")
        val MAORI = Language("mi", "Maori", "🇳🇿", "Te Reo Māori")
        val MONGOLIAN = Language("mn", "Mongolian", "🇲🇳", "Монгол")
        val NEPALI = Language("ne", "Nepali", "🇳🇵", "नेपाली")
        val NORTHERN_SOTHO = Language("nso", "Northern Sotho", "🇿🇦", "Sesotho sa Leboa")
        val ODIA = Language("or", "Odia (Oriya)", "🇮🇳", "ଓଡ଼ିଆ")
        val OROMO = Language("om", "Oromo", "🇪🇹", "Afaan Oromoo")
        val PASHTO = Language("ps", "Pashto", "🇦🇫", "پښتو")
        val QUECHUA = Language("qu", "Quechua", "🇵🇪", "Runasimi")
        val SAMOAN = Language("sm", "Samoan", "🇼🇸", "Gagana Sāmoa")
        val SANSKRIT = Language("sa", "Sanskrit", "🇮🇳", "संस्कृतम्")
        val SCOTS_GAELIC = Language("gd", "Scots Gaelic", "🏴󠁧󠁢󠁳󠁣󠁴󠁿", "Gàidhlig")
        val SERBIAN = Language("sr", "Serbian", "🇷🇸", "Српски")
        val SESOTHO = Language("st", "Sesotho", "🇱🇸", "Sesotho")
        val SHONA = Language("sn", "Shona", "🇿🇼", "chiShona")
        val SINDHI = Language("sd", "Sindhi", "🇵🇰", "سنڌي")
        val SINHALA = Language("si", "Sinhala", "🇱🇰", "සිංහල")
        val SLOVAK = Language("sk", "Slovak", "🇸🇰", "Slovenčina")
        val SLOVENIAN = Language("sl", "Slovenian", "🇸🇮", "Slovenščina")
        val SOMALI = Language("so", "Somali", "🇸🇴", "Soomaaliga")
        val SUNDANESE = Language("su", "Sundanese", "🇮🇩", "Basa Sunda")
        val SWAHILI = Language("sw", "Swahili", "🇰🇪", "Kiswahili")
        val TAJIK = Language("tg", "Tajik", "🇹🇯", "Тоҷикӣ")
        val TATAR = Language("tt", "Tatar", "🇷🇺", "Татарча")
        val TIGRINYA = Language("ti", "Tigrinya", "🇪🇷", "ትግርኛ")
        val TSONGA = Language("ts", "Tsonga", "🇿🇦", "Xitsonga")
        val TURKMEN = Language("tk", "Turkmen", "🇹🇲", "Türkmençe")
        val UYGHUR = Language("ug", "Uyghur", "🇨🇳", "ئۇيغۇرچە")
        val UZBEK = Language("uz", "Uzbek", "🇺🇿", "Oʻzbekcha")
        val WELSH = Language("cy", "Welsh", "🏴󠁧󠁢󠁷󠁬󠁳󠁿", "Cymraeg")
        val XHOSA = Language("xh", "Xhosa", "🇿🇦", "isiXhosa")
        val YIDDISH = Language("yi", "Yiddish", "🌐", "ייִדיש")
        val YORUBA = Language("yo", "Yoruba", "🇳🇬", "Yorùbá")
        val ZULU = Language("zu", "Zulu", "🇿🇦", "isiZulu")

        val POPULAR_LANGUAGES = listOf(
            ENGLISH, SPANISH, FRENCH, GERMAN, CHINESE_SIMPLIFIED, CHINESE_TRADITIONAL,
            JAPANESE, KOREAN, ITALIAN, PORTUGUESE, RUSSIAN, ARABIC, HINDI,
            DUTCH, TURKISH, VIETNAMESE, THAI, INDONESIAN, MALAY, POLISH,
            UKRAINIAN, PERSIAN, SWEDISH, GREEK, HEBREW, CZECH, ROMANIAN,
            HUNGARIAN, DANISH, FINNISH, NORWEGIAN, FILIPINO, BENGALI,
            TELUGU, MARATHI, TAMIL, URDU, GUJARATI, KANNADA, MALAYALAM, PUNJABI
        )

        val ALL_LANGUAGES = listOf(
            AFRIKAANS, ALBANIAN, AMHARIC, ARABIC, ARMENIAN, ASSAMESE, AZERBAIJANI,
            BASQUE, BELARUSIAN, BENGALI, BOSNIAN, BULGARIAN, BURMESE,
            CATALAN, CEBUANO, CHICHEWA, CHINESE_SIMPLIFIED, CHINESE_TRADITIONAL,
            CORSICAN, CROATIAN, CZECH,
            DANISH, DUTCH,
            ENGLISH, ESPERANTO, ESTONIAN, EWE,
            FAROESE, FIJIAN, FILIPINO, FINNISH, FRENCH, FRISIAN,
            GALICIAN, GEORGIAN, GERMAN, GREEK, GUARANI, GUJARATI,
            HAITIAN_CREOLE, HAUSA, HAWAIIAN, HEBREW, HINDI, HMONG, HUNGARIAN,
            ICELANDIC, IGBO, INDONESIAN, IRISH, ITALIAN,
            JAPANESE, JAVANESE,
            KANNADA, KAZAKH, KHMER, KINYARWANDA, KOREAN, KURDISH, KYRGYZ,
            LAO, LATIN, LATVIAN, LINGALA, LITHUANIAN, LUXEMBOURGISH,
            MACEDONIAN, MALAGASY, MALAY, MALAYALAM, MALTESE, MAORI, MARATHI, MONGOLIAN,
            NEPALI, NORTHERN_SOTHO, NORWEGIAN,
            ODIA, OROMO,
            PASHTO, PERSIAN, POLISH, PORTUGUESE, PUNJABI,
            QUECHUA,
            ROMANIAN, RUSSIAN,
            SAMOAN, SANSKRIT, SCOTS_GAELIC, SERBIAN, SESOTHO, SHONA, SINDHI, SINHALA,
            SLOVAK, SLOVENIAN, SOMALI, SPANISH, SUNDANESE, SWAHILI, SWEDISH,
            TAJIK, TAMIL, TATAR, TELUGU, THAI, TIGRINYA, TSONGA, TURKISH, TURKMEN,
            UKRAINIAN, URDU, UYGHUR, UZBEK,
            VIETNAMESE,
            WELSH,
            XHOSA,
            YIDDISH, YORUBA,
            ZULU
        ).distinctBy { it.code }.sortedBy { it.name }

        val SUPPORTED_LANGUAGES = ALL_LANGUAGES

        val SOURCE_LANGUAGES = listOf(AUTO) + ALL_LANGUAGES
    }
}

data class TrackedTextBlock(
    val id: Int,
    val text: String,
    val bounds: Rect,
    val translatedText: String? = null
)

data class PhotoTranslationResult(
    val originalText: String,
    val translatedText: String,
    val detectedSourceLanguage: String,
    val targetLanguage: String,
    val timestamp: Long = System.currentTimeMillis(),
    val blocks: List<TrackedTextBlock> = emptyList()
)
