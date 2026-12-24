@file:OptIn(ExperimentalMaterial3Api::class)

package com.svwb.cardlist.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.svwb.cardlist.data.Sv1Card

@Composable
fun Sv1ListScreen(vm: Sv1ViewModel, game: Game, onSelectGame: (Game) -> Unit) {
    val strings = remember { Sv1Strings() }
    val data = vm.data
    var showFilter by remember { mutableStateOf(false) }
    val cards = if (data != null) vm.visibleCards() else emptyList()

    Scaffold(
        topBar = {
            Surface(shadowElevation = 3.dp) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(strings.appName, style = MaterialTheme.typography.titleLarge)
                    GameSwitcher(game, onSelectGame, Modifier.padding(top = 4.dp))
                    OutlinedTextField(
                        value = vm.query,
                        onValueChange = { vm.query = it },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        singleLine = true,
                        placeholder = { Text(strings.searchHint) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (vm.query.isNotEmpty()) {
                                IconButton(onClick = { vm.query = "" }) {
                                    Icon(Icons.Filled.Clear, contentDescription = strings.clear)
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        shape = RoundedCornerShape(24.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            if (data != null) strings.countText(cards.size) else "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val active = vm.filters.activeCount
                        Box {
                            FilledTonalButton(onClick = { showFilter = true }, enabled = data != null) {
                                Text(strings.filter)
                            }
                            if (active > 0) {
                                Badge(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = (-4).dp, y = 2.dp),
                                ) { Text(active.toString()) }
                            }
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            when {
                data == null && vm.loading -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Text(strings.loading, modifier = Modifier.padding(top = 12.dp))
                }
                data == null -> Text(strings.loadFailed, color = MaterialTheme.colorScheme.error)
                cards.isEmpty() -> Text(strings.noResult, color = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(110.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(cards, key = { it.id }) { card ->
                        Sv1Image(
                            card = card,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(536f / 698f)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { vm.openDetail(card.id) },
                        )
                    }
                }
            }
        }
    }

    if (showFilter && data != null) {
        Sv1FilterSheet(
            data = data,
            strings = strings,
            filters = vm.filters,
            resultCount = cards.size,
            onChange = { vm.filters = it },
            onDismiss = { showFilter = false },
        )
    }
}

@Composable
fun Sv1Image(card: Sv1Card, modifier: Modifier = Modifier, imageId: Int = card.id) {
    val context = LocalContext.current
    if (!card.hasImage) {
        Sv1Placeholder(card.name, modifier)
        return
    }
    val request = remember(card.id, imageId) {
        ImageRequest.Builder(context)
            .data("file:///android_asset/sv1/img/$imageId.webp")
            .crossfade(true)
            .build()
    }
    SubcomposeAsyncImage(
        model = request,
        contentDescription = card.name,
        modifier = modifier,
        contentScale = ContentScale.Fit,
        loading = { Sv1Placeholder(card.name, Modifier.fillMaxSize()) },
        error = { Sv1Placeholder(card.name, Modifier.fillMaxSize()) },
    )
}

@Composable
fun Sv1Placeholder(name: String, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Text(
            name,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(4.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
