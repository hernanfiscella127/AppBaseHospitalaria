package com.hernan.fiscela.basemovil

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.google.firebase.auth.FirebaseAuth
import com.hernan.fiscela.basemovil.data.preferences.UserPreferencesRepository
import com.hernan.fiscela.basemovil.notifications.NotificationHelper
import com.hernan.fiscela.basemovil.ui.camera.CameraScreen
import com.hernan.fiscela.basemovil.ui.detail.PatientDetailScreen
import com.hernan.fiscela.basemovil.ui.home.HomeScreen
import com.hernan.fiscela.basemovil.ui.login.LoginScreen
import com.hernan.fiscela.basemovil.ui.notifications.NotificationScreen
import com.hernan.fiscela.basemovil.ui.settings.SettingsScreen
import com.hernan.fiscela.basemovil.utils.LocaleHelper
import com.hernan_fiscella.basemovil.ui.theme.BaseMovilTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.*

class MainActivity : ComponentActivity() {

    private lateinit var preferencesRepository: UserPreferencesRepository

    private var currentLanguage: String = "es"

    override fun attachBaseContext(newBase: Context) {
        val prefs = UserPreferencesRepository(newBase)
        val idioma = runBlocking {
            prefs.idiomaFlow.first()
        }
        android.util.Log.d("MainActivity", "🌍 attachBaseContext - Idioma: $idioma")

        val context = LocaleHelper.setLocale(newBase, idioma)
        super.attachBaseContext(context)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        preferencesRepository = UserPreferencesRepository(this)
        val auth = FirebaseAuth.getInstance()

        NotificationHelper.createNotificationChannel(this)

        val idiomaGuardado = runBlocking {
            preferencesRepository.idiomaFlow.first()
        }
        currentLanguage = idiomaGuardado

        android.util.Log.d("MainActivity", "🌍 onCreate - Idioma inicial: $currentLanguage")

        setContent {
            val idioma by preferencesRepository.idiomaFlow.collectAsState(initial = idiomaGuardado)
            val temaOscuro by preferencesRepository.temaOscuroFlow.collectAsState(initial = false)

            LaunchedEffect(idioma) {
                if (idioma != currentLanguage) {
                    android.util.Log.d("MainActivity", "🌍 IDIOMA CAMBIÓ: $currentLanguage -> $idioma")
                    android.util.Log.d("MainActivity", "🔄 RECREANDO ACTIVITY...")

                    // Pequeño delay para asegurar que se guardó
                    kotlinx.coroutines.delay(100)
                    recreate()
                }
            }

            BaseMovilTheme(darkTheme = temaOscuro) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val startDestination = if (auth.currentUser != null) "home" else "login"
                    AppNavigation(startDestination = startDestination)
                }
            }
        }
    }
}

@Composable
fun AppNavigation(startDestination: String) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = startDestination) {
        composable("login") {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate("home") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }

        composable("home") {
            HomeScreen(navController = navController)
        }

        composable("camera") {
            CameraScreen(
                onImageCaptured = { uri ->
                    navController.previousBackStackEntry?.savedStateHandle?.set("photo_uri", uri)
                    navController.popBackStack()
                },
                onError = {
                    navController.popBackStack()
                }
            )
        }

        composable("detail/{patientId}") {
            PatientDetailScreen(navController = navController)
        }

        composable("settings") {
            SettingsScreen(navController = navController)
        }

        composable("notifications") {
            NotificationScreen(navController = navController)
        }
    }
}