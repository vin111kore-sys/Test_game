package com.fruitslash

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.*

val Gold = Color(0xFFFFD43B)
val Leaf = Color(0xFF3DE08A)

/** Shared landscape page: wooden board, title bar with a back button, then the content. */
@Composable fun Frame(title: String, back: () -> Unit, extra: String = "", content: @Composable ColumnScope.() -> Unit) = Box(Modifier.fillMaxSize()) {
    Canvas(Modifier.fillMaxSize()) {
        val k = size.height / SIDE
        scale(k, Offset.Zero) { wood(size.width / k, SIDE) }
        drawRect(Color(0x66000000))
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Box(Modifier.panel(Color(0xFFB7791F)).clickable(onClick = back).padding(horizontal = 18.dp, vertical = 6.dp)) { Label("◀ Back", 16) }
            Label(title, 30, Gold)
            Box(Modifier.widthIn(min = 90.dp), Alignment.CenterEnd) { Label(extra, 18, Gold) }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally, content = content)
    }
}

fun Modifier.panel(edge: Color) = background(Color(0xE62B1208), RoundedCornerShape(18.dp)).border(3.dp, edge, RoundedCornerShape(18.dp))
