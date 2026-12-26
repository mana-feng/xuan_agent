package com.xuan.core

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** Civil-clock Ziwei flows, ported from iztro 2.5.7 FunctionalAstrolabe.
 * Lunar new year/month boundaries and leap-month day 16 match the mobile web.
 */
class ZiweiHoroscope(private val calendar: CalendarEngine = CalendarEngine()) {
    @Volatile private var cachedNatal: Pair<ChartResult, ZiweiNatalIndex>? = null

    private fun mod(i: Int, base: Int = 12) = Math.floorMod(i, base)
    private fun branchPalace(c: Char) = mod(GanZhi.ZHI.indexOf(c) - 2)

    fun prepare(natal: ChartResult): ZiweiNatalIndex {
        require(natal.type == "ziwei")
        val m = natal.metadata
        val birth = calendar.lunar(LocalDate.parse(m.getValue("calculationDate")))
        val birthMonthEffective = birth.month + if (birth.isLeap && birth.day > 15) 1 else 0
        val timeIndex = m.getValue("timeIndex").toInt()
        val decadalRanges = (0..11).map { i ->
            val parts = m.getValue("palace.$i.decadal").split(',')
            parts[0].toInt()..parts[1].toInt()
        }
        val stemBranches = (0..11).map { m.getValue("palace.$it.stemBranch") }
        val ageToPalace = IntArray(121) { -1 }
        for (i in 0..11) {
            m.getValue("palace.$i.ages").split(',').forEach { token ->
                val a = token.toIntOrNull()
                if (a != null && a in 1..120) ageToPalace[a] = i
            }
        }
        val childhoodNames = listOf("命宫", "财帛", "疾厄", "夫妻", "福德", "官禄")
        val childhoodPalaces = IntArray(6) { a ->
            (0..11).first { m["palace.$it.name"] == childhoodNames[a] }
        }
        return ZiweiNatalIndex(birth, birthMonthEffective, timeIndex, decadalRanges, stemBranches, ageToPalace, childhoodPalaces)
    }

    fun calculate(natal: ChartResult, target: LocalDateTime): ZiweiFlow? {
        val index = cachedNatal?.takeIf { it.first == natal }?.second
            ?: prepare(natal).also { cachedNatal = natal to it }
        return calculate(index, target)
    }

    fun calculate(index: ZiweiNatalIndex, target: LocalDateTime): ZiweiFlow? {
        val date = target.toLocalDate().plusDays(if (target.hour == 23) 1 else 0)
        val lunar = calendar.lunar(date)
        val age = lunar.year - index.birthLunar.year + 1
        if (age < 1) return null
        var decade = index.decadalRanges.indexOfFirst { age in it }
        var childhood = false
        if (decade < 0 && age <= 6) {
            decade = index.childhoodPalaces[age - 1]
            childhood = true
        }
        if (decade < 0) return null
        val ageCycle = mod(age - 1, 120) + 1
        val small = index.ageToPalace[ageCycle]
        if (small < 0) return null
        val yearGz = GanZhi.at(lunar.year - 4)
        val yearIndex = branchPalace(yearGz[1])
        val monthOffset = lunar.month - 1 + if (lunar.isLeap && lunar.day > 15) 1 else 0
        val monthStem = mod(GanZhi.GAN.indexOf(yearGz[0]) % 5 * 2 + 2 + monthOffset, 10)
        val monthGz = "${GanZhi.GAN[monthStem]}${GanZhi.ZHI[mod(monthOffset + 2)]}"
        val monthIndex = mod(yearIndex - index.birthMonthEffective + index.timeIndex + monthOffset + 1)
        val dayIndex = mod(monthIndex + lunar.day - 1)
        val dayGz = GanZhi.at(ChronoUnit.DAYS.between(LocalDate.of(2000, 1, 7), date).toInt())
        val timeIndex = if (target.hour == 23) 0 else (target.hour + 1) / 2
        val hourGz = "${GanZhi.GAN[mod(GanZhi.GAN.indexOf(dayGz[0]) % 5 * 2 + timeIndex, 10)]}${GanZhi.ZHI[timeIndex]}"
        fun scope(key: String, idx: Int, gz: String) = ZiweiScope(key, idx, gz,
            (0..11).map { ZiweiRules.palaceNames[mod(it - idx)] },
            ZiweiRules.transformations[GanZhi.GAN.indexOf(gz[0])], flowStars(key, gz))
        return ZiweiFlow(date, lunar, age, childhood, linkedMapOf(
            "decadal" to scope("decadal", decade, index.stemBranches[decade]),
            "age" to scope("age", small, index.stemBranches[small]),
            "yearly" to scope("yearly", yearIndex, yearGz),
            "monthly" to scope("monthly", monthIndex, monthGz),
            "daily" to scope("daily", dayIndex, dayGz),
            "hourly" to scope("hourly", mod(dayIndex + timeIndex), hourGz)))
    }

    fun dateForAge(natal: ChartResult, age: Int): LocalDate {
        require(age >= 1)
        val birth = calendar.lunar(LocalDate.parse(natal.metadata.getValue("calculationDate")))
        return calendar.solar(birth.year + age - 1, 1, 1)
    }

    fun dateForAgeOrNull(natal: ChartResult, age: Int): LocalDate? {
        if (age < 1) return null
        val index = cachedNatal?.takeIf { it.first == natal }?.second
            ?: prepare(natal).also { cachedNatal = natal to it }
        return dateForAgeOrNull(index, age)
    }

    fun dateForAgeOrNull(index: ZiweiNatalIndex, age: Int): LocalDate? {
        if (age < 1) return null
        return calendar.solarOrNull(index.birthLunar.year + age - 1, 1, 1)
    }

    fun months(year: Int): List<ZiweiMonth> = calendar.lunarMonths(year)

    fun monthStemBranch(lunarYear: Int, month: Int, isLeap: Boolean = false, day: Int = 1): String {
        val yearStem = mod(lunarYear - 4, 10)
        val monthOffset = month - 1 + if (isLeap && day > 15) 1 else 0
        val monthStem = mod(yearStem % 5 * 2 + 2 + monthOffset, 10)
        return "${GanZhi.GAN[monthStem]}${GanZhi.ZHI[mod(monthOffset + 2)]}"
    }

    fun transformations(stem: Char): List<String> = ZiweiRules.transformations[GanZhi.GAN.indexOf(stem)]
    fun related(index: Int) = listOf(index, mod(index + 4), mod(index + 6), mod(index + 8))
    fun yearlyDeities(index: Int, yearBranch: Char): Pair<String, String> {
        val branch = GanZhi.ZHI.indexOf(yearBranch)
        val start = branchPalace("子酉午卯"[branch % 4])
        return listOf("将星", "攀鞍", "岁驿", "息神", "华盖", "劫煞", "灾煞", "天煞", "指背", "咸池", "月煞", "亡神")[mod(index - start)] to
            listOf("岁建", "晦气", "丧门", "贯索", "官符", "小耗", "大耗", "龙德", "白虎", "天德", "吊客", "病符")[mod(index - branchPalace(yearBranch))]
    }
    private fun flowStars(scope: String, gz: String): List<List<String>> {
        val result = List(12) { mutableListOf<String>() }
        if (scope == "age") return result
        val stem = GanZhi.GAN.indexOf(gz[0]); val branch = GanZhi.ZHI.indexOf(gz[1])
        val prefix = mapOf("decadal" to "运", "yearly" to "流", "monthly" to "月", "daily" to "日", "hourly" to "时").getValue(scope)
        fun add(name: String, index: Int) { result[mod(index)].add(prefix + name) }
        val lu = branchPalace("寅卯巳午巳午申酉亥子"[stem])
        add("魁", branchPalace("丑子亥亥丑子丑午卯卯"[stem]))
        add("钺", branchPalace("未申酉酉未申未寅巳巳"[stem]))
        add("昌", branchPalace("巳午申酉申酉亥子寅卯"[stem]))
        add("曲", branchPalace("酉申午巳午巳卯寅子亥"[stem]))
        add("禄", lu); add("羊", lu + 1); add("陀", lu - 1)
        add("马", branchPalace("寅亥申巳"[branch % 4]))
        add("鸾", 1 - branch); add("喜", 7 - branch)
        if (scope == "yearly") result[mod(8 - branch)].add(0, "年解")
        return result
    }
}

class ZiweiNatalIndex(
    val birthLunar: LunarDate,
    val birthMonthEffective: Int,
    val timeIndex: Int,
    val decadalRanges: List<IntRange>,
    val stemBranches: List<String>,
    val ageToPalace: IntArray,
    val childhoodPalaces: IntArray,
)

data class ZiweiScope(val key: String, val index: Int, val stemBranch: String, val palaceNames: List<String>, val transformations: List<String>, val stars: List<List<String>>)
data class ZiweiFlow(val date: LocalDate, val lunar: LunarDate, val nominalAge: Int, val childhood: Boolean, val scopes: Map<String, ZiweiScope>)
data class ZiweiMonth(val month: Int, val leap: Boolean, val start: LocalDate, val days: Int)
