package com.moosich.player.feature.library

import com.moosich.player.core.Dimensions as Rhythm
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import com.moosich.player.core.Artwork
import com.moosich.player.model.Track
import com.moosich.player.repository.*
import com.moosich.player.repository.Category
import com.moosich.player.repository.Sort
import kotlinx.coroutines.launch

@Composable
internal fun SearchTools(vm: LibraryViewModel, filter: BrowseQuery, state: LibraryUiState) {
    val focus = LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(horizontal = Rhythm.space, vertical = Rhythm.gap),
        verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(filter.search, { vm.query.value = filter.copy(search = it.take(128)) },
            Modifier.weight(1f).onSearchFocus { focused = it },
            placeholder = { Text("Search library") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = if (filter.search.isBlank()) null else ({
                Action(Icons.Rounded.Close, "Clear search") { vm.query.value = filter.copy(search = "") }
            }),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { vm.rememberSearch(); focus.clearFocus() }))
        Action(Icons.Rounded.Refresh, "Refresh library") { vm.perform { vm.library.scan(refreshArtwork = true) } }
    }
    if (focused && filter.search.isBlank()) LazyRow(
        contentPadding = PaddingValues(horizontal = Rhythm.space), horizontalArrangement = Arrangement.spacedBy(Rhythm.gap)
    ) {
        if (state.options.recent.isNotEmpty()) item {
            TextButton({ vm.options { it.copy(recent = emptyList()) } }) { Text("Clear history") }
        }
        items((state.options.recent + state.suggestions).distinct()) { term ->
            SuggestionChip(onClick = {
                vm.query.value = filter.copy(search = term, category = Category.Songs)
                vm.rememberSearch()
                focus.clearFocus()
            }, label = { Text(term) })
        }
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Rhythm.gap)) {
        Category.entries.forEach { category ->
            val selected = filter.category == category
            TextButton({ vm.query.value = filter.copy(category = category) }) {
                Text(category.name, style = MaterialTheme.typography.titleMedium, color =
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun Modifier.onSearchFocus(setFocused: (Boolean) -> Unit) =
    this.onFocusChanged { setFocused(it.isFocused) }

@Composable
internal fun SortTools(
    vm: LibraryViewModel, options: LibraryOptions, results: Results,
    filter: BrowseQuery, scroll: LazyListState, addFolder: () -> Unit
) {
    var sortMenu by remember { mutableStateOf(false) }
    var jumpMenu by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Row(Modifier.fillMaxWidth().padding(horizontal = Rhythm.space), verticalAlignment = Alignment.CenterVertically) {
        if (filter.category == Category.Songs) {
            Box {
                TextButton({ sortMenu = true }) { Text(if (options.sort == Sort.Added) "Date added" else options.sort.name) }
                DropdownMenu(sortMenu, { sortMenu = false }) {
                    Sort.entries.forEach { sort ->
                        DropdownMenuItem({ Text(if (sort == Sort.Added) "Date added" else sort.name) }, {
                            vm.options { it.copy(sort = sort) }
                            sortMenu = false
                        })
                    }
                }
            }
            Action(if (options.descending) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                if (options.descending) "Sort ascending" else "Sort descending") {
                vm.options { it.copy(descending = !it.descending) }
            }
            Spacer(Modifier.weight(1f))
            Text(count(results.tracks.size), style = MaterialTheme.typography.bodySmall)
            if (results.tracks.size > 100) Box {
                Action(Icons.Rounded.LowPriority, "Jump to song") { jumpMenu = true }
                DropdownMenu(jumpMenu, { jumpMenu = false }) {
                    val step = maxOf(50, results.tracks.size / 50)
                    for (index in results.tracks.indices step step) {
                        DropdownMenuItem({ Text("${index + 1}   ${results.tracks[index].title.take(18)}") }, {
                            jumpMenu = false
                            scope.launch {
                                val start = (scroll.layoutInfo.totalItemsCount - results.tracks.size).coerceAtLeast(0)
                                scroll.scrollToItem(start + index)
                            }
                        })
                    }
                }
            }
        } else {
            Text(filter.category.name, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            if (filter.category == Category.Folders) {
                Action(Icons.Rounded.CreateNewFolder, "Add folder", action = addFolder)
            }
            val grid = options.gridFor(filter.category)
            Action(if (grid) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                if (grid) "List view" else "Grid view") {
                vm.options { it.toggleGrid(filter.category) }
            }
        }
    }
}

internal fun LazyListScope.groupRows(
    results: Results, category: Category, columns: Int, grid: Boolean, open: (Track) -> Unit
) {
    if (grid) {
        items((results.groups.size + columns - 1) / columns) { row ->
            Row(Modifier.fillMaxWidth().padding(horizontal = Rhythm.space, vertical = Rhythm.gap),
                horizontalArrangement = Arrangement.spacedBy(Rhythm.space)) {
                repeat(columns) { column ->
                    val group = results.groups.getOrNull(row * columns + column)
                    if (group.isNullOrEmpty()) Spacer(Modifier.weight(1f))
                    else {
                        val track = group.first()
                        Column(Modifier.weight(1f).clickable { open(track) }) {
                            Artwork(track, Modifier.fillMaxWidth().aspectRatio(1f).clip(MaterialTheme.shapes.small))
                            val subtitle = if (category == Category.Albums)
                                track.albumArtist ?: track.artist ?: "Unknown artist" else count(group.size)
                            Label(track.group(category), subtitle,
                                Modifier.padding(top = Rhythm.gap))
                            if (category == Category.Albums) Text(count(group.size), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    } else items(results.groups) { group ->
        val track = group.first()
        val artist = if (category == Category.Albums) (track.albumArtist ?: track.artist)?.plus("  ") else null
        LibraryRow(track.group(category), artist.orEmpty() + count(group.size), track, { open(track) })
    }
}
