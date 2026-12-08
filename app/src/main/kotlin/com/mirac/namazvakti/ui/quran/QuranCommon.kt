package com.mirac.namazvakti.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mirac.namazvakti.R
import com.mirac.namazvakti.quran.Hatim
import com.mirac.namazvakti.ui.theme.LocalAppColors
import java.util.Locale

/** Amiri Quran (SIL OFL 1.1): draws the Uthmani marks and the ornate ayah-end numbers. */
val QuranFont = FontFamily(Font(R.font.amiri_quran))

/** Fixed hatim colors, independent of the app palette so a hatim keeps its color across themes. */
object HatimColors {
    val all = listOf(
        Color(0xFF2E9E5B), Color(0xFF2F7FE0), Color(0xFF8E57C9), Color(0xFFE07A1F),
        Color(0xFFD0413E), Color(0xFF1FA2A6), Color(0xFF8D6E63), Color(0xFFD04C7A),
    )

    fun of(index: Int): Color = all[index.mod(all.size)]
}

val Hatim.uiColor: Color get() = HatimColors.of(color)

@Composable
fun durationText(seconds: Long): String {
    val h = (seconds / 3600).toInt()
    val m = ((seconds % 3600) / 60).toInt()
    return when {
        h > 0 -> stringResource(R.string.duration_h_m, h, m)
        m > 0 -> stringResource(R.string.duration_m, m)
        else -> stringResource(R.string.duration_s, seconds.toInt())
    }
}

/** 00:00 style for the live timer. */
fun clockText(seconds: Int): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) "%d:%02d:%02d".format(Locale.ROOT, h, m, s) else "%02d:%02d".format(Locale.ROOT, m, s)
}

/** Arabic-Indic digits, as printed in the mushaf. */
fun arabicDigits(n: Int): String = n.toString().map { '٠' + (it - '0') }.joinToString("")

@Composable
fun ColorDot(color: Color, size: Int = 12) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(color))
}

@Composable
fun LabelChip(text: String, color: Color) {
    Text(
        text,
        Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        style = MaterialTheme.typography.labelMedium,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** The tall teal bar used on the root tabs, so both tabs share one look. */
@Composable
fun TabTopBar(title: String, start: @Composable () -> Unit = {}, end: @Composable () -> Unit = {}) {
    val app = LocalAppColors.current
    Column(Modifier.fillMaxWidth().background(app.bar)) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            start()
            Text(
                title,
                Modifier.weight(1f).padding(horizontal = 12.dp),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = app.onBar,
                maxLines = 1,
            )
            end()
        }
        Box(Modifier.fillMaxWidth().height(3.dp).background(MaterialTheme.colorScheme.primary))
    }
}

@Composable
fun BarIcon(icon: Int, description: String, onClick: () -> Unit) {
    val app = LocalAppColors.current
    Box(
        Modifier.size(46.dp).clip(CircleShape).background(app.barButton).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = description, tint = app.onBar, modifier = Modifier.size(24.dp))
    }
}

/** Create or edit a hatim: name, optional label, color. */
@Composable
fun HatimDialog(
    initial: Hatim?,
    defaultName: String,
    onDismiss: () -> Unit,
    onSave: (name: String, color: Int, label: String) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: defaultName) }
    var label by remember { mutableStateOf(initial?.label.orEmpty()) }
    var color by remember { mutableIntStateOf(initial?.color ?: 0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) R.string.quran_new_hatim else R.string.quran_edit_hatim)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    name,
                    { name = it.take(MAX_NAME) },
                    label = { Text(stringResource(R.string.quran_hatim_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    label,
                    { label = it.take(MAX_NAME) },
                    label = { Text(stringResource(R.string.quran_hatim_label)) },
                    placeholder = { Text(stringResource(R.string.quran_hatim_label_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(R.string.quran_hatim_color), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HatimColors.all.forEachIndexed { i, c ->
                        Box(
                            Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(c)
                                .then(
                                    if (i == color) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier,
                                )
                                .clickable { color = i },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (i == color) {
                                Icon(painterResource(R.drawable.ic_check), null, Modifier.size(16.dp), tint = Color.White)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name.ifBlank { defaultName }, color, label) }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private const val MAX_NAME = 40
