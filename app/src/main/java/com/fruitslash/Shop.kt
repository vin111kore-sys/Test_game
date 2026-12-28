package com.fruitslash

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

@Composable fun Shop(store: Store, back: () -> Unit) {
    var version by remember { mutableIntStateOf(0) }
    key(version) {
        Frame("Blade shop", back, "🪙 ${store.coins}") {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                Blade.entries.forEach { b ->
                    val equipped = store.blade == b.ordinal
                    val owns = store.owns(b)
                    val open = store.unlocked(b)
                    Column(Modifier.padding(6.dp).width(180.dp).panel(if (equipped) Leaf else Color(b.tint)).padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Label(b.title, 19)
                        Canvas(Modifier.fillMaxWidth().height(70.dp)) {
                            translate(size.width / 2, size.height / 2) {
                                scale(density * 1.05f, Offset.Zero) { knife(Offset(6f, 0f), -18f, Color(b.tint)) }
                            }
                        }
                        Box(Modifier.height(40.dp), Alignment.Center) {
                            Text(b.power, color = Color(0xFFFFD9A0), fontSize = 13.sp, textAlign = TextAlign.Center)
                        }
                        Box(Modifier.height(40.dp), Alignment.Center) {
                            if (!owns && !open) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Label("🔒 ${b.goal}", 11)
                                Label("${store.stat(b.stat)}/${b.target}", 11, Gold)
                            }
                        }
                        Button({
                            if (owns) store.blade = b.ordinal else store.buy(b)
                            version++
                        }, enabled = !equipped && (owns || (open && store.coins >= b.price))) {
                            Text(if (equipped) "Equipped" else if (owns) "Equip" else "🪙 ${b.price}")
                        }
                    }
                }
            }
        }
    }
}
