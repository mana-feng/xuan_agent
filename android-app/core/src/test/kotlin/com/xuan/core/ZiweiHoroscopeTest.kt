package com.xuan.core
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime
class ZiweiHoroscopeTest {
    @Test fun matchesFrontendFlowScopesAcrossLeapAndNewYearBoundaries() {
        val engine = ZiweiHoroscope()
        val rows=javaClass.getResourceAsStream("/ziwei-flow-reference.tsv")!!.bufferedReader().readLines()
        assertTrue(rows.size > 20)
        rows.forEach { row ->
            val p=row.split('\t'); val natal=ZiweiEngine().calculate(ChartInput(p[0],gender=p[1].toInt()))
            val flow=engine.calculate(natal, LocalDateTime.parse(p[2].replace(' ','T')))!!
            assertEquals(row,p[3].toInt(),flow.nominalAge)
            p.drop(4).forEach { field ->
                val fieldKey=field.substringBefore('='); val scope=flow.scopes.getValue(fieldKey.substringBefore('.'))
                val actual=when { fieldKey.endsWith(".deities") -> (0..11).joinToString("|") { engine.yearlyDeities(it,scope.stemBranch[1]).let { pair -> pair.first+","+pair.second } };fieldKey.endsWith(".mutagens") -> scope.transformations.joinToString(",");fieldKey.endsWith(".stars") -> scope.stars.joinToString("|") { it.joinToString(",") };else -> "${scope.index},${scope.stemBranch}" };assertEquals(row+" "+field,field.substringAfter('='),actual)
            }
        }
    }
    @Test fun lunarTimelineIncludesRealLeapMonthAndAgeChangesAtNewYear() {
        val engine=ZiweiHoroscope();val natal=ZiweiEngine().calculate(ChartInput("1990-06-15 10:30"))
        assertEquals(13,engine.months(2023).size)
        assertEquals("2024-02-10",engine.dateForAge(natal,35).toString())
        assertEquals(34,engine.calculate(natal,LocalDateTime.parse("2024-02-09T22:59"))!!.nominalAge)
        assertEquals(35,engine.calculate(natal,LocalDateTime.parse("2024-02-09T23:00"))!!.nominalAge)
        assertEquals(null,engine.calculate(natal,LocalDateTime.parse("1989-01-01T00:00")))
        assertEquals(listOf(11,3,5,7),engine.related(11))
    }
    @Test fun monthStemBranchAndPreparedIndexMatchFullCalculation() {
        val engine=ZiweiHoroscope()
        val natal=ZiweiEngine().calculate(ChartInput("1990-06-15 10:30"))
        val index=engine.prepare(natal)
        val months2023=engine.months(2023)
        assertEquals(13,months2023.size)
        months2023.forEach { m ->
            val flow=engine.calculate(index,m.start.atStartOfDay())!!
            assertEquals(flow,engine.calculate(natal,m.start.atStartOfDay()))
            assertEquals(flow.scopes.getValue("monthly").stemBranch,engine.monthStemBranch(2023,m.month,m.leap,1))
        }
        val leapMonth=months2023.first { it.leap }
        val day15=leapMonth.start.plusDays(14).atStartOfDay()
        val day16=leapMonth.start.plusDays(15).atStartOfDay()
        assertEquals(engine.calculate(index,day15)!!.scopes.getValue("monthly").stemBranch,engine.monthStemBranch(2023,leapMonth.month,true,15))
        assertEquals(engine.calculate(index,day16)!!.scopes.getValue("monthly").stemBranch,engine.monthStemBranch(2023,leapMonth.month,true,16))
        assertNotEquals(engine.monthStemBranch(2023,leapMonth.month,true,15),engine.monthStemBranch(2023,leapMonth.month,true,16))
        assertNull(engine.dateForAgeOrNull(index,120))
        val startNs=System.nanoTime()
        repeat(100) { offset ->
            engine.calculate(index,leapMonth.start.plusDays(offset.toLong()).atStartOfDay())
            engine.months(2023)
        }
        val elapsedMs=(System.nanoTime()-startNs)/1_000_000
        assertTrue("Expected fast prepared timeline calculation (<200ms), got ${elapsedMs}ms",elapsedMs<200)
    }
}
