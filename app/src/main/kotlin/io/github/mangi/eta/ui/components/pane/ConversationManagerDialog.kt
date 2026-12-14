package io.github.mangi.eta.ui.components.pane

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.mangi.eta.R
import io.github.mangi.eta.ui.components.DialogActions
import io.github.mangi.eta.ui.components.currentGlassOverlayBackdrop
import io.github.mangi.eta.ui.model.ConversationSummaryUi
import org.json.JSONArray
import org.json.JSONObject
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.Sort1
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 会话管理（Compose 版）。
 *
 * 全部颜色与文字样式取自 MiuixTheme，因此浅色 / 深色 / 主题预设 / 莫奈取色切换时随应用主题一起变化，
 * 不再依赖平台 AlertDialog 与原生 View 的固定配色。
 */

private const val MARKS_PREFS_NAME = "session_manager_marks_v1"

/** 单会话的标记；按会话 id 分键存储，避免整表读改写互相覆盖。 */
private data class ConversationMark(
    val favorite: Boolean = false,
    val review: Boolean = false,
    val priority: Int = 0,
    val tags: List<String> = emptyList(),
    val note: String = "",
)

private enum class ManagerFilter { All, Favorites, Review }

private enum class ManagerSort { Recent, Title, Priority }

/** 返回 null 表示存储内容不可解析，调用方只提示失败，绝不静默覆盖用户原有数据。 */
private fun readMark(context: Context, id: String): ConversationMark? {
    val raw = context.getSharedPreferences(MARKS_PREFS_NAME, Context.MODE_PRIVATE)
        .getString(id, null) ?: return ConversationMark()
    return runCatching {
        val json = JSONObject(raw)
        val tags = json.optJSONArray("tags") ?: JSONArray()
        ConversationMark(
            favorite = json.optBoolean("favorite"),
            review = json.optBoolean("reviewLater"),
            priority = json.optInt("priority").coerceIn(0, 3),
            tags = (0 until tags.length()).map { tags.getString(it) },
            note = json.optString("note"),
        )
    }.getOrNull()
}

private fun writeMark(context: Context, id: String, mark: ConversationMark): Boolean {
    val json = JSONObject()
        .put("version", 1)
        .put("favorite", mark.favorite)
        .put("reviewLater", mark.review)
        .put("priority", mark.priority)
        .put("tags", JSONArray(mark.tags))
        .put("note", mark.note)
    return context.getSharedPreferences(MARKS_PREFS_NAME, Context.MODE_PRIVATE)
        .edit().putString(id, json.toString()).commit()
}

private fun parseTags(raw: String): List<String> = raw
    .split(',', '，')
    .map { it.trim() }
    .filter { it.isNotEmpty() }
    .distinct()

@Composable
internal fun ConversationManagerDialog(
    show: Boolean,
    conversations: List<ConversationSummaryUi>,
    onOpenConversation: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var retained by remember { mutableStateOf<List<ConversationSummaryUi>>(emptyList()) }
    if (show) retained = conversations
    val searchState = remember { TextFieldState() }
    var filter by remember { mutableStateOf(ManagerFilter.All) }
    var sort by remember { mutableStateOf(ManagerSort.Recent) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var marksRevision by remember { mutableIntStateOf(0) }

    // 每次重新打开都回到干净状态，避免上次的搜索词或编辑残留。
    LaunchedEffect(show) {
        if (show) {
            searchState.clearText()
            filter = ManagerFilter.All
            sort = ManagerSort.Recent
            editingId = null
        }
    }

    val marksById = remember(retained, marksRevision) {
        retained.associate { it.id to (readMark(context, it.id) ?: ConversationMark()) }
    }
    val query = searchState.text.toString().trim()
    val visible = remember(retained, marksById, query, filter, sort) {
        val matched = retained.filter { item ->
            val mark = marksById[item.id] ?: ConversationMark()
            val matchesFilter = when (filter) {
                ManagerFilter.All -> true
                ManagerFilter.Favorites -> mark.favorite
                ManagerFilter.Review -> mark.review
            }
            matchesFilter && (
                query.isEmpty() ||
                    item.title.contains(query, ignoreCase = true) ||
                    item.id.contains(query, ignoreCase = true) ||
                    mark.note.contains(query, ignoreCase = true) ||
                    mark.tags.any { it.contains(query, ignoreCase = true) }
                )
        }
        when (sort) {
            ManagerSort.Recent -> matched.sortedByDescending { it.updatedAtMillis }
            ManagerSort.Title -> matched.sortedBy { it.title.lowercase() }
            ManagerSort.Priority -> matched.sortedWith(
                compareByDescending<ConversationSummaryUi> { marksById[it.id]?.priority ?: 0 }
                    .thenByDescending { it.updatedAtMillis },
            )
        }
    }

    val editing = editingId?.let { id -> retained.firstOrNull { it.id == id } }
    val backdrop = currentGlassOverlayBackdrop()

    GlassDialog(
        show = show,
        backdrop = backdrop,
        title = stringResource(
            if (editing != null) R.string.session_manager_edit else R.string.session_manager_title,
        ),
        onDismissRequest = {
            if (editingId != null) editingId = null else onDismiss()
        },
        onDismissFinished = { if (!show) editingId = null },
    ) {
        if (editing != null) {
            ConversationMarkEditor(
                item = editing,
                onCancel = { editingId = null },
                onSaved = {
                    marksRevision++
                    editingId = null
                },
            )
        } else {
            ManagerListContent(
                visible = visible,
                marksById = marksById,
                searchState = searchState,
                filter = filter,
                sort = sort,
                onFilterChange = { filter = it },
                onSortChange = { sort = it },
                onOpen = { item -> onOpenConversation(item.id) },
                onEdit = { item -> editingId = item.id },
                onClose = onDismiss,
            )
        }
    }
}

@Composable
private fun ManagerListContent(
    visible: List<ConversationSummaryUi>,
    marksById: Map<String, ConversationMark>,
    searchState: TextFieldState,
    filter: ManagerFilter,
    sort: ManagerSort,
    onFilterChange: (ManagerFilter) -> Unit,
    onSortChange: (ManagerSort) -> Unit,
    onOpen: (ConversationSummaryUi) -> Unit,
    onEdit: (ConversationSummaryUi) -> Unit,
    onClose: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 540.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        GlassTextField(
            state = searchState,
            lineLimits = TextFieldLineLimits.SingleLine,
            label = stringResource(R.string.session_manager_search),
            useLabelAsPlaceholder = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ManagerChip(
                text = stringResource(R.string.session_manager_all),
                selected = filter == ManagerFilter.All,
                onClick = { onFilterChange(ManagerFilter.All) },
                modifier = Modifier.weight(1f),
            )
            ManagerChip(
                text = stringResource(R.string.session_manager_favorites),
                selected = filter == ManagerFilter.Favorites,
                onClick = { onFilterChange(ManagerFilter.Favorites) },
                modifier = Modifier.weight(1f),
            )
            ManagerChip(
                text = stringResource(R.string.session_manager_review_filter),
                selected = filter == ManagerFilter.Review,
                onClick = { onFilterChange(ManagerFilter.Review) },
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                painter = rememberSymbolPainter(MiuixIcons.Symbol.Sort1),
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = colors.onSurfaceVariantSummary,
            )
            ManagerChip(
                text = stringResource(R.string.session_manager_recent),
                selected = sort == ManagerSort.Recent,
                onClick = { onSortChange(ManagerSort.Recent) },
                modifier = Modifier.weight(1f),
            )
            ManagerChip(
                text = stringResource(R.string.session_manager_sort_title),
                selected = sort == ManagerSort.Title,
                onClick = { onSortChange(ManagerSort.Title) },
                modifier = Modifier.weight(1f),
            )
            ManagerChip(
                text = stringResource(R.string.session_manager_priority),
                selected = sort == ManagerSort.Priority,
                onClick = { onSortChange(ManagerSort.Priority) },
                modifier = Modifier.weight(1f),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (visible.isEmpty()) {
                Text(
                    text = stringResource(R.string.session_manager_empty),
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                )
            } else {
                visible.forEach { item ->
                    ConversationManagerRow(
                        item = item,
                        mark = marksById[item.id] ?: ConversationMark(),
                        onOpen = { onOpen(item) },
                        onEdit = { onEdit(item) },
                    )
                }
            }
        }
        GlassDialogButton(
            onClick = onClose,
            role = GlassDialogButtonRole.Normal,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.session_manager_close),
                style = MiuixTheme.textStyles.button,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ManagerChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Text(
        text = text,
        style = MiuixTheme.textStyles.footnote1,
        color = if (selected) colors.onPrimary else colors.onSurfaceVariantSummary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) colors.primary else colors.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

@Composable
private fun ConversationManagerRow(
    item: ConversationSummaryUi,
    mark: ConversationMark,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceContainer)
            .clickable(onClick = onOpen)
            .padding(start = 14.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.title,
                style = MiuixTheme.textStyles.body2,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = buildList {
                if (mark.favorite) add("★")
                if (mark.review) add("◷")
                if (mark.priority > 0) add("P${mark.priority}")
                if (mark.tags.isNotEmpty()) add(mark.tags.joinToString(" · "))
                if (mark.note.isNotBlank()) add("✎")
            }
            if (meta.isNotEmpty()) {
                Text(
                    text = meta.joinToString("  "),
                    style = MiuixTheme.textStyles.footnote2,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(
            onClick = onEdit,
            minWidth = 32.dp,
            minHeight = 32.dp,
        ) {
            Icon(
                painter = rememberSymbolPainter(MiuixIcons.Symbol.Edit),
                contentDescription = stringResource(R.string.session_manager_edit),
                modifier = Modifier.size(17.dp),
                tint = colors.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun ConversationMarkEditor(
    item: ConversationSummaryUi,
    onCancel: () -> Unit,
    onSaved: () -> Unit,
) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    // 只在切换会话时读取一次，避免重组时反复访问 SharedPreferences。
    val initial = remember(item.id) { readMark(context, item.id) }
    var favorite by remember(item.id) { mutableStateOf(initial?.favorite == true) }
    var review by remember(item.id) { mutableStateOf(initial?.review == true) }
    var priority by remember(item.id) { mutableIntStateOf(initial?.priority ?: 0) }
    val tagsState = remember(item.id) {
        TextFieldState(initial?.tags?.joinToString(", ").orEmpty())
    }
    val noteState = remember(item.id) {
        TextFieldState(initial?.note.orEmpty())
    }
    var tagsError by remember(item.id) { mutableStateOf(false) }
    var saveFailed by remember(item.id) { mutableStateOf(initial == null) }

    Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 540.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MarkSwitchRow(
            label = stringResource(R.string.session_manager_favorite),
            checked = favorite,
            onCheckedChange = { favorite = it },
        )
        MarkSwitchRow(
            label = stringResource(R.string.session_manager_review),
            checked = review,
            onCheckedChange = { review = it },
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.session_manager_priority),
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    R.string.session_manager_none,
                    R.string.session_manager_low,
                    R.string.session_manager_medium,
                    R.string.session_manager_high,
                ).forEachIndexed { index, labelRes ->
                    ManagerChip(
                        text = stringResource(labelRes),
                        selected = priority == index,
                        onClick = { priority = index },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        GlassTextField(
            state = tagsState,
            lineLimits = TextFieldLineLimits.SingleLine,
            label = stringResource(R.string.session_manager_tags),
            useLabelAsPlaceholder = true,
            modifier = Modifier.fillMaxWidth(),
        )
        GlassTextField(
            state = noteState,
            lineLimits = TextFieldLineLimits.Default,
            label = stringResource(R.string.session_manager_note),
            useLabelAsPlaceholder = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (tagsError) {
            Text(
                text = stringResource(R.string.session_manager_tags_invalid),
                style = MiuixTheme.textStyles.footnote2,
                color = colors.error,
            )
        }
        if (saveFailed) {
            Text(
                text = stringResource(R.string.session_manager_save_failed),
                style = MiuixTheme.textStyles.footnote2,
                color = colors.error,
            )
        }
        DialogActions(
            confirmText = stringResource(R.string.session_manager_save),
            cancelText = stringResource(R.string.session_manager_cancel),
            onCancel = onCancel,
            onConfirm = {
                tagsError = false
                val tagList = parseTags(tagsState.text.toString())
                when {
                    tagList.size > 20 || tagList.any { it.length > 32 } -> tagsError = true
                    initial == null -> saveFailed = true
                    else -> {
                        val saved = writeMark(
                            context = context,
                            id = item.id,
                            mark = ConversationMark(
                                favorite = favorite,
                                review = review,
                                priority = priority,
                                tags = tagList,
                                note = noteState.text.toString(),
                            ),
                        )
                        if (saved) {
                            onSaved()
                        } else {
                            saveFailed = true
                        }
                    }
                }
            },
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun MarkSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
