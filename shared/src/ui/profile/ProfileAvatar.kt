package ca.uwaterloo.cs346.pidgin.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme

// Circle showing the user's initials, in ink on paper; reusable anywhere a user is listed.
@Composable
fun ProfileAvatar(name: String, modifier: Modifier = Modifier, size: Dp = 72.dp) {
    val colors = PidginTheme.colors
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.paper2)
            .border(1.dp, colors.ink, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            initials(name),
            color = colors.ink,
            // Scale the letters with the circle so small avatars stay readable.
            fontSize = (size.value * 0.4f).sp,
            style = MaterialTheme.typography.headlineSmall
        )
    }
}

// First letter of the first and last names: "Priyanshi Ramani" -> "PR", "Cher" -> "C".
internal fun initials(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when (words.size) {
        0 -> "?"
        1 -> words.first().take(1).uppercase()
        else -> (words.first().take(1) + words.last().take(1)).uppercase()
    }
}
