package ca.uwaterloo.cs346.pidgin

/** What happened when a letter was handed to the platform to share. */
enum class ShareResult {
    /** The platform opened its share sheet so the user can pick another app. */
    Shared,

    /** The platform has no share sheet; the letter was copied to the clipboard instead. */
    CopiedToClipboard
}

/**
 * Hands [text] to the platform so it can leave Pidgin: the Android share sheet, or the
 * clipboard on desktop. [title] labels the share sheet where the platform shows one.
 */
expect fun shareText(title: String, text: String): ShareResult
