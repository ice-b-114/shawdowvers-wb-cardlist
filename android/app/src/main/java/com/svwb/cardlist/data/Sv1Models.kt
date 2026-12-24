package com.svwb.cardlist.data

import org.json.JSONObject

/** 一代卡牌。id 为营地站内主键，imageHash 即 assets 里的文件名。 */
data class Sv1Card(
    val id: Int,
    val gameId: String,
    val name: String,
    val cost: Int,
    val atk: Int,
    val life: Int,
    val faction: String,
    val mainType: String,
    val subType: String,
    val rarity: String,
    val series: Int,
    val skill: String,
    val flavour: String,
    val evoFlavour: String,
    val cv: String,
    val artist: String,
    val rotate: Boolean,
    val deckable: Boolean,
    val evolved: Boolean,
    val evoId: Int,
    val related: List<Int>,
    val hasImage: Boolean,
    val kind: Int,
    val visible: Boolean,
) {
    val isToken: Boolean get() = kind == 9
    val isAlt: Boolean get() = kind == 7
    val isFollower: Boolean get() = mainType == "随从"
}

class Sv1Data(
    val sets: Map<Int, String>,
    val byId: Map<Int, Sv1Card>,
    val cards: List<Sv1Card>,
) {
    /** 列表用：官方可见的正式卡（未进化、非 token、非异画） */
    val listCards: List<Sv1Card> = cards
        .filter { it.visible && !it.evolved && !it.isToken && !it.isAlt }
        .distinctBy { it.gameId }

    val setOrder: List<Int> = listCards.map { it.series }.distinct().sortedByDescending { it }

    val factions: List<String> = listCards.map { it.faction }.filter { it.isNotBlank() }.distinct()

    fun evolvedOf(card: Sv1Card): Sv1Card? = byId[card.evoId]?.takeIf { it.evolved && it.hasImage }

    fun stylesOf(card: Sv1Card): List<Sv1Card> = cards.filter {
        it.isAlt && it.hasImage && it.name == card.name && it.series == card.series
    }

    companion object {
        fun parse(json: String): Sv1Data {
            val root = JSONObject(json)
            val setsObj = root.getJSONObject("sets")
            val sets = LinkedHashMap<Int, String>()
            setsObj.keys().forEach { key -> sets[key.toInt()] = setsObj.getString(key) }

            val arr = root.getJSONArray("cards")
            val byId = HashMap<Int, Sv1Card>(arr.length() * 2)
            val list = ArrayList<Sv1Card>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val rc = o.optJSONArray("rc")
                val related = if (rc == null) emptyList() else List(rc.length()) { rc.getInt(it) }
                val card = Sv1Card(
                    id = o.getInt("i"),
                    gameId = o.optString("g"),
                    name = o.optString("n"),
                    cost = o.optInt("c"),
                    atk = o.optInt("a"),
                    life = o.optInt("l"),
                    faction = o.optString("cl"),
                    mainType = o.optString("t"),
                    subType = o.optString("st"),
                    rarity = o.optString("r"),
                    series = o.optInt("s"),
                    skill = o.optString("sk"),
                    flavour = o.optString("f"),
                    evoFlavour = o.optString("ef"),
                    cv = o.optString("cv"),
                    artist = o.optString("ar"),
                    rotate = o.optInt("ro") == 1,
                    deckable = o.optInt("dk") == 1,
                    evolved = o.optInt("ev") == 1,
                    evoId = o.optInt("ec"),
                    related = related,
                    hasImage = o.optInt("im") == 1,
                    kind = o.optInt("k", 1),
                    visible = o.optInt("v") == 1,
                )
                byId[card.id] = card
                list.add(card)
            }
            return Sv1Data(sets, byId, list)
        }
    }
}
