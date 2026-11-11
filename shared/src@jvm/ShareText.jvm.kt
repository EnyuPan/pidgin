package ca.uwaterloo.cs346.pidgin

import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

actual fun shareText(title: String, text: String): ShareResult {
    val selection = StringSelection(text)
    Toolkit.getDefaultToolkit().systemClipboard.setContents(selection, selection)
    return ShareResult.CopiedToClipboard
}
