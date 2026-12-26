package com.xuan.app

import com.xuan.core.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class BaziExportTest {
    private val input = ChartInput("1990-05-17 14:30", title = "测试占问", gender = 0)
    private val result = BaziEngine().calculate(input)
    private val record = SavedChart(
        id = "bazi-1",
        createdAt = 1L,
        input = input,
        result = result.copy(metadata = result.metadata + mapOf("原始时区" to "Asia/Shanghai", "重复时刻选择" to "reject")),
    )
    private val today = LocalDate.of(2026, 12, 25)

    @Test fun textStartsWithReadableHeaderAndDropsInternalMetadata() {
        val text = BaziExport.text(record, today = today)

        assertTrue(text.startsWith("1990-05-17 14:30 · Asia/Shanghai\n排盘口径：钟表时间 · 00:00 换日 · 立春换年\n姓名：测试占问\n"))
        assertTrue(text.contains("四柱\n"))
        assertTrue(text.contains("四柱神煞\n"))
        assertTrue(text.contains("干支关系\n"))
        assertTrue(text.contains("柱位对应关系\n"))
        assertTrue(text.contains("大运\n"))
        for (internal in listOf(
            "计算规则", "规则版本", "calendar-civil-v1", "八字规则", "bazi-civil-v1", "起运规则",
            "输入时间", "输入时区", "UTC偏移", "时间戳", "历法：", "原始时区", "重复时刻选择",
        )) {
            assertFalse("text should not contain $internal", text.contains(internal))
        }
    }

    @Test fun textOnlyIncludesYearsOfCurrentLuckCycle() {
        val transit = BaziTransit(input)
        val selection = transit.locate(today)
        val cycle = transit.cycles[selection.cycle]
        val expected = transit.years(selection)
        val text = BaziExport.text(record, today = today)

        assertNotEquals("童限", cycle.ganzhi)
        assertEquals(10, expected.size)
        assertTrue(text.contains("流年（当前大运 ${cycle.startYear}—${cycle.endYear} ${cycle.ganzhi}）"))
        val years = Regex("(?m)^(\\d{4}) 年：").findAll(text).map { it.groupValues[1].toInt() }.toList()
        assertEquals(expected.map { it.year }, years)
        for (year in expected) assertTrue(text.contains("${year.year} 年：${year.ganzhi} · "))
        assertFalse(text.contains("流年\n"))
        assertEquals(1, Regex("^流年（", RegexOption.MULTILINE).findAll(text).count())
    }

    @Test fun textCanOmitNameAndDescribesClockRules() {
        val text = BaziExport.text(
            record.copy(
                input = input.copy(dayDivide = "zi"),
                result = result.copy(metadata = result.metadata + ("重复时刻选择" to "later")),
            ),
            includeName = false,
            today = today,
        )

        assertFalse(text.contains("姓名："))
        assertTrue(text.contains("排盘口径：钟表时间 · 23:00 换日 · 立春换年 · 重复时刻取较晚的一次"))
    }
}
