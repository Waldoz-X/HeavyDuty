package com.example.heavyduty.feature.dashboard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.heavyduty.core.domain.model.CrashReport
import com.example.heavyduty.core.domain.repository.CrashReportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Home's word after a crash: the saved report, until it's sent or discarded. */
@HiltViewModel
class CrashNoticeViewModel @Inject constructor(private val reports: CrashReportRepository) : ViewModel() {

    private val _report = MutableStateFlow<CrashReport?>(null)

    /** The report waiting to be sent; null shows nothing. */
    val report: StateFlow<CrashReport?> = _report.asStateFlow()

    init {
        viewModelScope.launch { _report.value = reports.pending() }
    }

    /** Handed to the share sheet, or thrown away: either way it's dealt with and the card goes. */
    fun onDone() {
        _report.value = null
        viewModelScope.launch { reports.discard() }
    }
}
