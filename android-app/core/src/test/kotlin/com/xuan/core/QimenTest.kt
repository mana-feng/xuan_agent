package com.xuan.core

import org.junit.Assert.*
import org.junit.Test

class QimenTest {
    // Detects wrong term instants, FuTou, raw center-five counting, star rotation and hidden stems.
    @Test fun allBoardPositionsMatchFrozenFrontend() {
        javaClass.classLoader!!.getResourceAsStream("qimen-reference.tsv")!!.bufferedReader().readLines().forEach { row ->
            val (civil, rawExpected) = row.split('\t')
            val fields = rawExpected.split('|').toMutableList()
            // The frozen H5 reference lodged a center-five xun-head to Kun 2 before
            // looking up the duty star (天芮 / 原2宫). Under the declared convention
            // the duty star of the real center palace is 天禽 with raw origin 5;
            // all other fields, including the 禽芮 board marker, stay identical.
            val centerEarth = fields[19].split(',')[4]
            if (fields[8] == centerEarth && fields[11] == "2" && fields[12] == "天芮") {
                fields[11] = "5"
                fields[12] = "天禽"
            }
            assertEquals(civil, fields.joinToString("|"),
                QimenEngine().chart(ChartInput(civil.replace('T', ' '), timeZone = "+08:00")).signature())
        }
    }

    @Test fun centerFiveXunShouKeepsRawOriginAndUsesTianQin() {
        val chart = QimenEngine().chart(ChartInput("2026-01-01 02:00", timeZone = "+08:00"))
        assertEquals("己", chart.xun)
        assertEquals("己", chart.earth[5])
        assertEquals(5, chart.zhiFuOrigin)
        assertEquals("天禽", chart.zhiFuStar)
        assertEquals(1, chart.zhiFuPalace)
        assertEquals("禽芮", chart.stars[1])
        assertEquals(1, chart.qinRuiPalace)
        assertEquals("己", chart.centerStem)
        assertEquals("己", chart.heaven[5]) // internal center stays ground; not exported as a heavenly stem

        val atKun = QimenEngine().chart(ChartInput("2026-01-01 00:00", timeZone = "+08:00"))
        assertEquals(5, atKun.zhiFuOrigin)
        assertEquals("天禽", atKun.zhiFuStar)
        assertEquals(2, atKun.zhiFuPalace)
        assertEquals(2, atKun.qinRuiPalace)
        assertEquals("禽芮", atKun.stars[2])
    }

    @Test fun hiddenStemsUseRealDoorPalaceAndJiaAnchorsCenterFive() {
        val outer = QimenEngine().chart(ChartInput("2026-01-01 00:00", timeZone = "+08:00"))
        assertEquals(7, outer.rawDoorPalace)
        assertEquals("丙", outer.hidden[7])

        val centerDoor = QimenEngine().chart(ChartInput("2026-01-01 14:00", timeZone = "+08:00"))
        assertEquals("癸未", centerDoor.pillars.hour)
        assertEquals(5, centerDoor.rawDoorPalace)
        assertEquals(2, centerDoor.zhiShiPalace)
        assertEquals(mapOf(1 to "己", 2 to "庚", 3 to "辛", 4 to "壬", 5 to "癸", 6 to "丁", 7 to "丙", 8 to "乙", 9 to "戊"), centerDoor.hidden)

        val jia = QimenEngine().chart(ChartInput("2026-01-01 16:00", timeZone = "+08:00"))
        assertEquals("甲申", jia.pillars.hour)
        assertEquals(mapOf(1 to "丙", 2 to "乙", 3 to "戊", 4 to "己", 5 to "庚", 6 to "辛", 7 to "壬", 8 to "癸", 9 to "丁"), jia.hidden)
    }

    @Test fun sectionsShowRawDutyOriginAndHostedStemWithoutCenterHeavenStem() {
        val result = QimenEngine().calculate(ChartInput("2026-01-01 02:00", timeZone = "+08:00"))
        val layout = result.sections.first { it.title == "排局" }.rows.toMap()
        assertEquals("天禽 原5宫（寄坤二） → 1宫", layout["值符"])
        assertFalse(layout.getValue("值符").contains("原2宫"))
        val center = result.sections.first { it.title == "中5宫" }.rows.toMap()
        assertEquals("—（寄坤二随芮）", center["天盘"])
        assertEquals("", center["九星"])
        val kan = result.sections.first { it.title == "坎1宫" }.rows.toMap()
        assertEquals("己", kan["寄干"])
        val kun = result.sections.first { it.title == "坤2宫" }.rows.toMap()
        assertFalse(kun.containsKey("寄干"))
    }

    @Test fun sameInstantUsesFixedBeijingClockAndZiBoundary() {
        val engine = QimenEngine()
        val beijing=engine.chart(ChartInput("2024-02-10 23:00:00",timeZone="+08:00"))
        val utc=engine.chart(ChartInput("2024-02-10 15:00:00",timeZone="UTC"))
        assertEquals(beijing.signature(),utc.signature())
        assertEquals("乙巳",beijing.pillars.day)
        val result=engine.calculate(ChartInput("2024-02-10 15:00:00",timeZone="UTC"))
        assertEquals("qimen",result.type)
        assertEquals(9,result.sections.count { it.title.endsWith("宫") })
        assertEquals("北京时间 UTC+08:00",result.metadata["计算时钟"])
        assertFalse(result.asText().contains("综断"))
    }
}

private fun QimenChart.signature():String = (pillars.list()+listOf(term,yinYang,number.toString(),yuan,xun,dayXun,zhiFuPalace.toString(),
        zhiFuOrigin.toString(),zhiFuStar,zhiShiPalace.toString(),zhiShiDoor,emptyBranches.joinToString(","),
        emptyPalaces.joinToString(","),horseBranch,horsePalace.toString())+
        listOf(earth,heaven,stars,doors,spirits,hidden).map { board -> (1..9).joinToString(",") { board[it]?:"" } }).joinToString("|")
