package com.example.heavyduty.feature.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.heavyduty.core.domain.model.Clock
import com.example.heavyduty.core.domain.model.UpdateCheck
import com.example.heavyduty.core.domain.model.checkForUpdate
import com.example.heavyduty.core.domain.repository.UpdateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Profile's "Check for updates": asks right now, whatever the daily limit or a skipped version. */
@HiltViewModel
class UpdateCheckViewModel @Inject constructor(private val updates: UpdateRepository, private val clock: Clock) : ViewModel() {

    private val _state = MutableStateFlow(UpdateCheckUiState())
    val state: StateFlow<UpdateCheckUiState> = _state.asStateFlow()

    fun onCheck() {
        if (_state.value.isChecking) return
        _state.value = UpdateCheckUiState(isChecking = true)
        viewModelScope.launch {
            _state.value = UpdateCheckUiState(result = checkForUpdate(updates, clock.nowMillis(), manual = true))
        }
    }
}

/** Nothing asked yet (null result), asking, or what the last check found. */
data class UpdateCheckUiState(val isChecking: Boolean = false, val result: UpdateCheck? = null)
