package com.example.iotapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import com.example.iotapp.BlynkRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow


sealed class UiEvent {
    data class ShowSnackbar(val message: String) : UiEvent()
}


class MainViewModel(private val repo: BlynkRepository) : ViewModel() {
    private val _ledOn = MutableStateFlow(false)
    val ledOn: StateFlow<Boolean> = _ledOn


    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading


    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()


    fun toggleLed(deviceId: String, pin: Int, newState: Boolean) {
        viewModelScope.launch {
            _loading.value = true
            val ok = repo.setPin(deviceId, pin, if (newState) "1" else "0")
            _loading.value = false
            if (ok) _ledOn.value = newState
            else _events.send(UiEvent.ShowSnackbar("Failed to set LED"))
        }
    }


    fun startBlink(deviceId: String, pin: Int, intervalMs: Long, durationMs: Long) {
        viewModelScope.launch {
            _loading.value = true
            val ok = repo.blink(deviceId, pin, intervalMs, durationMs)
            _loading.value = false
            if (!ok) _events.send(UiEvent.ShowSnackbar("Failed to start blink"))
        }
    }


    fun stopBlink(deviceId: String, pin: Int) {
        viewModelScope.launch {
            _loading.value = true
            val ok = repo.blink(deviceId, pin, 0L, 0L)
            _loading.value = false
            if (!ok) _events.send(UiEvent.ShowSnackbar("Failed to stop blink"))
        }
    }


    fun setTimer(deviceId: String, pin: Int, action: String, whenEpochMs: Long) {
        viewModelScope.launch {
            _loading.value = true
            val ok = repo.setTimer(deviceId, pin, action, whenEpochMs)
            _loading.value = false
            if (!ok) _events.send(UiEvent.ShowSnackbar("Failed to set timer"))
            else _events.send(UiEvent.ShowSnackbar("Timer set"))
        }
    }
}