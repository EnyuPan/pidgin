package ca.uwaterloo.cs346.pidgin.ui.format

object VoiceFormats {
    /** A memo's length as a clock reads it: "0:07", "1:42". */
    fun clock(millis: Long): String {
        val seconds = (millis.coerceAtLeast(0) / 1000).toInt()
        return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
    }
}
