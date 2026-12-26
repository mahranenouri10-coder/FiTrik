package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.DriverRatingSummary
import com.example.data.FiTriqRepository
import com.example.data.LuggageSize
import com.example.data.Ride
import com.example.data.RideFilters
import com.example.data.UserPrivate
import com.example.data.UserPublic
import com.example.data.UserRole
import com.example.data.computeDriverSummary
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class FiTriqViewModel(
    private val repository: FiTriqRepository,
    val currentUserId: String
) : ViewModel() {

    private val _filters = MutableStateFlow(RideFilters())
    val filters: StateFlow<RideFilters> = _filters.asStateFlow()

    private val _feedback = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val feedback = _feedback.asSharedFlow()

    private val _actionLoading = MutableStateFlow(false)
    val actionLoading: StateFlow<Boolean> = _actionLoading.asStateFlow()

    private val _selectedDriverForSheet = MutableStateFlow<String?>(null)
    val selectedDriverForSheet: StateFlow<String?> = _selectedDriverForSheet.asStateFlow()

    private val _driverProfileCache = MutableStateFlow<UserPublic?>(null)
    val driverProfileCache: StateFlow<UserPublic?> = _driverProfileCache.asStateFlow()

    val publicProfileState: StateFlow<UiState<UserPublic?>> = repository.observePublicProfile(currentUserId)
        .map<UserPublic?, UiState<UserPublic?>> { UiState.Success(it) }
        .unwrapFirestoreErrors("observePublicProfile")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), UiState.Loading)

    val privateProfileState: StateFlow<UiState<UserPrivate?>> = repository.observePrivateProfile(currentUserId)
        .map<UserPrivate?, UiState<UserPrivate?>> { UiState.Success(it) }
        .unwrapFirestoreErrors("observePrivateProfile")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), UiState.Loading)

    private val rawZoneRides = _filters
        .map { it.selectedGovernorateId }
        .flatMapLatest { govId ->
            repository.observeOpenRides(govId)
                .map<List<Ride>, UiState<List<Ride>>> { UiState.Success(it) }
                .unwrapFirestoreErrors("observeOpenRides")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), UiState.Loading)

    val filteredRidesState: StateFlow<UiState<List<Ride>>> = combine(rawZoneRides, _filters) { state, filter ->
        when (state) {
            is UiState.Loading -> state
            is UiState.Error -> state
            is UiState.Success -> {
                val filtered = state.data.filter { ride ->
                    val matchesDate = filter.dateFilter.isBlank() || ride.departureDate == filter.dateFilter
                    val matchesPrice = filter.maxPriceTnd == null || ride.priceTnd <= filter.maxPriceTnd
                    val matchesSeats = ride.seatsAvailable >= filter.minSeats
                    val q = filter.searchQuery.trim().lowercase()
                    val matchesQuery = q.isEmpty() ||
                        ride.meetingPoint.lowercase().contains(q) ||
                        ride.driverName.lowercase().contains(q) ||
                        ride.fromGovernorateId.lowercase().contains(q) ||
                        ride.toGovernorateId.lowercase().contains(q) ||
                        ride.vehicleInfo.lowercase().contains(q)
                    matchesDate && matchesPrice && matchesSeats && matchesQuery
                }
                UiState.Success(filtered)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), UiState.Loading)

    val myDriverRidesState: StateFlow<UiState<List<Ride>>> = repository.observeMyDriverRides(currentUserId)
        .map<List<Ride>, UiState<List<Ride>>> { UiState.Success(it) }
        .unwrapFirestoreErrors("observeMyDriverRides")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), UiState.Loading)

    val passengerBookingsState: StateFlow<UiState<List<Booking>>> = repository.observePassengerBookings(currentUserId)
        .map<List<Booking>, UiState<List<Booking>>> { UiState.Success(it) }
        .unwrapFirestoreErrors("observePassengerBookings")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), UiState.Loading)

    val driverBookingsState: StateFlow<UiState<List<Booking>>> = repository.observeDriverBookings(currentUserId)
        .map<List<Booking>, UiState<List<Booking>>> { UiState.Success(it) }
        .unwrapFirestoreErrors("observeDriverBookings")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), UiState.Loading)

    val conversationsState: StateFlow<UiState<List<Conversation>>> = repository.observeConversations(currentUserId)
        .map<List<Conversation>, UiState<List<Conversation>>> { UiState.Success(it) }
        .unwrapFirestoreErrors("observeConversations")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), UiState.Loading)

    val totalUnreadMessages: StateFlow<Int> = conversationsState
        .map { state ->
            if (state is UiState.Success) {
                state.data.sumOf { it.unreadCountFor(currentUserId) }
            } else 0
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), 0)

    val selectedDriverRatings: StateFlow<UiState<DriverRatingSummary>> = _selectedDriverForSheet
        .flatMapLatest { driverId ->
            if (driverId.isNullOrBlank()) {
                kotlinx.coroutines.flow.flowOf(UiState.Success(DriverRatingSummary()))
            } else {
                repository.observeDriverRatings(driverId)
                    .map<List<com.example.data.Rating>, UiState<DriverRatingSummary>> {
                        UiState.Success(computeDriverSummary(it))
                    }
                    .unwrapFirestoreErrors("observeDriverRatings")
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), UiState.Loading)

    val myRatingsState: StateFlow<UiState<DriverRatingSummary>> = repository.observeDriverRatings(currentUserId)
        .map<List<com.example.data.Rating>, UiState<DriverRatingSummary>> {
            UiState.Success(computeDriverSummary(it))
        }
        .unwrapFirestoreErrors("observeMyRatings")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), UiState.Loading)

    // ---- Filters ----

    fun selectGovernorateZone(govId: String?) {
        _filters.value = _filters.value.copy(selectedGovernorateId = govId)
    }

    fun updateFilters(
        dateFilter: String = _filters.value.dateFilter,
        maxPriceTnd: Double? = _filters.value.maxPriceTnd,
        minSeats: Int = _filters.value.minSeats,
        searchQuery: String = _filters.value.searchQuery
    ) {
        _filters.value = _filters.value.copy(
            dateFilter = dateFilter,
            maxPriceTnd = maxPriceTnd,
            minSeats = minSeats,
            searchQuery = searchQuery
        )
    }

    fun clearFilters() {
        _filters.value = RideFilters(selectedGovernorateId = _filters.value.selectedGovernorateId)
    }

    // ---- Driver public sheet ----

    fun openDriverProfile(driverId: String) {
        _selectedDriverForSheet.value = driverId
        _driverProfileCache.value = null
        viewModelScope.launch {
            _driverProfileCache.value = repository.fetchPublicProfileOnce(driverId)
        }
    }

    fun closeDriverProfile() {
        _selectedDriverForSheet.value = null
        _driverProfileCache.value = null
    }

    // ---- Profile mutations ----

    fun saveInitialProfile(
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
        vehicleAc: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _actionLoading.value = true
            val result = repository.saveInitialProfile(
                fullName = fullName,
                email = email,
                phone = phone,
                role = role,
                homeGovernorateId = homeGovernorateId,
                photoUrl = photoUrl,
                vehicleBrand = vehicleBrand,
                vehicleModel = vehicleModel,
                vehicleColor = vehicleColor,
                vehicleYear = vehicleYear,
                vehiclePlate = vehiclePlate,
                vehicleAc = vehicleAc
            )
            _actionLoading.value = false
            result.onSuccess {
                _feedback.tryEmit("Profil enregistré avec succès !")
                onDone()
            }.onFailure {
                _feedback.tryEmit(it.localizedMessage ?: "Erreur lors de l'enregistrement du profil.")
            }
        }
    }

    fun updateProfile(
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
        vehicleAc: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _actionLoading.value = true
            val result = repository.updateProfile(
                fullName = fullName,
                phone = phone,
                role = role,
                homeGovernorateId = homeGovernorateId,
                photoUrl = photoUrl,
                vehicleBrand = vehicleBrand,
                vehicleModel = vehicleModel,
                vehicleColor = vehicleColor,
                vehicleYear = vehicleYear,
                vehiclePlate = vehiclePlate,
                vehicleAc = vehicleAc
            )
            _actionLoading.value = false
            result.onSuccess {
                _feedback.tryEmit("Profil mis à jour.")
                onDone()
            }.onFailure {
                _feedback.tryEmit(it.localizedMessage ?: "Échec de la mise à jour.")
            }
        }
    }

    // ---- Rides ----

    fun publishRide(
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
        notes: String?,
        onSuccess: (String) -> Unit
    ) {
        val profile = (publicProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _actionLoading.value = true
            val result = repository.publishRide(
                driverProfile = profile,
                fromGovernorateId = fromGovernorateId,
                toGovernorateId = toGovernorateId,
                meetingPoint = meetingPoint,
                departureDate = departureDate,
                departureTime = departureTime,
                seatsTotal = seatsTotal,
                priceTnd = priceTnd,
                vehicleInfo = vehicleInfo,
                hasAc = hasAc,
                allowSmoking = allowSmoking,
                luggageSize = luggageSize,
                notes = notes
            )
            _actionLoading.value = false
            result.onSuccess { id ->
                _feedback.tryEmit("Annonce publiée !")
                onSuccess(id)
            }.onFailure {
                _feedback.tryEmit(it.localizedMessage ?: "Impossible de publier l'annonce.")
            }
        }
    }

    fun cancelRide(rideId: String) {
        viewModelScope.launch {
            repository.cancelRide(rideId)
                .onSuccess { _feedback.tryEmit("Trajet annulé.") }
                .onFailure { _feedback.tryEmit(it.localizedMessage ?: "Erreur d'annulation.") }
        }
    }

    fun completeRide(rideId: String) {
        viewModelScope.launch {
            repository.completeRide(rideId)
                .onSuccess { _feedback.tryEmit("Trajet marqué comme terminé.") }
                .onFailure { _feedback.tryEmit(it.localizedMessage ?: "Erreur.") }
        }
    }

    // ---- Bookings ----

    fun requestBooking(ride: Ride, seats: Int, note: String?, onSuccess: () -> Unit) {
        val profile = (publicProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _actionLoading.value = true
            val result = repository.requestBooking(ride, profile, seats, note)
            _actionLoading.value = false
            result.onSuccess {
                _feedback.tryEmit("Demande envoyée au conducteur !")
                onSuccess()
            }.onFailure {
                _feedback.tryEmit(it.localizedMessage ?: "Erreur lors de la réservation.")
            }
        }
    }

    fun respondToBooking(booking: Booking, status: BookingStatus) {
        viewModelScope.launch {
            repository.updateBookingStatusByDriver(booking, status)
                .onSuccess {
                    val label = when (status) {
                        BookingStatus.ACCEPTED -> "Réservation acceptée !"
                        BookingStatus.REJECTED -> "Réservation refusée."
                        BookingStatus.COMPLETED -> "Trajet terminé avec le passager."
                        else -> "Statut mis à jour."
                    }
                    _feedback.tryEmit(label)
                }
                .onFailure {
                    _feedback.tryEmit(it.localizedMessage ?: "Impossible de mettre à jour la réservation.")
                }
        }
    }

    fun cancelBooking(bookingId: String) {
        viewModelScope.launch {
            repository.cancelBookingByPassenger(bookingId)
                .onSuccess { _feedback.tryEmit("Réservation annulée.") }
                .onFailure { _feedback.tryEmit(it.localizedMessage ?: "Erreur d'annulation.") }
        }
    }

    // ---- Chat ----

    fun observeMessages(conversationId: String): kotlinx.coroutines.flow.Flow<UiState<List<ChatMessage>>> =
        repository.observeMessages(conversationId, currentUserId)
            .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
            .unwrapFirestoreErrors("observeMessages")

    fun startOrOpenChat(
        rideId: String,
        fromGovernorateId: String,
        toGovernorateId: String,
        departureDate: String,
        driverId: String,
        driverName: String,
        passengerId: String,
        passengerName: String,
        onReady: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.getOrCreateConversation(
                rideId = rideId,
                fromGovernorateId = fromGovernorateId,
                toGovernorateId = toGovernorateId,
                departureDate = departureDate,
                driverId = driverId,
                driverName = driverName,
                passengerId = passengerId,
                passengerName = passengerName
            ).onSuccess { convId ->
                onReady(convId)
            }.onFailure {
                _feedback.tryEmit(it.localizedMessage ?: "Impossible d'ouvrir la messagerie.")
            }
        }
    }

    fun sendMessage(conversation: Conversation, text: String) {
        val profile = (publicProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.sendMessage(conversation, profile.fullName, text)
                .onFailure {
                    _feedback.tryEmit(it.localizedMessage ?: "Message non envoyé.")
                }
        }
    }

    fun markConversationRead(conversation: Conversation) {
        if (conversation.unreadCountFor(currentUserId) <= 0) return
        viewModelScope.launch {
            repository.markConversationRead(conversation)
        }
    }

    // ---- Ratings ----

    fun submitRating(
        booking: Booking,
        punctuality: Int,
        safety: Int,
        cleanliness: Int,
        communication: Int,
        comment: String?,
        onDone: () -> Unit
    ) {
        val profile = (publicProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _actionLoading.value = true
            repository.submitRating(
                booking = booking,
                passengerName = profile.fullName,
                punctuality = punctuality,
                safety = safety,
                cleanliness = cleanliness,
                communication = communication,
                comment = comment
            ).onSuccess {
                _actionLoading.value = false
                _feedback.tryEmit("Merci pour votre évaluation !")
                onDone()
            }.onFailure {
                _actionLoading.value = false
                _feedback.tryEmit(it.localizedMessage ?: "Évaluation impossible.")
            }
        }
    }

    private fun <T> kotlinx.coroutines.flow.Flow<UiState<T>>.unwrapFirestoreErrors(
        label: String
    ): kotlinx.coroutines.flow.Flow<UiState<T>> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error in $label", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Erreur de synchronisation Firestore."))
    }

    private companion object {
        const val TAG = "FiTriqVM"
        const val STOP_MS = 5000L
    }
}
