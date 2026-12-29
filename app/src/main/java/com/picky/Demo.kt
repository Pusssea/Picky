package com.picky

import androidx.compose.runtime.*
import com.picky.domain.*
import com.picky.ui.screens.*
import androidx.compose.ui.platform.LocalContext

@Composable
fun Demo() {
    val dir = LocalContext.current.filesDir
    val items = remember {
        listOf("chelsea.png", "coffee.png", "rocket.jpg", "ui.png", "long.png")
            .mapIndexed { i, file -> Photo(i.toLong(), "file://$dir/$file") }
    }
    val history = remember { mutableStateListOf<Decision>() }
    val pos = history.size
    SortScreen(Deck(
        items.drop(pos).take(3), history.lastOrNull()?.let { items[pos - 1] to it },
        pos, items.size, history.count { it == Decision.REMOVE }, history.count { it == Decision.FAVORITE }
    ), {}, {}, { history.add(it) }, { history.removeAt(pos - 1) })
}
