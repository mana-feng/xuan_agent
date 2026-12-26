package com.xuan.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.Collator
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val PAGE_SIZE = 15

private fun SavedChart.historyGender(): Int? = when (result.type) {
    "qimen" -> null
    "liuyao" -> input.gender.takeUnless { result.metadata["性别填写"] == "false" }
    else -> input.gender
}

private fun chartEventVerb(type: String): String = when (type) {
    "liuyao" -> "起卦"
    "qimen" -> "起局"
    else -> "出生"
}

internal fun historyRecordSubtitle(record: SavedChart): String {
    val event = chartEventVerb(record.result.type)
    val gender = record.historyGender()?.let { if (it == 0) " · 男" else " · 女" }.orEmpty()
    return "${chartTypeName(record.result.type)} · $event：${record.input.civil}$gender"
}

internal fun historyCompactSubtitle(record: SavedChart): String =
    "${chartTypeName(record.result.type)} · ${chartEventVerb(record.result.type)} ${record.input.civil}"

internal fun historyShortDate(time: Long, nowYear: Int = LocalDate.now(ZoneId.systemDefault()).year): String {
    val z = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault())
    return DateTimeFormatter.ofPattern(if (z.year == nowYear) "MM-dd" else "yy-MM-dd").format(z)
}

private fun <T> sortTitles(items: List<T>, title: (T) -> String): List<T> {
    val collator = Collator.getInstance(Locale.CHINA).apply { strength = Collator.PRIMARY }
    return items.sortedWith { a, b -> collator.compare(title(a), title(b)) }
}

internal fun sortHistoryCharts(records: List<SavedChart>, byTitle: Boolean, descending: Boolean): List<SavedChart> {
    val sorted = if (byTitle) sortTitles(records) { it.result.title } else records.sortedBy { it.createdAt }
    return if (descending) sorted.asReversed() else sorted
}

@Composable
fun WebHistoryPage(
    state: AppState, model: ChartViewModel, openRecord: (SavedChart) -> Unit, openChat: (Conversation) -> Unit,
    exportAll: () -> Unit, importAll: () -> Unit, exportChart: (SavedChart) -> Unit, exportChat: (Conversation) -> Unit,
    startExploring: () -> Unit = {}, chatOnly: Boolean = false,
) {
    val p = LocalWebPalette.current
    var query by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf("all") }
    var gender by rememberSaveable { mutableStateOf<Int?>(null) }
    var sortName by rememberSaveable { mutableStateOf(false) }
    var descending by rememberSaveable { mutableStateOf(true) }
    var page by rememberSaveable { mutableIntStateOf(1) }
    var pendingChart by remember { mutableStateOf<SavedChart?>(null) }
    var pendingChat by remember { mutableStateOf<Conversation?>(null) }
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    val queryTrimmed = query.trim()
    val charts = remember(state.records, chatOnly, type, gender, queryTrimmed, sortName, descending) {
        if (chatOnly) emptyList() else {
            val matches = state.records.filter { record ->
                (type == "all" || type == record.result.type) && (gender == null || record.historyGender() == gender) &&
                    "${record.result.title} ${record.input.title} ${record.input.civil} ${chartTypeName(record.result.type)}".contains(queryTrimmed, true)
            }
            sortHistoryCharts(matches, sortName, descending)
        }
    }
    val chats = remember(state.conversations, chatOnly, queryTrimmed, sortName, descending) {
        if (!chatOnly) emptyList() else {
            val matches = state.conversations.filter { chat ->
                chat.title.contains(queryTrimmed, true) || chat.messages.any { it.content.contains(queryTrimmed, true) }
            }
            // The store returns conversations newest first.
            val sorted = if (sortName) sortTitles(matches) { it.title } else matches.asReversed()
            if (descending) sorted.asReversed() else sorted
        }
    }
    val total = charts.size + chats.size
    val totalPages = maxOf(1, (total + PAGE_SIZE - 1) / PAGE_SIZE)
    val currentPage = page.coerceIn(1, totalPages)
    val start = (currentPage - 1) * PAGE_SIZE
    val pageCharts = charts.drop(start).take(PAGE_SIZE)
    val pageChats = chats.drop(start).take(PAGE_SIZE)
    LaunchedEffect(query, type, gender, sortName, descending) { page = 1 }
    LaunchedEffect(totalPages) { if (page > totalPages) page = totalPages }
    fun reset() { query = ""; type = "all"; gender = null; sortName = false; descending = true; page = 1 }
    val filtered = queryTrimmed.isNotEmpty() || type != "all" || gender != null
    val hasFilterOrSort = type != "all" || gender != null || sortName || !descending
    val chatAvailable = !state.sending && !state.chatUnsaved
    val cardShape = RoundedCornerShape(14.dp)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HistorySearchRow(
            query = query,
            onQueryChange = { query = it },
            placeholder = if (chatOnly) "搜索对话" else "搜索姓名、问题或日期",
            filtersOpen = filtersOpen,
            hasCustomFilter = hasFilterOrSort,
            onToggleFilters = { filtersOpen = !filtersOpen },
            onRefresh = model::refreshRecords,
        )

        if (!chatOnly) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("all" to "全部", "bazi" to "八字", "ziwei" to "紫微", "liuyao" to "六爻", "qimen" to "奇门").forEach { (id, label) ->
                        CompactChip(label, type == id) { type = id; if (id == "qimen") gender = null }
                    }
                }
                Text("$total 条", fontSize = 11.sp, color = p.muted, maxLines = 1)
            }
        }

        if (filtersOpen) {
            Surface(Modifier.fillMaxWidth(), shape = cardShape, color = Color.White, border = BorderStroke(1.dp, p.border)) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("排序", fontSize = 12.sp, color = p.muted)
                        CompactChip(if (sortName) "按标题" else "按保存时间", false) { sortName = !sortName }
                        CompactChip(if (descending) "降序" else "升序", false) { descending = !descending }
                        Spacer(Modifier.weight(1f))
                        if (filtered || sortName || !descending) {
                            Text(
                                "重置",
                                fontSize = 12.sp,
                                color = p.primary,
                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = ::reset).padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                        }
                    }
                    if (!chatOnly && type != "qimen") {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("性别", fontSize = 12.sp, color = p.muted)
                            CompactChip("全部", gender == null) { gender = null }
                            CompactChip("男", gender == 0) { gender = 0 }
                            CompactChip("女", gender == 1) { gender = 1 }
                        }
                    }
                }
            }
        }

        Surface(Modifier.fillMaxWidth(), shape = cardShape, color = Color.White, border = BorderStroke(1.dp, p.border)) {
            if (total == 0) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        if (filtered) "没有符合条件的记录" else if (chatOnly) "暂无对话记录" else "暂无排盘记录",
                        fontFamily = FontFamily.Serif, fontSize = 18.sp, color = p.ink,
                    )
                    if (!filtered) {
                        if (!chatOnly) Text("排盘后点「保存到本机」，就能在这里打开。", fontSize = 12.sp, color = p.muted)
                        WebPrimaryButton(if (chatOnly) "去对话" else "去排盘", startExploring)
                    } else {
                        CompactChip("清除筛选", true, ::reset)
                    }
                }
            } else {
                Column {
                    pageCharts.forEachIndexed { index, record ->
                        if (index > 0) HorizontalDivider(Modifier.padding(start = 58.dp, end = 14.dp), thickness = 0.5.dp, color = p.border)
                        HistoryRow(
                            type = record.result.type,
                            title = record.result.title.ifBlank { "未命名命盘" },
                            genderLabel = record.historyGender()?.let { if (it == 0) "男" else "女" },
                            subtitle = historyCompactSubtitle(record),
                            trailingDate = historyShortDate(record.createdAt),
                            enabled = true,
                            open = { openRecord(record) },
                            export = { exportChart(record) },
                            delete = { pendingChart = record },
                        )
                    }
                    pageChats.forEachIndexed { index, chat ->
                        if (index > 0) HorizontalDivider(Modifier.padding(start = 58.dp, end = 14.dp), thickness = 0.5.dp, color = p.border)
                        val preview = chat.messages.lastOrNull()?.let { AgentActions.visibleText(it.content) }.orEmpty()
                        val meta = "${chat.messages.size} 条消息" +
                            (if (chat.chartText.isNotBlank()) " · 已关联盘面" else "") +
                            (if (preview.isNotBlank()) " · $preview" else "")
                        HistoryRow(
                            type = "chat",
                            title = chat.title.ifBlank { "未命名对话" },
                            genderLabel = null,
                            subtitle = meta,
                            trailingDate = "",
                            enabled = chatAvailable,
                            open = { openChat(chat) },
                            export = { exportChat(chat) },
                            delete = { pendingChat = chat },
                        )
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            val pages = if (totalPages > 1) " · 第 $currentPage/$totalPages 页" else ""
            Text("共 $total 条记录$pages", fontSize = 12.sp, color = p.muted, modifier = Modifier.weight(1f))
            if (filtered) {
                Text(
                    "清除筛选",
                    fontSize = 12.sp,
                    color = p.primary,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = ::reset).padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            if (totalPages > 1) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PagePill("上一页", currentPage > 1) { page = currentPage - 1 }
                PagePill("下一页", currentPage < totalPages) { page = currentPage + 1 }
            }
        }

        Surface(Modifier.fillMaxWidth(), shape = cardShape, color = Color.White, border = BorderStroke(1.dp, p.border)) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("本机备份", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.ink, modifier = Modifier.weight(1f))
                    Text("不含 API Key", fontSize = 11.sp, color = p.muted)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = exportAll,
                        modifier = Modifier.weight(1f).height(38.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, p.border),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    ) {
                        Icon(HistoryIcons.Upload, null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("导出备份", fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = importAll,
                        enabled = chatAvailable,
                        modifier = Modifier.weight(1f).height(38.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, p.border),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    ) {
                        Icon(HistoryIcons.Download, null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("导入备份", fontSize = 13.sp)
                    }
                }
                Text("导入时，同编号的记录将被备份中的内容替换。", fontSize = 11.sp, color = p.muted, lineHeight = 16.sp)
            }
        }
    }

    pendingChart?.let { record ->
        DeleteDialog("排盘", record.result.title, true, { pendingChart = null }) { model.deleteRecord(record.id) }
    }
    pendingChat?.let { chat ->
        DeleteDialog("对话", chat.title, chatAvailable, { pendingChat = null }) { model.deleteChat(chat.id) }
    }
}

@Composable
private fun HistorySearchRow(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    filtersOpen: Boolean,
    hasCustomFilter: Boolean,
    onToggleFilters: () -> Unit,
    onRefresh: () -> Unit,
) {
    val p = LocalWebPalette.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            Modifier.weight(1f).height(42.dp),
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            border = BorderStroke(1.dp, p.border),
        ) {
            Row(
                Modifier.fillMaxSize().padding(start = 12.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(HistoryIcons.Search, null, tint = p.muted, modifier = Modifier.size(16.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) Text(placeholder, fontSize = 13.sp, color = p.muted.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(color = p.ink, fontSize = 13.sp),
                        cursorBrush = SolidColor(p.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(30.dp).semantics { contentDescription = "清除" }) {
                        Icon(HistoryIcons.Close, null, tint = p.muted, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }

        Surface(
            onClick = onToggleFilters,
            modifier = Modifier.size(42.dp).semantics { contentDescription = if (filtersOpen) "收起筛选" else "筛选与排序" },
            shape = RoundedCornerShape(12.dp),
            color = if (filtersOpen || hasCustomFilter) p.tint else Color.White,
            border = BorderStroke(1.dp, if (filtersOpen || hasCustomFilter) p.primary.copy(alpha = 0.35f) else p.border),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(HistoryIcons.Sliders, null, tint = if (filtersOpen || hasCustomFilter) p.primary else p.ink, modifier = Modifier.size(18.dp))
                if (hasCustomFilter) {
                    Box(Modifier.align(Alignment.TopEnd).padding(7.dp).size(6.dp).clip(CircleShape).background(p.primary))
                }
            }
        }

        Surface(
            onClick = onRefresh,
            modifier = Modifier.size(42.dp).semantics { contentDescription = "刷新记录" },
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            border = BorderStroke(1.dp, p.border),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(HistoryIcons.Refresh, null, tint = p.ink, modifier = Modifier.size(17.dp))
            }
        }
    }
}

@Composable
private fun CompactChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val p = LocalWebPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) p.tint else Color.White,
        border = BorderStroke(1.dp, if (selected) p.primary.copy(alpha = 0.35f) else p.border),
    ) {
        Text(
            text,
            Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = if (selected) p.primary else p.muted,
            maxLines = 1,
        )
    }
}

@Composable
private fun PagePill(text: String, enabled: Boolean, onClick: () -> Unit) {
    val p = LocalWebPalette.current
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        color = Color.White,
        border = BorderStroke(1.dp, if (enabled) p.border else p.border.copy(alpha = 0.5f)),
    ) {
        Text(
            text,
            Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            fontSize = 12.sp,
            color = if (enabled) p.primary else p.muted.copy(alpha = 0.45f),
            maxLines = 1,
        )
    }
}

@Composable
private fun HistoryRow(
    type: String,
    title: String,
    genderLabel: String?,
    subtitle: String,
    trailingDate: String,
    enabled: Boolean,
    open: () -> Unit,
    export: () -> Unit,
    delete: () -> Unit,
) {
    val p = LocalWebPalette.current
    var menuOpen by remember { mutableStateOf(false) }
    val (badgeBg, badgeFg, badgeSymbol) = when (type) {
        "qimen" -> Triple(Color(0xFFFCF2E8), Color(0xFFAA5B26), "▦")
        "liuyao" -> Triple(Color(0xFFE9F5F1), Color(0xFF1E755B), "☷")
        "ziwei" -> Triple(Color(0xFFF1ECFA), Color(0xFF6B4FA8), "✦")
        "chat" -> Triple(p.tint, p.primary, "")
        else -> Triple(p.tint, p.primary, "八")
    }

    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = open).padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(color = badgeBg, shape = RoundedCornerShape(9.dp)) {
            Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                if (type == "chat") {
                    Icon(HistoryIcons.ChatBubble, null, tint = badgeFg, modifier = Modifier.size(16.dp))
                } else {
                    Text(badgeSymbol, fontSize = 15.sp, color = badgeFg)
                }
            }
        }

        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, Modifier.weight(1f, fill = false), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (genderLabel != null) {
                        val isMale = genderLabel == "男"
                        Surface(
                            color = if (isMale) Color(0xFFEAF3FB) else Color(0xFFFCEEF2),
                            shape = RoundedCornerShape(4.dp),
                        ) {
                            Text(
                                genderLabel,
                                Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isMale) Color(0xFF1F6BA6) else Color(0xFFB3486B),
                            )
                        }
                    }
                }
                if (trailingDate.isNotBlank()) {
                    Text(trailingDate, fontSize = 11.sp, color = p.muted.copy(alpha = 0.85f), maxLines = 1)
                }
            }
            Text(subtitle, fontSize = 12.sp, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        Box {
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier.size(36.dp).semantics { contentDescription = "更多操作：$title" },
            ) {
                Icon(HistoryIcons.MoreVertical, null, tint = p.muted, modifier = Modifier.size(18.dp))
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                modifier = Modifier.background(Color.White),
            ) {
                DropdownMenuItem(
                    text = { Text("导出记录", fontSize = 13.sp, color = p.ink) },
                    leadingIcon = { Icon(HistoryIcons.Upload, null, tint = p.ink, modifier = Modifier.size(16.dp)) },
                    onClick = { menuOpen = false; export() },
                )
                DropdownMenuItem(
                    text = { Text("删除记录", fontSize = 13.sp, color = MaterialTheme.colorScheme.error) },
                    leadingIcon = { Icon(HistoryIcons.Trash, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp)) },
                    enabled = enabled,
                    onClick = { menuOpen = false; delete() },
                )
            }
        }
    }
}

@Composable
private fun DeleteDialog(kind: String, title: String, enabled: Boolean, dismiss: () -> Unit, confirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("删除确认") },
        text = { Text("确定要删除这条${kind}记录吗？\n$title") },
        confirmButton = { TextButton(onClick = { confirm(); dismiss() }, enabled = enabled) { Text("删除", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = dismiss) { Text("取消") } },
    )
}
