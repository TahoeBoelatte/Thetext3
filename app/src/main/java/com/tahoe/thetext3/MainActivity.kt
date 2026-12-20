package com.tahoe.thetext3

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var editor: EditText
    private lateinit var status: TextView
    private lateinit var output: TextView
    private lateinit var fileTitle: TextView
    private var currentUri: Uri? = null
    private var currentName = "gamemode.pwn"
    private var panelVisible = false

    private external fun nativeFormatPawn(source: String): String
    private external fun nativeAnalyzePawn(source: String): String

    companion object {
        private const val REQUEST_OPEN = 1101
        private const val REQUEST_SAVE = 1102
        init { System.loadLibrary("thetext3_engine") }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(30, 30, 30)
        window.navigationBarColor = Color.rgb(30, 30, 30)
        buildNativeWorkspace()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun buildNativeWorkspace() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(30, 30, 30))
        }

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.rgb(45, 45, 48))
            setPadding(dp(5), dp(5), dp(5), dp(5))
        }
        val menuScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val menu = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(
            "New" to { newFile() },
            "Open" to { openFile() },
            "Save" to { saveFile() },
            "Save As" to { saveAs() },
            "Find" to { findText() },
            "Format" to { formatPawn() },
            "Analyze" to { analyzePawn() }
        ).forEach { (label, action) -> menu.addView(toolButton(label, action)) }
        menuScroll.addView(menu)
        top.addView(menuScroll, LinearLayout.LayoutParams(0, dp(42), 1f))
        root.addView(top)

        fileTitle = TextView(this).apply {
            text = "  $currentName"
            textSize = 12f
            setTextColor(Color.LTGRAY)
            setBackgroundColor(Color.rgb(37, 37, 38))
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), 0, 0, 0)
        }
        root.addView(fileTitle, LinearLayout.LayoutParams(-1, dp(36)))

        editor = EditText(this).apply {
            setTextColor(Color.rgb(220, 220, 220))
            setHintTextColor(Color.GRAY)
            hint = "// Start writing Pawn / open.mp code"
            textSize = 13f
            typeface = Typeface.MONOSPACE
            gravity = Gravity.TOP or Gravity.START
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setBackgroundColor(Color.rgb(30, 30, 30))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            isVerticalScrollBarEnabled = true
            setHorizontallyScrolling(true)
            setText("// Thetext3 native workspace\n// C++ engine + Android native interface\n\n")
        }
        root.addView(editor, LinearLayout.LayoutParams(-1, 0, 1f))

        output = TextView(this).apply {
            text = "C++ engine ready."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setBackgroundColor(Color.rgb(24, 24, 24))
            setPadding(dp(10), dp(8), dp(10), dp(8))
            visibility = View.GONE
        }
        root.addView(output, LinearLayout.LayoutParams(-1, dp(125)))

        val keysScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setBackgroundColor(Color.rgb(37, 37, 38))
        }
        val keys = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(5), dp(4), dp(5), dp(4))
        }
        listOf(
            "⌨" to { showKeyboard() },
            "Tab" to { insertText("    ") },
            "{" to { insertText("{}"); moveCursor(-1) },
            "(" to { insertText("()"); moveCursor(-1) },
            ";" to { insertText(";") },
            "->" to { insertText("->") },
            "Ctrl+A" to { editor.selectAll() },
        ).forEach { (label, action) -> keys.addView(toolButton(label, action)) }
        keysScroll.addView(keys)
        root.addView(keysScroll, LinearLayout.LayoutParams(-1, dp(42)))

        status = TextView(this).apply {
            text = "Ready  •  C++ engine  •  Pawn"
            textSize = 11f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(0, 122, 204))
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(9), 0, 0, 0)
        }
        root.addView(status, LinearLayout.LayoutParams(-1, dp(27)))
        setContentView(root)
    }

    private fun toolButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 11f
            isAllCaps = false
            minWidth = dp(48)
            minimumWidth = dp(48)
            setPadding(dp(7), 0, dp(7), 0)
            setTextColor(Color.LTGRAY)
            setBackgroundColor(Color.rgb(55, 55, 58))
            setOnClickListener { action() }
        }

    private fun insertText(value: String) {
        val start = editor.selectionStart.coerceAtLeast(0)
        val end = editor.selectionEnd.coerceAtLeast(start)
        editor.text.replace(start, end, value)
        editor.setSelection((start + value.length).coerceAtMost(editor.text.length))
        editor.requestFocus()
    }

    private fun moveCursor(delta: Int) {
        editor.setSelection((editor.selectionStart + delta).coerceIn(0, editor.text.length))
    }

    private fun showKeyboard() {
        editor.requestFocus()
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showSoftInput(editor, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun newFile() {
        currentUri = null
        currentName = "gamemode.pwn"
        fileTitle.text = "  $currentName"
        editor.setText("")
        status.text = "New file"
    }

    private fun openFile() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("text/plain", "application/octet-stream"))
        }
        startActivityForResult(intent, REQUEST_OPEN)
    }

    private fun saveFile() {
        val uri = currentUri
        if (uri == null) saveAs() else writeFile(uri)
    }

    private fun saveAs() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/plain"
            putExtra(Intent.EXTRA_TITLE, currentName)
        }
        startActivityForResult(intent, REQUEST_SAVE)
    }

    private fun writeFile(uri: Uri) {
        try {
            contentResolver.openOutputStream(uri, "wt")?.use {
                it.write(editor.text.toString().toByteArray(Charsets.UTF_8))
            } ?: error("Output stream unavailable")
            status.text = "Saved $currentName"
            Toast.makeText(this, "Saved $currentName", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Save failed: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun findText() {
        val field = EditText(this).apply { hint = "Find in current file" }
        AlertDialog.Builder(this).setTitle("Find").setView(field)
            .setPositiveButton("Find") { _, _ ->
                val query = field.text.toString()
                if (query.isNotEmpty()) {
                    val start = (editor.selectionStart + 1).coerceAtLeast(0)
                    val found = editor.text.indexOf(query, start, true)
                    if (found >= 0) {
                        editor.requestFocus()
                        editor.setSelection(found, found + query.length)
                    } else Toast.makeText(this, "Text not found", Toast.LENGTH_SHORT).show()
                }
            }.setNegativeButton("Cancel", null).show()
    }

    private fun formatPawn() {
        editor.setText(nativeFormatPawn(editor.text.toString()))
        editor.setSelection(editor.text.length)
        status.text = "Formatted by C++ engine"
    }

    private fun analyzePawn() {
        output.text = nativeAnalyzePawn(editor.text.toString())
        output.visibility = View.VISIBLE
        panelVisible = true
        status.text = "Analysis complete"
    }

    @Deprecated("Uses compatible activity result API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        when (requestCode) {
            REQUEST_OPEN -> try {
                val content = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                currentUri = uri
                currentName = uri.lastPathSegment?.substringAfterLast('/') ?: "opened.pwn"
                editor.setText(content)
                fileTitle.text = "  $currentName"
                status.text = "Opened $currentName"
            } catch (e: Exception) {
                Toast.makeText(this, "Open failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
            REQUEST_SAVE -> {
                currentUri = uri
                writeFile(uri)
            }
        }
    }
}
