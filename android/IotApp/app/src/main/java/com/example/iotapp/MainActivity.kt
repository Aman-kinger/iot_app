package com.example.iotapp

import android.app.TimePickerDialog
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import com.example.iotapp.BlynkRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.*

class MainActivity : ComponentActivity() {

    private val FUNCTION_BASE_URL = "https://us-central1-iot-app-235cf.cloudfunctions.net"
    private val API_KEY = "secret123"
    private val DEVICE_ID = "esp1"
    private val pinMap = mapOf("toggle" to 1, "blink" to 2, "timer" to 3)


    private val repo by lazy { BlynkRepository(FUNCTION_BASE_URL, API_KEY) }
    private val viewModel: MainViewModel by viewModels { MainViewModelFactory(repo) }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)


        setContent {
            val snackbarHostState = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()


// collect UI events (snackbar)
            LaunchedEffect(Unit) {
                viewModel.events.collectLatest { event ->
                    when (event) {
                        is UiEvent.ShowSnackbar -> snackbarHostState.showSnackbar(event.message)
                    }
                }
            }

            val ledOn by viewModel.ledOn.collectAsState()
            val loading by viewModel.loading.collectAsState()


            MaterialTheme {
                Scaffold(
                    topBar = { TopAppBar(title = { Text("Smart LED — Prototype") }) },
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { padding ->
                    Column(
                        modifier = Modifier
                            .padding(padding)
                            .padding(16.dp)
                            .fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {


                        LEDCardComposable(
                            isOn = ledOn,
                            loading = loading,
                            onToggle = { newState -> viewModel.toggleLed(DEVICE_ID, pinMap["toggle"]!!, newState) }
                        )


                        BlinkCardComposable(
                            onStart = { interval, duration ->
                                viewModel.startBlink(
                                    DEVICE_ID,
                                    pinMap["blink"]!!,
                                    interval,
                                    duration
                                )
                            },
                            onStop = { viewModel.stopBlink(DEVICE_ID, pinMap["blink"]!!) }
                        )


                        TimerCardComposable(onSet = { action, epochMs ->
                            viewModel.setTimer(
                                DEVICE_ID,
                                pinMap["timer"]!!,
                                action,
                                epochMs
                            )
                        })


                        Spacer(modifier = Modifier.weight(1f))


                        Text(
                            text = "Prototype — tokens kept on server. Add auth next.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }
            }
        }
    }
}
