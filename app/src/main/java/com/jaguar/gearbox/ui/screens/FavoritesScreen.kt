package com.jaguar.gearbox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.jaguar.gearbox.R
import com.jaguar.gearbox.data.FavoritesStore
import com.jaguar.gearbox.data.Tool
import com.jaguar.gearbox.data.ToolSearchCatalog
import com.jaguar.gearbox.data.localizedLabel
import com.jaguar.gearbox.data.localizedName
import com.jaguar.gearbox.logic.favoriteDragTranslation
import com.jaguar.gearbox.logic.favoriteEdgeScrollVelocity
import kotlinx.coroutines.launch

/** A personal launcher first; editing is a deliberate, accessible mode. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    tools: List<Tool>, favorites: FavoritesStore, onOpenTool: (Tool) -> Unit,
    onOpenPreset: ((String, Map<String, String>) -> Unit)? = null,
    onManagePresets: (() -> Unit)? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val toolsByRoute = remember(tools) { tools.associateBy { it.route } }
    val favTools = favorites.favorites.mapNotNull { toolsByRoute[it] }
    var showPresets by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var choosing by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var draggedRoute by remember { mutableStateOf<String?>(null) }
    var dragCenter by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val edgePx = with(density) { 64.dp.toPx() }
    val maxSpeedPx = with(density) { 480.dp.toPx() }
    val chooseFocus = remember { FocusRequester() }
    val rowFocus = remember { mutableMapOf<String, FocusRequester>() }
    var returnToChoose by remember { mutableStateOf(false) }
    var returnToRoute by remember { mutableStateOf<String?>(null) }
    fun finishDrag() {
        draggedRoute = null
    }

    fun reorderAtPointer() {
        val route = draggedRoute ?: return
        val visible = listState.layoutInfo.visibleItemsInfo
        val current = visible.firstOrNull { it.key == route } ?: return
        val target = visible.firstOrNull {
            it.key != route && it.key in favorites.favorites &&
                    dragCenter >= it.offset && dragCenter < it.offset + it.size &&
                    ((it.index > current.index && dragCenter > it.offset + it.size / 2f) ||
                            (it.index < current.index && dragCenter < it.offset + it.size / 2f))
        } ?: return
        favorites.move(
            favorites.favorites.indexOf(route),
            favorites.favorites.indexOf(target.key as String)
        )
    }
    LaunchedEffect(draggedRoute) {
        if (draggedRoute == null) return@LaunchedEffect
        var previous = withFrameNanos { it }
        while (draggedRoute != null) {
            val now = withFrameNanos { it }
            val seconds = ((now - previous) / 1_000_000_000f).coerceIn(0f, 0.032f)
            previous = now
            reorderAtPointer()
            val layout = listState.layoutInfo
            val velocity = favoriteEdgeScrollVelocity(
                dragCenter, layout.viewportStartOffset.toFloat(),
                layout.viewportEndOffset.toFloat(), edgePx, maxSpeedPx
            )
            if (velocity != 0f) listState.scrollBy(velocity * seconds)
            // Translation is derived from the new item offset, so consumed scroll cannot drift it.
        }
    }
    LaunchedEffect(returnToChoose, choosing) {
        if (returnToChoose && !choosing) {
            listState.scrollToItem(0)
            withFrameNanos { }
            chooseFocus.requestFocus()
            returnToChoose = false
        }
    }
    LaunchedEffect(returnToRoute) {
        val route = returnToRoute ?: return@LaunchedEffect
        val index = favTools.indexOfFirst { it.route == route }
        if (index >= 0) {
            listState.scrollToItem(index + 1) // header is the first lazy item
            withFrameNanos { }
            rowFocus[route]?.requestFocus()
        }
        returnToRoute = null
    }

    if (showPresets && onOpenPreset != null) FavoritePresetsDialog(
        onDismiss = { showPresets = false },
        onManage = onManagePresets?.let { manage -> { showPresets = false; manage() } },
        onOpen = { route, inputs -> showPresets = false; onOpenPreset(route, inputs) },
    )

    BackHandler(enabled = editing && !choosing) { finishDrag(); editing = false }
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) }) { insets ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(insets),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "favorites_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        context.getString(R.string.screen_your_toolbox),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        context.getString(R.string.screen_your_everyday_tools_one_tap_away),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = { finishDrag(); choosing = true },
                            modifier = Modifier.focusRequester(chooseFocus)
                        ) {
                            Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text(
                            context.getString(R.string.screen_choose_tools)
                        )
                        }
                        if (favTools.isNotEmpty()) TextButton(onClick = {
                            finishDrag(); editing = !editing
                        }) {
                            Text(
                                if (editing) context.getString(R.string.screen_done) else context.getString(
                                    R.string.screen_edit
                                )
                            )
                        }
                    }
                    if (onOpenPreset != null && !editing) OutlinedButton(onClick = {
                        finishDrag(); showPresets = true
                    }) {
                        Icon(Icons.Default.Bookmarks, null); Spacer(Modifier.width(8.dp)); Text(
                        context.getString(R.string.shared_presets)
                    )
                    }
                    if (editing) Text(
                        context.getString(R.string.screen_drag_a_handle_or_use_the_arrows_to_reorder_remove_a_tool_with_the),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            if (favTools.isEmpty()) item(key = "favorites_empty") {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.StarOutline, null, Modifier.size(32.dp))
                        Text(
                            context.getString(R.string.screen_make_this_space_yours),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(context.getString(R.string.screen_choose_the_tools_you_reach_for_most_their_order_is_always_yours_t))
                    }
                }
            }
            itemsIndexed(favTools, key = { _, tool -> tool.route }) { index, tool ->
                val isDragged = tool.route == draggedRoute
                val focusRequester = rowFocus.getOrPut(tool.route) { FocusRequester() }
                fun moveBy(delta: Int): Boolean {
                    val target = favTools.getOrNull(index + delta) ?: return false
                    finishDrag()
                    favorites.move(
                        favorites.favorites.indexOf(tool.route),
                        favorites.favorites.indexOf(target.route)
                    )
                    return true
                }

                val moveUp =
                    context.getString(R.string.screen_move_1_s_up, tool.localizedName(context))
                val moveDown =
                    context.getString(R.string.screen_move_1_s_down, tool.localizedName(context))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp)
                        .graphicsLayer {
                            val slot =
                                listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == tool.route }
                            translationY = if (isDragged && slot != null) favoriteDragTranslation(
                                dragCenter,
                                slot.offset,
                                slot.size
                            ) else 0f
                        }
                        .zIndex(if (isDragged) 1f else 0f)
                        .then(
                            if (!editing) Modifier
                                .focusRequester(focusRequester)
                                .clickable { onOpenTool(tool) } else Modifier)
                        .semantics {
                            stateDescription = context.getString(
                                R.string.screen_1_s_of_2_s,
                                index + 1,
                                favTools.size
                            )
                            if (editing) customActions = buildList {
                                if (index > 0) add(CustomAccessibilityAction(moveUp) { moveBy(-1) })
                                if (index < favTools.lastIndex) add(
                                    CustomAccessibilityAction(
                                        moveDown
                                    ) { moveBy(1) })
                            }
                        },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    elevation = CardDefaults.cardElevation(if (isDragged) 8.dp else 0.dp),
                ) {
                    Column(Modifier
                        .fillMaxWidth()
                        .padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                tool.icon,
                                null,
                                Modifier.size(28.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp)) {
                                Text(
                                    tool.localizedName(context),
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    tool.category.localizedLabel(context),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (editing) IconButton(
                                modifier = Modifier.focusRequester(
                                    focusRequester
                                ), onClick = {
                                    finishDrag()
                                    val position = favorites.favorites.indexOf(tool.route)
                                    favorites.toggle(tool.route)
                                    scope.launch {
                                        snackbar.currentSnackbarData?.dismiss()
                                        if (snackbar.showSnackbar(
                                                context.getString(
                                                    R.string.screen_1_s_removed,
                                                    tool.localizedName(context)
                                                ),
                                                context.getString(R.string.screen_undo),
                                                duration = SnackbarDuration.Short
                                            ) == SnackbarResult.ActionPerformed
                                        ) {
                                            favorites.restore(tool.route, position)
                                            returnToRoute = tool.route
                                        }
                                    }
                                }) {
                                Icon(
                                    Icons.Default.RemoveCircleOutline,
                                    context.getString(
                                        R.string.screen_remove_1_s,
                                        tool.localizedName(context)
                                    )
                                )
                            }
                        }
                        if (editing) Row(
                            Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { moveBy(-1) },
                                enabled = index > 0
                            ) { Icon(Icons.Default.ArrowUpward, moveUp) }
                            IconButton(
                                onClick = { moveBy(1) },
                                enabled = index < favTools.lastIndex
                            ) { Icon(Icons.Default.ArrowDownward, moveDown) }
                            Icon(
                                Icons.Default.DragHandle,
                                context.getString(
                                    R.string.screen_drag_to_reorder_1_s,
                                    tool.localizedName(context)
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .pointerInput(tool.route) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == tool.route }
                                                    ?.let { slot ->
                                                        dragCenter = slot.offset + slot.size / 2f
                                                        draggedRoute = tool.route
                                                    }
                                            },
                                            onDragEnd = { finishDrag() },
                                            onDragCancel = { finishDrag() },
                                            onDrag = { change, delta ->
                                                change.consume()
                                                val viewport = listState.layoutInfo
                                                dragCenter = (dragCenter + delta.y).coerceIn(
                                                    viewport.viewportStartOffset.toFloat() + 1f,
                                                    viewport.viewportEndOffset.toFloat() - 1f
                                                )
                                                reorderAtPointer()
                                            },
                                        )
                                    })
                        }
                    }
                }
            }
        }
    }
    if (choosing) ChooseFavoriteTools(
        tools,
        favorites,
        onDismiss = { choosing = false; returnToChoose = true })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChooseFavoriteTools(
    tools: List<Tool>,
    favorites: FavoritesStore,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable(
        stateSaver = listSaver<Set<String>, String>(
            save = { it.toList() }, restore = { it.toSet() },
        )
    ) { mutableStateOf(emptySet()) }
    // Share task aliases and ranking with Home; choosing favorites never invokes an operation.
    val matches = remember(context, query, tools) {
        ToolSearchCatalog.search(context, query.trim(), tools).map { it.tool }
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                context.getString(R.string.screen_choose_tools),
                style = MaterialTheme.typography.headlineSmall
            )
            OutlinedTextField(
                query,
                { query = it },
                Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(context.getString(R.string.layout_search_tools)) },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                placeholder = { Text(context.getString(R.string.discovery_search_example)) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                        Icon(Icons.Default.Clear, context.getString(R.string.layout_clear_search))
                    }
                })
            LazyColumn(Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 420.dp)) {
                if (matches.isEmpty()) item {
                    Column(Modifier.padding(vertical = 12.dp)) {
                        Text(context.getString(R.string.screen_no_matching_tools))
                        SearchRecovery(query, tools, { query = it })
                    }
                }
                items(matches, key = { it.route }) { tool ->
                    val existing = favorites.isFavorite(tool.route)
                    val checked = existing || tool.route in selected
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .toggleable(checked, enabled = !existing, role = Role.Checkbox) {
                                selected = if (it) selected + tool.route else selected - tool.route
                            }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked, onCheckedChange = null, enabled = !existing)
                        Icon(tool.icon, null, Modifier
                            .padding(horizontal = 8.dp)
                            .size(24.dp))
                        Column(Modifier.weight(1f)) {
                            Text(tool.localizedName(context))
                            Text(
                                if (existing) context.getString(R.string.screen_already_in_favorites) else tool.category.localizedLabel(
                                    context
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text(context.getString(R.string.screen_cancel)) }
                Button(enabled = selected.isNotEmpty(), onClick = {
                    favorites.addAll(tools.filter { it.route in selected }
                        .map { it.route }); onDismiss()
                }) { Text(context.getString(R.string.screen_add_1_s, selected.size)) }
            }
        }
    }
}


/** Explicit launcher only: selection imports saved setup and never presses Generate/Start. */
@Composable
private fun FavoritePresetsDialog(
    onDismiss: () -> Unit,
    onOpen: (String, Map<String, String>) -> Unit,
    onManage: (() -> Unit)? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val store = remember(context) { com.jaguar.gearbox.data.ToolMemoryStore(context) }
    var presets by remember { mutableStateOf<List<com.jaguar.gearbox.data.SavedToolItem>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(store) {
        presets =
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { store.presets() }
        loaded = true
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(context.getString(R.string.shared_presets)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(context.getString(R.string.screen_open_a_saved_setup_without_pressing_generate_or_start_live_calcul))
                if (!loaded) Text(context.getString(R.string.screen_loading_presets))
                else if (presets.isEmpty()) Text(context.getString(R.string.screen_no_saved_presets_yet))
                LazyColumn(Modifier.heightIn(max = 400.dp)) {
                    items(presets, key = { it.id }) { preset ->
                        val tool = com.jaguar.gearbox.data.Tools.byRoute(preset.route)
                        ListItem(
                            headlineContent = { Text(preset.name) },
                            supportingContent = {
                                Text(
                                    tool?.localizedName(context)
                                        ?: context.getString(R.string.screen_tool_unavailable)
                                )
                            },
                            modifier = Modifier.clickable(enabled = tool != null) {
                                onOpen(
                                    preset.route,
                                    preset.inputs
                                )
                            })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(context.getString(R.string.screen_close_presets)) } },
        dismissButton = {
            if (onManage != null) TextButton(onClick = onManage) {
                Text(
                    context.getString(
                        R.string.workbench_manage_presets
                    )
                )
            }
        })
}
