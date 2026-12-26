package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FiTriqRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Utilisateur non connecté.")

    private fun handleStreamError(error: Throwable, uid: String, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    // ---- PROFILES (Split Public / Private PII) ----

    fun observePublicProfile(userId: String): Flow<UserPublic?> = flow {
        val uid = requireUserId()
        val path = "users_public/$userId"
        emitAll(
            db.collection("users_public").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserPublic::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observePrivateProfile(userId: String): Flow<UserPrivate?> = flow {
        val uid = requireUserId()
        val path = "users_private/$userId"
        emitAll(
            db.collection("users_private").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserPrivate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.GET, path)
                    throw error
                }
        )
    }

    suspend fun saveInitialProfile(
        fullName: String,
        email: String,
        phone: String,
        role: UserRole,
        homeGovernorateId: String,
        photoUrl: String?,
        vehicleBrand: String?,
        vehicleModel: String?,
        vehicleColor: String?,
        vehicleYear: Int?,
        vehiclePlate: String?,
        vehicleAc: Boolean
    ): Result<Unit> = try {
        val uid = requireUserId()
        val cleanName = fullName.trim().take(80)
        val cleanEmail = email.trim().take(160)
        val cleanPhone = phone.trim().take(20)
        require(cleanName.length >= 2) { "Nom complet requis (min. 2 caractères)." }
        require(cleanEmail.length >= 5) { "Email valide requis." }
        require(cleanPhone.length >= 8) { "Numéro tunisien (+216) invalide." }

        val publicMap = mutableMapOf<String, Any?>(
            "userId" to uid,
            "fullName" to cleanName,
            "photoUrl" to photoUrl?.takeIf { it.isNotBlank() && it.length <= 600 },
            "role" to role.name,
            "homeGovernorateId" to homeGovernorateId,
            "verified" to false,
            "vehicleBrand" to vehicleBrand?.trim()?.takeIf { it.isNotBlank() }?.take(40),
            "vehicleModel" to vehicleModel?.trim()?.takeIf { it.isNotBlank() }?.take(40),
            "vehicleColor" to vehicleColor?.trim()?.takeIf { it.isNotBlank() }?.take(30),
            "vehicleYear" to vehicleYear?.takeIf { it in 1985..2030 },
            "vehicleAc" to vehicleAc,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }

        val privateMap = mutableMapOf<String, Any?>(
            "userId" to uid,
            "email" to cleanEmail,
            "phone" to cleanPhone,
            "vehiclePlate" to vehiclePlate?.trim()?.takeIf { it.isNotBlank() }?.take(30),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }

        val batch = db.batch()
        batch.set(db.collection("users_public").document(uid), publicMap)
        batch.set(db.collection("users_private").document(uid), privateMap)
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users_public/users_private")
        Result.failure(e)
    }

    suspend fun updateProfile(
        fullName: String,
        phone: String,
        role: UserRole,
        homeGovernorateId: String,
        photoUrl: String?,
        vehicleBrand: String?,
        vehicleModel: String?,
        vehicleColor: String?,
        vehicleYear: Int?,
        vehiclePlate: String?,
        vehicleAc: Boolean
    ): Result<Unit> = try {
        val uid = requireUserId()
        val cleanName = fullName.trim().take(80)
        val cleanPhone = phone.trim().take(20)
        require(cleanName.length >= 2) { "Nom complet requis (min. 2 caractères)." }
        require(cleanPhone.length >= 8) { "Numéro tunisien (+216) invalide." }

        val publicUpdates = mapOf<String, Any?>(
            "fullName" to cleanName,
            "photoUrl" to photoUrl?.takeIf { it.isNotBlank() && it.length <= 600 },
            "role" to role.name,
            "homeGovernorateId" to homeGovernorateId,
            "vehicleBrand" to vehicleBrand?.trim()?.takeIf { it.isNotBlank() }?.take(40),
            "vehicleModel" to vehicleModel?.trim()?.takeIf { it.isNotBlank() }?.take(40),
            "vehicleColor" to vehicleColor?.trim()?.takeIf { it.isNotBlank() }?.take(30),
            "vehicleYear" to vehicleYear?.takeIf { it in 1985..2030 },
            "vehicleAc" to vehicleAc,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val privateUpdates = mapOf<String, Any?>(
            "phone" to cleanPhone,
            "vehiclePlate" to vehiclePlate?.trim()?.takeIf { it.isNotBlank() }?.take(30),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val batch = db.batch()
        batch.update(db.collection("users_public").document(uid), publicUpdates)
        batch.update(db.collection("users_private").document(uid), privateUpdates)
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users_public/users_private")
        Result.failure(e)
    }

    // ---- RIDES (24 Governorates) ----

    fun observeOpenRides(governorateId: String?): Flow<List<Ride>> = flow {
        val uid = requireUserId()
        val baseQuery = db.collection("rides").whereEqualTo("status", RideStatus.OPEN.name)
        val query = if (governorateId != null) {
            baseQuery.whereArrayContains("routeGovernorates", governorateId)
        } else {
            baseQuery
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(Ride::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ it.departureDate }, { it.departureTime }))
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, "rides")
                    throw error
                }
        )
    }

    fun observeMyDriverRides(driverId: String): Flow<List<Ride>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("rides")
                .whereEqualTo("driverId", driverId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Ride::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.departureDate + it.departureTime }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, "rides")
                    throw error
                }
        )
    }

    suspend fun publishRide(
        driverProfile: UserPublic,
        fromGovernorateId: String,
        toGovernorateId: String,
        meetingPoint: String,
        departureDate: String,
        departureTime: String,
        seatsTotal: Int,
        priceTnd: Double,
        vehicleInfo: String,
        hasAc: Boolean,
        allowSmoking: Boolean,
        luggageSize: LuggageSize,
        notes: String?
    ): Result<String> = try {
        val uid = requireUserId()
        require(fromGovernorateId != toGovernorateId) { "La wilaya d'arrivée doit être différente de celle de départ." }
        val cleanMeeting = meetingPoint.trim().take(160)
        val cleanVehicle = vehicleInfo.trim().take(120)
        require(cleanMeeting.length >= 3) { "Précisez le point de rendez-vous (min. 3 caractères)." }
        require(departureDate.length == 10) { "Format de date invalide (AAAA-MM-JJ)." }
        require(departureTime.length == 5) { "Format d'heure invalide (HH:mm)." }
        require(seatsTotal in 1..8) { "Nombre de places entre 1 et 8." }
        require(priceTnd in 1.0..500.0) { "Prix entre 1 et 500 TND." }
        require(cleanVehicle.length >= 2) { "Indiquez les informations du véhicule." }

        val docRef = db.collection("rides").document()
        val payload = mapOf<String, Any?>(
            "driverId" to uid,
            "driverName" to driverProfile.fullName.take(80),
            "driverPhotoUrl" to driverProfile.photoUrl?.takeIf { it.isNotBlank() && it.length <= 600 },
            "driverVerified" to driverProfile.verified,
            "fromGovernorateId" to fromGovernorateId,
            "toGovernorateId" to toGovernorateId,
            "routeGovernorates" to listOf(fromGovernorateId, toGovernorateId),
            "meetingPoint" to cleanMeeting,
            "departureDate" to departureDate,
            "departureTime" to departureTime,
            "seatsTotal" to seatsTotal,
            "seatsAvailable" to seatsTotal,
            "priceTnd" to priceTnd,
            "vehicleInfo" to cleanVehicle,
            "hasAc" to hasAc,
            "allowSmoking" to allowSmoking,
            "luggageSize" to luggageSize.name,
            "notes" to notes?.trim()?.takeIf { it.isNotBlank() }?.take(400),
            "status" to RideStatus.OPEN.name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }

        docRef.set(payload).await()
        Result.success(docRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "rides")
        Result.failure(e)
    }

    suspend fun cancelRide(rideId: String): Result<Unit> = try {
        requireUserId()
        val docRef = db.collection("rides").document(rideId)
        docRef.update(
            mapOf(
                "status" to RideStatus.CANCELLED.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "rides/$rideId")
        Result.failure(e)
    }

    suspend fun completeRide(rideId: String): Result<Unit> = try {
        requireUserId()
        val docRef = db.collection("rides").document(rideId)
        docRef.update(
            mapOf(
                "status" to RideStatus.COMPLETED.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "rides/$rideId")
        Result.failure(e)
    }

    // ---- BOOKINGS ----

    fun observePassengerBookings(passengerId: String): Flow<List<Booking>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("bookings")
                .whereEqualTo("passengerId", passengerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, "bookings")
                    throw error
                }
        )
    }

    fun observeDriverBookings(driverId: String): Flow<List<Booking>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("bookings")
                .whereEqualTo("driverId", driverId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, "bookings")
                    throw error
                }
        )
    }

    suspend fun requestBooking(
        ride: Ride,
        passengerProfile: UserPublic,
        seatsRequested: Int,
        note: String?
    ): Result<String> = try {
        val uid = requireUserId()
        require(uid != ride.driverId) { "Vous ne pouvez pas réserver votre propre trajet." }
        require(seatsRequested in 1..ride.seatsAvailable.toInt()) { "Nombre de places indisponible." }

        val docRef = db.collection("bookings").document()
        val payload = mapOf<String, Any?>(
            "rideId" to ride.id,
            "driverId" to ride.driverId,
            "driverName" to ride.driverName,
            "passengerId" to uid,
            "passengerName" to passengerProfile.fullName.take(80),
            "fromGovernorateId" to ride.fromGovernorateId,
            "toGovernorateId" to ride.toGovernorateId,
            "departureDate" to ride.departureDate,
            "departureTime" to ride.departureTime,
            "seatsRequested" to seatsRequested,
            "totalPriceTnd" to (ride.priceTnd * seatsRequested),
            "note" to note?.trim()?.takeIf { it.isNotBlank() }?.take(240),
            "status" to BookingStatus.PENDING.name,
            "ratedByPassenger" to false,
            "memberUids" to listOf(uid, ride.driverId),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }

        docRef.set(payload).await()
        Result.success(docRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "bookings")
        Result.failure(e)
    }

    suspend fun updateBookingStatusByDriver(booking: Booking, newStatus: BookingStatus): Result<Unit> = try {
        requireUserId()
        val batch = db.batch()
        val bookingRef = db.collection("bookings").document(booking.id)
        batch.update(
            bookingRef,
            mapOf(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        if (newStatus == BookingStatus.ACCEPTED) {
            val rideRef = db.collection("rides").document(booking.rideId)
            val rideSnap = rideRef.get().await()
            val currentSeats = rideSnap.getLong("seatsAvailable") ?: 0L
            val remaining = (currentSeats - booking.seatsRequested).coerceAtLeast(0L)
            val nextRideStatus = if (remaining == 0L) RideStatus.FULL.name else RideStatus.OPEN.name
            batch.update(
                rideRef,
                mapOf(
                    "seatsAvailable" to remaining,
                    "status" to nextRideStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "bookings/${booking.id}")
        Result.failure(e)
    }

    suspend fun cancelBookingByPassenger(bookingId: String): Result<Unit> = try {
        requireUserId()
        db.collection("bookings").document(bookingId).update(
            mapOf(
                "status" to BookingStatus.CANCELLED.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "bookings/$bookingId")
        Result.failure(e)
    }

    // ---- REAL-TIME CHAT ----

    fun observeConversations(userId: String): Flow<List<Conversation>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("conversations")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.lastMessageAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, "conversations")
                    throw error
                }
        )
    }

    fun observeMessages(conversationId: String, userId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId)
                .collection("messages")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun getOrCreateConversation(
        rideId: String,
        fromGovernorateId: String,
        toGovernorateId: String,
        departureDate: String,
        driverId: String,
        driverName: String,
        passengerId: String,
        passengerName: String
    ): Result<String> = try {
        requireUserId()
        val convId = "${rideId}_${passengerId}"
        val convRef = db.collection("conversations").document(convId)
        val snap = convRef.get().await()
        if (!snap.exists()) {
            val payload = mapOf(
                "rideId" to rideId,
                "fromGovernorateId" to fromGovernorateId,
                "toGovernorateId" to toGovernorateId,
                "departureDate" to departureDate,
                "driverId" to driverId,
                "driverName" to driverName,
                "passengerId" to passengerId,
                "passengerName" to passengerName,
                "memberUids" to listOf(passengerId, driverId),
                "lastMessageText" to "",
                "lastMessageSenderId" to "",
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "unreadCountDriver" to 0,
                "unreadCountPassenger" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            convRef.set(payload).await()
        }
        Result.success(convId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "conversations")
        Result.failure(e)
    }

    suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        text: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val cleanText = text.trim().take(1000)
        require(cleanText.isNotEmpty()) { "Le message ne peut pas être vide." }

        val convRef = db.collection("conversations").document(conversation.id)
        val msgRef = convRef.collection("messages").document()
        val isDriverSender = uid == conversation.driverId

        val batch = db.batch()
        batch.set(
            msgRef,
            mapOf(
                "conversationId" to conversation.id,
                "senderId" to uid,
                "senderName" to senderName.take(80),
                "text" to cleanText,
                "memberUids" to conversation.memberUids,
                "readByRecipient" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            convRef,
            mapOf(
                "lastMessageText" to cleanText.take(500),
                "lastMessageSenderId" to uid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "unreadCountDriver" to if (isDriverSender) 0L else FieldValue.increment(1L),
                "unreadCountPassenger" to if (isDriverSender) FieldValue.increment(1L) else 0L,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "conversations/${conversation.id}/messages")
        Result.failure(e)
    }

    suspend fun markConversationRead(conversation: Conversation): Result<Unit> = try {
        val uid = requireUserId()
        val convRef = db.collection("conversations").document(conversation.id)
        val fieldToReset = if (uid == conversation.driverId) "unreadCountDriver" else "unreadCountPassenger"
        convRef.update(
            mapOf(
                fieldToReset to 0,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "conversations/${conversation.id}")
        Result.failure(e)
    }

    // ---- RATINGS & REVIEWS ----

    fun observeDriverRatings(driverId: String): Flow<List<Rating>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("ratings")
                .whereEqualTo("driverId", driverId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Rating::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, "ratings")
                    throw error
                }
        )
    }

    suspend fun fetchPublicProfileOnce(userId: String): UserPublic? = try {
        requireUserId()
        val snap = db.collection("users_public").document(userId).get().await()
        if (snap.exists()) {
            snap.toObject(UserPublic::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } else null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "users_public/$userId")
        null
    }

    suspend fun submitRating(
        booking: Booking,
        passengerName: String,
        punctuality: Int,
        safety: Int,
        cleanliness: Int,
        communication: Int,
        comment: String?
    ): Result<Unit> = try {
        val uid = requireUserId()
        val overall = (punctuality + safety + cleanliness + communication) / 4.0
        val ratingRef = db.collection("ratings").document(booking.id)
        val bookingRef = db.collection("bookings").document(booking.id)

        val ratingPayload = mapOf<String, Any?>(
            "bookingId" to booking.id,
            "rideId" to booking.rideId,
            "driverId" to booking.driverId,
            "passengerId" to uid,
            "passengerName" to passengerName.take(80),
            "punctuality" to punctuality.coerceIn(1, 5),
            "safety" to safety.coerceIn(1, 5),
            "cleanliness" to cleanliness.coerceIn(1, 5),
            "communication" to communication.coerceIn(1, 5),
            "overall" to overall,
            "comment" to comment?.trim()?.takeIf { it.isNotBlank() }?.take(500),
            "createdAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }

        val batch = db.batch()
        batch.set(ratingRef, ratingPayload)
        batch.update(
            bookingRef,
            mapOf(
                "ratedByPassenger" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "ratings/${booking.id}")
        Result.failure(e)
    }
}
