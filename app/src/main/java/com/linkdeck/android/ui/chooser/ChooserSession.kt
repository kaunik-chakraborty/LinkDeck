package com.linkdeck.android.ui.chooser

import androidx.lifecycle.ViewModel
import com.linkdeck.android.core.inspector.LinkInspectionData
import com.linkdeck.android.core.model.AppTarget
import com.linkdeck.android.core.model.SanitizedLink
import com.linkdeck.android.core.model.ShareTarget

internal class ChooserSession : ViewModel() {
    var input: SanitizedLink? = null
    var content: ChooserContent? = null
    var usingOriginal = false
}

internal data class ChooserContent(
    val link: SanitizedLink,
    val openTargets: List<AppTarget>,
    val shareTargets: List<ShareTarget>,
    val originalLink: SanitizedLink?,
    val wasCleaned: Boolean,
    val wasDeAmped: Boolean,
    val inspectionData: LinkInspectionData,
    val allowRememberChoices: Boolean
)
