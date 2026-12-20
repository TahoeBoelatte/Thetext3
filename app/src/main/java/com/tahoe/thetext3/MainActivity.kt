package com.tahoe.thetext3

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.view.View
import org.json.JSONObject

class MainActivity : Activity() {
    private lateinit var web: WebView
    private var currentUri: Uri? = null
    private var currentName = "gamemode.pwn"
    private var pendingContent = ""
    private var pendingName = "gamemode.pwn"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(24, 24, 24)
        window.navigationBarColor = android.graphics.Color.rgb(24, 24, 24)
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.allowContentAccess = true
            webChromeClient = WebChromeClient()
            webViewClient = WebViewClient()
            addJavascriptInterface(EditorBridge(), "AndroidBridge")
            setBackgroundColor(android.graphics.Color.rgb(30, 30, 30))
            loadUrl("file:///android_asset/index.html")
        }
        setContentView(web)
    }

    inner class EditorBridge {
        @JavascriptInterface fun showKeyboard() {
            runOnUiThread {
                web.requestFocus(View.FOCUS_DOWN)
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showSoftInput(web, InputMethodManager.SHOW_IMPLICIT)
            }
        }

        @JavascriptInterface fun openFile() {
            runOnUiThread {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                    putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("text/plain", "text/x-c", "application/octet-stream"))
                }
                startActivityForResult(intent, REQUEST_OPEN)
            }
        }

        @JavascriptInterface fun saveFile(content: String, name: String) {
            runOnUiThread {
                pendingContent = content
                pendingName = name
                val uri = currentUri
                if (uri != null) writeToUri(uri, content, name) else createDocument()
            }
        }

        @JavascriptInterface fun saveAs(content: String, name: String) {
            runOnUiThread {
                pendingContent = content
                pendingName = name
                createDocument()
            }
        }
    }

    private fun createDocument() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/plain"
            putExtra(Intent.EXTRA_TITLE, pendingName)
        }
        startActivityForResult(intent, REQUEST_SAVE)
    }

    private fun writeToUri(uri: Uri, content: String, name: String) {
        try {
            contentResolver.openOutputStream(uri, "wt")?.use {
                it.write(content.toByteArray(Charsets.UTF_8))
            } ?: throw IllegalStateException("Cannot open output stream")
            Toast.makeText(this, "Saved $name", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Save failed: ${e.message}", Toast.LENGTH_LONG).show()
        }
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
                val js = "window.loadNativeFile(${JSONObject.quote(currentName)},${JSONObject.quote(content)});"
                web.evaluateJavascript(js, null)
            } catch (e: Exception) {
                Toast.makeText(this, "Open failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
            REQUEST_SAVE -> {
                currentUri = uri
                currentName = pendingName
                writeToUri(uri, pendingContent, pendingName)
            }
        }
    }

    override fun onDestroy() {
        web.removeJavascriptInterface("AndroidBridge")
        web.destroy()
        super.onDestroy()
    }

    companion object {
        private const val REQUEST_OPEN = 1001
        private const val REQUEST_SAVE = 1002
    }
}
