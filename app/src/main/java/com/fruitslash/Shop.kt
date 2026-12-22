package com.fruitslash

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.*

@Composable fun Shop(store: Store, back: () -> Unit) {
    var version by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        key(version) {
            Label("Blade shop", 34)
            Label("Wallet: ${store.coins} coins", 20, Color(0xFFFFE15A))
            Blade.entries.forEach { b ->
                val equipped = store.blade == b.ordinal
                val owns = store.owns(b)
                val open = store.unlocked(b)
                Column(Modifier.fillMaxWidth().padding(6.dp)
                    .background(Color(0xCC2B1208), RoundedCornerShape(18.dp))
                    .border(3.dp, if (equipped) Color(0xFF3DE08A) else Color(b.tint), RoundedCornerShape(18.dp))
                    .padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Label(b.title, 22)
                    Canvas(Modifier.fillMaxWidth().height(60.dp)) {
                        translate(size.width / 2, size.height / 2) {
                            scale(density * 1.4f, Offset.Zero) { knife(Offset(8f, 0f), -8f, Color(b.tint)) }
                        }
                    }
                    Label(b.power, 14, Color(0xFFFFD9A0))
                    if (!owns && !open) {
                        Label("Locked: ${b.goal} (${store.stat(b.stat)}/${b.target})", 13)
                        LinearProgressIndicator({ store.stat(b.stat).toFloat() / b.target }, Modifier.fillMaxWidth().padding(6.dp))
                    }
                    val text = when {
                        equipped -> "Equipped"
                        owns -> "Equip"
                        !open -> "Price: ${b.price}"
                        else -> "Buy: ${b.price} coins"
                    }
                    Button({
                        if (owns) store.blade = b.ordinal else store.buy(b)
                        version++
                    }, enabled = !equipped && (owns || (open && store.coins >= b.price))) { Text(text) }
                }
            }
        }
        Choice("Back", back)
    }
}
