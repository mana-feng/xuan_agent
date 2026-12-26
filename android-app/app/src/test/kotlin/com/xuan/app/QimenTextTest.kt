package com.xuan.app

import com.xuan.core.ChartInput
import com.xuan.core.QimenEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QimenTextTest {
    private fun record(civil: String, title: String): SavedChart {
        val input = ChartInput(civil, title = title, timeZone = "Asia/Shanghai")
        val result = QimenEngine().calculate(input)
        return SavedChart(
            id = "qimen-1",
            createdAt = 1L,
            input = input,
            result = result.copy(metadata = result.metadata + mapOf(
                "原始输入" to civil,
                "原始时区" to "Asia/Shanghai",
                "额外内部字段" to "不应输出",
            )),
        )
    }

    private fun line(text: String, label: String) = text.lineSequence().first { it.startsWith("$label：") }

    @Test
    fun textIncludesReadableChartAndExcludesInternalMetadata() {
        val text = QimenText.text(record("2026-01-01 00:00", "合作推进"))

        assertTrue(text.startsWith("""
            2026-01-01 00:00 · Asia/Shanghai
            排盘口径：时家转盘 · 符头拆补 · 精确交节 · 23:00 换日 · 北京时间 UTC+08:00 · 中五寄坤二（天禽随芮）
            暗干：非甲时以时干加值使真实落宫起；甲时以旬首六仪入中五起；三奇六仪按宫数阳顺阴逆
            占问：合作推进
            冬至 · 下元 · 阳遁 4 局
            北京时间：2026-01-01 00:00（UTC+08:00）
            四柱：乙巳 戊子 乙亥 丙子
            值符：天禽（原5宫寄坤二）→ 坤2宫
            值使：死门 → 兑7宫
            旬空：申酉 · 驿马：寅（艮8宫）

            九宫：
        """.trimIndent() + "\n"))

        val kan = line(text, "坎1宫")
        assertEquals("坎1宫：九星 天蓬 · 八门 开门 · 八神 六合 · 天盘 丁 · 地盘 丁 · 暗干 己", kan)
        assertEquals(
            "坤2宫：九星 禽芮 · 八门 景门 · 八神 值符 · 天盘 丙 · 地盘 丙 · 暗干 庚 · 寄干 己 · 值符落宫 · 旬空",
            line(text, "坤2宫"),
        )
        assertEquals(
            "中5宫：地盘 己 · 天禽寄坤二随芮（中宫不排九星、八门、八神、暗干、天盘干；寄干 己 随禽芮落坤2宫）",
            line(text, "中5宫"),
        )
        assertTrue(line(text, "兑7宫").contains("值使落宫"))
        assertTrue(line(text, "艮8宫").contains("驿马"))

        for (internal in listOf("计算规则", "额外内部字段", "算法", "来源", "规则版本", "计算时钟", "qfdk", "Kotlin", "原始时区")) {
            assertFalse("text should not contain $internal", text.contains(internal))
        }
    }

    @Test
    fun canOmitQuestionForExternalPrompt() {
        val text = QimenText.text(record("2026-01-01 00:00", "合作推进"), includeQuestion = false)

        assertFalse(text.contains("占问："))
        assertFalse(text.contains("合作推进"))
        assertTrue(text.contains("九宫："))
    }

    @Test
    fun hostedStemMovesWithQinRuiAndRawCenterDoorIsKeptInText() {
        val moved = QimenText.text(record("2026-01-01 02:00", "测试"))
        assertTrue(moved.contains("值符：天禽（原5宫寄坤二）→ 坎1宫"))
        assertTrue(line(moved, "坎1宫").contains("九星 禽芮"))
        assertTrue(line(moved, "坎1宫").contains("寄干 己"))
        assertFalse(line(moved, "坤2宫").contains("寄干"))
        assertTrue(line(moved, "中5宫").contains("随禽芮落坎1宫"))

        val rawDoorCenter = QimenText.text(record("2026-01-01 14:00", "测试"))
        assertTrue(rawDoorCenter.contains("值使：死门 → 坤2宫（真实落5宫，寄坤二）"))
    }
}
