package com.happymax.fcmpushviewer

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class AppListSortTest {

    private fun fakeApp(name: String, pkg: String = "com.example.$name") = AppInfo(
        appName = name,
        packageName = pkg,
        icon = null,
        systemApp = false,
        supportFCM = true,
    )

    @Test
    fun sortAppsAlphabetically_englishCaseInsensitive() {
        val input = listOf(
            fakeApp("YouTube"),
            fakeApp("discord"),
            fakeApp("Chrome"),
            fakeApp("Telegram"),
            fakeApp("gmail"),
        )
        val sorted = sortAppsAlphabetically(input, Locale.US)
        assertEquals(
            listOf("Chrome", "discord", "gmail", "Telegram", "YouTube"),
            sorted.map { it.appName },
        )
    }

    @Test
    fun sortAppsAlphabetically_chineseByPinyinInitial() {
        val input = listOf(
            fakeApp("微信", "com.tencent.mm"),
            fakeApp("支付宝", "com.eg.android.AlipayGphone"),
            fakeApp("高德地图", "com.autonavi.minimap"),
            fakeApp("百度", "com.baidu.searchbox"),
        )
        val sorted = sortAppsAlphabetically(input, Locale.TRADITIONAL_CHINESE)
        assertEquals(
            listOf("百度", "高德地图", "微信", "支付宝"),
            sorted.map { it.appName },
        )
        assertEquals(
            listOf("B", "G", "W", "Z"),
            sorted.map { it.initialLetter },
        )
    }

    @Test
    fun sortAppsAlphabetically_mixedEnglishChineseAndNumbersMonotonic() {
        val input = listOf(
            fakeApp("12306", "com.MobileTicket"),
            fakeApp("微信", "com.tencent.mm"),
            fakeApp("WhatsApp", "com.whatsapp"),
            fakeApp("Chrome", "com.android.chrome"),
            fakeApp("百度", "com.baidu.searchbox"),
        )
        val sorted = sortAppsAlphabetically(input, Locale.TRADITIONAL_CHINESE)
        assertEquals(
            listOf("B", "C", "W", "W", "#"),
            sorted.map { it.initialLetter },
        )
        assertEquals("12306", sorted.last().appName)
    }

    @Test
    fun sortAppsAlphabetically_sameNameTieBreaksByPackageName() {
        val input = listOf(
            fakeApp("App", "com.z.app"),
            fakeApp("App", "com.a.app"),
        )
        val sorted = sortAppsAlphabetically(input, Locale.US)
        assertEquals(listOf("com.a.app", "com.z.app"), sorted.map { it.packageName })
    }
}
