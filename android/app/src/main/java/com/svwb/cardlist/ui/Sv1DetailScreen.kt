@file:OptIn(ExperimentalMaterial3Api::class)

package com.svwb.cardlist.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.svwb.cardlist.data.Sv1Card
import com.svwb.cardlist.data.Sv1Data

@Composable
fun Sv1DetailScreen(
    cardId: Int,
    data: Sv1Data,
    strings: Sv1Strings,
    onOpen: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val card = data.byId[cardId] ?: return
    val evolved = data.evolvedOf(card)
    var showEvo by remember(cardId) { mutableStateOf(false) }
    var styleIndex by remember(cardId) { mutableStateOf(-1) }
    val styles = remember(cardId) { data.stylesOf(card) }
    val style = styles.getOrNull(styleIndex)

    val display: Sv1Card = when {
        style != null -> style
        showEvo && evolved != null -> evolved
        else -> card
    }
    val related = card.related.mapNotNull { data.byId[it] }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(card.name) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Sv1Image(
                    card = display,
                    imageId = display.id,
                    modifier = Modifier.fillMaxWidth(0.7f).aspectRatio(536f / 697f),
                )
            }
            if (evolved != null && style == null) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    OutlinedButton(onClick = { showEvo = !showEvo }) {
                        Text(if (showEvo) strings.showBase else strings.showEvo)
                    }
                }
            }
            if (styles.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(strings.detailStyle, style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = styleIndex == -1,
                                onClick = { styleIndex = -1; showEvo = false },
                                label = { Text(strings.styleOriginal) },
                            )
                        }
                        itemsIndexed(styles) { i, s ->
                            FilterChip(
                                selected = styleIndex == i,
                                onClick = { styleIndex = i; showEvo = false },
                                label = { Text(strings.altTag + " " + (i + 1)) },
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (card.isToken || card.isAlt) {
                    Text(
                        if (card.isToken) strings.tokenTag else strings.altTag,
                        color = MaterialTheme.colorScheme.tertiary,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Sv1InfoRow(strings.detailCost, display.cost.toString())
                if (display.isFollower) {
                    Sv1InfoRow(strings.detailAtk, display.atk.toString())
                    Sv1InfoRow(strings.detailLife, display.life.toString())
                }
                Sv1InfoRow(
                    strings.secClass,
                    listOf(display.faction, display.mainType, strings.rarityName(display.rarity))
                        .filter { it.isNotBlank() }.joinToString(" / "),
                )
                data.sets[display.series]?.let { Sv1InfoRow(strings.detailSet, it) }
                if (display.subType.isNotBlank() && display.subType != "全部") {
                    Sv1InfoRow(strings.detailTribe, display.subType)
                }
                Sv1InfoRow(
                    strings.secFormat,
                    if (display.rotate) strings.formatBoth else strings.formatUnlimited,
                )
            }

            if (display.skill.isNotBlank()) {
                Sv1Block(strings.detailSkill) { SkillText(display.skill) }
            }
            val evolvedSkill = evolved?.skill.orEmpty().trim()
            if (!showEvo && evolvedSkill.isNotEmpty() && evolvedSkill != card.skill.trim()) {
                Sv1Block(strings.detailEvo) { SkillText(evolvedSkill) }
            }
            val flavour = display.flavour.ifBlank { card.flavour }
            if (flavour.isNotBlank()) {
                Sv1Block(strings.detailFlavour) {
                    Text(
                        flavour,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (display.cv.isNotBlank() || display.artist.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (display.cv.isNotBlank()) Sv1InfoRow(strings.detailCv, display.cv)
                    if (display.artist.isNotBlank()) Sv1InfoRow(strings.detailIllustrator, display.artist)
                }
            }

            if (related.isNotEmpty()) {
                Sv1Block(strings.detailRelated) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(related, key = { it.id }) { r ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.width(100.dp),
                            ) {
                                Sv1Image(
                                    card = r,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(536f / 697f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onOpen(r.id) },
                                )
                                Text(
                                    r.name + if (r.isToken) "\n(${strings.tokenTag})" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    textAlign = TextAlign.Center,
                                    maxLines = 3,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Sv1InfoRow(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            label,
            modifier = Modifier.width(64.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun Sv1Block(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        HorizontalDivider()
        Text(title, style = MaterialTheme.typography.titleSmall)
        content()
    }
}
