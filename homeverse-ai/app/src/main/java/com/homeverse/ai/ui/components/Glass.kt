package com.homeverse.ai.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.homeverse.ai.ui.theme.HV

/** Dark navy backdrop with soft electric-blue glows. */
@Composable
fun HvBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        Modifier.fillMaxSize().background(HV.Navy).drawBehind {
            drawCircle(Brush.radialGradient(listOf(HV.Blue.copy(alpha = 0.28f), Color.Transparent), Offset(size.width * 0.9f, 0f), size.width * 0.8f),
                radius = size.width * 0.8f, center = Offset(size.width * 0.9f, 0f))
            drawCircle(Brush.radialGradient(listOf(HV.Cyan.copy(alpha = 0.14f), Color.Transparent), Offset(0f, size.height * 0.75f), size.width * 0.9f),
                radius = size.width * 0.9f, center = Offset(0f, size.height * 0.75f))
        },
        content = content,
    )
}

/** Glassmorphism card: translucent gradient fill + hairline border. */
@Composable
fun GlassCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    val base = modifier
        .clip(shape)
        .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.03f))))
        .border(BorderStroke(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.25f), Color.White.copy(alpha = 0.05f)))), shape)
    Column(if (onClick != null) base.clickable(onClick = onClick).padding(16.dp) else base.padding(16.dp)) { content() }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(), color = HV.Muted, style = androidx.compose.material3.MaterialTheme.typography.labelMedium, modifier = modifier.padding(vertical = 8.dp))
}
