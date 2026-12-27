package com.jeiel85.nightseedbastion.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.jeiel85.nightseedbastion.ui.LocalAudio
import com.jeiel85.nightseedbastion.ui.Sfx
import com.jeiel85.nightseedbastion.ui.theme.Night

val PanelShape = CutCornerShape(10.dp)
private val ButtonShape = CutCornerShape(12.dp)

fun Modifier.nightPanel(edge: Color = Night.Edge, alpha: Float = 0.92f): Modifier = this
    .clip(PanelShape)
    .background(Brush.verticalGradient(listOf(Night.PanelHigh.copy(alpha = alpha), Night.Panel.copy(alpha = alpha))))
    .border(1.dp, Brush.verticalGradient(listOf(edge.copy(alpha = 0.95f), edge.copy(alpha = 0.35f))), PanelShape)

@Composable
fun Art(@DrawableRes id: Int, size: Dp, modifier: Modifier = Modifier, silhouette: Boolean = false, description: String? = null) {
    Image(
        painter = painterResource(id),
        contentDescription = description,
        contentScale = ContentScale.Fit,
        colorFilter = if (silhouette) ColorFilter.tint(Color(0xFF05060B)) else null,
        modifier = modifier.size(size),
    )
}

/** Full-bleed painting with a scrim that keeps the text areas at the top and bottom readable. */
@Composable
fun ArtBackdrop(
    @DrawableRes id: Int,
    top: Float = 0.35f,
    bottom: Float = 0.9f,
    alignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize().background(Night.Ink)) {
        Image(painterResource(id), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = alignment)
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Night.Ink.copy(alpha = top),
                    0.35f to Color.Transparent,
                    0.55f to Night.Ink.copy(alpha = bottom * 0.35f),
                    1f to Night.Ink.copy(alpha = bottom),
                )
            )
        )
        content()
    }
}

enum class ButtonTone { PRIMARY, DANGER, QUIET }

@Composable
fun NightButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: ButtonTone = ButtonTone.PRIMARY,
    enabled: Boolean = true,
    @DrawableRes art: Int? = null,
) {
    val audio = LocalAudio.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, label = "press")
    val fill = when {
        !enabled -> listOf(Color(0xFF2A2D3A), Color(0xFF1D202B))
        tone == ButtonTone.PRIMARY -> listOf(Color(0xFFF8DF9A), Color(0xFFC98E3C))
        tone == ButtonTone.DANGER -> listOf(Color(0xFFD8474F), Color(0xFF82202F))
        else -> listOf(Night.PanelHigh.copy(alpha = 0.95f), Night.Panel.copy(alpha = 0.95f))
    }
    val ink = when {
        !enabled -> Night.Mute.copy(alpha = 0.7f)
        tone == ButtonTone.PRIMARY -> Color(0xFF2B1A08)
        else -> Night.Text
    }
    val edge = when {
        !enabled -> Night.Mute.copy(alpha = 0.25f)
        tone == ButtonTone.PRIMARY -> Color(0xFFFFF0C4)
        tone == ButtonTone.DANGER -> Color(0xFFFF9AA0)
        else -> Night.Edge
    }
    Row(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .heightIn(min = 52.dp)
            .clip(ButtonShape)
            .background(Brush.verticalGradient(fill))
            .border(1.5.dp, Brush.verticalGradient(listOf(edge, edge.copy(alpha = 0.3f))), ButtonShape)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button) {
                audio?.play(Sfx.TAP, 0.7f)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (art != null) Art(art, 28.dp)
        Text(text, color = ink, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
fun StatChip(@DrawableRes art: Int, value: String, label: String, modifier: Modifier = Modifier, color: Color = Night.Text) {
    Row(
        modifier = modifier.nightPanel(alpha = 0.82f).padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Art(art, 28.dp)
        Column {
            Text(label, color = Night.Mute, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            Text(value, color = color, style = MaterialTheme.typography.titleMedium, maxLines = 1)
        }
    }
}

@Composable
fun Bar(fraction: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 8.dp) {
    val shape = CutCornerShape(3.dp)
    Box(modifier.height(height).clip(shape).background(Color.Black.copy(alpha = 0.55f)).border(1.dp, Color.White.copy(alpha = 0.14f), shape)) {
        Box(
            Modifier.fillMaxHeight().fillMaxWidth(fraction.coerceIn(0f, 1f))
                .background(Brush.verticalGradient(listOf(color, color.copy(alpha = 0.6f))))
        )
    }
}

@Composable
fun NightDialog(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth().nightPanel(alpha = 0.98f).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(title, color = Night.Moon, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirm: String,
    cancel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    enabled: Boolean = true,
    tone: ButtonTone = ButtonTone.DANGER,
    confirmModifier: Modifier = Modifier,
) {
    NightDialog(title, onDismiss) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            Text(body, color = Night.Text, style = MaterialTheme.typography.bodyLarge)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NightButton(cancel, onDismiss, Modifier.weight(1f), ButtonTone.QUIET)
            NightButton(confirm, onConfirm, confirmModifier.weight(1f), tone, enabled)
        }
    }
}

/** The seven nights as a row of moons: past ones lit, tonight outlined. */
@Composable
fun NightTrack(night: Int, total: Int, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 1..total) {
            val shape = CutCornerShape(50)
            Box(
                Modifier.size(if (i == night) 13.dp else 9.dp).clip(shape)
                    .background(if (i < night) Night.Moon else if (i == night) Night.Ember else Color.White.copy(alpha = 0.14f))
                    .border(1.dp, if (i == night) Night.Text else Color.Transparent, shape)
            )
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, color = Night.Moon, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}
