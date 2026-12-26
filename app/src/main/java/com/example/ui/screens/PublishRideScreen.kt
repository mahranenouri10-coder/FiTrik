package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.LuggageSize
import com.example.data.TunisiaGovernorates
import com.example.data.UserPublic
import com.example.ui.components.GovernoratePickerSheet
import java.util.Calendar
import java.util.Locale

@Composable
fun PublishRideScreen(
    userProfile: UserPublic?,
    isArabic: Boolean,
    isLoading: Boolean,
    onPublish: (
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
    ) -> Unit
) {
    val context = LocalContext.current
    val cal = remember { Calendar.getInstance() }
    val defaultDate = remember {
        String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    var fromGovId by remember { mutableStateOf(userProfile?.homeGovernorateId ?: "tunis") }
    var toGovId by remember { mutableStateOf(if (fromGovId == "sousse") "tunis" else "sousse") }
    var meetingPoint by remember { mutableStateOf("") }
    var departureDate by remember { mutableStateOf(defaultDate) }
    var departureTime by remember { mutableStateOf("08:30") }
    var seatsTotal by remember { mutableIntStateOf(3) }
    var priceText by remember { mutableStateOf("15") }
    var vehicleInfo by remember { mutableStateOf(userProfile?.vehicleSummary?.ifBlank { "Berline climatisée" } ?: "") }
    var hasAc by remember { mutableStateOf(userProfile?.vehicleAc ?: true) }
    var allowSmoking by remember { mutableStateOf(false) }
    var luggageSize by remember { mutableStateOf(LuggageSize.MOYEN) }
    var notes by remember { mutableStateOf("") }

    var pickingFrom by remember { mutableStateOf(false) }
    var pickingTo by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val suggestedPoints = remember(fromGovId) {
        TunisiaGovernorates.findById(fromGovId)?.popularMeetingPoints ?: emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (isArabic) "نشر إعلان رحلة" else "Publier une annonce",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isArabic)
                    "حدد ولاية الانطلاق والوصول بين 24 ولاية، والسعر بالدينار التونسي."
                else
                    "Choisissez vos wilayas parmi les 24 gouvernorats et fixez votre prix en TND.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // From / Swap / To card
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    OutlinedCard(
                        onClick = { pickingFrom = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("publish_from_gov")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isArabic) "ولاية الانطلاق" else "Wilaya de départ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = TunisiaGovernorates.displayName(fromGovId, isArabic),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        IconButton(
                            onClick = {
                                val temp = fromGovId
                                fromGovId = toGovId
                                toGovId = temp
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = if (isArabic) "عكس المسار" else "Inverser départ et arrivée",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    OutlinedCard(
                        onClick = { pickingTo = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("publish_to_gov")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isArabic) "ولاية الوصول" else "Wilaya d'arrivée",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = TunisiaGovernorates.displayName(toGovId, isArabic),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null)
                        }
                    }
                }
            }

            // Meeting point + quick chips
            OutlinedTextField(
                value = meetingPoint,
                onValueChange = { meetingPoint = it },
                label = { Text(if (isArabic) "نقطة الالتقاء الدقيقة" else "Point de rendez-vous précis") },
                placeholder = { Text(suggestedPoints.firstOrNull() ?: "Ex: Station Métro Barcelone") },
                leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("publish_meeting_input")
            )
            if (suggestedPoints.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 0.dp)
                ) {
                    items(suggestedPoints) { point ->
                        SuggestionChip(
                            onClick = { meetingPoint = point },
                            label = { Text(point, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            // Date & time pickers
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedCard(
                    onClick = {
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                departureDate = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("publish_date_picker")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(departureDate, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                }

                OutlinedCard(
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, h, min ->
                                departureTime = String.format(Locale.US, "%02d:%02d", h, min)
                            },
                            8,
                            30,
                            true
                        ).show()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("publish_time_picker")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(departureTime, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Seats & Price (TND)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { if (seatsTotal > 1) seatsTotal-- }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Moins de places")
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$seatsTotal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                if (isArabic) "مقاعد" else "Places",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { if (seatsTotal < 8) seatsTotal++ }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Plus de places")
                        }
                    }
                }

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { input -> priceText = input.filter { it.isDigit() || it == '.' }.take(6) },
                    label = { Text(if (isArabic) "السعر / مقعد" else "Prix / place") },
                    suffix = { Text("TND", fontWeight = FontWeight.Bold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("publish_price_input")
                )
            }

            // Vehicle info
            OutlinedTextField(
                value = vehicleInfo,
                onValueChange = { vehicleInfo = it },
                label = { Text(if (isArabic) "السيارة" else "Véhicule") },
                placeholder = { Text("Ex: Peugeot 208 Gris") },
                leadingIcon = { Icon(Icons.Rounded.DirectionsCar, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("publish_vehicle_input")
            )

            // Rules card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isArabic) "القواعد والراحة" else "Règles & confort",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isArabic) "مكيّف هواء" else "Climatisation", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = hasAc, onCheckedChange = { hasAc = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isArabic) "مسموح بالتدخين" else "Fumeur accepté", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = allowSmoking, onCheckedChange = { allowSmoking = it })
                    }
                    Text(
                        text = if (isArabic) "حجم الأمتعة" else "Bagages acceptés",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LuggageSize.entries.forEach { size ->
                            FilterChip(
                                selected = luggageSize == size,
                                onClick = { luggageSize = size },
                                label = { Text(size.label(isArabic), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(if (isArabic) "ملاحظات إضافية (اختياري)" else "Informations complémentaires (optionnel)") },
                placeholder = { Text(if (isArabic) "مثال: انطلاق دقيق، استراحة قصيرة" else "Ex: Départ ponctuel, arrêt café possible") },
                shape = RoundedCornerShape(14.dp),
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (validationError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val price = priceText.toDoubleOrNull()
                    when {
                        fromGovId == toGovId -> {
                            validationError = if (isArabic) "يجب أن تكون ولاية الوصول مختلفة عن الانطلاق."
                            else "La wilaya d'arrivée doit être différente de celle de départ."
                        }
                        meetingPoint.trim().length < 3 -> {
                            validationError = if (isArabic) "يرجى تحديد نقطة الالتقاء."
                            else "Veuillez préciser le point de rendez-vous (min. 3 caractères)."
                        }
                        price == null || price !in 1.0..500.0 -> {
                            validationError = if (isArabic) "السعر يجب أن يكون بين 1 و 500 دينار."
                            else "Veuillez saisir un prix valide entre 1 et 500 TND."
                        }
                        vehicleInfo.trim().length < 2 -> {
                            validationError = if (isArabic) "يرجى ذكر نوع السيارة."
                            else "Veuillez indiquer votre véhicule."
                        }
                        else -> {
                            validationError = null
                            onPublish(
                                fromGovId,
                                toGovId,
                                meetingPoint.trim(),
                                departureDate,
                                departureTime,
                                seatsTotal,
                                price,
                                vehicleInfo.trim(),
                                hasAc,
                                allowSmoking,
                                luggageSize,
                                notes.takeIf { it.isNotBlank() }
                            )
                        }
                    }
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("submit_publish_ride_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (isArabic) "نشر الإعلان الآن" else "Publier l'annonce",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(80.dp))
        }
    }

    if (pickingFrom) {
        GovernoratePickerSheet(
            title = if (isArabic) "ولاية الانطلاق" else "Wilaya de départ",
            selectedGovernorateId = fromGovId,
            allowAllOption = false,
            isArabic = isArabic,
            onSelect = { if (it != null) fromGovId = it },
            onDismiss = { pickingFrom = false }
        )
    }

    if (pickingTo) {
        GovernoratePickerSheet(
            title = if (isArabic) "ولاية الوصول" else "Wilaya d'arrivée",
            selectedGovernorateId = toGovId,
            allowAllOption = false,
            isArabic = isArabic,
            onSelect = { if (it != null) toGovId = it },
            onDismiss = { pickingTo = false }
        )
    }
}
