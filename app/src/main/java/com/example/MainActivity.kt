package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.data.FiTriqRepository
import com.example.data.LanguagePreferences
import com.example.ui.FiTriqAppScaffold
import com.example.ui.theme.FiTriqTheme
import com.example.viewmodel.FiTriqViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FiTriqRoot()
        }
    }
}

@Composable
fun FiTriqRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val langPrefs = remember(context) { LanguagePreferences(context) }
    val isArabic by langPrefs.isArabicFlow.collectAsStateWithLifecycle(initialValue = false)

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val toggleLanguage: () -> Unit = {
        scope.launch { langPrefs.setArabic(!isArabic) }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        FiTriqTheme(isArabic = isArabic) {
            val user = currentUser
            if (user == null) {
                AuthScreen(
                    isArabic = isArabic,
                    onToggleLanguage = toggleLanguage,
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                )
            } else {
                val uid = user.uid
                key(uid) {
                    val viewModel: FiTriqViewModel = viewModel(
                        key = uid,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY]) {
                                    "APPLICATION_KEY missing from CreationExtras"
                                }
                                val databaseId = app.getString(R.string.firestore_database_id)
                                val db = FirebaseFirestore.getInstance(databaseId)
                                FiTriqViewModel(FiTriqRepository(db), uid)
                            }
                        }
                    )
                    FiTriqAppScaffold(
                        firebaseUser = user,
                        viewModel = viewModel,
                        isArabic = isArabic,
                        onToggleLanguage = toggleLanguage,
                        onSignedOut = { currentUser = null }
                    )
                }
            }
        }
    }
}
