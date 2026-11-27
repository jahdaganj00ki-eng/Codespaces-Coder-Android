package com.codespacescoder.android.ui.editor

class MonacoBridge(
    private val saveCallback: (path: String, content: String) -> Unit,
) {
    @android.webkit.JavascriptInterface
    fun onSave(path: String, content: String) {
        saveCallback(path, content)
    }
}