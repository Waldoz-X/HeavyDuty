package com.example.heavyduty.core.ui

import androidx.annotation.StringRes
import com.example.heavyduty.core.common.R
import com.example.heavyduty.core.domain.model.BackupFailureReason

/** Why the automatic backup failed, as Profile and Home both say it. */
@get:StringRes
val BackupFailureReason.labelResId: Int
    get() = when (this) {
        BackupFailureReason.FOLDER_MISSING -> R.string.auto_backup_reason_folder_missing
        BackupFailureReason.NO_PERMISSION -> R.string.auto_backup_reason_no_permission
        BackupFailureReason.NO_SPACE -> R.string.auto_backup_reason_no_space
        BackupFailureReason.OTHER -> R.string.auto_backup_reason_other
    }
