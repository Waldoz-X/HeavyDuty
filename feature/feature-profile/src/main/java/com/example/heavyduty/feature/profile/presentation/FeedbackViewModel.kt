package com.example.heavyduty.feature.profile.presentation

import androidx.lifecycle.ViewModel
import com.example.heavyduty.core.domain.repository.CrashReportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** What a comment carries besides the user's words: the app and phone, to make it actionable. */
@HiltViewModel
class FeedbackViewModel @Inject constructor(reports: CrashReportRepository) : ViewModel() {
    val appSummary: String = reports.appInfo().summary
}
