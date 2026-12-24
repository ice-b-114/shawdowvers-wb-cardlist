package com.svwb.cardlist.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.svwb.cardlist.data.Sv1Card
import com.svwb.cardlist.data.Sv1Data
import com.svwb.cardlist.data.Sv1Repository
import kotlinx.coroutines.launch

data class Sv1Filters(
    val sets: Set<Int> = emptySet(),
    val factions: Set<String> = emptySet(),
    val costs: Set<Int> = emptySet(),
    val types: Set<String> = emptySet(),
    val rarities: Set<String> = emptySet(),
    val format: FormatFilter = FormatFilter.ALL,
) {
    val activeCount: Int
        get() = listOf(sets, factions, costs, types, rarities).count { it.isNotEmpty() } +
            if (format != FormatFilter.ALL) 1 else 0

    fun matches(c: Sv1Card): Boolean {
        if (sets.isNotEmpty() && c.series !in sets) return false
        if (factions.isNotEmpty() && c.faction !in factions) return false
        if (costs.isNotEmpty() && costs.none { if (it >= MAX_COST) c.cost >= MAX_COST else c.cost == it }) return false
        if (types.isNotEmpty() && c.mainType !in types) return false
        if (rarities.isNotEmpty() && c.rarity !in rarities) return false
        return when (format) {
            FormatFilter.ALL -> true
            FormatFilter.ROTATION -> c.rotate
            FormatFilter.UNLIMITED_ONLY -> !c.rotate
        }
    }

    companion object {
        const val MAX_COST = 7
    }
}

class Sv1ViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = Sv1Repository(app)

    val strings = Sv1Strings()

    var data by mutableStateOf<Sv1Data?>(null)
        private set
    var loading by mutableStateOf(true)
        private set
    var failed by mutableStateOf(false)
        private set
    var query by mutableStateOf("")
    var filters by mutableStateOf(Sv1Filters())
    var detailStack by mutableStateOf<List<Int>>(emptyList())
        private set

    init {
        viewModelScope.launch {
            runCatching { repo.load() }
                .onSuccess { data = it }
                .onFailure { failed = true }
            loading = false
        }
    }

    fun visibleCards(): List<Sv1Card> {
        val d = data ?: return emptyList()
        val q = query.trim()
        return d.listCards.filter { c ->
            filters.matches(c) && (q.isEmpty() || c.name.contains(q, ignoreCase = true))
        }
    }

    fun openDetail(id: Int) {
        if (data?.byId?.containsKey(id) == true) detailStack = detailStack + id
    }

    fun closeDetail() {
        if (detailStack.isNotEmpty()) detailStack = detailStack.dropLast(1)
    }
}
