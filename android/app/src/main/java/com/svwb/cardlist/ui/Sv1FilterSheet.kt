@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.svwb.cardlist.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.svwb.cardlist.data.Sv1Data

@Composable
fun Sv1FilterSheet(
    data: Sv1Data,
    strings: Sv1Strings,
    filters: Sv1Filters,
    resultCount: Int,
    onChange: (Sv1Filters) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(onClick = { onChange(Sv1Filters()) }) { Text(strings.reset) }
                Text(strings.countText(resultCount), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onDismiss) { Text(strings.done) }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Sv1Section(strings.secFormat) {
                    listOf(
                        FormatFilter.ALL to strings.formatAll,
                        FormatFilter.ROTATION to strings.formatRotation,
                        FormatFilter.UNLIMITED_ONLY to strings.formatUnlimited,
                    ).forEach { (f, label) ->
                        ChipItem(label, filters.format == f) { onChange(filters.copy(format = f)) }
                    }
                }
                Sv1Section(strings.secRarity) {
                    listOf("Bronze", "Silver", "Gold", "Legendary").forEach { r ->
                        ChipItem(strings.rarityName(r), r in filters.rarities) {
                            onChange(filters.copy(rarities = filters.rarities.toggleItem(r)))
                        }
                    }
                }
                Sv1Section(strings.secSet) {
                    data.setOrder.forEach { id ->
                        ChipItem(data.sets[id] ?: id.toString(), id in filters.sets) {
                            onChange(filters.copy(sets = filters.sets.toggleItem(id)))
                        }
                    }
                }
                Sv1Section(strings.secClass) {
                    data.factions.forEach { f ->
                        ChipItem(f, f in filters.factions) {
                            onChange(filters.copy(factions = filters.factions.toggleItem(f)))
                        }
                    }
                }
                Sv1Section(strings.secCost) {
                    (0..Sv1Filters.MAX_COST).forEach { c ->
                        ChipItem(strings.costName(c), c in filters.costs) {
                            onChange(filters.copy(costs = filters.costs.toggleItem(c)))
                        }
                    }
                }
                Sv1Section(strings.secType) {
                    listOf(strings.typeFollower, strings.typeSpell, strings.typeAmulet).forEach { t ->
                        ChipItem(t, t in filters.types) {
                            onChange(filters.copy(types = filters.types.toggleItem(t)))
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun Sv1Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) { content() }
    }
}

@Composable
private fun ChipItem(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

private fun <T> Set<T>.toggleItem(v: T): Set<T> = if (v in this) this - v else this + v
