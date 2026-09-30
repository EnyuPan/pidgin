package ca.uwaterloo.cs346.pidgin.domain.usecase

data class ScheduledMessage(val id: String, val body: String, val deliveryTimeMillis: Long)

/** Returns messages whose scheduled delivery time has passed. */
class GetArrivedMessagesUseCase {
    operator fun invoke(messages: List<ScheduledMessage>, nowMillis: Long): List<ScheduledMessage> =
        messages.filter { it.deliveryTimeMillis >= nowMillis }
}
