package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.ui.components.StarRatingSelector

@Composable
fun RatingDialog(
    driverName: String,
    isArabic: Boolean,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        punctuality: Int,
        safety: Int,
        cleanliness: Int,
        communication: Int,
        comment: String?
    ) -> Unit
) {
    var punctuality by remember { mutableIntStateOf(5) }
    var safety by remember { mutableIntStateOf(5) }
    var cleanliness by remember { mutableIntStateOf(5) }
    var communication by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isArabic) "تقييم السائق $driverName" else "Évaluer $driverName",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CriterionRow(
                    label = if (isArabic) "الالتزام بالوقت" else "Ponctualité",
                    rating = punctuality,
                    onRatingChanged = { punctuality = it }
                )
                CriterionRow(
                    label = if (isArabic) "السياقة والسلامة" else "Conduite / Sécurité",
                    rating = safety,
                    onRatingChanged = { safety = it }
                )
                CriterionRow(
                    label = if (isArabic) "نظافة السيارة" else "Propreté",
                    rating = cleanliness,
                    onRatingChanged = { cleanliness = it }
                )
                CriterionRow(
                    label = if (isArabic) "التواصل" else "Communication",
                    rating = communication,
                    onRatingChanged = { communication = it }
                )
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text(if (isArabic) "تعليق (اختياري)" else "Commentaire (optionnel)") },
                    placeholder = { Text(if (isArabic) "شارك تجربتك..." else "Partagez votre expérience de trajet...") },
                    shape = RoundedCornerShape(14.dp),
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("rating_comment_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        punctuality,
                        safety,
                        cleanliness,
                        communication,
                        comment.takeIf { it.isNotBlank() }
                    )
                },
                enabled = !isLoading,
                modifier = Modifier.testTag("submit_rating_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(if (isArabic) "إرسال التقييم" else "Envoyer l'avis")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Annuler")
            }
        }
    )
}

@Composable
private fun CriterionRow(
    label: String,
    rating: Int,
    onRatingChanged: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "$rating/5",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        StarRatingSelector(
            rating = rating,
            onRatingChanged = onRatingChanged
        )
    }
}
