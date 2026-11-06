package ca.uwaterloo.cs346.pidgin.ui.friend

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.uwaterloo.cs346.pidgin.domain.friend.FriendRequest
import ca.uwaterloo.cs346.pidgin.domain.friend.FriendRequestResponse
import ca.uwaterloo.cs346.pidgin.domain.friend.FriendUseCases
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class FriendUiState(
    val loading: Boolean = true,
    val friends: List<Profile> = emptyList(),
    val pendingRequests: List<FriendRequest> = emptyList(),
    val message: String? = null,
    val requestSending: Boolean = false,
    val requestMessage: String? = null,
    val respondingRequestId: String? = null,
    val requestListMessage: String? = null,
    val removingFriendId: String? = null,
    val relationshipMessage: String? = null
)

class FriendViewModel(private val friends: FriendUseCases) : ViewModel() {
    private val mutableState = MutableStateFlow(FriendUiState())
    val state = mutableState.asStateFlow()
    private val refreshMutex = Mutex()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch { refresh() }
    }

    private suspend fun refresh() = refreshMutex.withLock {
        mutableState.update {
            it.copy(loading = true, message = null, requestListMessage = null)
        }
        try {
            var friendList: List<Profile>? = null
            var pendingRequests: List<FriendRequest>? = null
            var friendError: String? = null
            var requestError: String? = null
            try {
                friendList = friends.listFriends()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                friendError = e.message ?: "Could not load your friends. Try again."
            }
            try {
                pendingRequests = friends.listPendingRequests()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                requestError = e.message ?: "Could not load friend requests. Try again."
            }
            mutableState.update {
                it.copy(
                    friends = friendList ?: it.friends,
                    pendingRequests = pendingRequests ?: it.pendingRequests,
                    message = friendError,
                    requestListMessage = requestError
                )
            }
        } finally {
            mutableState.update { it.copy(loading = false) }
        }
    }

    fun sendRequest(handle: String) {
        if (mutableState.value.requestSending) return
        viewModelScope.launch {
            mutableState.update { it.copy(requestSending = true, requestMessage = null) }
            val message = try {
                val recipient = friends.sendRequestByHandle(handle)
                refresh()
                "Friend request sent to @${recipient.handle}."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.message ?: "Could not send the friend request. Try again."
            }
            mutableState.update {
                it.copy(requestSending = false, requestMessage = message)
            }
        }
    }

    fun clearRequestMessage() {
        mutableState.update { it.copy(requestMessage = null) }
    }

    fun respondToRequest(request: FriendRequest, response: FriendRequestResponse) {
        if (mutableState.value.respondingRequestId != null) return
        viewModelScope.launch {
            mutableState.update {
                it.copy(respondingRequestId = request.id, requestListMessage = null)
            }
            try {
                friends.respondToRequest(request, response)
                mutableState.update {
                    it.copy(
                        pendingRequests = it.pendingRequests.filterNot { item ->
                            item.id == request.id
                        },
                        friends = if (response == FriendRequestResponse.Accept) {
                            (it.friends + request.otherProfile).distinctBy(Profile::id)
                        } else {
                            it.friends
                        }
                    )
                }
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.update {
                    it.copy(
                        requestListMessage = e.message ?: "Could not update the friend request."
                    )
                }
            } finally {
                mutableState.update { it.copy(respondingRequestId = null) }
            }
        }
    }

    fun removeFriend(friend: Profile) {
        if (mutableState.value.removingFriendId != null ||
            mutableState.value.respondingRequestId != null
        ) {
            return
        }
        viewModelScope.launch {
            mutableState.update {
                it.copy(removingFriendId = friend.id, relationshipMessage = null)
            }
            try {
                friends.removeFriend(friend)
                mutableState.update {
                    it.copy(friends = it.friends.filterNot { item -> item.id == friend.id })
                }
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.update {
                    it.copy(relationshipMessage = e.message ?: "Could not remove this friend.")
                }
            } finally {
                mutableState.update { it.copy(removingFriendId = null) }
            }
        }
    }

    fun withdrawRequest(request: FriendRequest) {
        if (mutableState.value.removingFriendId != null ||
            mutableState.value.respondingRequestId != null
        ) {
            return
        }
        viewModelScope.launch {
            mutableState.update {
                it.copy(respondingRequestId = request.id, relationshipMessage = null)
            }
            try {
                friends.withdrawRequest(request)
                mutableState.update {
                    it.copy(
                        pendingRequests = it.pendingRequests.filterNot { item ->
                            item.id == request.id
                        }
                    )
                }
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.update {
                    it.copy(
                        relationshipMessage = e.message ?: "Could not withdraw this request."
                    )
                }
            } finally {
                mutableState.update { it.copy(respondingRequestId = null) }
            }
        }
    }
}
