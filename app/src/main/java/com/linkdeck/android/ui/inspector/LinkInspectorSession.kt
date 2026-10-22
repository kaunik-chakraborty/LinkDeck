package com.linkdeck.android.ui.inspector

import androidx.lifecycle.ViewModel
import com.linkdeck.android.core.inspector.LinkInspectionData

// URLs stay in memory across rotation, outside saved instance state and fragment arguments.
internal class LinkInspectorSession : ViewModel() {
    var data: LinkInspectionData? = null
    var editorUrl: String? = null
    var draft: String? = null
    var isEditing = false
}
