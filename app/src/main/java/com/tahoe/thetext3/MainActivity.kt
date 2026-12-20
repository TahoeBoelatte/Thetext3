package com.tahoe.thetext3

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var editor: EditText
    private lateinit var fileLabel: TextView
    private var currentUri: Uri? = null
    private var currentName = "untitled.pwn"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(21, 23, 27)
        window.navigationBarColor = Color.rgb(21, 23, 27)
        buildEditor()
    }

    private fun buildEditor() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(25, 27, 31))
            layoutParams = ViewGroup.LayoutParams(-1, -1)
        }

        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            setBackgroundColor(Color.rgb(32, 35, 40))
        }

        fileLabel = TextView(this).apply {
            text = currentName
            setTextColor(Color.rgb(225, 228, 232))
            textSize = 14f
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER_VERTICAL
        }
        toolbar.addView(fileLabel, LinearLayout.LayoutParams(0, dp(42), 1f))
        toolbar.addView(actionButton("OPEN") { openFile() })
        toolbar.addView(actionButton("SAVE") { saveFile() })
        root.addView(toolbar)

        val status = TextView(this).apply {
            text = "PAWN  •  SA-MP / open.mp"
            setTextColor(Color.rgb(130, 139, 151))
            textSize = 11f
            setPadding(dp(12), dp(7), dp(12), dp(7))
            setBackgroundColor(Color.rgb(28, 30, 35))
        }
        root.addView(status)

        editor = EditText(this).apply {
            setTextColor(Color.rgb(220, 223, 228))
            setHintTextColor(Color.rgb(105, 112, 122))
            setHint("Start writing Pawn code…")
            textSize = 13f
            typeface = Typeface.MONOSPACE
            gravity = Gravity.TOP or Gravity.START
            setPadding(dp(12), dp(12), dp(12), dp(24))
            setBackgroundColor(Color.rgb(25, 27, 31))
            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            setHorizontallyScrolling(true)
            isVerticalScrollBarEnabled = true
            setText("// 3Thex - Pawn editor\n\n#include <a_samp>\n\npublic OnGameModeInit()\n{\n    print(\"3Thex ready\");\n    return 1;\n}\n")
        }
        root.addView(editor, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun actionButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 11f
            isAllCaps = true
            setTextColor(Color.rgb(220, 225, 232))
            setBackgroundColor(Color.rgb(54, 60, 69))
            setPadding(dp(8), 0, dp(8), 0)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(40)
            ).apply { marginStart = dp(6) }
            setOnClickListener { action() }
        }

    private fun openFile() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf(
                "text/plain", "text/x-c", "application/octet-stream"
            ))
        }
        startActivityForResult(intent, REQUEST_OPEN)
    }

    private fun saveFile() {
        val uri = currentUri
        if (uri != null) {
            writeToUri(uri)
        } else {
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "text/plain"
                putExtra(Intent.EXTRA_TITLE, currentName)
            }
            startActivityForResult(intent, REQUEST_SAVE)
        }
    }

    private fun writeToUri(uri: Uri) {
        try {
            contentResolver.openOutputStream(uri, "wt")?.use { stream ->
                stream.write(editor.text.toString().toByteArray(Charsets.UTF_8))
            } ?: throw IllegalStateException("Cannot open output stream")
            Toast.makeText(this, "Saved $currentName", Toast.LENGTH_SHORT).show()
        } catch (error: Exception) {
            Toast.makeText(this, "Save failed: ${error.message}", Toast.LENGTH_LONG).show()
        }
    }

    @Deprecated("Uses the compatible activity result API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        when (requestCode) {
            REQUEST_OPEN -> {
                try {
                    val content = contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                        it.readText()
                    } ?: ""
                    currentUri = uri
                    currentName = uri.lastPathSegment?.substringAfterLast('/') ?: "opened.pwn"
                    fileLabel.text = currentName
                    editor.setText(content)
                } catch (error: Exception) {
                    Toast.makeText(this, "Open failed: ${error.message}", Toast.LENGTH_LONG).show()
                }
            }
            REQUEST_SAVE -> {
                currentUri = uri
                currentName = uri.lastPathSegment?.substringAfterLast('/') ?: currentName
                fileLabel.text = currentName
                writeToUri(uri)
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQUEST_OPEN = 1001
        private const val REQUEST_SAVE = 1002
    }
}
