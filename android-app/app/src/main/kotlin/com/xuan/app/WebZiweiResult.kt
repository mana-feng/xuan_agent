@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.xuan.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xuan.core.*
import java.time.LocalDate
import java.time.LocalDateTime

internal fun validZiweiPalaces(metadata: Map<String, String>): Boolean = (0..11).all { i ->
    val stemBranch = metadata["palace.$i.stemBranch"].orEmpty()
    val range = metadata["palace.$i.decadal"].orEmpty().split(',')
    val start = range.first().toIntOrNull()
    val end = range.last().toIntOrNull()
    stemBranch.length == 2 && stemBranch[0] in GanZhi.GAN && stemBranch[1] in GanZhi.ZHI &&
        range.size == 2 && start != null && end != null && start in 1..150 && end in start..150
}

private data class ZiweiPalaceUi(
    val index: Int,
    val name: String,
    val stemBranch: String,
    val decadalStart: Int,
    val decadalEnd: Int,
    val decadalLabel: String,
    val isBody: Boolean,
    val changsheng: String,
    val majorStars: List<List<String>>,
    val minorStars: List<List<String>>,
)

private data class ZiweiTimelineEntry(
    val key: String,
    val title: String,
    val subtitle: String,
    val date: LocalDate?,
    val enabled: Boolean = date != null,
)

private data class ZiweiDecadeItem(
    val palaceIndex: Int,
    val isChildhood: Boolean,
    val startAge: Int,
    val endAge: Int,
    val title: String,
    val subtitle: String,
    val startDate: LocalDate?,
)

@Composable fun WebZiweiResult(record: SavedChart, focusPalace: String? = null, onViewChange: (ZiweiViewState) -> Unit = {}) {
    val p=LocalWebPalette.current; val natal=record.result; val m=natal.metadata
    if (!remember(m) { validZiweiPalaces(m) }) {
        WebCard("命盘数据不完整") { Text("请点击「修改信息」核对出生时间后重新排盘。", color = p.muted) }
        return
    }
    val engine=remember { ZiweiHoroscope() }
    val natalIndex=remember(record.id,natal) { engine.prepare(natal) }
    val palaces=remember(record.id,natal) {
        (0..11).map { i ->
            val key="palace.$i."
            val parts=m.getValue(key+"decadal").split(',')
            val start=parts[0].toInt()
            val end=parts[1].toInt()
            ZiweiPalaceUi(
                index=i,
                name=displayZiweiName(m[key+"name"].orEmpty()),
                stemBranch=m[key+"stemBranch"].orEmpty(),
                decadalStart=start,
                decadalEnd=end,
                decadalLabel="$start–$end",
                isBody=m[key+"isBody"]=="true",
                changsheng=m[key+"changsheng"].orEmpty(),
                majorStars=ziweiStars(m[key+"majorStars"]),
                minorStars=ziweiStars(m[key+"minorStars"]),
            )
        }
    }
    val soul=remember(palaces) { palaces.firstOrNull { it.name=="命宫" }?.index ?: 0 }
    var selected by rememberSaveable(record.id) { mutableStateOf(soul) }
    var hasFocus by rememberSaveable(record.id) { mutableStateOf(false) }
    LaunchedEffect(record.id,focusPalace) {
        val name=focusPalace?.let { AgentActions.normalizeZiweiPalace(it) }
        val index=palaces.firstOrNull { it.name==name }?.index
        if(index!=null) { selected=index;hasFocus=true }
    }
    var dialog by rememberSaveable(record.id) { mutableStateOf<Int?>(null) }
    var mode by rememberSaveable(record.id) { mutableStateOf("origin") }
    var dateText by rememberSaveable(record.id) { mutableStateOf(LocalDateTime.now().withSecond(0).withNano(0).toString()) }
    var rules by rememberSaveable { mutableStateOf(false) }
    var lastTap by remember(record.id) { mutableStateOf(0L) }
    var lastTapPalace by remember(record.id) { mutableStateOf<Int?>(null) }
    val publishView by rememberUpdatedState(onViewChange)
    val view=ZiweiViewState(record.id,dateText,mode,if(hasFocus) selected else -1)
    LaunchedEffect(view) { publishView(view) }
    val target=remember(dateText) { LocalDateTime.parse(dateText) }
    val flow=remember(natalIndex,dateText) { runCatching { engine.calculate(natalIndex,target) }.getOrNull() }
    val scope=if(mode=="origin") null else flow?.scopes?.get(mode)
    val scopeTitle=when {
        mode=="origin" -> "本命 · 十二宫"
        mode=="decadal" && flow?.childhood==true -> "童限 · 十二宫"
        scope!=null -> scope.stemBranch+ziweiScopeNames.getValue(mode)
        else -> "本命 · 十二宫"
    }
    val fly=remember(hasFocus,selected,palaces) {
        if(hasFocus) engine.transformations(palaces[selected].stemBranch[0]) else emptyList()
    }
    val related=remember(hasFocus,selected) {
        if(hasFocus) engine.related(selected) else emptyList()
    }
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        WebCard {
            Column(verticalArrangement=Arrangement.spacedBy(7.dp)) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                        Text(record.input.title.ifBlank { "匿名命盘" },fontSize=16.sp,fontFamily=FontFamily.Serif,fontWeight=FontWeight.SemiBold,color=p.ink)
                        Surface(color=p.tint,shape=RoundedCornerShape(6.dp)) {
                            Text("${if(record.input.gender==0) "男" else "女"} · ${m["fiveElementsClass"].orEmpty()}",Modifier.padding(horizontal=6.dp,vertical=2.dp),fontSize=11.sp,fontWeight=FontWeight.Medium,color=p.primary)
                        }
                    }
                    Text("规则 ${if(rules) "−" else "+"}",fontSize=11.5.sp,fontWeight=FontWeight.Medium,color=p.primary,modifier=Modifier.clickable { rules=!rules }.padding(horizontal=4.dp,vertical=2.dp))
                }
                FlowRow(horizontalArrangement=Arrangement.spacedBy(14.dp),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                    Text("命主 ${m["soul"].orEmpty()} · 身主 ${m["body"].orEmpty()}",fontSize=12.sp,color=p.muted)
                    Text("公历 ${record.input.civil.take(10)} · ${record.input.civil.substringAfter(' ').take(5)}",fontSize=12.sp,color=p.muted)
                    Text("阴历 ${m["lunar"].orEmpty()}",fontSize=12.sp,color=p.muted)
                }
                if(rules) {
                    HorizontalDivider(color=p.border.copy(alpha=0.7f))
                    Text("按出生地民用钟表时间排盘；23 点换日，闰月十五／十六分界，正月初一换年，不校正真太阳时。",fontSize=11.5.sp,color=p.muted,lineHeight=17.sp)
                    Text("亮度采用《紫微斗数全书》表，已修正旧版酉宫三项数据；四化采用戊右弼化科、庚太阴化科、壬左辅化科。",fontSize=11.5.sp,color=p.muted,lineHeight=17.sp)
                }
                if(m["lateZiRollover"]=="true") Text("晚子时按 ${m["calculationDate"]} 子时排盘；阴历为排盘历日。",fontSize=11.sp,color=p.secondary)
            }
        }
        Surface(color=Color.White,shape=RoundedCornerShape(15.dp),border=BorderStroke(1.dp,p.border),shadowElevation=1.dp) {
            Column(Modifier.fillMaxWidth().padding(10.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(Modifier.padding(horizontal=3.dp).fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                    WebSectionTitle("命盘总览")
                    Text("$scopeTitle（点选看三方）",fontSize=10.5.sp,color=p.muted)
                }
                if(mode!="origin" && flow==null) Text("选定时间超出可用运限范围，请从下方时间轴选择大限。当前显示本命盘。",fontSize=11.5.sp,color=p.muted)
                BoxWithConstraints(Modifier.fillMaxWidth().background(p.tint.copy(alpha=0.55f),RoundedCornerShape(10.dp)).padding(4.dp)) {
                    val gap=4.dp;val w=(maxWidth-gap*3)/4;val h=122.dp
                    Column(verticalArrangement=Arrangement.spacedBy(gap)) {
                        listOf(listOf(3,4,5,6),listOf(2,-1,-1,7),listOf(1,-1,-1,8),listOf(0,11,10,9)).forEach { row ->
                            Row(Modifier.heightIn(min=h).height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(gap)) { row.forEach { index ->
                                if(index<0) Spacer(Modifier.width(w).fillMaxHeight()) else {
                                    val palace=palaces[index]
                                    Surface(
                                        Modifier.width(w).fillMaxHeight().clickable(role=Role.Button) {
                                            selected=index;hasFocus=true
                                            val now=android.os.SystemClock.uptimeMillis()
                                            if(lastTapPalace==index && now-lastTap<=280L) { dialog=index;lastTapPalace=null;lastTap=0L }
                                            else { lastTapPalace=index;lastTap=now }
                                        }
                                            .semantics { contentDescription="${palace.name}，点选查看三方四正" },
                                        color=if(index==selected) p.tint else if(index in related) p.background.copy(alpha=0.65f) else Color.White,
                                        shape=RoundedCornerShape(8.dp),
                                        border=BorderStroke(if(index==selected) 1.5.dp else 1.dp,if(index==selected) p.primary else if(index in related) p.secondary.copy(alpha=.4f) else p.border),
                                    ) {
                                        Column(Modifier.padding(horizontal=5.dp,vertical=6.dp),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                                            FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(3.dp),verticalArrangement=Arrangement.spacedBy(1.dp)) {
                                                Text(palace.name,fontSize=11.sp,fontWeight=FontWeight.SemiBold,color=if(index==selected) p.primary else p.ink)
                                                Text(palace.stemBranch,fontSize=9.5.sp,color=p.muted)
                                            }
                                            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                                                if(palace.majorStars.isEmpty()) Text("无主星",fontSize=10.5.sp,color=p.muted)
                                                palace.majorStars.forEach { star -> ZiweiStarLine(star,scope,compact=true) }
                                            }
                                            scope?.let { Text(ziweiScopePrefix.getValue(mode)+displayZiweiName(it.palaceNames[index]),fontSize=9.5.sp,color=p.secondary) }
                                            if(fly.isNotEmpty()) {
                                                val tags=(palace.majorStars+palace.minorStars).mapNotNull { star -> fly.indexOf(star[0]).takeIf { it>=0 }?.let { "飞"+ziweiMutagens[it] } }
                                                if(tags.isNotEmpty()) Text(tags.joinToString(" "),fontSize=8.5.sp,color=Color(0xFF966F38))
                                            }
                                            FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                                                Text(palace.decadalLabel,fontSize=9.sp,color=p.muted)
                                                Text(if(palace.isBody) "身宫" else palace.changsheng,fontSize=9.sp,color=if(palace.isBody) p.secondary else p.muted,fontWeight=if(palace.isBody) FontWeight.SemiBold else FontWeight.Normal)
                                            }
                                        }
                                    }
                                }
                            } }
                        }
                    }
                    Surface(
                        Modifier.align(Alignment.Center).width(w*2+gap).height(h*2+gap),
                        shape=RoundedCornerShape(9.dp),
                        color=Color.White,
                        border=BorderStroke(1.dp,p.border),
                    ) {
                        Column(Modifier.padding(6.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp,Alignment.CenterVertically)) {
                            Text(scopeTitle,fontSize=10.5.sp,fontWeight=FontWeight.Medium,color=p.secondary)
                            Text("✳",fontSize=20.sp,color=p.secondary)
                            Text(record.input.title.ifBlank { "匿名命盘" },fontSize=14.5.sp,fontFamily=FontFamily.Serif,fontWeight=FontWeight.SemiBold,color=p.ink)
                            Text("${record.input.civil.take(10)} · ${if(m["lateZiRollover"]=="true") "晚子时" else "${GanZhi.ZHI[natalIndex.timeIndex.coerceIn(0,11)]}时"}",fontSize=10.sp,color=p.muted,textAlign=TextAlign.Center)
                            Surface(color=p.tint,shape=RoundedCornerShape(999.dp)) {
                                Text("当前：${palaces[selected].name}",Modifier.padding(horizontal=8.dp,vertical=2.dp),fontSize=10.sp,fontWeight=FontWeight.Medium,color=p.primary)
                            }
                        }
                    }
                }
                WebCompactActionButton("查看${palaces[selected].name}完整信息 ↗",{hasFocus=true;dialog=selected},Modifier.fillMaxWidth())
            }
        }
        WebCard("运限时间轴") {
            ZiweiTimeline(record.id,natalIndex,palaces,flow,target,mode,engine) { nextMode,next ->
                mode=nextMode;dateText=next.toString()
            }
        }
    }
    dialog?.let { index -> AlertDialog(onDismissRequest={dialog=null},title={Text("宫位完整信息",fontFamily=FontFamily.Serif)},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            ZiweiPalaceDetails(natal,index,scope,flow,mode,engine,fly)
        }
    },confirmButton={TextButton(onClick={dialog=null}) { Text("关闭 ×") }}) }
}

private val ziweiScopeNames=linkedMapOf("origin" to "本命","decadal" to "大限","yearly" to "流年","monthly" to "流月","daily" to "流日","age" to "小限","hourly" to "流时")
private val ziweiScopePrefix=mapOf("decadal" to "大","age" to "小","yearly" to "年","monthly" to "月","daily" to "日","hourly" to "时")
private val ziweiMutagens=listOf("禄","权","科","忌")
private fun displayZiweiName(name:String)=if(name=="仆役") "交友" else name
private fun ziweiStars(value:String?)=value.orEmpty().split(',').filter { it.isNotBlank() }.map { it.split(':') }

@Composable private fun ZiweiMutagenChip(tag:String) {
    val (bg,fg)=when {
        tag.endsWith("禄") -> Color(0xFFE3F5EC) to Color(0xFF13734A)
        tag.endsWith("权") -> Color(0xFFE6EDFB) to Color(0xFF2851A3)
        tag.endsWith("科") -> Color(0xFFE2F4F4) to Color(0xFF107073)
        else -> Color(0xFFFBE9E4) to Color(0xFFAD3F28)
    }
    Surface(color=bg,shape=RoundedCornerShape(4.dp)) {
        Text(tag,Modifier.padding(horizontal=3.dp,vertical=1.dp),fontSize=9.sp,fontWeight=FontWeight.SemiBold,color=fg)
    }
}
@Composable private fun ZiweiStarLine(star:List<String>,scope:ZiweiScope?,compact:Boolean=false) {
    val p=LocalWebPalette.current
    val natalTag=star.getOrNull(2).orEmpty();val flowTag=scope?.transformations?.indexOf(star[0]) ?: -1
    FlowRow(horizontalArrangement=Arrangement.spacedBy(2.dp),verticalArrangement=Arrangement.spacedBy(2.dp)) {
        Text(star[0],fontSize=if(compact) 12.5.sp else 15.5.sp,fontFamily=FontFamily.Serif,fontWeight=FontWeight.SemiBold,color=p.ink)
        val br=star.getOrNull(1).orEmpty()
        if(br.isNotEmpty()) Text(br,fontSize=9.5.sp,color=p.muted)
        if(natalTag.isNotEmpty()) ZiweiMutagenChip(natalTag)
        if(flowTag>=0) ZiweiMutagenChip(ziweiScopePrefix[scope?.key].orEmpty()+ziweiMutagens[flowTag])
    }
}
@Composable private fun ZiweiPalaceDetails(natal:ChartResult,index:Int,scope:ZiweiScope?,flow:ZiweiFlow?,mode:String,engine:ZiweiHoroscope,fly:List<String>) {
    val p=LocalWebPalette.current;val m=natal.metadata;val key="palace.$index."
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) { Text(displayZiweiName(m[key+"name"].orEmpty()),fontSize=23.sp,color=p.ink,fontFamily=FontFamily.Serif);Text(m[key+"stemBranch"].orEmpty(),color=p.muted) }
    listOf("主星" to "majorStars","辅星" to "minorStars","杂曜" to "adjectiveStars").forEach { (label,kind) ->
        Text(label,fontSize=11.sp,color=p.muted)
        val stars=ziweiStars(m[key+kind])
        if(stars.isEmpty()) Text("无",fontSize=12.sp,color=p.muted)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            stars.forEach { star ->
                if(kind=="adjectiveStars") Surface(color=p.tint,shape=RoundedCornerShape(5.dp)) {
                    Text(star[0],Modifier.padding(horizontal=6.dp,vertical=2.dp),fontSize=12.sp,color=p.ink)
                } else ZiweiStarLine(star,scope)
            }
        }
        HorizontalDivider(color=p.border)
    }
    if(flow!=null && mode!="origin") {
        Text("运限宫位",fontSize=11.sp,color=p.muted)
        val order=listOf("hourly","daily","monthly","yearly","decadal","age")
        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            order.forEach { key -> flow.scopes[key]?.let { Text(ziweiScopePrefix.getValue(key)+displayZiweiName(it.palaceNames[index]),fontSize=10.sp,color=p.secondary) } }
        }
        val stars=order.filter {it!="age"}.flatMap {flow.scopes[it]?.stars?.get(index).orEmpty()}.distinct()
        if(stars.isNotEmpty()) {
            Text("运限星曜",fontSize=11.sp,color=p.muted)
            FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                stars.forEach { star -> Surface(color=p.tint,shape=RoundedCornerShape(5.dp)) { Text(star,Modifier.padding(horizontal=6.dp,vertical=2.dp),fontSize=12.sp,color=p.ink) } }
            }
        }
    }
    val deities=if(mode=="yearly" && flow!=null) engine.yearlyDeities(index,flow.scopes.getValue("yearly").stemBranch[1]) else m[key+"jiangqian"].orEmpty() to m[key+"suiqian"].orEmpty()
    listOf("大限" to (m[key+"decadal"].orEmpty().replace(",","–")+" 岁"),"长生十二神" to m[key+"changsheng"].orEmpty(),"博士十二神" to m[key+"boshi"].orEmpty(),"将前 / 岁前" to "${deities.first} / ${deities.second}","小限年龄" to m[key+"ages"].orEmpty().replace(",","、")).forEach { (label,value) -> Text("$label  $value",fontSize=12.sp,color=p.ink,lineHeight=20.sp) }
    val related=engine.related(index)
    val all=related.flatMap { i -> ziweiStars(m["palace.$i.majorStars"])+ziweiStars(m["palace.$i.minorStars"]) }
    Text("三方四正 · 本命四化",fontSize=11.sp,color=p.muted)
    Text(ziweiMutagens.joinToString(" · ") { tag -> "$tag ${if(all.any { it.getOrNull(2)==tag }) "●" else "○"}" },fontSize=13.sp,color=p.secondary)
    val flyText=(0..11).mapNotNull { i ->
        val stars=(ziweiStars(m["palace.$i.majorStars"])+ziweiStars(m["palace.$i.minorStars"])).map { it[0] }
        val tags=fly.mapIndexedNotNull { n,star -> if(star in stars) ziweiMutagens[n] else null }
        if(tags.isEmpty()) null else displayZiweiName(m["palace.$i.name"].orEmpty())+tags.joinToString("")
    }.joinToString("、")
    Text("飞化：$flyText",fontSize=12.sp,color=Color(0xFF966F38),lineHeight=21.sp)
}

@Composable private fun ZiweiTimeline(
    recordId: String,
    natalIndex: ZiweiNatalIndex,
    palaces: List<ZiweiPalaceUi>,
    flow: ZiweiFlow?,
    target: LocalDateTime,
    mode: String,
    engine: ZiweiHoroscope,
    onSelect: (String, LocalDateTime) -> Unit,
) {
    val decadeItems = remember(recordId, natalIndex, palaces) {
        val sorted = palaces.sortedBy { it.decadalStart }
        val list = mutableListOf<ZiweiDecadeItem>()
        val firstStart = sorted.first().decadalStart
        if (firstStart > 1) {
            list += ZiweiDecadeItem(
                palaceIndex = -1,
                isChildhood = true,
                startAge = 1,
                endAge = firstStart - 1,
                title = "1–${firstStart - 1} 岁",
                subtitle = "童限",
                startDate = engine.dateForAgeOrNull(natalIndex, 1),
            )
        }
        sorted.forEach { pal ->
            list += ZiweiDecadeItem(
                palaceIndex = pal.index,
                isChildhood = false,
                startAge = pal.decadalStart,
                endAge = pal.decadalEnd,
                title = "${pal.decadalStart}–${pal.decadalEnd} 岁",
                subtitle = "${pal.name} ${pal.stemBranch}",
                startDate = engine.dateForAgeOrNull(natalIndex, pal.decadalStart),
            )
        }
        list
    }
    val activeDecadeIndex = if (mode == "origin" || flow == null) -1 else {
        decadeItems.indexOfFirst { item ->
            if (item.isChildhood) flow.childhood
            else !flow.childhood && flow.scopes["decadal"]?.index == item.palaceIndex
        }
    }
    val activeDecade = decadeItems.getOrNull(activeDecadeIndex)
    val decadeEntries = remember(decadeItems) {
        decadeItems.map { item ->
            ZiweiTimelineEntry("d-${item.startAge}-${item.endAge}", item.title, item.subtitle, item.startDate)
        }
    }
    ZiweiTimelineRow("大限", decadeEntries, activeDecadeIndex) { idx ->
        val item = decadeItems[idx]
        val isActive = idx == activeDecadeIndex
        if (mode == "decadal" && isActive) {
            onSelect("origin", target)
        } else {
            val keepCurrent = flow != null && flow.childhood == item.isChildhood && flow.nominalAge in item.startAge..item.endAge
            val nextDate = if (keepCurrent) target else item.startDate?.atStartOfDay() ?: return@ZiweiTimelineRow
            onSelect("decadal", nextDate)
        }
    }

    if (mode != "origin" && activeDecade != null) {
        val yearEntries = remember(recordId, natalIndex, activeDecade) {
            (activeDecade.startAge..activeDecade.endAge).map { age ->
                val lunarYear = natalIndex.birthLunar.year + age - 1
                val date = engine.dateForAgeOrNull(natalIndex, age)
                val label = date?.let { "${it.year} · ${age}岁" } ?: "$lunarYear · ${age}岁"
                ZiweiTimelineEntry("y-$age", label, GanZhi.at(lunarYear - 4), date)
            }
        }
        val activeYearIndex = flow?.let { it.nominalAge - activeDecade.startAge } ?: -1
        val yearSelectedIndex = if (mode == "decadal") -1 else activeYearIndex
        ZiweiTimelineRow("流年", yearEntries, yearSelectedIndex) { idx ->
            val entry = yearEntries[idx]
            val age = activeDecade.startAge + idx
            if (mode == "yearly" && flow?.nominalAge == age) {
                onSelect("decadal", target)
            } else {
                val nextDate = entry.date?.atStartOfDay() ?: return@ZiweiTimelineRow
                onSelect("yearly", nextDate)
            }
        }
    }

    if (flow != null && mode in listOf("yearly", "monthly", "daily")) {
        val lunarYear = flow.lunar.year
        val months = remember(recordId, lunarYear) { engine.months(lunarYear) }
        val activeMonthIndex = months.indexOfFirst { it.month == flow.lunar.month && it.leap == flow.lunar.isLeap }
        val monthEntries = remember(months, lunarYear, activeMonthIndex, flow.lunar.day, flow.lunar.isLeap) {
            months.mapIndexed { i, m ->
                val gz = if (i == activeMonthIndex && flow.lunar.isLeap && flow.lunar.day > 15) {
                    flow.scopes["monthly"]?.stemBranch ?: engine.monthStemBranch(lunarYear, m.month, m.leap, 16)
                } else {
                    engine.monthStemBranch(lunarYear, m.month, m.leap, 1)
                }
                ZiweiTimelineEntry(
                    key = "m-$lunarYear-${m.month}-${m.leap}",
                    title = (if (m.leap) "闰" else "") + "${m.month}月",
                    subtitle = gz,
                    date = m.start,
                )
            }
        }
        val monthSelectedIndex = if (mode == "yearly") -1 else activeMonthIndex
        ZiweiTimelineRow("流月", monthEntries, monthSelectedIndex) { idx ->
            val m = months[idx]
            val isActive = idx == activeMonthIndex
            if (isActive && mode in listOf("monthly", "daily")) {
                onSelect("yearly", target)
            } else {
                onSelect("monthly", m.start.atStartOfDay())
            }
        }

        if (mode in listOf("monthly", "daily")) {
            val activeMonth = months.getOrNull(activeMonthIndex)
            if (activeMonth != null) {
                val dayEntries = remember(recordId, lunarYear, activeMonth.month, activeMonth.leap) {
                    (1..activeMonth.days).map { day ->
                        val solar = activeMonth.start.plusDays((day - 1).toLong())
                        ZiweiTimelineEntry(
                            key = "day-$lunarYear-${activeMonth.month}-${activeMonth.leap}-$day",
                            title = BaziTransit.lunarDay(day),
                            subtitle = "${solar.monthValue}/${solar.dayOfMonth}",
                            date = solar,
                        )
                    }
                }
                val activeDayIndex = flow.lunar.day - 1
                val daySelectedIndex = if (mode == "monthly") -1 else activeDayIndex
                ZiweiTimelineRow("流日", dayEntries, daySelectedIndex) { idx ->
                    val entry = dayEntries[idx]
                    val day = idx + 1
                    if (mode == "daily" && flow.lunar.day == day) {
                        onSelect("monthly", target)
                    } else {
                        val nextDate = entry.date?.atStartOfDay() ?: return@ZiweiTimelineRow
                        onSelect("daily", nextDate)
                    }
                }
            }
        }
    }
}

@Composable private fun ZiweiTimelineRow(
    title: String,
    items: List<ZiweiTimelineEntry>,
    activeIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val p = LocalWebPalette.current
    val listState = rememberLazyListState()
    LaunchedEffect(activeIndex, items.size) {
        if (activeIndex in items.indices) listState.animateScrollToItem(activeIndex)
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.width(38.dp), fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = p.muted)
        LazyRow(
            state = listState,
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            itemsIndexed(items, key = { _, item -> item.key }) { i, item ->
                val selected = i == activeIndex
                Surface(
                    modifier = Modifier.width(82.dp).clickable(enabled = item.enabled, role = Role.Button) { onSelect(i) },
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) p.tint else p.background.copy(alpha = if (item.enabled) 0.55f else 0.25f),
                    border = BorderStroke(1.dp, if (selected) p.primary else p.border.copy(alpha = if (item.enabled) 0.7f else 0.4f)),
                ) {
                    Column(
                        Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            item.title,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (!item.enabled) p.muted.copy(alpha = 0.5f) else if (selected) p.primary else p.ink,
                            maxLines = 1,
                        )
                        Text(
                            item.subtitle,
                            fontSize = 9.5.sp,
                            color = if (!item.enabled) p.muted.copy(alpha = 0.45f) else p.muted,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
