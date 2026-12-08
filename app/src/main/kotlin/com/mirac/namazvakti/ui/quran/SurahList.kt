package com.mirac.namazvakti.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mirac.namazvakti.R
import com.mirac.namazvakti.quran.QuranText
import com.mirac.namazvakti.ui.common.BackTopBar

@Composable
fun SurahListScreen(text: QuranText?, onBack: () -> Unit, onOpen: (page: Int) -> Unit) {
    Scaffold(topBar = { BackTopBar(stringResource(R.string.quran_surahs), onBack) }) { p ->
        if (text != null) SurahList(text, Modifier.fillMaxSize().padding(p), onOpen)
    }
}

/** Page jump field, then the 114 surahs with their start pages. */
@Composable
fun SurahList(text: QuranText, modifier: Modifier, onOpen: (page: Int) -> Unit) {
    var pageInput by remember { mutableStateOf("") }
    val page = pageInput.toIntOrNull()?.takeIf { it in 1..QuranText.PAGES }
    LazyColumn(modifier) {
        item {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    pageInput,
                    { pageInput = it.filter(Char::isDigit).take(3) },
                    Modifier.weight(1f),
                    label = { Text(stringResource(R.string.quran_page_number)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = { page?.let(onOpen) }, enabled = page != null) { Text(stringResource(R.string.go)) }
            }
        }
        items(text.surahs, key = { it.number }) { s ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(s.startPage) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        s.number.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Text(
                        stringResource(R.string.quran_surah_row, s.ayahCount, s.startPage),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(s.arabicName, fontFamily = QuranFont, fontSize = 22.sp, color = MaterialTheme.colorScheme.primary)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }
        item { Spacer(Modifier.navigationBarsPadding()) }
    }
}
