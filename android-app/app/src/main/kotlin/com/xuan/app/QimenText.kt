package com.xuan.app

import com.xuan.core.*

internal fun qimenPalaceLabel(palace: Int): String =
    listOf("坎", "坤", "震", "巽", "中", "乾", "兑", "艮", "离")[palace - 1] + "${palace}宫"

internal fun QimenChart.zhiFuTitle(): String =
    if (zhiFuOrigin == 5) "$zhiFuStar（原5宫寄坤二）→ ${qimenPalaceLabel(zhiFuPalace)}"
    else "$zhiFuStar ${qimenPalaceLabel(zhiFuPalace)}"

internal fun QimenChart.zhiShiTitle(): String =
    "${zhiShiDoor} ${qimenPalaceLabel(zhiShiPalace)}" + if (rawDoorPalace == 5) "（真实落5宫，寄坤二）" else ""

/** Readable Qimen chart text for clipboard and external AI interpretation; internal metadata is never included. */
object QimenText {
    private const val RULES = "排盘口径：时家转盘 · 符头拆补 · 精确交节 · 23:00 换日 · 北京时间 UTC+08:00 · 中五寄坤二（天禽随芮）"
    private const val HIDDEN_RULE = "暗干：非甲时以时干加值使真实落宫起；甲时以旬首六仪入中五起；三奇六仪按宫数阳顺阴逆"

    private fun zone(record: SavedChart) = record.result.metadata["原始时区"] ?: record.input.timeZone
    private fun clock(record: SavedChart) = "${record.result.metadata["原始输入"] ?: record.input.civil} · ${zone(record)}"

    fun text(record: SavedChart, includeQuestion: Boolean = true): String {
        val head = buildString {
            appendLine(clock(record))
            appendLine(RULES)
            appendLine(HIDDEN_RULE)
            if (includeQuestion && record.input.title.isNotBlank()) appendLine("占问：${record.input.title.trim()}")
        }
        val body = runCatching { chartText(QimenEngine().chart(record.input)) }
            .getOrElse { sectionsText(record) }
        return (head + body).trimEnd()
    }

    private fun chartText(chart: QimenChart): String = buildString {
        val originNote = if (chart.zhiFuOrigin == 5) "原5宫寄坤二" else "原${chart.zhiFuOrigin}宫"
        appendLine("${chart.term} · ${chart.yuan} · ${if (chart.yinYang == "yang") "阳遁" else "阴遁"} ${chart.number} 局")
        appendLine("北京时间：${chart.beijing.toString().replace('T', ' ')}（UTC+08:00）")
        appendLine("四柱：${chart.pillars.list().joinToString(" ")}")
        appendLine("值符：${chart.zhiFuStar}（$originNote）→ ${qimenPalaceLabel(chart.zhiFuPalace)}")
        appendLine("值使：${chart.zhiShiDoor} → ${qimenPalaceLabel(chart.zhiShiPalace)}" +
            if (chart.rawDoorPalace == 5) "（真实落5宫，寄坤二）" else "")
        appendLine("旬空：${chart.emptyBranches.joinToString("")} · 驿马：${chart.horseBranch}（${qimenPalaceLabel(chart.horsePalace)}）")
        appendLine()
        appendLine("九宫：")
        for (n in 1..9) {
            if (n == 5) {
                appendLine("中5宫：地盘 ${chart.earth[5]} · 天禽寄坤二随芮" +
                    "（中宫不排九星、八门、八神、暗干、天盘干；寄干 ${chart.centerStem} 随禽芮落${qimenPalaceLabel(chart.qinRuiPalace)}）")
                continue
            }
            val parts = mutableListOf(
                "九星 ${chart.stars[n].orEmpty()}",
                "八门 ${chart.doors[n].orEmpty()}",
                "八神 ${chart.spirits[n].orEmpty()}",
                "天盘 ${chart.heaven[n].orEmpty()}",
                "地盘 ${chart.earth[n].orEmpty()}",
                "暗干 ${chart.hidden[n].orEmpty()}",
            )
            if (n == chart.qinRuiPalace) parts += "寄干 ${chart.centerStem}"
            if (chart.zhiFuPalace == n) parts += "值符落宫"
            if (chart.zhiShiPalace == n) parts += "值使落宫"
            if (n in chart.emptyPalaces) parts += "旬空"
            if (chart.horsePalace == n) parts += "驿马"
            appendLine("${qimenPalaceLabel(n)}：${parts.joinToString(" · ")}")
        }
    }.trimEnd()

    private fun sectionsText(record: SavedChart): String = buildString {
        record.result.sections.forEachIndexed { index, section ->
            if (index > 0) appendLine()
            appendLine(section.title)
            section.rows.forEach { (key, value) -> appendLine("$key：$value") }
        }
    }.trimEnd()
}
