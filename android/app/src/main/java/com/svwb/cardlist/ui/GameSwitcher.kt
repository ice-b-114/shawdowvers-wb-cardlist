package com.svwb.cardlist.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

enum class Game(val label: String) {
    WB("超凡世界"),
    SV1("一代"),
}

@Composable
fun GameSwitcher(current: Game, onSelect: (Game) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Game.entries.forEach { game ->
            FilterChip(
                selected = game == current,
                onClick = { onSelect(game) },
                label = { Text(game.label) },
            )
        }
    }
}
