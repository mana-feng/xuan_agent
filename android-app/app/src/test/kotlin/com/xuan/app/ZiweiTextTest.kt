package com.xuan.app

import com.xuan.core.ChartInput
import com.xuan.core.ZiweiEngine
import com.xuan.core.ZiweiHoroscope
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime

class ZiweiTextTest {
    private val input = ChartInput("1990-05-17 14:30", title = "测试占问", gender = 0)
    private val record = SavedChart("ziwei-1", 1L, input, ZiweiEngine().calculate(input))
    private val target = "2026-12-25T10:00"
    private val tags = listOf("禄", "权", "科", "忌")

    private fun display(name: String) = if (name == "仆役") "交友" else name

    @Test
    fun textStartsWithBasicInfoAndDropsInternalMetadata() {
        val text = ZiweiText.text(record)

        assertTrue(text.startsWith("""
            1990-05-17 14:30 · Asia/Shanghai
            排盘口径：钟表时间 · 23:00 换日 · 闰月十五／十六分界 · 正月初一换年
            姓名：测试占问
            性别：男
            五行局：土五局
            命主 / 身主：禄存 / 火星
            阳历：1990-05-17
            阴历：1990-4-23
        """.trimIndent() + "\n"))
        assertTrue(text.contains("\n官禄 戊寅\n"))
        assertTrue(text.contains("\n命宫 丙戌\n"))
        assertTrue(text.contains("\n福德 戊子 · 身宫\n"))
        assertTrue(text.contains("\n交友 己卯\n"))
        assertFalse(text.contains("仆役"))
        for (internal in listOf(
            "计算规则", "soulPalace", "bodyPalace", "fiveElementsClass", "calculationDate",
            "palace.0.name", "palace.0.majorStars", "ziwei-civil-v1", "brightnessTable",
            "birthCivil", "timeZone：", "lateZiRollover",
        )) {
            assertFalse("text should not contain $internal", text.contains(internal))
        }
    }

    @Test
    fun selectedFlowScopeAddsCurrentViewWithoutChangingNatalText() {
        val view = ZiweiViewState(record.id, target, "yearly", 0)
        val text = ZiweiText.text(record, view = view, includeName = false)
        val flow = ZiweiHoroscope().calculate(record.result, LocalDateTime.parse(target))!!
        val scope = flow.scopes.getValue("yearly")
        val m = record.result.metadata

        assertFalse(text.contains("姓名："))
        assertTrue(text.contains("\n当前运限\n运限：流年 ${scope.stemBranch}\n"))
        assertTrue(text.contains("目标时间：2026-12-25 10:00 · 排盘日 ${flow.date} · 农历"))
        assertTrue(text.contains("四化：" + scope.transformations.mapIndexed { i, star -> "$star 化${tags[i]}" }.joinToString("、")))
        assertTrue(text.contains("流年命宫：本命${display(m["palace.${scope.index}.name"].orEmpty())}（${m["palace.${scope.index}.stemBranch"]}）"))
        for (i in 0..11) {
            val natal = display(m["palace.$i.name"].orEmpty())
            val gz = m["palace.$i.stemBranch"].orEmpty()
            assertTrue(text.contains("$natal（$gz）：流${display(scope.palaceNames[i])}"))
        }
        scope.stars.forEachIndexed { i, stars ->
            if (stars.isNotEmpty()) {
                assertTrue(text.contains("${display(m["palace.$i.name"].orEmpty())}：${stars.joinToString("、")}"))
            }
        }
    }

    @Test
    fun originOrForeignViewOnlyIncludesNatalChart() {
        val origin = ZiweiText.text(record, view = ZiweiViewState(record.id, target, "origin", 0))
        val foreign = ZiweiText.text(record, view = ZiweiViewState("another", target, "yearly", 0))

        assertFalse(origin.contains("当前运限"))
        assertFalse(foreign.contains("当前运限"))
    }

    @Test
    fun lateZiRecordDescribesNextDayRollover() {
        val late = ChartInput("1990-05-17 23:15", title = "晚子", gender = 0)
        val lateRecord = SavedChart("ziwei-late", 1L, late, ZiweiEngine().calculate(late))
        val text = ZiweiText.text(lateRecord)

        assertTrue(text.contains("排盘口径：钟表时间 · 23:00 换日"))
        assertTrue(text.contains("晚子时：按次日 ${lateRecord.result.metadata["calculationDate"]} 排盘"))
    }
}
