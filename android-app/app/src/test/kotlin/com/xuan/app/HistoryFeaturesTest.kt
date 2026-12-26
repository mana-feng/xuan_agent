package com.xuan.app

import com.xuan.core.ChartInput
import com.xuan.core.ChartResult
import com.xuan.core.ZiweiEngine
import org.junit.Assert.*
import org.junit.Test

class HistoryFeaturesTest {
    private val input = ChartInput("1990-05-17 14:30", gender = 1)
    private fun chart(type: String, title: String = "测试", time: Long = 1L, meta: Map<String, String> = emptyMap()) =
        SavedChart(title, time, input, ChartResult(type, title, emptyList(), meta))

    @Test fun liuyaoUsesCastingTimeAndRespectsOptionalGender() {
        val female = "六爻 · 起卦：1990-05-17 14:30 · 女"
        assertEquals(female, historyRecordSubtitle(chart("liuyao", meta = mapOf("性别填写" to "true"))))
        assertEquals(female, historyRecordSubtitle(chart("liuyao")))
        assertEquals("六爻 · 起卦：1990-05-17 14:30", historyRecordSubtitle(chart("liuyao", meta = mapOf("性别填写" to "false"))))
    }

    @Test fun qimenOmitsGenderAndNatalChartsKeepIt() {
        assertEquals("奇门 · 起局：1990-05-17 14:30", historyRecordSubtitle(chart("qimen")))
        assertEquals("八字 · 出生：1990-05-17 14:30 · 男", historyRecordSubtitle(chart("bazi").copy(input = input.copy(gender = 0))))
        assertEquals("紫微 · 出生：1990-05-17 14:30 · 女", historyRecordSubtitle(chart("ziwei")))
        assertEquals("八字 · 出生 1990-05-17 14:30", historyCompactSubtitle(chart("bazi")))
        assertEquals("六爻 · 起卦 1990-05-17 14:30", historyCompactSubtitle(chart("liuyao")))
        val millis2024 = 1715904000000L
        assertEquals("05-17", historyShortDate(millis2024, nowYear = 2024))
        assertEquals("24-05-17", historyShortDate(millis2024, nowYear = 2026))
    }

    @Test fun sortByPinyinOrSaveTimeInBothDirections() {
        val records = listOf(chart("ziwei", "张", 2), chart("bazi", "李", 1), chart("bazi", "安", 3))
        fun order(title: Boolean, desc: Boolean) = sortHistoryCharts(records, title, desc).map { it.result.title }
        assertEquals(listOf("安", "李", "张"), order(true, false))
        assertEquals(listOf("张", "李", "安"), order(true, true))
        assertEquals(listOf("李", "张", "安"), order(false, false))
        assertEquals(listOf("安", "张", "李"), order(false, true))
    }

    @Test fun importSummaryIncludesOnlyRelevantCounts() {
        assertEquals("导入完成：2 条排盘、3 个对话；相同编号已合并", importNotice(2, 3))
        assertEquals("导入完成：2 条排盘记录；相同编号已合并", importNotice(2, 0))
        assertEquals("导入完成：3 个对话记录；相同编号已合并", importNotice(0, 3))
        assertEquals("备份文件中没有可导入的记录", importNotice(0, 0))
    }

    @Test fun ziweiViewRejectsMissingOrMalformedPalaceData() {
        val metadata = ZiweiEngine().calculate(input).metadata
        assertTrue(validZiweiPalaces(metadata))
        assertFalse(validZiweiPalaces(metadata - "palace.11.stemBranch"))
        assertFalse(validZiweiPalaces(metadata + ("palace.5.stemBranch" to "空白")))
        for (bad in listOf("", "1", "1,x", "4,3", "1,2,3", "1,2147483647")) {
            assertFalse(validZiweiPalaces(metadata + ("palace.0.decadal" to bad)))
        }
    }
}
