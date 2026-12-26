package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DriverRatingSummary
import com.example.data.TunisiaGovernorates
import com.example.data.UserPrivate
import com.example.data.UserPublic
import com.example.data.UserRole
import com.example.ui.components.GovernoratePickerSheet
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.AmberStar
import com.example.viewmodel.UiState
import java.util.Locale

@Composable
fun ProfileScreen(
    publicProfile: UserPublic?,
    privateProfile: UserPrivate?,
    myRatingsState: UiState<DriverRatingSummary>,
    isArabic: Boolean,
    onToggleLanguage: () -> Unit,
    onUpdateProfile: (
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
        onDone: () -> Unit
    ) -> Unit,
    onSignOut: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && publicProfile != null && privateProfile != null) {
            onUpdateProfile(
                publicProfile.fullName,
                privateProfile.phone,
                publicProfile.roleEnum,
                publicProfile.homeGovernorateId,
                uri.toString(),
                publicProfile.vehicleBrand,
                publicProfile.vehicleModel,
                publicProfile.vehicleColor,
                publicProfile.vehicleYear?.toInt(),
                privateProfile.vehiclePlate,
                publicProfile.vehicleAc
            ) {}
        }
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
                text = if (isArabic) "ملفي الشخصي" else "Mon profil",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            // Header profile card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        UserAvatar(
                            name = publicProfile?.fullName ?: "FiTriq",
                            photoUrl = publicProfile?.photoUrl,
                            size = 70.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = publicProfile?.fullName ?: "...",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                VerifiedBadge(
                                    verified = publicProfile?.verified == true,
                                    isArabic = isArabic,
                                    compact = false
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Text(
                                        text = publicProfile?.roleEnum?.label(isArabic) ?: "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isArabic) "الصورة" else "Photo")
                        }
                        Button(
                            onClick = { showEditDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isArabic) "تعديل" else "Modifier")
                        }
                    }
                }
            }

            // Private contact info (owner only)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isArabic) "بيانات الاتصال الخاصة" else "Coordonnées (privées)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    ProfileDetailRow(Icons.Rounded.Email, privateProfile?.email ?: "—")
                    ProfileDetailRow(Icons.Rounded.Phone, privateProfile?.phone ?: "—")
                    ProfileDetailRow(
                        Icons.Rounded.LocationOn,
                        TunisiaGovernorates.displayName(publicProfile?.homeGovernorateId ?: "tunis", isArabic)
                    )
                }
            }

            // Vehicle info
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isArabic) "معلومات السيارة" else "Véhicule",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    val summary = publicProfile?.vehicleSummary.orEmpty()
                    Text(
                        text = summary.ifBlank {
                            if (isArabic) "لم يتم تسجيل سيارة بعد." else "Aucun véhicule renseigné."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (summary.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface
                    )
                    if (!privateProfile?.vehiclePlate.isNullOrBlank()) {
                        Text(
                            text = "${if (isArabic) "الترقيم:" else "Immatriculation :"} ${privateProfile?.vehiclePlate}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Ratings received
            val ratingsSummary = (myRatingsState as? UiState.Success)?.data
            Surface(
                shape = RoundedCornerShape(20.dp),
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
                            text = if (isArabic) "تقييماتي كسائق" else "Mes évaluations conducteur",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = AmberStar, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (ratingsSummary != null && ratingsSummary.totalReviews > 0)
                                    String.format(Locale.FRANCE, "%.1f (%d)", ratingsSummary.averageOverall, ratingsSummary.totalReviews)
                                else "—",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (ratingsSummary != null && ratingsSummary.reviews.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        ratingsSummary.reviews.take(3).forEach { review ->
                            ReviewCardItem(review)
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }

            // Language FR / AR (RTL) switch
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isArabic) "اللغة (RTL مفعّل)" else "Langue de l'interface",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isArabic) "العربية" else "Français (prêt pour l'Arabe RTL)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = isArabic,
                        onCheckedChange = { onToggleLanguage() },
                        modifier = Modifier.testTag("profile_rtl_switch")
                    )
                }
            }

            // Sign out button
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isArabic) "تسجيل الخروج" else "Se déconnecter")
            }

            Spacer(modifier = Modifier.height(84.dp))
        }
    }

    if (showEditDialog && publicProfile != null && privateProfile != null) {
        EditProfileDialog(
            publicProfile = publicProfile,
            privateProfile = privateProfile,
            isArabic = isArabic,
            onDismiss = { showEditDialog = false },
            onSave = { name, phone, role, govId, brand, model, color, plate, ac ->
                onUpdateProfile(
                    name,
                    phone,
                    role,
                    govId,
                    publicProfile.photoUrl,
                    brand,
                    model,
                    color,
                    publicProfile.vehicleYear?.toInt(),
                    plate,
                    ac
                ) {
                    showEditDialog = false
                }
            }
        )
    }
}

@Composable
private fun ProfileDetailRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun EditProfileDialog(
    publicProfile: UserPublic,
    privateProfile: UserPrivate,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        phone: String,
        role: UserRole,
        govId: String,
        brand: String?,
        model: String?,
        color: String?,
        plate: String?,
        ac: Boolean
    ) -> Unit
) {
    var name by remember { mutableStateOf(publicProfile.fullName) }
    var phone by remember { mutableStateOf(privateProfile.phone) }
    var role by remember { mutableStateOf(publicProfile.roleEnum) }
    var govId by remember { mutableStateOf(publicProfile.homeGovernorateId) }
    var brand by remember { mutableStateOf(publicProfile.vehicleBrand ?: "") }
    var model by remember { mutableStateOf(publicProfile.vehicleModel ?: "") }
    var color by remember { mutableStateOf(publicProfile.vehicleColor ?: "") }
    var plate by remember { mutableStateOf(privateProfile.vehiclePlate ?: "") }
    var ac by remember { mutableStateOf(publicProfile.vehicleAc) }
    var showGovPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isArabic) "تعديل الملف الشخصي" else "Modifier le profil") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isArabic) "الاسم الكامل" else "Nom complet") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(if (isArabic) "الهاتف (+216)" else "Téléphone (+216)") },
                    singleLine = true
                )
                TextButton(onClick = { showGovPicker = true }) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(TunisiaGovernorates.displayName(govId, isArabic))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UserRole.entries.forEach { r ->
                        FilterChip(
                            selected = role == r,
                            onClick = { role = r },
                            label = { Text(r.label(isArabic), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                HorizontalDivider()
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text(if (isArabic) "ماركة السيارة" else "Marque véhicule") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text(if (isArabic) "الموديل" else "Modèle") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = color,
                    onValueChange = { color = it },
                    label = { Text(if (isArabic) "اللون" else "Couleur") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = plate,
                    onValueChange = { plate = it },
                    label = { Text(if (isArabic) "الترقيم" else "Immatriculation") },
                    singleLine = true
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isArabic) "مكيّف" else "Climatisation")
                    Switch(checked = ac, onCheckedChange = { ac = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.trim().ifBlank { publicProfile.fullName },
                        phone.trim().ifBlank { privateProfile.phone },
                        role,
                        govId,
                        brand.takeIf { it.isNotBlank() },
                        model.takeIf { it.isNotBlank() },
                        color.takeIf { it.isNotBlank() },
                        plate.takeIf { it.isNotBlank() },
                        ac
                    )
                }
            ) {
                Text(if (isArabic) "حفظ" else "Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Annuler")
            }
        }
    )

    if (showGovPicker) {
        GovernoratePickerSheet(
            title = if (isArabic) "الولاية الرئيسية" else "Wilaya principale",
            selectedGovernorateId = govId,
            allowAllOption = false,
            isArabic = isArabic,
            onSelect = { if (it != null) govId = it },
            onDismiss = { showGovPicker = false }
        )
    }
}
