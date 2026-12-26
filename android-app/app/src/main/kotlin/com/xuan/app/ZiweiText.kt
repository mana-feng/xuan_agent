package com.xuan.app

import com.xuan.core.*
import java.time.LocalDateTime

/** Readable Ziwei chart text for AI interpretation; internal metadata is never included. */
object ZiweiText {
    private val scopeNames = linkedMapOf(
        "origin" to "本命", "decadal" to "大限", "yearly" to "流年",
        "monthly" to "流月", "daily" to "流日", "age" to "小限", "hourly" to "流时",
    )
    private val scopePrefix = mapOf(
        "decadal" to "运", "age" to "小", "yearly" to "流",
        "monthly" to "月", "daily" to "日", "hourly" to "时",
    )
    private val mutagens = listOf("禄", "权", "科", "忌")

    private fun display(name: String) = if (name == "仆役") "交友" else name

    private fun clock(record: SavedChart) = "${record.input.civil} · ${record.result.metadata["原始时区"] ?: record.input.timeZone}"

    private fun rules(record: SavedChart) = buildString {
        append("钟表时间 · 23:00 换日 · 闰月十五／十六分界 · 正月初一换年")
        when (record.result.metadata["重复时刻选择"]) {
            "earlier" -> append(" · 重复时刻取较早的一次")
            "later" -> append(" · 重复时刻取较晚的一次")
        }
    }

    private fun sectionTitle(title: String): String {
        val name = title.substringBefore(' ')
        return if (name == "仆役") "交友" + title.removePrefix(name) else title
    }

    fun text(
        record: SavedChart,
        view: ZiweiViewState? = null,
        includeName: Boolean = true,
    ): String {
        val m = record.result.metadata
        return buildString {
            appendLine(clock(record))
            appendLine("排盘口径：${rules(record)}")
            if (includeName) appendLine("姓名：${record.input.title.trim().ifBlank { "佚名" }}")
            appendLine("性别：${if (record.input.gender == 0) "男" else "女"}")
            appendLine("五行局：${m["fiveElementsClass"].orEmpty()}")
            appendLine("命主 / 身主：${m["soul"].orEmpty()} / ${m["body"].orEmpty()}")
            appendLine("阳历：${record.input.civil.take(10)}")
            appendLine("阴历：${m["lunar"].orEmpty()}")
            if (m["lateZiRollover"] == "true") appendLine("晚子时：按次日 ${m["calculationDate"]} 排盘")
            record.result.sections.forEach { section ->
                appendLine()
                appendLine(sectionTitle(section.title))
                section.rows.forEach { (key, value) -> appendLine("$key：$value") }
            }
            flowText(record, view)?.let { flow ->
                appendLine()
                append(flow)
            }
        }.trimEnd()
    }

    private fun flowText(record: SavedChart, view: ZiweiViewState?): String? {
        val active = view?.takeIf { it.recordId == record.id && it.mode != "origin" } ?: return null
        val mode = active.mode.takeIf { it in scopeNames } ?: return null
        val flow = runCatching { ZiweiHoroscope().calculate(record.result, LocalDateTime.parse(active.target)) }.getOrNull() ?: return null
        val scope = flow.scopes[mode] ?: return null
        val m = record.result.metadata
        val label = if (mode == "decadal" && flow.childhood) "童限" else scopeNames.getValue(mode)
        val prefix = scopePrefix.getValue(mode)
        return buildString {
            appendLine("当前运限")
            appendLine("运限：$label ${scope.stemBranch}")
            appendLine("目标时间：${active.target.replace('T', ' ')} · 排盘日 ${flow.date} · 农历${if (flow.lunar.isLeap) "闰" else ""}${flow.lunar.month}月${flow.lunar.day}日 · 虚岁${flow.nominalAge}")
            appendLine("四化：${scope.transformations.mapIndexed { i, star -> "$star 化${mutagens[i]}" }.joinToString("、")}")
            val soulPalace = display(m["palace.${scope.index}.name"].orEmpty())
            val soulBranch = m["palace.${scope.index}.stemBranch"].orEmpty()
            appendLine("${label}命宫：本命$soulPalace（$soulBranch）")
            appendLine("${label}十二宫：")
            for (i in 0..11) {
                val natal = display(m["palace.$i.name"].orEmpty())
                val gz = m["palace.$i.stemBranch"].orEmpty()
                appendLine("$natal（$gz）：$prefix${display(scope.palaceNames[i])}")
            }
            if (scope.stars.any { it.isNotEmpty() }) {
                appendLine("${label}星曜：")
                for (i in 0..11) {
                    if (scope.stars[i].isEmpty()) continue
                    appendLine("${display(m["palace.$i.name"].orEmpty())}：${scope.stars[i].joinToString("、")}")
                }
            }
        }
    }
}
