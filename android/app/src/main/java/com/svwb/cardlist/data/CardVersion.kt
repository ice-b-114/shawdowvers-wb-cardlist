package com.svwb.cardlist.data

/** count 使用官方排序表总数（含衍生卡），updatedAt 为 UTC Unix 秒。 */
data class CardVersion(val count: Int, val updatedAt: Long, val sha256: String) {
    fun shouldDownload(local: CardVersion?): Boolean = local == null ||
        (sha256 != local.sha256 && count >= local.count && updatedAt > local.updatedAt)
}
