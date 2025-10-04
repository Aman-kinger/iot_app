package com.example.iotapp

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import java.util.*


@Composable
fun LEDCardComposable(isOn: Boolean, loading: Boolean, onToggle: (Boolean) -> Unit) {
    var state by remember { mutableStateOf(isOn) }


// keep external state in sync when changed from ViewModel
    LaunchedEffect(isOn) { state = isOn }


    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(6.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "LED", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (loading) CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                else Switch(checked = state, onCheckedChange = { checked -> state = checked; onToggle(checked) })
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = if (state) "State: ON" else "State: OFF", color = if (state) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
    }
}

@Composable
fun BlinkCardComposable(onStart: (Long, Long) -> Unit, onStop: () -> Unit) {
    var intervalText by remember { mutableStateOf("500") }
    var durationText by remember { mutableStateOf("5000") }


    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(6.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = "Blink", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = intervalText, onValueChange = { intervalText = it.filter { ch -> ch.isDigit() } }, label = { Text("Interval ms") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = durationText, onValueChange = { durationText = it.filter { ch -> ch.isDigit() } }, label = { Text("Duration ms") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val intv = intervalText.toLongOrNull() ?: 500L
                    val dur = durationText.toLongOrNull() ?: 5000L
                    onStart(intv, dur)
                }, modifier = Modifier.weight(1f)) { Text("Start") }


                Button(onClick = { onStop() }, modifier = Modifier.weight(1f)) { Text("Stop") }
            }
        }
    }
}

@Composable
fun TimerCardComposable(onSet: (String, Long) -> Unit) {
    val context = LocalContext.current
    var pickedEpoch by remember { mutableStateOf(0L) }
    var action by remember { mutableStateOf("on") }
    val scope = rememberCoroutineScope()


    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(6.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = "Timer", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = {
                    val now = Calendar.getInstance()
                    TimePickerDialog(context, { _, hour, minute ->
                        val cal = Calendar.getInstance().apply {
                            set(Calendar.HOUR_OF_DAY, hour)
                            set(Calendar.MINUTE, minute)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        pickedEpoch = cal.timeInMillis
                        scope.launch { /* a snackbar will be shown by ViewModel events */ }
                    }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true).show()
                }) { Text("Pick time") }


                Spacer(modifier = Modifier.width(12.dp))
                DropdownMenuSpinner(selected = action, onSelect = { action = it })
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = { if (pickedEpoch > 0L) onSet(action, pickedEpoch) }) { Text("Set Timer") }
        }
    }
}

@Composable
fun DropdownMenuSpinner(selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val items = listOf("on", "off")
    Box {
        Button(onClick = { expanded = true }) { Text(selected) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            items.forEach { label ->
                DropdownMenuItem(text = { Text(label) }, onClick = { onSelect(label); expanded = false })
            }
        }
    }
}