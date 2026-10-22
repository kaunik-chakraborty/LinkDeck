package com.linkdeck.android.ui.inspector

import android.content.Context
import android.view.View
import android.view.ViewStub
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.linkdeck.android.R
import com.linkdeck.android.core.clipboard.ClipboardWriter
import com.linkdeck.android.core.intent.IntentSanitizer
import com.linkdeck.android.core.model.SanitizationResult
import com.linkdeck.android.core.model.SanitizedLink

internal object LinkInspectorUrlEditor {
    fun bind(
        root: View,
        session: LinkInspectorSession,
        insetsController: WindowInsetsControllerCompat,
        onApplied: (SanitizedLink) -> Unit
    ) {
        val url = session.editorUrl ?: session.data?.effectiveDestination?.rawUrl ?: return
        val actions = root.findViewById<View>(R.id.layoutInspectorUrlActions)
        val destination = root.findViewById<TextView>(R.id.textInspectorDestinationUrl)
        var editor: View? = null

        fun showEditor() {
            val editorView = editor ?: root.findViewById<ViewStub>(R.id.stubInspectorUrlEditor)
                .inflate().also { inflated ->
                    editor = inflated
                    bindInput(inflated, session, url, insetsController, onApplied) {
                        session.isEditing = false
                        actions.visibility = View.VISIBLE
                        destination.visibility = View.VISIBLE
                        inflated.visibility = View.GONE
                    }
                }
            session.isEditing = true
            actions.visibility = View.GONE
            destination.visibility = View.GONE
            editorView.visibility = View.VISIBLE
            val input = editorView.findViewById<TextInputEditText>(R.id.editInspectorUrl)
            input.requestFocus()
            input.setSelection(input.text?.length ?: 0)
            input.post { insetsController.show(WindowInsetsCompat.Type.ime()) }
        }

        root.findViewById<View>(R.id.btnInspectorCopyUrl).setOnClickListener {
            val destinationUrl = session.data?.effectiveDestination?.rawUrl ?: return@setOnClickListener
            ClipboardWriter.copy(root.context, "Link", destinationUrl)
            Toast.makeText(root.context, R.string.link_copied_toast, Toast.LENGTH_SHORT).show()
        }
        root.findViewById<View>(R.id.btnInspectorEditUrl).setOnClickListener { showEditor() }
        if (session.isEditing) showEditor()
    }

    private fun bindInput(
        editor: View,
        session: LinkInspectorSession,
        url: String,
        insetsController: WindowInsetsControllerCompat,
        onApplied: (SanitizedLink) -> Unit,
        onCancelled: () -> Unit
    ) {
        val inputLayout = editor.findViewById<TextInputLayout>(R.id.layoutInspectorUrlInput)
        val input = editor.findViewById<TextInputEditText>(R.id.editInspectorUrl)
        input.setText(session.draft ?: url)
        input.doAfterTextChanged {
            session.draft = it?.toString()
            inputLayout.error = null
        }
        editor.findViewById<View>(R.id.btnInspectorCancelEdit).setOnClickListener {
            input.setText(url)
            session.draft = null
            inputLayout.error = null
            insetsController.hide(WindowInsetsCompat.Type.ime())
            onCancelled()
        }
        editor.findViewById<View>(R.id.btnInspectorApplyUrl).setOnClickListener {
            when (val result = IntentSanitizer.sanitizeUrl(input.text?.toString())) {
                is SanitizationResult.Error -> inputLayout.error = result.message
                is SanitizationResult.Success -> {
                    insetsController.hide(WindowInsetsCompat.Type.ime())
                    onApplied(result.link)
                }
            }
        }
    }
}
