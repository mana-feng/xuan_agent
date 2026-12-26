package com.xuan.app

import com.xuan.core.*
import java.time.LocalDate
import java.time.ZoneId

/** Readable Bazi chart text for AI interpretation; internal metadata is never included. */
object BaziExport {
    private fun clock(record: SavedChart) = "${record.input.civil} · ${record.input.timeZone}"

    private fun rules(record: SavedChart) = buildString {
        append("钟表时间 · ${if (record.input.dayDivide == "zi") "23:00" else "00:00"} 换日 · 立春换年")
        when (record.result.metadata["重复时刻选择"]) {
            "earlier" -> append(" · 重复时刻取较早的一次")
            "later" -> append(" · 重复时刻取较晚的一次")
        }
    }

    fun text(
        record: SavedChart,
        includeName: Boolean = true,
        today: LocalDate = runCatching { LocalDate.now(ZoneId.of(record.input.timeZone)) }.getOrElse { LocalDate.now() },
    ): String {
        val currentYears = currentYearLines(record, today)
        return buildString {
            appendLine(clock(record))
            appendLine("排盘口径：${rules(record)}")
            if (includeName) appendLine("姓名：${record.input.title.trim().ifBlank { "佚名" }}")
            record.result.sections.filterNot { it.title == "流年" }.forEach { section ->
                appendLine()
                appendLine(section.title)
                section.rows.forEach { (key, value) -> appendLine("$key：$value") }
            }
            currentYears?.let { (title, rows) ->
                appendLine()
                appendLine(title)
                rows.forEach(::appendLine)
            }
        }.trimEnd()
    }

    /** Keep only the ten (or childhood-range) year rows belonging to the active luck cycle. */
    private fun currentYearLines(record: SavedChart, today: LocalDate): Pair<String, List<String>>? = runCatching {
        val transit = BaziTransit(record.input)
        val selection = transit.locate(today)
        val cycle = transit.cycles[selection.cycle]
        val years = transit.years(selection)
        val engine = BaziEngine()
        val dayGan = transit.pillars.day[0]
        val title = if (cycle.ganzhi == "童限") {
            "流年（童限 ${cycle.startYear}—${cycle.endYear}）"
        } else {
            "流年（当前大运 ${cycle.startYear}—${cycle.endYear} ${cycle.ganzhi}）"
        }
        val rows = years.map { year ->
            "${year.year} 年：${year.ganzhi} · ${engine.tenGod(dayGan, year.ganzhi[0])} · 虚岁${year.age}"
        }
        title to rows
    }.getOrNull()
}
