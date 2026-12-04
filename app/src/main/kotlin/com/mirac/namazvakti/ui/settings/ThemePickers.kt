package com.mirac.namazvakti.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mirac.namazvakti.R
import com.mirac.namazvakti.data.ColorPalette
import com.mirac.namazvakti.data.ThemeMode
import com.mirac.namazvakti.ui.theme.Palettes

@Composable
fun ThemeModePicker(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    val options = listOf(
        ThemeMode.SYSTEM to R.string.theme_system,
        ThemeMode.LIGHT to R.string.theme_light,
        ThemeMode.DARK to R.string.theme_dark,
    )
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        options.forEachIndexed { i, (mode, label) ->
            SegmentedButton(
                selected = mode == selected,
                onClick = { onSelect(mode) },
                shape = SegmentedButtonDefaults.itemShape(i, options.size),
            ) { Text(stringResource(label)) }
        }
    }
}

/** Four swatches per row; each shows the palette's bar and accent as a split circle. */
@Composable
fun PalettePicker(selected: ColorPalette, onSelect: (ColorPalette) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)) {
        ColorPalette.entries.chunked(PER_ROW).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { p -> Swatch(p, p == selected) { onSelect(p) } }
                repeat(PER_ROW - row.size) { Spacer(Modifier.size(SWATCH_W)) }
            }
        }
    }
}

@Composable
private fun Swatch(palette: ColorPalette, selected: Boolean, onClick: () -> Unit) {
    val light = Palettes.tones(palette, dark = false)
    val ring = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent
    Column(
        Modifier
            .size(SWATCH_W, 88.dp)
            .clip(MaterialTheme.shapes.medium)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(48.dp).border(2.dp, ring, CircleShape).padding(4.dp).clip(CircleShape),
        ) {
            Column {
                Box(Modifier.fillMaxWidth().height(20.dp).background(Color(light.bar)))
                Box(Modifier.fillMaxWidth().height(20.dp).background(Color(light.primary)))
            }
            if (selected) {
                Text(
                    "✓",
                    Modifier.align(Alignment.Center),
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(paletteName(palette)),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

fun paletteName(p: ColorPalette): Int = when (p) {
    ColorPalette.TEAL -> R.string.palette_teal
    ColorPalette.OCEAN -> R.string.palette_ocean
    ColorPalette.EMERALD -> R.string.palette_emerald
    ColorPalette.NIGHT -> R.string.palette_night
    ColorPalette.LAVENDER -> R.string.palette_lavender
    ColorPalette.AMBER -> R.string.palette_amber
    ColorPalette.ROSE -> R.string.palette_rose
    ColorPalette.GRAPHITE -> R.string.palette_graphite
}

private const val PER_ROW = 4
private val SWATCH_W = 76.dp
