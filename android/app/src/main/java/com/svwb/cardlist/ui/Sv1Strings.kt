package com.svwb.cardlist.ui

/** 一代界面文案（卡表为简体中文，界面固定简体）。 */
class Sv1Strings {
    val appName = "影之诗查卡器"
    val searchHint = "搜索卡名"
    val filter = "筛选"
    val reset = "重置"
    val done = "完成"
    val clear = "清除"
    val back = "返回"
    val noResult = "没有符合条件的卡牌"
    val loading = "正在加载卡表…"
    val loadFailed = "卡表加载失败"
    fun countText(n: Int) = "共 $n 张"

    val secFormat = "使用范围"
    val secRarity = "稀有度"
    val secSet = "卡包"
    val secClass = "职业"
    val secCost = "费用"
    val secType = "类型"

    val formatAll = "不限"
    val formatRotation = "指定系列"
    val formatUnlimited = "仅无限制"
    val formatBoth = "指定系列、无限制"

    val rarityBronze = "铜卡"
    val raritySilver = "银卡"
    val rarityGold = "金卡"
    val rarityLegendary = "虹卡"

    val typeFollower = "随从"
    val typeSpell = "法术"
    val typeAmulet = "护符"

    fun rarityName(raw: String): String = when (raw) {
        "Bronze" -> rarityBronze
        "Silver" -> raritySilver
        "Gold" -> rarityGold
        "Legendary" -> rarityLegendary
        else -> raw
    }

    fun costName(c: Int) = if (c >= Sv1Filters.MAX_COST) "${Sv1Filters.MAX_COST}+" else c.toString()

    val detailCost = "费用"
    val detailAtk = "攻击力"
    val detailLife = "生命值"
    val detailSet = "卡包"
    val detailTribe = "类型"
    val detailSkill = "卡牌效果"
    val detailEvo = "进化后"
    val detailFlavour = "背景故事"
    val detailRelated = "相关卡牌（含衍生卡）"
    val detailCv = "CV"
    val detailIllustrator = "插画"
    val showEvo = "查看进化图"
    val showBase = "查看原画"
    val detailStyle = "卡片风格"
    val styleOriginal = "原版"
    val tokenTag = "衍生卡"
    val altTag = "异画"
    val offlineTag = "离线卡表"
}
