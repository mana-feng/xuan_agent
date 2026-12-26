@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.xuan.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xuan.core.*

private data class WebQimenCell(val number:Int,val name:String,val direction:String,val element:String)
private val webQimenCells=listOf(WebQimenCell(4,"巽","东南","木"),WebQimenCell(9,"离","南","火"),WebQimenCell(2,"坤","西南","土"),WebQimenCell(3,"震","东","木"),WebQimenCell(5,"中","中宫","土"),WebQimenCell(7,"兑","西","金"),WebQimenCell(8,"艮","东北","土"),WebQimenCell(1,"坎","北","水"),WebQimenCell(6,"乾","西北","金"))
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun WebQimenResult(record:SavedChart) {
    val p=LocalWebPalette.current
    val originalZone=record.result.metadata["原始时区"]?:record.input.timeZone
    val originalCivil=record.result.metadata["原始输入"]?:record.input.civil
    val chart=remember(record.input) { runCatching { QimenEngine().chart(record.input) }.getOrNull() }
    var list by rememberSaveable(record.id) { mutableStateOf(false) }
    var selected by rememberSaveable(record.id) { mutableStateOf(2) }
    var details by rememberSaveable(record.id) { mutableStateOf(false) }
    var rules by rememberSaveable(record.id) { mutableStateOf(false) }
    if(chart==null) { WebCard("还没有可显示的九宫盘") { Text("起局时间无效，请修改起局信息。",color=p.muted) };return }
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        WebCard {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                    Text("${chart.term} · ${chart.yuan}",fontSize=11.5.sp,fontWeight=FontWeight.Medium,color=p.secondary)
                    Text(record.input.title.ifBlank { "未命名起局" },fontFamily=FontFamily.Serif,fontSize=17.5.sp,fontWeight=FontWeight.SemiBold,color=p.ink)
                }
                Surface(color=p.tint,shape=RoundedCornerShape(8.dp),border=BorderStroke(1.dp,p.primary.copy(alpha=0.22f))) {
                    Text("${if(chart.yinYang=="yang") "阳遁" else "阴遁"} ${chart.number} 局",Modifier.padding(horizontal=10.dp,vertical=6.dp),color=p.primary,fontSize=13.5.sp,fontWeight=FontWeight.SemiBold)
                }
            }
            HorizontalDivider(color=p.border.copy(alpha=0.7f))
            Column(verticalArrangement=Arrangement.spacedBy(5.dp)) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    QimenSummaryLine("时间",chart.beijing.toString().replace('T',' ').take(16),Modifier.weight(1f))
                    QimenSummaryLine("四柱",chart.pillars.list().joinToString(" "),Modifier.weight(1.25f))
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    QimenSummaryLine("值符",chart.zhiFuTitle(),Modifier.weight(1f))
                    QimenSummaryLine("值使",chart.zhiShiTitle(),Modifier.weight(1.25f))
                }
                if(originalZone!="Asia/Shanghai") Text("输入时刻：$originalCivil · $originalZone",fontSize=11.sp,color=p.muted)
            }
        }
        Surface(color=Color.White,shape=RoundedCornerShape(15.dp),border=BorderStroke(1.dp,p.border),shadowElevation=1.dp) {
            Column(Modifier.fillMaxWidth().padding(11.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                    Column(verticalArrangement=Arrangement.spacedBy(2.dp)) {
                        WebSectionTitle("九宫盘")
                        Text("南上北下 · 点选宫位看详情",fontSize=11.sp,color=p.muted)
                    }
                    Box(Modifier.width(104.dp)) {
                        WebSegments(listOf("九宫","列表"),if(list) 1 else 0) { list = it == 1 }
                    }
                }
                if(list) {
                    webQimenCells.chunked(2).forEach { row ->
                        Row(Modifier.fillMaxWidth().heightIn(min=128.dp).height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                            row.forEach { cell -> QimenCell(chart,cell,cell.number==selected,true,Modifier.weight(1f).fillMaxHeight()) { selected=cell.number;details=true } }
                            if(row.size==1) Spacer(Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                } else {
                    Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
                        webQimenCells.chunked(3).forEach { row -> Row(Modifier.fillMaxWidth().heightIn(min=136.dp).height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                            row.forEach { cell -> QimenCell(chart,cell,cell.number==selected,false,Modifier.weight(1f).fillMaxHeight()) { selected=cell.number;details=true } }
                        } }
                    }
                }
                Text("符：值符 · 使：值使 · 空：旬空 · 马：驿马",fontSize=10.5.sp,color=p.muted,lineHeight=15.sp)
            }
        }
        WebCard {
            Row(Modifier.fillMaxWidth().clickable(role=Role.Button) { rules=!rules },horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                Text("排盘规则与时间说明",fontSize=13.5.sp,fontWeight=FontWeight.Medium,color=p.ink);Text(if(rules) "−" else "+",color=p.primary,fontSize=16.sp)
            }
            if(rules) {
                Text("时家转盘 · 符头拆补，统一北京时间 UTC+08:00 起局，23:00 换日，按精确交节时刻切换节气。",fontSize=11.5.sp,color=p.muted,lineHeight=17.sp)
                Text("中五寄坤二，天禽随芮；旬首落中五时值符为天禽，中五地盘寄干随天芮转动。暗干非甲时以时干加值使真实落宫起，甲时以旬首六仪入中五起，三奇六仪按宫数阳顺阴逆；值使入中五从五宫起算，门显示寄坤二。",fontSize=11.5.sp,color=p.muted,lineHeight=17.sp)
                Text("输入时刻：$originalCivil（$originalZone）。\n规则版本 qimen-civil-v1 · qfdk/qimen / xuan-1",fontSize=11.sp,color=p.muted,lineHeight=16.sp)
            }
        }
    }
    if(details) {
        val cell=webQimenCells.first { it.number==selected }
        val maxHeight=(LocalConfiguration.current.screenHeightDp*.85f).dp
        ModalBottomSheet(onDismissRequest={details=false},sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true),dragHandle=null,
            containerColor=Color.White,shape=RoundedCornerShape(topStart=16.dp,topEnd=16.dp)) {
            Column(Modifier.fillMaxWidth().heightIn(max=maxHeight).verticalScroll(rememberScrollState()).padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                        Text("当前选中",fontSize=10.sp,color=p.muted)
                        Text("${cell.name}$selected 宫",fontFamily=FontFamily.Serif,fontSize=19.sp,color=p.ink)
                        Text("${cell.direction} · ${cell.element}",fontSize=11.sp,color=p.muted)
                    }
                    OutlinedButton(onClick={details=false}) { Text("关闭 ×") }
                }
                val fields=if(selected==5) listOf("地盘干" to chart.earth[5])
                else listOf("九星" to chart.stars[selected],"八门" to chart.doors[selected],"八神" to chart.spirits[selected],"天盘干" to chart.heaven[selected],"地盘干" to chart.earth[selected],"暗干" to chart.hidden[selected])+if(selected==chart.qinRuiPalace) listOf("寄干" to chart.centerStem) else emptyList()
                fields.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        row.forEach { (key,value) -> Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                            Text(key,fontSize=11.sp,color=p.muted);Text(value.orEmpty().ifBlank { "—" },color=p.ink,fontSize=15.sp)
                        } }
                    }
                }
                HorizontalDivider(color=p.border)
                if(selected==5) Text("中宫只列地盘干，不排九星、八门、八神、暗干与天盘干。天禽随天芮转动，中五寄干随芮同宫。",fontSize=12.sp,color=p.muted,lineHeight=17.sp)
                else if(selected==chart.qinRuiPalace) Text("禽芮落此宫，中五地盘寄干 ${chart.centerStem} 随天芮寄于此宫。",fontSize=12.sp,color=p.muted,lineHeight=17.sp)
                val marks=qimenMarks(chart,selected)
                if(marks.isNotEmpty()) Text(marks.joinToString(" · "),fontSize=11.sp,color=p.primary)
                Text("旬空 ${chart.emptyBranches.joinToString("")} · 驿马 ${chart.horseBranch}",fontSize=10.sp,color=p.muted)
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}
@Composable private fun QimenSummaryLine(label:String,value:String,modifier:Modifier=Modifier) {
    val p=LocalWebPalette.current
    Row(modifier,horizontalArrangement=Arrangement.spacedBy(5.dp),verticalAlignment=Alignment.Top) {
        Text(label,fontSize=11.5.sp,color=p.muted,lineHeight=17.sp)
        Text(value,fontSize=12.sp,color=p.ink,lineHeight=17.sp)
    }
}
private fun qimenMarks(chart:QimenChart,n:Int)=if(n==5) emptyList() else listOfNotNull(if(chart.zhiFuPalace==n) "符" else null,if(chart.zhiShiPalace==n) "使" else null,if(n in chart.emptyPalaces) "空" else null,if(chart.horsePalace==n) "马" else null)
@Composable private fun QimenCell(chart:QimenChart,cell:WebQimenCell,selected:Boolean,list:Boolean,modifier:Modifier,onClick:()->Unit) {
    val p=LocalWebPalette.current;val n=cell.number
    Surface(
        modifier.clickable(role=Role.Button,onClick=onClick).semantics { contentDescription="${cell.name}${cell.number}宫，查看详情" },
        color=if(selected) p.tint else if(n==5) p.background.copy(alpha=0.55f) else Color.White,
        shape=RoundedCornerShape(10.dp),
        border=BorderStroke(if(selected) 1.5.dp else 1.dp,if(selected) p.primary else p.border),
    ) {
        Column(Modifier.padding(if(list) 10.dp else 7.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                Text("${cell.name} $n",fontSize=11.sp,color=p.ink,fontWeight=FontWeight.SemiBold)
                Text(cell.direction,fontSize=10.sp,color=p.muted)
            }
            if(n==5) {
                Column(Modifier.fillMaxWidth().weight(1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp,Alignment.CenterVertically)) {
                    Text("中",fontSize=24.sp,color=p.secondary,fontFamily=FontFamily.Serif)
                    Text("地盘 ${chart.earth[5]}",fontSize=11.5.sp,color=p.ink)
                    Text("天禽随芮",fontSize=10.sp,color=p.muted)
                }
            } else {
                Text(chart.spirits[n].orEmpty(),fontSize=11.5.sp,fontWeight=FontWeight.Medium,color=p.secondary)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                    Text(chart.stars[n].orEmpty(),fontSize=14.5.sp,color=p.ink,fontFamily=FontFamily.Serif,fontWeight=FontWeight.Medium)
                    Text(chart.doors[n].orEmpty(),fontSize=14.5.sp,color=p.primary,fontWeight=FontWeight.SemiBold,fontFamily=FontFamily.Serif)
                }
                Text("天${chart.heaven[n]} 地${chart.earth[n]} 暗${chart.hidden[n]}",fontSize=10.5.sp,color=p.ink)
                val marks=qimenMarks(chart,n)+if(n==chart.qinRuiPalace) listOf("寄${chart.centerStem}") else emptyList()
                Box(Modifier.fillMaxWidth().heightIn(min=18.dp)) {
                    if(marks.isNotEmpty()) FlowRow(horizontalArrangement=Arrangement.spacedBy(4.dp),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                        marks.forEach { badge ->
                            Surface(color=p.tint,shape=RoundedCornerShape(4.dp)) {
                                Text(badge,Modifier.padding(horizontal=4.dp,vertical=1.dp),fontSize=9.5.sp,fontWeight=FontWeight.Medium,color=p.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
