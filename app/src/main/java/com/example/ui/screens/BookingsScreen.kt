package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.Ride
import com.example.data.TunisiaGovernorates
import com.example.ui.components.EmptyStateView
import com.example.ui.components.formatTnd
import com.example.viewmodel.UiState

@Composable
fun BookingsScreen(
    passengerBookingsState: UiState<List<Booking>>,
    driverBookingsState: UiState<List<Booking>>,
    myDriverRidesState: UiState<List<Ride>>,
    isArabic: Boolean,
    isLoading: Boolean,
    onAcceptBooking: (Booking) -> Unit,
    onRejectBooking: (Booking) -> Unit,
    onCompleteBooking: (Booking) -> Unit,
    onCancelBooking: (String) -> Unit,
    onOpenChatForBooking: (Booking) -> Unit,
    onSubmitRating: (
        booking: Booking,
        punctuality: Int,
        safety: Int,
        cleanliness: Int,
        communication: Int,
        comment: String?,
        onDone: () -> Unit
    ) -> Unit,
    onCompleteRide: (String) -> Unit,
    onCancelRide: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var ratingTarget by remember { mutableStateOf<Booking?>(null) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .padding(top = 12.dp)
        ) {
            Text(
                text = if (isArabic) "الحجوزات والرحلات" else "Réservations & trajets",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(if (isArabic) "حجوزاتي" else "Passager", maxLines = 1) },
                    modifier = Modifier.testTag("tab_passenger_bookings")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(if (isArabic) "الطلبات" else "Demandes", maxLines = 1) },
                    modifier = Modifier.testTag("tab_driver_bookings")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(if (isArabic) "إعلاناتي" else "Annonces", maxLines = 1) },
                    modifier = Modifier.testTag("tab_my_rides")
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            contentAlignment = Alignment.TopCenter
        ) {
            when (selectedTab) {
                0 -> PassengerBookingsList(
                    state = passengerBookingsState,
                    isArabic = isArabic,
                    onCancel = onCancelBooking,
                    onChat = onOpenChatForBooking,
                    onRate = { ratingTarget = it }
                )
                1 -> DriverBookingsList(
                    state = driverBookingsState,
                    isArabic = isArabic,
                    onAccept = onAcceptBooking,
                    onReject = onRejectBooking,
                    onComplete = onCompleteBooking,
                    onChat = onOpenChatForBooking
                )
                2 -> MyPublishedRidesList(
                    state = myDriverRidesState,
                    isArabic = isArabic,
                    onComplete = onCompleteRide,
                    onCancel = onCancelRide
                )
            }
        }
    }

    if (ratingTarget != null) {
        val booking = ratingTarget!!
        RatingDialog(
            driverName = booking.driverName,
            isArabic = isArabic,
            isLoading = isLoading,
            onDismiss = { ratingTarget = null },
            onSubmit = { p, s, c, com, comment ->
                onSubmitRating(booking, p, s, c, com, comment) {
                    ratingTarget = null
                }
            }
        )
    }
}

@Composable
private fun PassengerBookingsList(
    state: UiState<List<Booking>>,
    isArabic: Boolean,
    onCancel: (String) -> Unit,
    onChat: (Booking) -> Unit,
    onRate: (Booking) -> Unit
) {
    when (state) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        is UiState.Error -> EmptyStateView(if (isArabic) "خطأ" else "Erreur", state.message)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                EmptyStateView(
                    title = if (isArabic) "لا توجد حجوزات بعد" else "Aucune réservation en cours",
                    subtitle = if (isArabic)
                        "اختر رحلة من تبويب الرحلات واحجز مقعدك."
                    else
                        "Explorez les trajets des 24 gouvernorats pour réserver votre première place."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)
                ) {
                    items(state.data, key = { it.id }) { booking ->
                        BookingCard(
                            booking = booking,
                            isDriverView = false,
                            isArabic = isArabic,
                            onChat = { onChat(booking) },
                            onCancel = { onCancel(booking.id) },
                            onRate = { onRate(booking) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DriverBookingsList(
    state: UiState<List<Booking>>,
    isArabic: Boolean,
    onAccept: (Booking) -> Unit,
    onReject: (Booking) -> Unit,
    onComplete: (Booking) -> Unit,
    onChat: (Booking) -> Unit
) {
    when (state) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        is UiState.Error -> EmptyStateView(if (isArabic) "خطأ" else "Erreur", state.message)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                EmptyStateView(
                    title = if (isArabic) "لا توجد طلبات واردة" else "Aucune demande reçue",
                    subtitle = if (isArabic)
                        "ستظهر طلبات المسافرين هنا فور حجزهم في رحلاتك."
                    else
                        "Les demandes de réservation des passagers apparaîtront ici en temps réel."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)
                ) {
                    items(state.data, key = { it.id }) { booking ->
                        BookingCard(
                            booking = booking,
                            isDriverView = true,
                            isArabic = isArabic,
                            onChat = { onChat(booking) },
                            onAccept = { onAccept(booking) },
                            onReject = { onReject(booking) },
                            onComplete = { onComplete(booking) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MyPublishedRidesList(
    state: UiState<List<Ride>>,
    isArabic: Boolean,
    onComplete: (String) -> Unit,
    onCancel: (String) -> Unit
) {
    when (state) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        is UiState.Error -> EmptyStateView(if (isArabic) "خطأ" else "Erreur", state.message)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                EmptyStateView(
                    title = if (isArabic) "لم تنشر أي رحلة بعد" else "Aucune annonce publiée",
                    subtitle = if (isArabic)
                        "استخدم تبويب النشر لمشاركة مقاعدك الشاغرة."
                    else
                        "Partagez vos trajets depuis l'onglet Publier."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)
                ) {
                    items(state.data, key = { it.id }) { ride ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${TunisiaGovernorates.displayName(ride.fromGovernorateId, isArabic)} → ${TunisiaGovernorates.displayName(ride.toGovernorateId, isArabic)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(50.dp)
                                    ) {
                                        Text(
                                            text = ride.statusEnum.label(isArabic),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${ride.departureDate} • ${ride.departureTime} • ${formatTnd(ride.priceTnd)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (isArabic)
                                        "المقاعد المتبقية: ${ride.seatsAvailable}/${ride.seatsTotal}"
                                    else
                                        "Places restantes : ${ride.seatsAvailable}/${ride.seatsTotal}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (ride.status == "OPEN" || ride.status == "FULL") {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onComplete(ride.id) },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(if (isArabic) "إنهاء" else "Terminer")
                                        }
                                        OutlinedButton(
                                            onClick = { onCancel(ride.id) },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(if (isArabic) "إلغاء" else "Annuler")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookingCard(
    booking: Booking,
    isDriverView: Boolean,
    isArabic: Boolean,
    onChat: () -> Unit,
    onAccept: () -> Unit = {},
    onReject: () -> Unit = {},
    onComplete: () -> Unit = {},
    onCancel: () -> Unit = {},
    onRate: () -> Unit = {}
) {
    val statusColor = when (booking.statusEnum) {
        BookingStatus.PENDING -> MaterialTheme.colorScheme.secondaryContainer
        BookingStatus.ACCEPTED -> MaterialTheme.colorScheme.tertiaryContainer
        BookingStatus.COMPLETED -> MaterialTheme.colorScheme.primaryContainer
        BookingStatus.REJECTED, BookingStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer
    }
    val statusTextColor = when (booking.statusEnum) {
        BookingStatus.PENDING -> MaterialTheme.colorScheme.onSecondaryContainer
        BookingStatus.ACCEPTED -> MaterialTheme.colorScheme.onTertiaryContainer
        BookingStatus.COMPLETED -> MaterialTheme.colorScheme.onPrimaryContainer
        BookingStatus.REJECTED, BookingStatus.CANCELLED -> MaterialTheme.colorScheme.onErrorContainer
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth().testTag("booking_card_${booking.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${TunisiaGovernorates.displayName(booking.fromGovernorateId, isArabic)} → ${TunisiaGovernorates.displayName(booking.toGovernorateId, isArabic)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(color = statusColor, shape = RoundedCornerShape(50.dp)) {
                    Text(
                        text = booking.statusEnum.label(isArabic),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = statusTextColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${booking.departureDate} • ${booking.departureTime}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isDriverView) {
                    if (isArabic) "المسافر: ${booking.passengerName} • ${booking.seatsRequested} مقعد • ${formatTnd(booking.totalPriceTnd)}"
                    else "Passager : ${booking.passengerName} • ${booking.seatsRequested} pl. • ${formatTnd(booking.totalPriceTnd)}"
                } else {
                    if (isArabic) "السائق: ${booking.driverName} • ${booking.seatsRequested} مقعد • ${formatTnd(booking.totalPriceTnd)}"
                    else "Conducteur : ${booking.driverName} • ${booking.seatsRequested} pl. • ${formatTnd(booking.totalPriceTnd)}"
                },
                style = MaterialTheme.typography.bodyMedium
            )
            if (!booking.note.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "« ${booking.note} »",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onChat,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(if (isArabic) "دردشة" else "Chat")
                }

                if (isDriverView) {
                    if (booking.statusEnum == BookingStatus.PENDING) {
                        Button(
                            onClick = onAccept,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("accept_booking_${booking.id}")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isArabic) "قبول" else "Accepter")
                        }
                        OutlinedButton(
                            onClick = onReject,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Refuser", modifier = Modifier.size(16.dp))
                        }
                    } else if (booking.statusEnum == BookingStatus.ACCEPTED) {
                        Button(
                            onClick = onComplete,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isArabic) "تأكيد إتمام الرحلة" else "Marquer terminé")
                        }
                    }
                } else {
                    if (booking.statusEnum == BookingStatus.PENDING || booking.statusEnum == BookingStatus.ACCEPTED) {
                        OutlinedButton(
                            onClick = onCancel,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isArabic) "إلغاء" else "Annuler")
                        }
                    } else if (booking.statusEnum == BookingStatus.COMPLETED && !booking.ratedByPassenger) {
                        Button(
                            onClick = onRate,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.weight(1f).testTag("rate_booking_${booking.id}")
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isArabic) "تقييم السائق" else "Évaluer")
                        }
                    }
                }
            }
        }
    }
}
