package com.svwb.cardlist

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.svwb.cardlist.ui.CardListScreen
import com.svwb.cardlist.ui.CardViewModel
import com.svwb.cardlist.ui.DetailScreen
import com.svwb.cardlist.ui.Game
import com.svwb.cardlist.ui.Sv1DetailScreen
import com.svwb.cardlist.ui.Sv1ListScreen
import com.svwb.cardlist.ui.Sv1ViewModel

class MainActivity : ComponentActivity() {

    private val sv1Vm: Sv1ViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 即使上次停留在一代，也在应用启动时检查 WB 卡表版本。旋转屏幕复用同一 ViewModel。
        val vm = androidx.lifecycle.ViewModelProvider(this)[CardViewModel::class.java]
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF6B46C1))) {
                Surface(Modifier.fillMaxSize()) {
                    val prefs = LocalContext.current.getSharedPreferences("settings", 0)
                    var game by remember {
                        mutableStateOf(
                            if (prefs.getString("game", null) == Game.SV1.name) Game.SV1 else Game.WB
                        )
                    }
                    val selectGame: (Game) -> Unit = { target ->
                        if (target != game) {
                            game = target
                            prefs.edit().putString("game", target.name).apply()
                        }
                    }

                    Box(Modifier.fillMaxSize()) {
                        when (game) {
                            Game.WB -> {
                                val top = vm.detailStack.lastOrNull()
                                val data = vm.data
                                BackHandler(enabled = top != null) { vm.closeDetail() }
                                CardListScreen(vm, game, selectGame)
                                if (top != null && data != null) {
                                    Surface(Modifier.fillMaxSize()) {
                                        DetailScreen(
                                            cardId = top,
                                            data = data,
                                            strings = vm.strings,
                                            onOpen = vm::openDetail,
                                            onBack = vm::closeDetail,
                                        )
                                    }
                                }
                            }

                            Game.SV1 -> {
                                val top = sv1Vm.detailStack.lastOrNull()
                                val sv1Data = sv1Vm.data
                                BackHandler(enabled = top != null) { sv1Vm.closeDetail() }
                                Sv1ListScreen(sv1Vm, game, selectGame)
                                if (top != null && sv1Data != null) {
                                    Surface(Modifier.fillMaxSize()) {
                                        Sv1DetailScreen(
                                            cardId = top,
                                            data = sv1Data,
                                            strings = sv1Vm.strings,
                                            onOpen = sv1Vm::openDetail,
                                            onBack = sv1Vm::closeDetail,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
