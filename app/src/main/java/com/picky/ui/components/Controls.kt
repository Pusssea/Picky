package com.picky.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.picky.domain.Decision
import com.picky.ui.theme.LocalStyle

@Composable
fun Wordmark() {
    val style = LocalStyle.current
    Text(buildAnnotatedString {
        append("Picky")
        withStyle(SpanStyle(color = style.accent)) { append(".") }
    }, style = style.type.displayMedium)
}

@Composable
fun Tool(
    icon: ImageVector, name: String, enabled: Boolean = true,
    tint: Color = LocalStyle.current.ink, onClick: () -> Unit
) {
    IconButton(onClick = withTap(onClick), enabled = enabled, modifier = Modifier.size(48.dp)) {
        Icon(icon, name, tint = if (enabled) tint else tint.copy(alpha = .27f))
    }
}

@Composable
fun QueueCount(kind: Decision, count: Int) {
    val s = LocalStyle.current
    val trash = kind == Decision.REMOVE
    val name = if (trash) "待删除" else "临时收藏"
    Row(
        Modifier.clearAndSetSemantics { contentDescription = "$name，$count 张" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(if (trash) s.icons.trash else s.icons.favorite, null, Modifier.size(22.dp))
        Text(count.toString(), style = s.type.titleMedium)
    }
}

@Composable
fun PrimaryAction(
    text: String, enabled: Boolean = true, color: Color = LocalStyle.current.ink, onClick: () -> Unit
) {
    val style = LocalStyle.current
    Button(
        onClick = withTap(onClick), enabled = enabled, shape = style.corners,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = style.paper),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = style.elevation)
    ) {
        Text(text, style = style.type.labelLarge)
    }
}

@Composable
fun Notice(message: String, action: String? = null, onClick: () -> Unit = {}) {
    Column(
        Modifier.fillMaxSize().padding(LocalStyle.current.margin),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(message, color = LocalStyle.current.muted)
        if (action != null) TextButton(onClick = withTap(onClick)) { Text(action) }
    }
}
