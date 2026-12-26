package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val labelFr: String, val labelAr: String) {
    PASSENGER("Passager", "راكب"),
    DRIVER("Conducteur", "سائق"),
    BOTH("Les deux", "كلاهما");

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelFr

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: PASSENGER
    }
}

enum class LuggageSize(val labelFr: String, val labelAr: String) {
    PETIT("Petit sac", "حقيبة صغيرة"),
    MOYEN("Valise moyenne", "حقيبة متوسطة"),
    GRAND("Grand bagage", "أمتعة كبيرة");

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelFr

    companion object {
        fun fromRaw(raw: String?): LuggageSize =
            entries.firstOrNull { it.name == raw } ?: MOYEN
    }
}

enum class RideStatus(val labelFr: String, val labelAr: String) {
    OPEN("Ouvert", "مفتوح"),
    FULL("Complet", "مكتمل"),
    COMPLETED("Terminé", "منتهي"),
    CANCELLED("Annulé", "ملغى");

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelFr

    companion object {
        fun fromRaw(raw: String?): RideStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class BookingStatus(val labelFr: String, val labelAr: String) {
    PENDING("En attente", "قيد الانتظار"),
    ACCEPTED("Acceptée", "مقبولة"),
    REJECTED("Refusée", "مرفوضة"),
    CANCELLED("Annulée", "ملغاة"),
    COMPLETED("Terminé", "منتهي");

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelFr

    companion object {
        fun fromRaw(raw: String?): BookingStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class UserPublic(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val photoUrl: String? = null,
    val role: String = UserRole.PASSENGER.name,
    val homeGovernorateId: String = "tunis",
    val verified: Boolean = false,
    val vehicleBrand: String? = null,
    val vehicleModel: String? = null,
    val vehicleColor: String? = null,
    val vehicleYear: Long? = null,
    val vehicleAc: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roleEnum: UserRole get() = UserRole.fromRaw(role)
    val vehicleSummary: String
        get() = listOfNotNull(
            vehicleBrand?.takeIf { it.isNotBlank() },
            vehicleModel?.takeIf { it.isNotBlank() },
            vehicleColor?.takeIf { it.isNotBlank() }
        ).joinToString(" ")
}

@Keep
@IgnoreExtraProperties
data class UserPrivate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val phone: String = "",
    val vehiclePlate: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Ride(
    @DocumentId val id: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val driverPhotoUrl: String? = null,
    val driverVerified: Boolean = false,
    val fromGovernorateId: String = "tunis",
    val toGovernorateId: String = "sousse",
    val routeGovernorates: List<String> = emptyList(),
    val meetingPoint: String = "",
    val departureDate: String = "",
    val departureTime: String = "",
    val seatsTotal: Long = 3L,
    val seatsAvailable: Long = 3L,
    val priceTnd: Double = 0.0,
    val vehicleInfo: String = "",
    val hasAc: Boolean = true,
    val allowSmoking: Boolean = false,
    val luggageSize: String = LuggageSize.MOYEN.name,
    val notes: String? = null,
    val status: String = RideStatus.OPEN.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: RideStatus get() = RideStatus.fromRaw(status)
    val luggageEnum: LuggageSize get() = LuggageSize.fromRaw(luggageSize)
}

@Keep
@IgnoreExtraProperties
data class Booking(
    @DocumentId val id: String = "",
    val rideId: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val passengerId: String = "",
    val passengerName: String = "",
    val fromGovernorateId: String = "tunis",
    val toGovernorateId: String = "sousse",
    val departureDate: String = "",
    val departureTime: String = "",
    val seatsRequested: Long = 1L,
    val totalPriceTnd: Double = 0.0,
    val note: String? = null,
    val status: String = BookingStatus.PENDING.name,
    val ratedByPassenger: Boolean = false,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: BookingStatus get() = BookingStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val rideId: String = "",
    val fromGovernorateId: String = "tunis",
    val toGovernorateId: String = "sousse",
    val departureDate: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val passengerId: String = "",
    val passengerName: String = "",
    val memberUids: List<String> = emptyList(),
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    val unreadCountDriver: Long = 0L,
    val unreadCountPassenger: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun unreadCountFor(uid: String): Int =
        if (uid == driverId) unreadCountDriver.toInt() else unreadCountPassenger.toInt()

    fun otherParticipantName(uid: String): String =
        if (uid == driverId) passengerName else driverName
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val memberUids: List<String> = emptyList(),
    val readByRecipient: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Rating(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val rideId: String = "",
    val driverId: String = "",
    val passengerId: String = "",
    val passengerName: String = "",
    val punctuality: Long = 5L,
    val safety: Long = 5L,
    val cleanliness: Long = 5L,
    val communication: Long = 5L,
    val overall: Double = 5.0,
    val comment: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class DriverRatingSummary(
    val averageOverall: Double = 0.0,
    val averagePunctuality: Double = 0.0,
    val averageSafety: Double = 0.0,
    val averageCleanliness: Double = 0.0,
    val averageCommunication: Double = 0.0,
    val totalReviews: Int = 0,
    val reviews: List<Rating> = emptyList()
)

fun computeDriverSummary(reviews: List<Rating>): DriverRatingSummary {
    if (reviews.isEmpty()) return DriverRatingSummary()
    val sorted = reviews.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    val count = sorted.size.toDouble()
    return DriverRatingSummary(
        averageOverall = sorted.sumOf { it.overall } / count,
        averagePunctuality = sorted.sumOf { it.punctuality.toDouble() } / count,
        averageSafety = sorted.sumOf { it.safety.toDouble() } / count,
        averageCleanliness = sorted.sumOf { it.cleanliness.toDouble() } / count,
        averageCommunication = sorted.sumOf { it.communication.toDouble() } / count,
        totalReviews = sorted.size,
        reviews = sorted
    )
}

data class RideFilters(
    val selectedGovernorateId: String? = null,
    val dateFilter: String = "",
    val maxPriceTnd: Double? = null,
    val minSeats: Int = 1,
    val searchQuery: String = ""
)
