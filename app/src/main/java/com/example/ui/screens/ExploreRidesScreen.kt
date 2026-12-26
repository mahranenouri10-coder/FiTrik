package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Ride
import com.example.data.RideFilters
import com.example.data.TunisiaGovernorates
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GovernoratePickerSheet
import com.example.ui.components.RideCard
import com.example.ui.components.formatTnd
import com.example.viewmodel.UiState
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreRidesScreen(
    ridesState: UiState<List<Ride>>,
    filters: RideFilters,
    isArabic: Boolean,
    onSelectGovernorate: (String?) -> Unit,
    onUpdateFilters: (dateFilter: String, maxPrice: Double?, minSeats: Int, query: String) -> Unit,
    onClearFilters: () -> Unit,
    onRideClick: (Ride) -> Unit,
    onDriverClick: (String) -> Unit,
    onPublishClick: () -> Unit
) {
    var showGovPicker by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }

    val activeFilterCount = remember(filters) {
        var count = 0
        if (filters.dateFilter.isNotBlank()) count++
        if (filters.maxPriceTnd != null) count++
        if (filters.minSeats > 1) count++
        count
    }

    val quickGovIds = remember {
        listOf("tunis", "sousse", "sfax", "nabeul", "monastir", "bizerte", "gabes", "medenine", "kairouan", "gafsa", "tozeur")
    }

    val zoneLabel = if (filters.selectedGovernorateId != null) {
        TunisiaGovernorates.displayName(filters.selectedGovernorateId, isArabic)
    } else {
        if (isArabic) "كل تونس (24 ولاية)" else "Toute la Tunisie (24)"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header with Mediterranean gradient zone switcher
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary,
                            Color(0xFF0A4262)
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .align(Alignment.Center)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "منطقة الإعلانات" else "Zone d'annonces dédiée",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showGovPicker = true }
                                .padding(vertical = 4.dp)
                                .testTag("zone_selector_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = Color(0xFFFFB5A0),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = zoneLabel,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (isArabic) "تغيير الولاية" else "Changer de wilaya",
                                tint = Color.White
                            )
                        }
                    }

                    Surface(
                        color = if (activeFilterCount > 0) MaterialTheme.colorScheme.secondary else Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showFilterSheet = true }
                            .testTag("open_filters_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = if (isArabic) "تصفية" else "Filtres",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            if (activeFilterCount > 0) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "$activeFilterCount",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Search input
                OutlinedTextField(
                    value = filters.searchQuery,
                    onValueChange = { onUpdateFilters(filters.dateFilter, filters.maxPriceTnd, filters.minSeats, it) },
                    placeholder = {
                        Text(
                            text = if (isArabic) "ابحث عن نقطة التقاء أو سائق..." else "Point de rendez-vous, véhicule, conducteur...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (filters.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    onUpdateFilters(filters.dateFilter, filters.maxPriceTnd, filters.minSeats, "")
                                }
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Effacer")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White.copy(alpha = 0.96f),
                        focusedTextColor = Color(0xFF10212E),
                        unfocusedTextColor = Color(0xFF10212E),
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ride_search_input")
                )
            }
        }

        // Quick 24-governorate strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item(key = "chip_all") {
                FilterChip(
                    selected = filters.selectedGovernorateId == null,
                    onClick = { onSelectGovernorate(null) },
                    label = { Text(if (isArabic) "الكل (24)" else "Toutes (24)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
            items(quickGovIds, key = { it }) { govId ->
                FilterChip(
                    selected = filters.selectedGovernorateId == govId,
                    onClick = {
                        onSelectGovernorate(if (filters.selectedGovernorateId == govId) null else govId)
                    },
                    label = { Text(TunisiaGovernorates.displayName(govId, isArabic)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
            item(key = "chip_more") {
                FilterChip(
                    selected = false,
                    onClick = { showGovPicker = true },
                    label = { Text(if (isArabic) "عرض 24 ولاية..." else "Voir les 24…") }
                )
            }
        }

        // Active filter chips bar
        if (activeFilterCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (filters.dateFilter.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = filters.dateFilter,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                if (filters.maxPriceTnd != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = "≤ ${formatTnd(filters.maxPriceTnd)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                if (filters.minSeats > 1) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = "${filters.minSeats}+ places",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = onClearFilters) {
                    Text(if (isArabic) "إلغاء" else "Effacer")
                }
            }
        }

        // Rides feed
        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            contentAlignment = Alignment.TopCenter
        ) {
            when (ridesState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    EmptyStateView(
                        title = if (isArabic) "تعذر تحميل الرحلات" else "Chargement impossible",
                        subtitle = ridesState.message
                    )
                }
                is UiState.Success -> {
                    val rides = ridesState.data
                    if (rides.isEmpty()) {
                        EmptyStateView(
                            title = if (isArabic) "لا توجد رحلات في هذه المنطقة حالياً"
                            else "Aucun trajet ouvert dans cette zone",
                            subtitle = if (isArabic)
                                "كن أول من ينشر رحلة من أو إلى $zoneLabel."
                            else
                                "Publiez la première annonce au départ ou à destination de $zoneLabel, ou changez de gouvernorat.",
                            illustrationRes = R.drawable.img_empty_rides,
                            action = {
                                Button(
                                    onClick = onPublishClick,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.testTag("empty_publish_ride_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isArabic) "نشر رحلة" else "Publier une annonce")
                                }
                            }
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 720.dp)
                        ) {
                            item(key = "results_header") {
                                Text(
                                    text = if (isArabic)
                                        "${rides.size} رحلة متوفرة"
                                    else
                                        "${rides.size} trajet${if (rides.size > 1) "s" else ""} disponible${if (rides.size > 1) "s" else ""}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                            items(rides, key = { it.id }) { ride ->
                                RideCard(
                                    ride = ride,
                                    isArabic = isArabic,
                                    onClick = { onRideClick(ride) },
                                    onDriverClick = { onDriverClick(ride.driverId) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGovPicker) {
        GovernoratePickerSheet(
            title = if (isArabic) "اختر ولاية (24)" else "Sélectionner une wilaya",
            selectedGovernorateId = filters.selectedGovernorateId,
            allowAllOption = true,
            isArabic = isArabic,
            onSelect = onSelectGovernorate,
            onDismiss = { showGovPicker = false }
        )
    }

    if (showFilterSheet) {
        RideFiltersBottomSheet(
            filters = filters,
            isArabic = isArabic,
            onApply = { date, maxPrice, seats ->
                onUpdateFilters(date, maxPrice, seats, filters.searchQuery)
                showFilterSheet = false
            },
            onReset = {
                onClearFilters()
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RideFiltersBottomSheet(
    filters: RideFilters,
    isArabic: Boolean,
    onApply: (date: String, maxPrice: Double?, minSeats: Int) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var date by remember { mutableStateOf(filters.dateFilter) }
    var useMaxPrice by remember { mutableStateOf(filters.maxPriceTnd != null) }
    var maxPrice by remember { mutableFloatStateOf((filters.maxPriceTnd ?: 60.0).toFloat()) }
    var minSeats by remember { mutableIntStateOf(filters.minSeats) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = if (isArabic) "تصفية الرحلات" else "Filtrer les trajets",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Date picker row
            OutlinedButton(
                onClick = {
                    val cal = Calendar.getInstance()
                    android.app.DatePickerDialog(
                        context,
                        { _, year, month, day ->
                            date = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH)
                    ).show()
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (date.isBlank()) {
                        if (isArabic) "اختيار تاريخ المغادرة" else "Choisir une date de départ"
                    } else date
                )
            }
            if (date.isNotBlank()) {
                TextButton(onClick = { date = "" }) {
                    Text(if (isArabic) "إلغاء التاريخ" else "Toutes les dates")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Max price slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) "السعر الأقصى" else "Prix maximum (TND)",
                    style = MaterialTheme.typography.titleSmall
                )
                FilterChip(
                    selected = useMaxPrice,
                    onClick = { useMaxPrice = !useMaxPrice },
                    label = { Text(if (useMaxPrice) "${maxPrice.toInt()} TND" else if (isArabic) "الكل" else "Sans limite") }
                )
            }
            if (useMaxPrice) {
                Slider(
                    value = maxPrice,
                    onValueChange = { maxPrice = it },
                    valueRange = 5f..150f,
                    steps = 28
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Min seats
            Text(
                text = if (isArabic) "عدد المقاعد المطلوبة" else "Nombre minimum de places",
                style = MaterialTheme.typography.titleSmall
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 2, 3, 4).forEach { seats ->
                    FilterChip(
                        selected = minSeats == seats,
                        onClick = { minSeats = seats },
                        label = { Text("$seats+") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onReset,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isArabic) "إعادة ضبط" else "Réinitialiser")
                }
                Button(
                    onClick = {
                        onApply(
                            date,
                            if (useMaxPrice) maxPrice.toDouble() else null,
                            minSeats
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("apply_filters_button")
                ) {
                    Text(if (isArabic) "تطبيق" else "Appliquer")
                }
            }
        }
    }
}
