package com.example.fmsinhalakeyboard

object FmConverter {

    private val FM_KEY_MAP = mapOf(
        "අ" to "w", "ආ" to "wd", "අා" to "wd", "ඇ" to "we", "අැ" to "we", "ඈ" to "wE", "අෑ" to "wE", "ඇැ" to "wE",
        "ඉ" to "b", "ඊ" to "B", "උ" to "W", "ඌ" to "W!", "උෟ" to "W!",
        "ඍ" to "R", "ඎ" to "R", "ඍෘ" to "R", "ඏ" to "R", "ඐ" to "R",
        "එ" to "t", "ඒ" to "ta", "එ්" to "ta", "ඓ" to "ft", "ෙඑ" to "ft",
        "ඔ" to "T", "ඕ" to "´", "ඔ්" to "´", "ඖ" to "T!", "ඔෟ" to "T!",
        "ක" to "l", "කා" to "ld", "කැ" to "le", "කෑ" to "lE", "කි" to "ls", "කී" to "lS",
        "කු" to "l=", "කූ" to "l+", "කෙ" to "fl", "කේ" to "fla", "කො" to "fld", "කෝ" to "flda",
        "කෞ" to "fl!", "ක්" to "la", "කෘ" to "lD", "කෲ" to "lDD", "කං" to "lx", "කඃ" to "l#",
        "ඛ" to "L", "ඛා" to "Ld", "ඛැ" to "Le", "ඛෑ" to "LE", "ඛි" to "Å", "ඛී" to "Ç",
        "ඛු" to "Lq", "ඛූ" to "LQ", "ඛෙ" to "fn", "ඛේ" to "fÄ", "ඛො" to "fLd", "ඛෝ" to "fLda",
        "ඛෞ" to "fL!", "ඛ්" to "Ä", "ඛෘ" to "LD", "ඛෲ" to "LDD", "ඛං" to "Lx", "ඛඃ" to "L#",
        "ග" to ".", "ගා" to ".d", "ගැ" to ".e", "ගෑ" to ".E", "ගි" to ".s", "ගී" to ".S",
        "ගු" to ".=", "ගූ" to ".+", "ගෙ" to "f.", "ගේ" to "f.a", "ගො" to "f.d", "ගෝ" to "f.da",
        "ගෞ" to "f.!", "ග්" to ".a", "ගෘ" to ".D", "ගෲ" to ".DD", "ගං" to ".x", "ගඃ" to ".#",
        "ඝ" to ">", "ඝා" to ">d", "ඝැ" to ">e", "ඝෑ" to ">E", "ඝි" to ">s", "ඝී" to ">S",
        "ඝු" to ">q", "ඝූ" to ">Q", "ඝෙ" to "f>", "ඝේ" to "f>a", "ඝො" to "f>d", "ඝෝ" to "f>da",
        "ඝෞ" to "f>!", "ඝ්" to ">a", "ඝෘ" to ">D", "ඝෲ" to ">DD", "ඝං" to ">x", "ඝඃ" to ">#",
        "ඞ" to "Ù", "ඞී" to "ü", "ඟ" to "Õ", "ඟා" to "Ûd", "ඟැ" to "Ûe", "ඟෑ" to "ÛE",
        "ඟි" to "Ûs", "ඟී" to "ÛS", "ඟු" to "Ûq", "ඟූ" to "ÛQ", "ඟෙ" to "fÛ", "ඟේ" to "fÛa",
        "ඟො" to "fÕd", "ඟෝ" to "fÛda", "ඟෞ" to "fÛ!", "ඟ්" to "Ûa", "ඟං" to "Ûx", "ඟඃ" to "Û#",
        "ච" to "p", "චා" to "pd", "චැ" to "pe", "චෑ" to "pE", "චි" to "Ñ", "චී" to "Ö",
        "චු" to "pq", "චූ" to "pQ", "චෙ" to "fp", "චේ" to "fÉ", "චො" to "fpd", "චෝ" to "fpda",
        "චෞ" to "fp!", "ච්" to "É", "චං" to "px", "චඃ" to "p#",
        "ඡ" to "P", "ඡා" to "Pd", "ඡැ" to "Pe", "ඡෑ" to "PE", "ඡි" to "ý", "ඡී" to "Â",
        "ඡු" to "Pq", "ඡූ" to "PQ", "ඡෙ" to "fP", "ඡේ" to "fþ", "ඡො" to "fPd", "ඡෝ" to "fPda",
        "ඡෞ" to "fP!", "ඡ්" to "þ", "ඡං" to "Px", "ඡඃ" to "P#",
        "ජ" to "c", "ජා" to "cd", "ජැ" to "ce", "ජෑ" to "cE", "ජි" to "ð", "ජී" to "Ô",
        "ජු" to "cq", "ජූ" to "cQ", "ජෙ" to "fc", "ජේ" to "f–", "ජො" to "fcd", "ජෝ" to "fcda",
        "ජෞ" to "fc!", "ජ්" to "Ê", "ජං" to "cx", "ජඃ" to "c#",
        "ඣ" to "Cc",
        "ඦ" to "Õc", "ඦා" to "Õcd", "ඦැ" to "Õce", "ඦෑ" to "ÕcE", "ඦි" to "Õð", "ඦී" to "ÕÔ",
        "ඦු" to "Õcq", "ඦූ" to "ÕcQ", "ඦෙ" to "fÕc", "ඦේ" to "fÕ–", "ඦො" to "fÕcd", "ඦෝ" to "fÕcda",
        "ඦ්" to "ÕÊ", "ඦං" to "Õcx", "ඦඃ" to "Õc#",
        "ඤ" to "[", "ඤා" to "[d", "ඤැ" to "[e", "ඤෑ" to "[E", "ඤි" to "[s", "ඤී" to "[S",
        "ඤු" to "™", "ඤූ" to "[Q", "ඤෙ" to "f[", "ඤේ" to "f[a", "ඤො" to "f[d", "ඤෝ" to "f[da",
        "ඤ්" to "[a", "ඤං" to "[x", "ඤඃ" to "[#",
        "ඥ" to "{", "ඥා" to "{d", "ඥැ" to "{e", "ඥෑ" to "{E", "ඥි" to "{s", "ඥී" to "{S",
        "ඥු" to "{q", "ඥූ" to "{Q", "ඥෙ" to "f{", "ඥේ" to "f{a", "ඥො" to "f{d", "ඥෝ" to "f{da",
        "ඥ්" to "{a", "ඥං" to "{x", "ඥඃ" to "{#",
        "ට" to "g", "ටා" to "gd", "ටැ" to "ge", "ටෑ" to "gE", "ටි" to "á", "ටී" to "à",
        "ටු" to "gq", "ටූ" to "gQ", "ටෙ" to "fg", "ටේ" to "fÜ", "ටො" to "fgd", "ටෝ" to "fgda",
        "ටෞ" to "fg!", "ට්" to "Ü", "ටං" to "gx", "ටඃ" to "g#",
        "ඨ" to "G", "ඨා" to "Gd", "ඨැ" to "Ge", "ඨෑ" to "GE", "ඨි" to "À", "ඨී" to "Á",
        "ඨු" to "Gq", "ඨූ" to "GQ", "ඨෙ" to "fG", "ඨේ" to "fGa", "ඨො" to "fGd", "ඨෝ" to "fGda",
        "ඨ්" to "Ga", "ඨං" to "Gx", "ඨඃ" to "G#",
        "ඩ" to "v", "ඩා" to "vd", "ඩැ" to "ve", "ඩෑ" to "vE", "ඩි" to "ä", "ඩී" to "ã",
        "ඩු" to "vq", "ඩූ" to "vQ", "ඩෙ" to "fv", "ඩේ" to "fâ", "ඩො" to "fvd", "ඩෝ" to "fvda",
        "ඩෞ" to "fv!", "ඩ්" to "â", "ඩං" to "vx", "ඩඃ" to "v#",
        "ඪ" to "V", "ඪී" to "Î", "ණ" to "K", "ණී" to "”",
        "ඬ" to "~", "ඬා" to "~d", "ඬැ" to "~e", "ඬෑ" to "~E", "ඬි" to "ç", "ඬී" to "é",
        "ඬු" to "~q", "ඬූ" to "~Q", "ඬෙ" to "f~", "ඬේ" to "f~a", "ඬො" to "f~d", "ඬෝ" to "f~da",
        "ඬෞ" to "f~!", "ඬ්" to "å", "ඬං" to "~x", "ඬඃ" to "~#",
        "ත" to ";", "තා" to ";d", "තැ" to ";e", "තෑ" to ";E", "ති" to ";s", "තී" to ";S",
        "තු" to ";=", "තූ" to ";+", "තෙ" to "f;", "තේ" to "f;a", "තො" to "f;d", "තෝ" to "f;da",
        "තෞ" to "f;!", "ත්" to ";a", "තං" to ";x", "තඃ" to ";#",
        "ථ" to ":", "ථී" to "Ò", "ථෙ" to "f:", "ථේ" to "f:a", "ථො" to "f:d", "ථෝ" to "f:da",
        "ද" to "o", "දා" to "od", "දැ" to "oe", "දෑ" to "oE", "දි" to "È", "දී" to "§",
        "දු" to "ÿ", "දූ" to "¥", "දෙ" to "fo", "දේ" to "foa", "දො" to "fod", "දෝ" to "foda",
        "දෞ" to "fo!", "ද්" to "oa", "දං" to "ox", "දඃ" to "o#",
        "ධ" to "O", "ධා" to "Od", "ධැ" to "Oe", "ධෑ" to "OE", "ධි" to "ê", "ධී" to "ë",
        "ධෙ" to "fO", "ධේ" to "fè", "ධො" to "fOd", "ධෝ" to "fOda", "ධ්" to "è", "ධං" to "Ox",
        "න" to "k", "නා" to "kd", "නැ" to "ke", "නෑ" to "kE", "නි" to "ks", "නී" to "kS",
        "නු" to "kq", "නූ" to "kQ", "නෙ" to "fk", "නේ" to "fka", "නො" to "fkd", "නෝ" to "fkda",
        "නෞ" to "fk!", "න්" to "ka", "නං" to "kx", "නඃ" to "k#",
        "ඳ" to "|", "ඳා" to "|d", "ඳැ" to "|e", "ඳෑ" to "|E", "ඳි" to "¢", "ඳී" to "£",
        "ඳු" to "÷", "ඳූ" to "ª", "ඳෙ" to "f|", "ඳේ" to "f|a", "ඳො" to "f|d", "ඳෝ" to "f|da",
        "ඳෞ" to "f|!", "ඳ්" to "|a", "ඳං" to "|x", "ඳඃ" to "|#",
        "ප" to "m", "පා" to "md", "පැ" to "me", "පෑ" to "mE", "පි" to "ms", "පී" to "mS",
        "පු" to "mq", "පූ" to "mQ", "පෙ" to "fm", "පේ" to "fma", "පො" to "fmd", "පෝ" to "fmda",
        "පෞ" to "fm!", "ප්" to "ma", "පං" to "mx", "පඃ" to "m#",
        "ඵ" to "M", "ඵි" to "Ý", "ඵී" to "Ú",
        "බ" to "n", "බා" to "nd", "බැ" to "ne", "බෑ" to "nE", "බි" to "ì", "බී" to "î",
        "බු" to "nq", "බූ" to "nQ", "බෙ" to "fn", "බේ" to "fí", "බො" to "fnd", "බෝ" to "fnda",
        "බෞ" to "fn!", "බ්" to "í", "බං" to "nx", "බඃ" to "n#",
        "භ" to "N", "භා" to "Nd", "භැ" to "Ne", "භෑ" to "NE", "භි" to "Ns", "භී" to "NS",
        "භෙ" to "fN", "භේ" to "fNa", "භො" to "fNd", "භෝ" to "fNda", "භ්" to "Na", "භං" to "Nx",
        "ම" to "u", "මා" to "ud", "මැ" to "ue", "මෑ" to "uE", "මි" to "ñ", "මී" to "ó",
        "මු" to "uq", "මූ" to "uQ", "මෙ" to "fu", "මේ" to "fï", "මො" to "fud", "මෝ" to "fuda",
        "මෞ" to "fu!", "ම්" to "ï", "මං" to "ux", "මඃ" to "u#",
        "ඹ" to "U", "ඹි" to "ô", "ඹී" to "ö", "ඹ්" to "ò",
        "ය" to "h", "යා" to "hd", "යැ" to "he", "යෑ" to "hE", "යි" to "hs", "යී" to "hS",
        "යු" to "hq", "යූ" to "hQ", "යෙ" to "fh", "යේ" to "fha", "යො" to "fhd", "යෝ" to "fhda",
        "ය්" to "ha", "යං" to "hx", "යඃ" to "h#",
        "ර" to "r", "රා" to "rd", "රැ" to "/", "රෑ" to "?", "රි" to "ß", "රී" to "Í",
        "රු" to "re", "රූ" to "rE", "රෙ" to "fr", "රේ" to "f¾", "රො" to "frd", "රෝ" to "frda",
        "රෞ" to "fr!", "ර්" to "¾", "රං" to "rx", "රඃ" to "r#",
        "ල" to ",", "ලා" to ",d", "ලැ" to ",e", "ලෑ" to ",E", "ලි" to ",s", "ලී" to ",S",
        "ලු" to "¨", "ලූ" to "Æ", "ලෙ" to "f,", "ලේ" to "f,a", "ලො" to "f,d", "ලෝ" to "f,da",
        "ලෞ" to "f,!", "ල්" to ",a", "ලං" to ",x", "ලඃ" to ",#",
        "ව" to "j", "වා" to "jd", "වැ" to "je", "වෑ" to "jE", "වි" to "ú", "වී" to "ù",
        "වු" to "jq", "වූ" to "jQ", "වෙ" to "fj", "වේ" to "fõ", "වො" to "fjd", "වෝ" to "fjda",
        "ව්" to "õ", "වං" to "jx", "වඃ" to "j#",
        "ශ" to "Y", "ශා" to "Yd", "ශැ" to "Ye", "ශෑ" to "YE", "ශි" to "Ys", "ශී" to "YS",
        "ශෙ" to "fY", "ශේ" to "fYa", "ශො" to "fYd", "ශෝ" to "fYda", "ශ්" to "Ya", "ශං" to "Yx",
        "ෂ" to "I", "ෂා" to "Id", "ෂැ" to "Ie", "ෂෑ" to "IE", "ෂි" to "Is", "ෂී" to "IS",
        "ෂෙ" to "fI", "ෂේ" to "fIa", "ෂො" to "fId", "ෂෝ" to "fIda", "ෂ්" to "Ia", "ෂං" to "Ix",
        "ස" to "i", "සා" to "id", "සැ" to "ie", "සෑ" to "iE", "සි" to "is", "සී" to "iS",
        "සු" to "iq", "සූ" to "iQ", "සෙ" to "fi", "සේ" to "fia", "සො" to "fid", "සෝ" to "fida",
        "සෞ" to "fi!", "ස්" to "ia", "සං" to "ix", "සඃ" to "i#",
        "හ" to "y", "හා" to "yd", "හැ" to "ye", "හෑ" to "yE", "හි" to "ys", "හී" to "yS",
        "හු" to "yq", "හූ" to "yQ", "හෙ" to "fy", "හේ" to "fya", "හො" to "fyd", "හෝ" to "fyda",
        "හ්" to "ya", "හං" to "yx", "හඃ" to "y#",
        "ළ" to "<", "ළා" to "<d", "ළැ" to "<e", "ළෑ" to "<E", "ළි" to "<s", "ළී" to "<S",
        "ළු" to "¿", "ළෙ" to "f<", "ළේ" to "f<a", "ළො" to "f<d", "ළෝ" to "f<da", "ළ්" to "<a",
        "ෆ" to "*", "ෆා" to "*d", "ෆැ" to "*e", "ෆෑ" to "*E", "ෆි" to "*s", "ෆී" to "*S",
        "ෆෙ" to "f*", "ෆේ" to "f*", "ෆො" to "f*d", "ෆෝ" to "f*da", "ෆ්" to "*a",
        // Standalone vowel signs & special signs fallback
        "්" to "a", "ා" to "d", "ැ" to "e", "ෑ" to "E",
        "ි" to "s", "ී" to "S", "ු" to "q", "ූ" to "Q",
        "ෘ" to "D", "ෲ" to "DD", "ෙ" to "f", "ේ" to "fa", "ෛ" to "ff",
        "ො" to "fd", "ෝ" to "fda", "ෞ" to "f!", "ඃ" to "#",
        "ෟ" to "!", "ං" to "x", "ංඃ" to "x#", "්‍ර" to "%", "්‍ය" to "H",
        "ද\u0DCA\u200Dර" to "ø",
        ":" to "(",
        "‘" to "z",
        "’" to "Z",
        "ක්" to "C"
    )

    private val MAX_KEY_LEN = FM_KEY_MAP.keys.maxOf { it.length }
    private val RAKAR_KOMBU_REGEX = Regex("([ක-ෆ])\u0DCA\u200Dර([\u0DD9\u0DDA\u0DDB\u0DDC\u0DDD\u0DDE])")
    private val YANSA_KOMBU_REGEX = Regex("([ක-ෆ])\u0DCA\u200Dය([\u0DD9\u0DDA\u0DDB\u0DDC\u0DDD\u0DDE])")
    private val RAKAR_REGEX = Regex("([ක-ෆ])\u0DCA\u200Dර")
    private val YANSAYA_REGEX = Regex("([ක-ෆ])\u0DCA\u200Dය")
    private val KOMBU_DEKA_REGEX = Regex("([ක-ෆ])\u0DDB")
    private val REPAYA_REGEX = Regex("ර්\u200D?([ක-ෆ])")
    private val SINHALA_STRIP_REGEX = Regex("[\u0D80-\u0DFF\u200C\u200D]")

    private fun applyFmPostRules(fmStr: String): String {
        return fmStr
            .replace("CO", "Cc")
            .replace("ua", "ï").replace("fua", "fï")
            .replace("us", "ñ").replace("uS", "ó")
            .replace("ps", "Ñ").replace("pS", "Ö").replace("pa", "É")
            .replace("ga", "Ü").replace("gs", "à").replace("gS", "Á")
            .replace("ja", "õ").replace("js", "ú").replace("õS", "ù").replace("jS", "ù")
            .replace("rs", "ß").replace("rS", "Í")
            .replace("os", "È").replace("oS", "§")
            .replace("|s", "¢").replace("|S", "£")
            .replace("~s", "ç").replace("~S", "é").replace("~a", "å")
    }

    private fun expandKombuWithMedial(consonant: String, medialToken: String, vowelSign: String): String {
        val cluster = if (consonant == "ද" && medialToken == "%") {
            "ø"
        } else {
            val baseFm = FM_KEY_MAP[consonant] ?: consonant
            "$baseFm$medialToken"
        }
        return when (vowelSign) {
            "\u0DD9" -> "f$cluster"
            "\u0DDA" -> "f${cluster}a"
            "\u0DDB" -> "ff$cluster"
            "\u0DDC" -> "f${cluster}d"
            "\u0DDD" -> "f${cluster}da"
            "\u0DDE" -> "f$cluster!"
            else -> cluster
        }
    }

    enum class Direction {
        UNICODE_TO_FM,
        FM_TO_UNICODE
    }

    private val BASE_CONSONANT_FM_TO_UNI: Map<String, String> = mapOf(
        "Õc" to "ඦ", "Cc" to "ඣ",
        "l" to "ක", "L" to "ඛ", "." to "ග", ">" to "ඝ", "Ù" to "ඞ", "Õ" to "ඟ",
        "p" to "ච", "P" to "ඡ", "c" to "ජ", "C" to "ඣ", "[" to "ඤ", "{" to "ඥ",
        "g" to "ට", "G" to "ඨ", "v" to "ඩ", "V" to "ඪ", "K" to "ණ", "~" to "ඬ",
        ";" to "ත", ":" to "ථ", "o" to "ද", "O" to "ධ", "k" to "න", "|" to "ඳ",
        "m" to "ප", "M" to "ඵ", "n" to "බ", "N" to "භ", "u" to "ම", "U" to "ඹ",
        "h" to "ය", "r" to "ර", "," to "ල", "j" to "ව", "Y" to "ශ", "I" to "ෂ",
        "i" to "ස", "y" to "හ", "<" to "ළ", "*" to "ෆ"
    )

    private val REVERSE_FM_MAP: Map<String, String> by lazy {
        val map = LinkedHashMap<String, String>()
        // Canonical explicit overrides first
        map["Y%S"] = "ශ්‍රී"
        map["laI"] = "ක්ෂ"
        map["f*a"] = "ෆේ"
        map["f*"] = "ෆෙ"
        map["ø"] = "ද\u0DCA\u200Dර"
        map["fø"] = "ද\u0DCA\u200Dරෙ"
        map["føa"] = "ද\u0DCA\u200Dරේ"
        map["fød"] = "ද\u0DCA\u200Dරො"
        map["føda"] = "ද\u0DCA\u200Dරෝ"
        map["fø!"] = "ද\u0DCA\u200Dරෞ"
        map["ffø"] = "ද\u0DCA\u200Dරෛ"
        map["("] = ":"
        // Legacy FM / FMBindumathi symbol & punctuation mappings (FM -> Unicode only)
        map["$"] = "/"
        map["¡"] = "."
        map["^"] = "("
        map["&"] = ")"
        map["\""] = ","
        map["'"] = "."
        map["C"] = "ක්"
        map["z"] = "‘"
        map["Z"] = "’"
        for ((uni, fm) in FM_KEY_MAP) {
            if (!map.containsKey(fm)) {
                map[fm] = uni
            }
        }
        map
    }

    private val MAX_FM_KEY_LEN: Int by lazy {
        REVERSE_FM_MAP.keys.maxOf { it.length }
    }

    fun convert(input: String, direction: Direction): String = when (direction) {
        Direction.UNICODE_TO_FM -> unicodeToFm(input)
        Direction.FM_TO_UNICODE -> fmToUnicode(input)
    }

    fun unicodeToFm(text: String): String = convertUniToFm(text)

    private val COMMON_ENGLISH_WORDS = setOf(
        "email", "gmail", "yahoo", "hotmail", "com", "org", "net", "edu", "gov",
        "http", "https", "www", "facebook", "whatsapp", "telegram", "twitter", "instagram",
        "hello", "hi", "hey", "welcome", "thank", "thanks", "please", "yes", "no",
        "test", "app", "keyboard", "sinhala", "lanka", "type", "converter", "mobile",
        "android", "google", "apple", "version", "update", "download", "file", "text"
    )

    private fun isEnglishWord(word: String): Boolean {
        val lower = word.lowercase()
        if (lower in COMMON_ENGLISH_WORDS) return true
        if (lower.contains("@") || lower.startsWith("http://") || lower.startsWith("https://") || lower.contains(".com")) return true
        return false
    }

    fun fmToUnicode(text: String): String {
        if (text.isEmpty()) return ""
        val parts = text.split(Regex("(?<=\\s)|(?=\\s)"))
        val out = StringBuilder(text.length)
        for (part in parts) {
            if (part.any { it in '\u0D80'..'\u0DFF' }) {
                out.append(part)
            } else {
                val trimmed = part.trim()
                if (trimmed.isNotEmpty() && trimmed.all { it.isLetter() } && isEnglishWord(trimmed)) {
                    out.append(part)
                } else {
                    out.append(convertFmSegmentToUnicode(part))
                }
            }
        }
        return out.toString()
    }

    private fun convertFmSegmentToUnicode(text: String): String {
        if (text.isEmpty()) return ""
        val out = StringBuilder(text.length)
        var inFmWordContext = false
        var i = 0
        while (i < text.length) {
            // 1. Handle double-kombuwa (`ff` + consonant [+ medial]) -> <C>ෛ
            if (text.startsWith("ff", i) && i + 2 < text.length) {
                val matchedCons = matchFmConsonant(text, i + 2)
                if (matchedCons != null) {
                    val (cLen, cUni) = matchedCons
                    val afterC = i + 2 + cLen
                    if (afterC < text.length && (text[afterC] == '%' || text[afterC] == 'H')) {
                        val medial = if (text[afterC] == '%') "\u0DCA\u200Dර" else "\u0DCA\u200Dය"
                        out.append(cUni).append(medial).append('\u0DDB')
                        i = afterC + 1
                    } else {
                        out.append(cUni).append('\u0DDB')
                        i = afterC
                    }
                    inFmWordContext = true
                    continue
                }
            }

            // 2. Handle kombuwa (`f` + consonant + medial `%`/`H` + optional `da`/`d`/`a`/`!`)
            if (text[i] == 'f' && i + 1 < text.length) {
                val matchedCons = matchFmConsonant(text, i + 1)
                if (matchedCons != null) {
                    val (cLen, cUni) = matchedCons
                    val afterC = i + 1 + cLen
                    if (afterC < text.length && (text[afterC] == '%' || text[afterC] == 'H')) {
                        val medial = if (text[afterC] == '%') "\u0DCA\u200Dර" else "\u0DCA\u200Dය"
                        val afterMedial = afterC + 1
                        when {
                            text.startsWith("da", afterMedial) -> {
                                out.append(cUni).append(medial).append('\u0DDD') // ෝ
                                i = afterMedial + 2
                            }
                            afterMedial < text.length && text[afterMedial] == 'd' -> {
                                out.append(cUni).append(medial).append('\u0DDC') // ො
                                i = afterMedial + 1
                            }
                            afterMedial < text.length && text[afterMedial] == 'a' -> {
                                out.append(cUni).append(medial).append('\u0DDA') // ේ
                                i = afterMedial + 1
                            }
                            afterMedial < text.length && text[afterMedial] == '!' -> {
                                out.append(cUni).append(medial).append('\u0DDE') // ෞ
                                i = afterMedial + 1
                            }
                            else -> {
                                out.append(cUni).append(medial).append('\u0DD9') // ෙ
                                i = afterMedial
                            }
                        }
                        inFmWordContext = true
                        continue
                    }
                }
            }

            // 3. Longest-match multi-character tokens first (handles flda, fld, fla, fl, ñ, l=, .=, ;=, etc.)
            val ch = text[i]
            val maxLen = minOf(MAX_FM_KEY_LEN, text.length - i)
            var matchedLen = 0
            var mapped: String? = null
            for (len in maxLen downTo 2) {
                val candidate = text.substring(i, i + len)
                val found = REVERSE_FM_MAP[candidate]
                if (found != null) {
                    mapped = found
                    matchedLen = len
                    break
                }
            }
            if (mapped != null) {
                out.append(mapped)
                inFmWordContext = containsSinhalaChar(mapped)
                i += matchedLen
                continue
            }

            // 4. For single-char ambiguous ASCII symbols (., , ( ) : ; ' " | / etc.),
            // keep the literal symbol unless directly attached to an FM letter/Sinhala word.
            if (ch in AMBIGUOUS_FM_SYMBOLS && !inFmWordContext && !hasAdjacentFmLetter(text, i)) {
                out.append(ch)
                inFmWordContext = false
                i += 1
                continue
            }

            val singleMapped = REVERSE_FM_MAP[ch.toString()]
            if (singleMapped != null) {
                out.append(singleMapped)
                inFmWordContext = when {
                    containsSinhalaChar(singleMapped) -> true
                    ch in UNCONDITIONAL_FM_PUNCTUATION -> inFmWordContext
                    else -> false
                }
            } else {
                out.append(ch)
                inFmWordContext = false
            }
            i += 1
        }
        return out.toString()
    }

    private fun containsSinhalaChar(s: String): Boolean = s.any { it in '\u0D80'..'\u0DFF' }

    private fun hasAdjacentFmLetter(text: String, index: Int): Boolean {
        val prev = if (index > 0) text[index - 1] else null
        val next = if (index + 1 < text.length) text[index + 1] else null
        return (prev != null && isFmLetterOrExt(prev)) || (next != null && isFmLetterOrExt(next))
    }

    private fun isFmLetterOrExt(c: Char): Boolean {
        if (c in 'a'..'z' || c in 'A'..'Z') return true
        return (c != '¡' && c != '´' && c.code in 0x00A0..0x024F) || c == '™' || c == '–' || c == '—' || c == '“' || c == '”'
    }

    private val UNCONDITIONAL_FM_PUNCTUATION: Set<Char> = setOf('$', '¡', '^', '&')

    private val AMBIGUOUS_FM_SYMBOLS: Set<Char> = setOf(
        '.', ',', ';', ':', '(', ')', '-', '\'', '"', '|', '/',
        '<', '>', '[', ']', '{', '}', '~', '*', '?', '=', '+', '%', '!', '#', '´'
    )

    private fun matchFmConsonant(text: String, start: Int): Pair<Int, String>? {
        if (start + 2 <= text.length) {
            val two = text.substring(start, start + 2)
            val foundTwo = BASE_CONSONANT_FM_TO_UNI[two]
            if (foundTwo != null) return 2 to foundTwo
        }
        val one = text.substring(start, start + 1)
        val foundOne = BASE_CONSONANT_FM_TO_UNI[one]
        return if (foundOne != null) 1 to foundOne else null
    }

    fun convertUniToFm(text: String): String {
        if (text.isEmpty()) return ""
        var s = text
        if (s.indexOf('\u200D') >= 0) {
            s = RAKAR_KOMBU_REGEX.replace(s) { m ->
                expandKombuWithMedial(m.groupValues[1], "%", m.groupValues[2])
            }
            s = YANSA_KOMBU_REGEX.replace(s) { m ->
                expandKombuWithMedial(m.groupValues[1], "H", m.groupValues[2])
            }
            s = s.replace("ද\u0DCA\u200Dර", "ø")
                .replace(RAKAR_REGEX, "$1%")
                .replace(YANSAYA_REGEX, "$1H")
                .replace("\u0DCA\u200Dර", "%")
                .replace("\u0DCA\u200Dය", "H")
        }
        if (s.indexOf('\u0DDB') >= 0) {
            s = KOMBU_DEKA_REGEX.replace(s) { m ->
                val c = m.groupValues[1]
                "f" + (FM_KEY_MAP["$c\u0DD9"] ?: ("f" + (FM_KEY_MAP[c] ?: c)))
            }
        }
        s = s.replace(REPAYA_REGEX, "¾$1")
            .replace("\u200C", "")
            .replace("\u200D", "")

        val out = StringBuilder(s.length * 2)
        var i = 0
        while (i < s.length) {
            val maxLen = minOf(MAX_KEY_LEN, s.length - i)
            var matchedLen = 0
            var mapped: String? = null
            for (len in maxLen downTo 1) {
                val candidate = s.substring(i, i + len)
                val found = FM_KEY_MAP[candidate]
                if (found != null) {
                    mapped = found
                    matchedLen = len
                    break
                }
            }
            if (mapped != null) {
                out.append(mapped)
                i += matchedLen
            } else {
                out.append(s[i])
                i += 1
            }
        }
        return applyFmPostRules(out.toString())
            .replace(SINHALA_STRIP_REGEX, "")
    }
}
