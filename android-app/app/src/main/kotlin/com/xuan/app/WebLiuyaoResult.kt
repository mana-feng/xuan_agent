@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.xuan.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.gson.JsonParser
import com.xuan.core.*

private val guaciData by lazy { JsonParser.parseReader(object {}.javaClass.getResourceAsStream("/liuyao-guaci.json")!!.reader(Charsets.UTF_8)).asJsonArray.associate { element->val o=element.asJsonObject;o["code"].asJsonArray.joinToString(""){it.asInt.toString()} to o } }
@Composable fun WebLiuyaoResult(record:SavedChart) {
 val p=LocalWebPalette.current
 val data=remember(record) {runCatching {LiuyaoExport.data(record)}.getOrNull()}
 if(data==null){WebCard("卦象数据不完整"){Text("请返回起卦页面核对后重新排盘。")};return}
 val lines=data.lines;val pillars=data.pillars;val c=data.chart
 var expanded by rememberSaveable(record.id){mutableStateOf(false)}
 Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
  // Merged Summary & Main/Changed Hexagram Comparison Card
  WebCard {
   FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
    if(record.input.title.isNotBlank()) LiuMeta("问事",record.input.title)
    LiuMeta("", "${LiuyaoExport.gender(record)} · ${record.result.metadata["起卦方式"].orEmpty()}")
    LiuMeta("", LiuyaoExport.clock(record))
    LiuMeta("", pillars.list().joinToString(" "))
    LiuMeta("空", GanZhi.empty(pillars.day))
   }
   HorizontalDivider(color=p.border.copy(alpha=0.7f))
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
    Column(
     Modifier.weight(1f).background(p.tint.copy(alpha=0.55f),RoundedCornerShape(10.dp)).border(1.dp,p.border.copy(alpha=0.7f),RoundedCornerShape(10.dp)).padding(10.dp),
     verticalArrangement=Arrangement.spacedBy(3.dp),
    ) {
     Text("本卦 · ${c.kind.ifBlank { "—" }}",fontSize=10.5.sp,fontWeight=FontWeight.Medium,color=p.primary)
     Text(c.name,fontSize=16.5.sp,fontFamily=FontFamily.Serif,fontWeight=FontWeight.SemiBold,color=p.ink)
     Text("${c.palace}宫属${LiuyaoExport.element(c.palace)} · 世${LiuyaoExport.label(c.shiYing[0]-1).take(1)}应${LiuyaoExport.label(c.shiYing[1]-1).take(1)}",fontSize=11.sp,color=p.muted)
    }
    Text(if(c.changed!=null) "→" else "·",fontSize=15.sp,fontWeight=FontWeight.SemiBold,color=p.primary)
    Column(
     Modifier.weight(1f).background(p.background.copy(alpha=0.7f),RoundedCornerShape(10.dp)).border(1.dp,p.border.copy(alpha=0.7f),RoundedCornerShape(10.dp)).padding(10.dp),
     verticalArrangement=Arrangement.spacedBy(3.dp),
    ) {
     val ch=c.changed
     if(ch!=null) {
      Text("变卦 · ${data.changed?.kind?.ifBlank { "—" } ?: "—"}",fontSize=10.5.sp,fontWeight=FontWeight.Medium,color=p.secondary)
      Text(ch.name,fontSize=16.5.sp,fontFamily=FontFamily.Serif,fontWeight=FontWeight.SemiBold,color=p.ink)
      Text("${ch.palace}宫属${LiuyaoExport.element(ch.palace)} · ${c.moving.size}爻动",fontSize=11.sp,color=p.muted)
     } else {
      Text("变卦",fontSize=10.5.sp,fontWeight=FontWeight.Medium,color=p.muted)
      Text("本卦静卦",fontSize=16.5.sp,fontFamily=FontFamily.Serif,fontWeight=FontWeight.SemiBold,color=p.muted)
      Text("无动爻，静观其变",fontSize=11.sp,color=p.muted)
     }
    }
   }
   val main=guaciData[c.mark]
   if(main!=null) {
    Text(main["guaci"].asString,color=p.ink,fontSize=12.5.sp,lineHeight=19.sp)
   }
  }

  // Liuyao Detail Table
  WebCard(horizontalPadding=0.dp) {
   Row(Modifier.fillMaxWidth().padding(horizontal=15.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
    WebSectionTitle("六爻明细")
    Text("自上而下 · 动爻高亮",fontSize=11.sp,color=p.muted)
   }
   Column(Modifier.horizontalScroll(rememberScrollState()).width(600.dp)) {
    LiuTableHeader()
    for(i in 5 downTo 0) {
     val moving=lines[i]>2
     val hidden=c.hidden?.takeIf { i in it.seats }?.let { "伏：${it.relatives[i]}${it.ganZhiElements[i]}" }.orEmpty()
     val role=LiuyaoExport.role(c,i)
     val bg=when {
      moving -> Color(0x0DC0392B)
      (5-i)%2==1 -> p.background.copy(alpha=0.55f)
      else -> Color.White
     }
     Row(Modifier.fillMaxWidth().background(bg).padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
      Text(LiuyaoExport.label(i),Modifier.width(44.dp).padding(horizontal=6.dp),fontSize=11.5.sp,color=p.muted)
      Text(c.spirits[i],Modifier.width(48.dp).padding(horizontal=4.dp),fontSize=11.5.sp,color=p.ink)
      Column(Modifier.width(136.dp).padding(horizontal=5.dp)) {
       Text(c.relatives[i]+c.ganZhiElements[i],fontSize=11.5.sp,color=p.ink,lineHeight=16.sp)
       if(hidden.isNotBlank()) Text(hidden,fontSize=10.5.sp,color=p.secondary,lineHeight=15.sp)
      }
      Row(Modifier.width(126.dp).padding(horizontal=5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
       LiuYaoBar(lines[i],moving,Modifier.width(48.dp))
       if(role.isNotBlank()) LiuBadge(role,false)
       if(moving) LiuBadge("动",true)
      }
      Text(c.changed?.let { it.relatives[i]+it.ganZhiElements[i] } ?: "—",Modifier.width(122.dp).padding(horizontal=5.dp),fontSize=11.5.sp,color=p.ink)
      Row(Modifier.width(124.dp).padding(horizontal=5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
       val ch=c.changed
       if(ch!=null) {
        val cv=ch.mark[i].digitToInt()
        LiuYaoBar(cv,false,Modifier.width(48.dp))
        val chRole=LiuyaoExport.role(data.changed,i)
        if(chRole.isNotBlank()) LiuBadge(chRole,false)
       } else Text("—",fontSize=11.5.sp,color=p.muted)
      }
     }
     if(i>0) HorizontalDivider(color=p.border.copy(alpha=0.6f))
    }
   }
  }

  // Casting Parameters Card
  WebCard {
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
    WebSectionTitle("起卦参数")
    Text(if(c.moving.isEmpty())"六爻皆静" else "${c.moving.size} 个动爻",fontSize=11.5.sp,fontWeight=FontWeight.Medium,color=p.primary)
   }
   Text("原始参数（初→上）：${lines.joinToString(", ")}",fontSize=12.sp,color=p.muted)
   Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
    for(i in 5 downTo 0) {
     val moving=lines[i]>2
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
      Text(LiuyaoExport.label(i),Modifier.width(36.dp),fontSize=12.sp,color=p.muted)
      LiuYaoBar(lines[i],moving,Modifier.width(88.dp))
      Text("${LiuyaoExport.lineName(lines[i])}（${lines[i]}）",fontSize=12.sp,color=if(moving) Color(0xFFC0392B) else p.muted,fontWeight=if(moving) FontWeight.SemiBold else FontWeight.Normal)
     }
    }
   }
   Text(LiuyaoExport.rule(record),fontSize=11.sp,lineHeight=16.sp,color=p.muted)
  }

  // Guaci & Yaoci Card
  WebCard {
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
    WebSectionTitle("卦辞与爻辞")
    Text(if(expanded)"收起原文 −" else "展开原文 +",fontSize=12.sp,fontWeight=FontWeight.Medium,color=p.primary,modifier=Modifier.clickable { expanded=!expanded }.padding(horizontal=2.dp))
   }
   guaciData[c.mark]?.let { Text(it["guaci"].asString,color=p.ink,fontSize=13.sp,lineHeight=19.sp) }
   if(expanded) Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
    HorizontalDivider(color=p.border.copy(alpha=0.7f))
    guaciData[c.mark]?.let { entry->
     entry["guaciDetailed"]?.asJsonArray?.forEach { o->o.asJsonObject.entrySet().forEach { e->Text(e.value.asString.trim(),fontSize=12.5.sp,color=p.ink,lineHeight=19.sp) } }
     entry["yaoci"]?.asJsonArray?.forEachIndexed { i,o->
      Text(o.asJsonObject["yao"].asString,color=if(i in c.moving) p.primary else p.ink,fontSize=13.sp,fontWeight=if(i in c.moving) FontWeight.SemiBold else FontWeight.Medium)
      Text(o.asJsonObject["yaoDetailed"].asString.trim(),fontSize=12.sp,color=p.muted,lineHeight=18.sp)
     }
    }
   }
  }
 }
}

@Composable private fun LiuMeta(label:String,value:String) {
 val p=LocalWebPalette.current
 Row(horizontalArrangement=Arrangement.spacedBy(4.dp),verticalAlignment=Alignment.CenterVertically) {
  if(label.isNotEmpty()) Text("$label：",color=p.muted,fontSize=12.sp)
  Text(value.ifBlank {"—"},color=if(label.isNotEmpty()) p.ink else p.muted,fontSize=12.sp,fontWeight=if(label.isNotEmpty()) FontWeight.Medium else FontWeight.Normal)
 }
}

@Composable private fun LiuTableHeader() {
 val p=LocalWebPalette.current
 Row(Modifier.fillMaxWidth().background(p.tint.copy(alpha=0.55f)).padding(vertical=7.dp),verticalAlignment=Alignment.CenterVertically) {
  Text("爻位",Modifier.width(44.dp).padding(horizontal=6.dp),fontSize=11.sp,fontWeight=FontWeight.Medium,color=p.muted)
  Text("六神",Modifier.width(48.dp).padding(horizontal=4.dp),fontSize=11.sp,fontWeight=FontWeight.Medium,color=p.muted)
  Text("六亲（含伏神）",Modifier.width(136.dp).padding(horizontal=5.dp),fontSize=11.sp,fontWeight=FontWeight.Medium,color=p.muted)
  Text("原卦",Modifier.width(126.dp).padding(horizontal=5.dp),fontSize=11.sp,fontWeight=FontWeight.Medium,color=p.muted)
  Text("变卦六亲",Modifier.width(122.dp).padding(horizontal=5.dp),fontSize=11.sp,fontWeight=FontWeight.Medium,color=p.muted)
  Text("变卦爻",Modifier.width(124.dp).padding(horizontal=5.dp),fontSize=11.sp,fontWeight=FontWeight.Medium,color=p.muted)
 }
 HorizontalDivider(color=p.border.copy(alpha=0.7f))
}

@Composable private fun LiuYaoBar(value:Int,moving:Boolean,modifier:Modifier=Modifier) {
 val p=LocalWebPalette.current
 val yang=value==1 || value==3
 val color=if(moving) Color(0xFFC0392B) else p.primary
 Row(modifier,horizontalArrangement=Arrangement.spacedBy(5.dp),verticalAlignment=Alignment.CenterVertically) {
  if(yang) Box(Modifier.fillMaxWidth().height(5.dp).background(color,RoundedCornerShape(999.dp)))
  else {
   Box(Modifier.weight(1f).height(5.dp).background(color,RoundedCornerShape(999.dp)))
   Box(Modifier.weight(1f).height(5.dp).background(color,RoundedCornerShape(999.dp)))
  }
 }
}

@Composable private fun LiuBadge(text:String,danger:Boolean) {
 val p=LocalWebPalette.current
 Surface(color=if(danger) Color(0xFFFBE9E4) else p.tint,shape=RoundedCornerShape(4.dp)) {
  Text(text,Modifier.padding(horizontal=4.dp,vertical=1.dp),fontSize=10.sp,fontWeight=FontWeight.SemiBold,color=if(danger) Color(0xFFC0392B) else p.primary)
 }
}
