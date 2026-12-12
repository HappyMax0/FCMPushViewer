package com.happymax.fcmpushviewer

import android.icu.text.AlphabeticIndex
import android.icu.util.ULocale
import java.text.Collator
import java.util.Locale

private object AndroidIcuAlphabetResolver {
    private val immutableIndex: AlphabeticIndex.ImmutableIndex<Nothing>? by lazy {
        val pinyinLocale = ULocale.Builder()
            .setLocale(ULocale.SIMPLIFIED_CHINESE)
            .setExtension('u', "co-pinyin")
            .build()
        AlphabeticIndex<Nothing>(pinyinLocale)
            .addLabels(ULocale.ENGLISH)
            .buildImmutableIndex()
    }

    fun resolve(text: String): String? {
        val index = immutableIndex ?: return null
        val bucketIndex = index.getBucketIndex(text)
        val label = index.getBucket(bucketIndex)?.label
        return if (!label.isNullOrEmpty() && label.length == 1 && label[0] in 'A'..'Z') {
            label
        } else {
            null
        }
    }
}

object AppAlphabetIndex {

    private var icuAvailable: Boolean = true

    private val chineseCollator: Collator by lazy {
        Collator.getInstance(Locale.CHINA)
    }

    fun resolveInitialLetter(appName: String): String {
        val trimmed = appName.trim()
        if (trimmed.isEmpty()) return "#"

        val firstChar = trimmed[0]
        if (firstChar in 'a'..'z') return firstChar.uppercaseChar().toString()
        if (firstChar in 'A'..'Z') return firstChar.toString()
        if (firstChar in '0'..'9') return "#"

        // Primary path on Android devices (API 24+): ICU AlphabeticIndex with Pinyin + English labels
        if (icuAvailable) {
            try {
                AndroidIcuAlphabetResolver.resolve(trimmed)?.let { return it }
            } catch (_: Throwable) {
                icuAvailable = false
            }
        }

        // Fallback path for non-Android JVM unit tests
        return resolveChineseInitialFallback(trimmed.substring(0, 1))
    }

    fun initialLetterRank(letter: String): Int {
        return if (letter.length == 1 && letter[0] in 'A'..'Z') {
            letter[0] - 'A'
        } else {
            26
        }
    }

    private fun resolveChineseInitialFallback(firstCharStr: String): String {
        val boundaries = arrayOf(
            "啊" to "A",
            "芭" to "B",
            "擦" to "C",
            "搭" to "D",
            "蛾" to "E",
            "发" to "F",
            "噶" to "G",
            "哈" to "H",
            "击" to "J",
            "喀" to "K",
            "垃" to "L",
            "妈" to "M",
            "拿" to "N",
            "哦" to "O",
            "啪" to "P",
            "期" to "Q",
            "然" to "R",
            "撒" to "S",
            "塌" to "T",
            "挖" to "W",
            "昔" to "X",
            "压" to "Y",
            "匝" to "Z",
        )
        if (chineseCollator.compare(firstCharStr, boundaries.first().first) < 0) {
            return "#"
        }
        var matched = "#"
        for ((boundaryChar, letter) in boundaries) {
            if (chineseCollator.compare(firstCharStr, boundaryChar) >= 0) {
                matched = letter
            } else {
                break
            }
        }
        return matched
    }
}
