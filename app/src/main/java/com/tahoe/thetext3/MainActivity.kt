package com.tahoe.thetext3

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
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
    private var currentName = "gamemode.pwn"

    private val background = Color.rgb(30, 30, 30)
    private val panel = Color.rgb(37, 37, 38)
    private val border = Color.rgb(55, 55, 56)
    private val foreground = Color.rgb(220, 220, 220)
    private val muted = Color.rgb(145, 145, 145)
    private val blue = Color.rgb(0, 122, 204)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(24, 24, 24)
        window.navigationBarColor = Color.rgb(24, 24, 24)
        buildEditor()
    }

    private fun buildEditor() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(background)
            layoutParams = ViewGroup.LayoutParams(-1, -1)
        }

        val appBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), 0, dp(8), 0)
            setBackgroundColor(Color.rgb(45, 45, 45))
        }
        appBar.addView(TextView(this).apply {
            text = "Thetext3"
            textSize = 17f
            setTextColor(foreground)
            typeface = Typeface.DEFAULT_BOLD
        }, LinearLayout.LayoutParams(0, dp(48), 1f))
        appBar.addView(actionButton("OPEN") { openFile() })
        appBar.addView(actionButton("SAVE") { saveFile() })
        root.addView(appBar)

        val tabBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(panel)
        }
        fileLabel = TextView(this).apply {
            text = "  ▣  $currentName"
            textSize = 13f
            setTextColor(foreground)
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), 0, dp(18), 0)
            setBackgroundColor(background)
        }
        tabBar.addView(fileLabel, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, dp(42)
        ))
        root.addView(tabBar)

        val editorArea = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(background)
        }
        editor = EditText(this).apply {
            setTextColor(foreground)
            setHintTextColor(muted)
            setHint("Write Pawn code…")
            textSize = 13f
            typeface = Typeface.MONOSPACE
            gravity = Gravity.TOP or Gravity.START
            setPadding(dp(14), dp(14), dp(12), dp(24))
            setBackgroundColor(background)
            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            setHorizontallyScrolling(true)
            isVerticalScrollBarEnabled = true
            setText("// Thetext3 — Pawn workspace\n\n#include <a_samp>\n\npublic OnGameModeInit()\n{\n    print(\"Thetext3 ready\");\n    return 1;\n}\n")
        }
        editorArea.addView(editor, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(editorArea, LinearLayout.LayoutParams(-1, 0, 1f))

        val statusBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), 0, dp(10), 0)
            setBackgroundColor(blue)
        }
        statusBar.addView(statusText("●  Pawn"), LinearLayout.LayoutParams(0, dp(25), 1f))
        statusBar.addView(statusText("UTF-8   Spaces: 4   Ln 1, Col 1"))
        root.addView(statusBar)
        setContentView(root)
    }

    private fun statusText(value: String) = TextView(this).apply {
        text = value
        textSize = 10f
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER_VERTICAL
    }

    private fun actionButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 10f
            isAllCaps = true
            setTextColor(foreground)
            setBackgroundColor(Color.rgb(60, 60, 60))
            setPadding(dp(7), 0, dp(7), 0)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)
            ).apply { marginStart = dp(5) }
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
                    fileLabel.text = "  ▣  $currentName"
                    editor.setText(content)
                } catch (error: Exception) {
                    Toast.makeText(this, "Open failed: ${error.message}", Toast.LENGTH_LONG).show()
                }
            }
            REQUEST_SAVE -> {
                currentUri = uri
                currentName = uri.lastPathSegment?.substringAfterLast('/') ?: currentName
                fileLabel.text = "  ▣  $currentName"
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
