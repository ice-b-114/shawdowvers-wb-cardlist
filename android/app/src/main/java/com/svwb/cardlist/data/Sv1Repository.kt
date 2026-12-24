package com.svwb.cardlist.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 一代卡表随 APK 内置，不联网。 */
class Sv1Repository(private val context: Context) {

    private var cached: Sv1Data? = null

    suspend fun load(): Sv1Data = withContext(Dispatchers.IO) {
        cached ?: context.assets.open("sv1/cards.json").bufferedReader().use { reader ->
            Sv1Data.parse(reader.readText())
        }.also { cached = it }
    }
}
