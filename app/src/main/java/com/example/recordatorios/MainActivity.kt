package com.example.recordatorios

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.recordatorios.data.local.AppDatabase
import com.example.recordatorios.data.preferences.PreferencesRepository
import com.example.recordatorios.data.remote.FirebaseAuthService
import com.example.recordatorios.data.remote.FirestoreReminderService
import com.example.recordatorios.data.repository.LocalFirstReminderRepository

class MainActivity : ComponentActivity() {

    private val viewModel: ReminderViewModel by viewModels {
        val database = AppDatabase.getInstance(applicationContext)
        val firestoreService = FirestoreReminderService()
        val authService = FirebaseAuthService()
        val repository = LocalFirstReminderRepository(
            reminderDao = database.reminderDao(),
            firestoreService = firestoreService
        )
        val preferencesRepository = PreferencesRepository(applicationContext)
        ReminderViewModelFactory(repository, preferencesRepository, authService)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val userPrefs by viewModel.userPreferences.collectAsState()
            val authState by viewModel.authState.collectAsState()
            val colorScheme = if (userPrefs.isDarkMode) darkColorScheme() else lightColorScheme()

            MaterialTheme(colorScheme = colorScheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (authState.user == null) {
                        PantallaAuth(viewModel = viewModel)
                    } else {
                        NavegacionApp(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

@Composable
fun NavegacionApp(viewModel: ReminderViewModel) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "listado") {

        // Destino 1: Listado inicial
        composable("listado") {
            PantallaListado(
                viewModel = viewModel,
                onCrearRecordatorio = { navController.navigate("creacion") },
                onRecordatorioClick = { id ->
                    navController.navigate("detalle/$id")
                },
                onIrAConfiguracion = { navController.navigate("configuracion") }
            )
        }

        // Destino 2: Creación de un recordatorio
        composable("creacion") {
            PantallaCreacion(
                viewModel = viewModel,
                onVolver = { navController.popBackStack() },
                onGuardarExitoso = { navController.popBackStack() }
            )
        }

        // Destino 3: Detalle del registro (recibe el ID String como argumento)
        composable(
            route = "detalle/{recordatorioId}",
            arguments = listOf(navArgument("recordatorioId") { type = NavType.StringType })
        ) { backStackEntry ->
            val recordatorioId = backStackEntry.arguments?.getString("recordatorioId") ?: ""

            PantallaDetalle(
                recordatorioId = recordatorioId,
                viewModel = viewModel,
                onVolver = { navController.popBackStack() }
            )
        }

        // Destino 4: Configuración de preferencias (DataStore)
        composable("configuracion") {
            PantallaConfiguracion(
                viewModel = viewModel,
                onVolver = { navController.popBackStack() }
            )
        }
    }
}