package ca.uwaterloo.cs346.pidgin

import android.content.Context
import android.content.Intent

/**
 * The application context the share sheet is launched from. The activity sets this once at
 * startup; shared code cannot reach a Context on its own.
 */
object ShareTextContext {
    lateinit var applicationContext: Context
}

actual fun shareText(title: String, text: String): ShareResult {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
        putExtra(Intent.EXTRA_TITLE, title)
    }
    val chooser = Intent.createChooser(send, title).apply {
        // Launched from the application context, outside any activity task.
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    ShareTextContext.applicationContext.startActivity(chooser)
    return ShareResult.Shared
}
