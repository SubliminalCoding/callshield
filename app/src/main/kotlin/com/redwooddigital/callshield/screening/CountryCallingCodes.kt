package com.redwooddigital.callshield.screening

/**
 * ISO 3166 country (as Android reports it from the SIM/network, e.g. "us") ->
 * international calling code, digits only. Used to pre-fill "your country" for
 * the only-ring-my-country rule; the user can always type the code themselves.
 */
object CountryCallingCodes {

    fun forIso(iso: String?): String? = CODES[iso?.trim()?.lowercase()]

    fun isValidCode(code: String): Boolean {
        val digits = code.filter { it.isDigit() }
        return digits.isNotEmpty() && digits.length <= 3 && digits == code.trim().removePrefix("+")
    }

    private val NANP = listOf(
        "us", "ca", "ag", "ai", "as", "bb", "bm", "bs", "dm", "do", "gd", "gu", "jm", "kn",
        "ky", "lc", "mp", "ms", "pr", "sx", "tc", "tt", "vc", "vg", "vi",
    )

    private val CODES: Map<String, String> = buildMap {
        NANP.forEach { put(it, "1") }
        putAll(
            mapOf(
                "ru" to "7", "kz" to "7",
                "eg" to "20", "za" to "27", "gr" to "30", "nl" to "31", "be" to "32",
                "fr" to "33", "es" to "34", "hu" to "36", "it" to "39", "ro" to "40",
                "ch" to "41", "at" to "43", "gb" to "44", "dk" to "45", "se" to "46",
                "no" to "47", "pl" to "48", "de" to "49", "pe" to "51", "mx" to "52",
                "cu" to "53", "ar" to "54", "br" to "55", "cl" to "56", "co" to "57",
                "ve" to "58", "my" to "60", "au" to "61", "id" to "62", "ph" to "63",
                "nz" to "64", "sg" to "65", "th" to "66", "jp" to "81", "kr" to "82",
                "vn" to "84", "cn" to "86", "tr" to "90", "in" to "91", "pk" to "92",
                "af" to "93", "lk" to "94", "mm" to "95", "ir" to "98",
                "ma" to "212", "dz" to "213", "tn" to "216", "ly" to "218", "gm" to "220",
                "sn" to "221", "mr" to "222", "ml" to "223", "gn" to "224", "ci" to "225",
                "bf" to "226", "ne" to "227", "tg" to "228", "bj" to "229", "mu" to "230",
                "lr" to "231", "sl" to "232", "gh" to "233", "ng" to "234", "td" to "235",
                "cf" to "236", "cm" to "237", "cv" to "238", "st" to "239", "gq" to "240",
                "ga" to "241", "cg" to "242", "cd" to "243", "ao" to "244", "gw" to "245",
                "sc" to "248", "sd" to "249", "rw" to "250", "et" to "251", "so" to "252",
                "dj" to "253", "ke" to "254", "tz" to "255", "ug" to "256", "bi" to "257",
                "mz" to "258", "zm" to "260", "mg" to "261", "re" to "262", "zw" to "263",
                "na" to "264", "mw" to "265", "ls" to "266", "bw" to "267", "sz" to "268",
                "km" to "269", "er" to "291", "aw" to "297", "fo" to "298", "gl" to "299",
                "gi" to "350", "pt" to "351", "lu" to "352", "ie" to "353", "is" to "354",
                "al" to "355", "mt" to "356", "cy" to "357", "fi" to "358", "bg" to "359",
                "lt" to "370", "lv" to "371", "ee" to "372", "md" to "373", "am" to "374",
                "by" to "375", "ad" to "376", "mc" to "377", "sm" to "378", "ua" to "380",
                "rs" to "381", "me" to "382", "xk" to "383", "hr" to "385", "si" to "386",
                "ba" to "387", "mk" to "389", "cz" to "420", "sk" to "421", "li" to "423",
                "bz" to "501", "gt" to "502", "sv" to "503", "hn" to "504", "ni" to "505",
                "cr" to "506", "pa" to "507", "ht" to "509", "bo" to "591", "gy" to "592",
                "ec" to "593", "py" to "595", "sr" to "597", "uy" to "598",
                "bn" to "673", "pg" to "675", "to" to "676", "sb" to "677", "vu" to "678",
                "fj" to "679", "ws" to "685", "nc" to "687", "pf" to "689",
                "hk" to "852", "mo" to "853", "kh" to "855", "la" to "856", "bd" to "880",
                "tw" to "886", "mv" to "960", "lb" to "961", "jo" to "962", "sy" to "963",
                "iq" to "964", "kw" to "965", "sa" to "966", "ye" to "967", "om" to "968",
                "ps" to "970", "ae" to "971", "il" to "972", "bh" to "973", "qa" to "974",
                "bt" to "975", "mn" to "976", "np" to "977", "tj" to "992", "tm" to "993",
                "az" to "994", "ge" to "995", "kg" to "996", "uz" to "998",
            )
        )
    }
}
