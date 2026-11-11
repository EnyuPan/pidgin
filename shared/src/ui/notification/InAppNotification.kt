package ca.uwaterloo.cs346.pidgin.ui.notification

import ca.uwaterloo.cs346.pidgin.domain.friend.FriendRequest
import ca.uwaterloo.cs346.pidgin.domain.letter.Letter

sealed interface InAppNotification {
    val id: String

    data class LetterArrived(val letter: Letter) : InAppNotification {
        override val id = "letter:${letter.id}"
    }

    data class FriendRequestReceived(val request: FriendRequest) : InAppNotification {
        override val id = "friend-request:${request.id}"
    }
}

fun nextInAppNotification(
    letters: List<Letter>,
    friendRequests: List<FriendRequest>,
    dismissedIds: Set<String>
): InAppNotification? {
    letters.firstOrNull { it.isUnread && "letter:${it.id}" !in dismissedIds }?.let {
        return InAppNotification.LetterArrived(it)
    }
    friendRequests.firstOrNull {
        !it.sentByMe && "friend-request:${it.id}" !in dismissedIds
    }?.let {
        return InAppNotification.FriendRequestReceived(it)
    }
    return null
}
