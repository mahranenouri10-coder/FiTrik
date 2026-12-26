package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.TunisiaGovernorates
import com.example.data.UserRole
import com.example.ui.components.GovernoratePickerSheet
import com.example.ui.components.UserAvatar
import com.google.firebase.auth.FirebaseUser

@Composable
fun OnboardingProfileScreen(
    firebaseUser: FirebaseUser,
    isArabic: Boolean,
    isLoading: Boolean,
    onSave: (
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
    ) -> Unit,
    onSignOut: () -> Unit
) {
    var fullName by remember { mutableStateOf(firebaseUser.displayName ?: "") }
    var phoneDigits by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(UserRole.BOTH) }
    var homeGovernorateId by remember { mutableStateOf("tunis") }
    var showGovPicker by remember { mutableStateOf(false) }
    var selectedPhotoUri by remember { mutableStateOf(firebaseUser.photoUrl?.toString()) }

    var vehicleBrand by remember { mutableStateOf("") }
    var vehicleModel by remember { mutableStateOf("") }
    var vehicleColor by remember { mutableStateOf("") }
    var vehicleYearText by remember { mutableStateOf("2021") }
    var vehiclePlate by remember { mutableStateOf("") }
    var vehicleAc by remember { mutableStateOf(true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedPhotoUri = uri.toString()
        }
    }

    val isDriverRole = selectedRole == UserRole.DRIVER || selectedRole == UserRole.BOTH

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "أكمل ملفك الشخصي" else "Finalisez votre profil",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = onSignOut) {
                        Text(if (isArabic) "خروج" else "Déconnexion")
                    }
                }
                Text(
                    text = if (isArabic)
                        "معلوماتك الأساسية لضمان رحلات آمنة وموثوقة في تونس."
                    else
                        "Ces informations sécurisent vos trajets et réservations entre les 24 wilayas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Avatar + zero-permission Photo Picker
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .padding(vertical = 4.dp)
                ) {
                    UserAvatar(
                        name = fullName.ifBlank { "FiTriq" },
                        photoUrl = selectedPhotoUri,
                        size = 68.dp
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = if (isArabic) "صورة الملف الشخصي" else "Photo de profil",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AddAPhoto,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isArabic) "اختيار من المعرض" else "Choisir une photo",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text(if (isArabic) "الاسم الكامل" else "Nom complet") },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_fullname_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = phoneDigits,
                    onValueChange = { input ->
                        phoneDigits = input.filter { it.isDigit() }.take(8)
                    },
                    label = { Text(if (isArabic) "رقم الهاتف التونسي" else "Téléphone tunisien") },
                    prefix = { Text("+216 ", fontWeight = FontWeight.SemiBold) },
                    placeholder = { Text("52 123 456") },
                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_phone_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Governorate selector
                OutlinedCard(
                    onClick = { showGovPicker = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_gov_picker")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "الولاية الرئيسية" else "Gouvernorat principal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = TunisiaGovernorates.displayName(homeGovernorateId, isArabic),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = if (isArabic) "دورك في FiTriq" else "Votre rôle sur FiTriq",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UserRole.entries.forEach { role ->
                        FilterChip(
                            selected = selectedRole == role,
                            onClick = { selectedRole = role },
                            label = { Text(role.label(isArabic)) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("role_chip_${role.name}")
                        )
                    }
                }

                AnimatedVisibility(visible = isDriverRole) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(18.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isArabic) "معلومات السيارة (اختياري الآن)" else "Votre véhicule (optionnel)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = vehicleBrand,
                                onValueChange = { vehicleBrand = it },
                                label = { Text(if (isArabic) "الماركة" else "Marque") },
                                placeholder = { Text("Peugeot") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = vehicleModel,
                                onValueChange = { vehicleModel = it },
                                label = { Text(if (isArabic) "الموديل" else "Modèle") },
                                placeholder = { Text("208") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = vehicleColor,
                                onValueChange = { vehicleColor = it },
                                label = { Text(if (isArabic) "اللون" else "Couleur") },
                                placeholder = { Text("Gris") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = vehicleYearText,
                                onValueChange = { vehicleYearText = it.filter { c -> c.isDigit() }.take(4) },
                                label = { Text(if (isArabic) "السنة" else "Année") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = vehiclePlate,
                            onValueChange = { vehiclePlate = it },
                            label = { Text(if (isArabic) "الترقيم المنجمي" else "Immatriculation (privée)") },
                            placeholder = { Text("215 TUN 4820") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) "مكيّف هواء متوفر" else "Climatisation disponible",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Switch(
                                checked = vehicleAc,
                                onCheckedChange = { vehicleAc = it }
                            )
                        }
                    }
                }

                if (validationError != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = validationError!!,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        val trimmedName = fullName.trim()
                        val email = firebaseUser.email ?: "user@fitriq.tn"
                        when {
                            trimmedName.length < 2 -> {
                                validationError = if (isArabic) "يرجى إدخال الاسم الكامل." else "Veuillez saisir votre nom complet (min. 2 caractères)."
                            }
                            phoneDigits.length != 8 -> {
                                validationError = if (isArabic) "رقم الهاتف التونسي يجب أن يتكون من 8 أرقام." else "Le numéro tunisien (+216) doit comporter 8 chiffres."
                            }
                            else -> {
                                validationError = null
                                onSave(
                                    trimmedName,
                                    email,
                                    "+216 $phoneDigits",
                                    selectedRole,
                                    homeGovernorateId,
                                    selectedPhotoUri,
                                    vehicleBrand.takeIf { isDriverRole },
                                    vehicleModel.takeIf { isDriverRole },
                                    vehicleColor.takeIf { isDriverRole },
                                    vehicleYearText.toIntOrNull()?.takeIf { isDriverRole && it in 1985..2030 },
                                    vehiclePlate.takeIf { isDriverRole },
                                    vehicleAc
                                )
                            }
                        }
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_onboarding_profile_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = if (isArabic) "حفظ والدخول إلى FiTriq" else "Enregistrer et accéder à FiTriq",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showGovPicker) {
        GovernoratePickerSheet(
            title = if (isArabic) "اختر ولايتك" else "Choisir votre wilaya",
            selectedGovernorateId = homeGovernorateId,
            allowAllOption = false,
            isArabic = isArabic,
            onSelect = { if (it != null) homeGovernorateId = it },
            onDismiss = { showGovPicker = false }
        )
    }
}
