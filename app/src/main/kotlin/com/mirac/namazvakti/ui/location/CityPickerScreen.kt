package com.mirac.namazvakti.ui.location

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mirac.namazvakti.AppContainer
import com.mirac.namazvakti.R
import com.mirac.namazvakti.data.City
import com.mirac.namazvakti.ui.common.BackTopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CityPickerScreen(container: AppContainer, onBack: () -> Unit, onDone: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<City>()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(query) {
        results = withContext(Dispatchers.Default) { container.cities.search(query) }
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        BackTopBar(stringResource(R.string.location_pick_city), onBack)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            singleLine = true,
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
            placeholder = { Text(stringResource(R.string.city_search_hint)) },
        )
        LazyColumn(Modifier.fillMaxSize()) {
            items(results) { city ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            scope.launch {
                                container.location.chooseCity(city)
                                onDone()
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(city.name, style = MaterialTheme.typography.bodyLarge)
                    val sub = listOf(city.province, if (city.countryCode == "TR") "" else city.countryCode)
                        .filter { it.isNotEmpty() && it != city.name }
                        .joinToString(" · ")
                    if (sub.isNotEmpty()) {
                        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
