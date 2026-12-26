package com.xuan.app

import com.xuan.core.BaziEngine
import com.xuan.core.ChartInput
import com.xuan.core.ChartResult
import com.xuan.core.ChartSection
import com.xuan.core.LiuyaoEngine
import com.xuan.core.QimenEngine
import com.xuan.core.ZiweiEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExternalAiShareTest {
    @Test
    fun builtinChatReadableTextKeepsOwnerAndQuestionWithoutMetadata() {
        val input = ChartInput("2026-01-01 00:00", title = "合作推进", timeZone = "Asia/Shanghai")
        val result = QimenEngine().calculate(input)
        val text = readableChartText(SavedChart("qimen-1", 1L, input, result))

        assertTrue(text.contains("占问：合作推进"))
        assertTrue(text.contains("值符：天禽（原5宫寄坤二）→ 坤2宫"))
        assertTrue(text.contains("坎1宫：九星 天蓬"))
        assertFalse(text.contains("计算规则"))
        assertFalse(text.contains("规则版本"))
    }

    @Test
    fun qimenPromptHasOneQuestionAndReadableChartDetailsWithoutMetadata() {
        val input = ChartInput("2026-01-01 00:00", title = "这次合作能否顺利推进", timeZone = "Asia/Shanghai")
        val result = QimenEngine().calculate(input)
        val prompt = ExternalAiShare.prompt(SavedChart("qimen-1", 1L, input, result))

        assertEquals(1, Regex("占问：").findAll(prompt).count())
        assertTrue(prompt.contains("占问：这次合作能否顺利推进"))
        assertTrue(prompt.contains("坎1宫：九星 天蓬"))
        assertTrue(prompt.contains("值符：天禽（原5宫寄坤二）→ 坤2宫"))
        assertTrue(prompt.contains("值使：死门 → 兑7宫"))
        assertTrue(prompt.contains("北京时间：2026-01-01 00:00（UTC+08:00）"))
        assertTrue(prompt.contains("冬至 · 下元 · 阳遁 4 局"))
        assertTrue(prompt.contains("四柱：乙巳 戊子 乙亥 丙子"))
        assertTrue(prompt.contains("寄干 己"))
        for (internal in listOf("计算规则", "算法", "来源", "规则版本", "计算时钟", "原始时区", "qfdk", "xuan-1", "Kotlin")) {
            assertFalse("prompt should not contain $internal", prompt.contains(internal))
        }
    }

    @Test
    fun liuyaoPromptHasOneQuestionAndNoInternalMetadata() {
        val prompt = ExternalAiShare.prompt(liuyaoRecord())

        assertEquals(1, Regex("占问：").findAll(prompt).count())
        assertTrue(prompt.contains("占问：合作推进"))
        assertFalse(prompt.contains("占问：\"合作推进\""))
        assertTrue(prompt.contains("本卦：火雷噬嗑 / 巽宫 · 五行：木"))
        assertTrue(prompt.contains("变卦爻象 | 变卦世应"))
        for (internal in listOf("规则版本", "原始参数", "原始爻", "算法", "计算规则")) {
            assertFalse("prompt should not contain $internal", prompt.contains(internal))
        }
    }

    @Test
    fun legacyLiuyaoRecordWithoutOriginalLinesCanStillBeShared() {
        val prompt = ExternalAiShare.prompt(record("liuyao"))

        assertEquals(1, Regex("占问：").findAll(prompt).count())
        assertTrue(prompt.contains("占问：这次合作能否顺利推进"))
        assertTrue(prompt.contains("九星：天蓬"))
        assertFalse(prompt.contains("时区："))
        assertFalse(prompt.contains("计算规则"))
    }

    @Test
    fun baziPromptLabelsNameOnceAndOnlyKeepsCurrentLuckYears() {
        val input = ChartInput("1990-05-17 14:30", title = "测试占问", gender = 0)
        val result = BaziEngine().calculate(input)
        val prompt = ExternalAiShare.prompt(SavedChart("bazi-1", 1L, input, result))

        assertEquals(1, Regex("姓名：").findAll(prompt).count())
        assertTrue(prompt.contains("姓名：测试占问"))
        assertFalse(prompt.contains("占问："))
        assertFalse(prompt.contains("计算规则"))
        assertFalse(prompt.contains("bazi-civil-v1"))
        assertFalse(prompt.contains("八字规则"))
        assertEquals(1, Regex("^流年（当前大运", RegexOption.MULTILINE).findAll(prompt).count())
        assertEquals(10, Regex("^\\d{4} 年：", RegexOption.MULTILINE).findAll(prompt).count())
    }

    @Test
    fun ziweiPromptUsesNameAndOnlyAddsSelectedFlowView() {
        val input = ChartInput("1990-05-17 14:30", title = "测试占问", gender = 0)
        val result = ZiweiEngine().calculate(input)
        val record = SavedChart("ziwei-1", 1L, input, result)
        val natal = ExternalAiShare.prompt(record)

        assertTrue(natal.contains("姓名：测试占问"))
        assertFalse(natal.contains("占问："))
        assertEquals(1, Regex("姓名：").findAll(natal).count())
        assertTrue(natal.contains("五行局：土五局"))
        assertTrue(natal.contains("官禄 戊寅"))
        assertFalse(natal.contains("当前运限"))
        for (internal in listOf("计算规则", "soulPalace", "palace.0.name", "ziwei-civil-v1", "brightnessTable")) {
            assertFalse("prompt should not contain $internal", natal.contains(internal))
        }

        val view = ZiweiViewState(record.id, "2026-12-25T10:00", "yearly", 0)
        val withFlow = ExternalAiShare.prompt(record, view)
        assertTrue(withFlow.contains("当前运限"))
        assertTrue(withFlow.contains("运限：流年 "))
        assertFalse(withFlow.contains("计算规则"))
    }

    @Test
    fun pickerOnlyIncludesRecognizedAppsWithLaunchEntries() {
        val launchablePackages = setOf(
            "com.deepseek.chat", "com.aliyun.tongyi", "com.moonshot.kimichat",
            "com.openai.chatgpt", "com.google.android.apps.bard", "com.example.browser",
        )

        assertEquals(
            listOf("DeepSeek", "千问", "Kimi", "ChatGPT", "Gemini"),
            ExternalAiShare.installedProviders { it in launchablePackages }.map { it.label },
        )
    }

    @Test
    fun qwenVariantsCanBothAppearAndEmptyDeviceHasNoAppChoices() {
        val qwenPackages = setOf("com.aliyun.tongyi", "com.tongyi.intl")

        assertEquals(
            listOf("千问", "Qwen 国际版"),
            ExternalAiShare.installedProviders { it in qwenPackages }.map { it.label },
        )
        assertTrue(ExternalAiShare.installedProviders { false }.isEmpty())
    }

    private fun liuyaoRecord(): SavedChart {
        val input = ChartInput("2026-10-25 10:30", title = "合作推进", gender = 1)
        val result = LiuyaoEngine().calculate(input, listOf(3, 0, 4, 1, 0, 1))
        return SavedChart(
            id = "liu-1",
            createdAt = 1L,
            input = input,
            result = result.copy(metadata = result.metadata + ("起卦方式" to "手工指定")),
        )
    }

    private fun record(type: String) = SavedChart(
        id = "chart-1",
        createdAt = 1L,
        input = ChartInput("2026-11-22 16:00", title = "这次合作能否顺利推进"),
        result = ChartResult(
            type = type,
            title = "测试排盘",
            sections = listOf(ChartSection("坎一宫", listOf("九星" to "天蓬"))),
            metadata = mapOf("时区" to "Asia/Shanghai"),
        ),
    )
}
