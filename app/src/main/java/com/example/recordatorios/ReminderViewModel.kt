package com.example.recordatorios

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.recordatorios.data.preferences.PreferencesRepository
import com.example.recordatorios.data.preferences.SortOrder
import com.example.recordatorios.data.preferences.UserPreferences
import com.example.recordatorios.data.remote.FirebaseAuthService
import com.example.recordatorios.data.repository.LocalFirstReminderRepository
import com.example.recordatorios.data.repository.SyncOutcome
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ReminderUiState {
    object Loading : ReminderUiState
    data class Success(
        val reminders: List<ReminderItem>,
        val isRefreshing: Boolean = false
    ) : ReminderUiState
    object Empty : ReminderUiState
    data class Error(val message: String) : ReminderUiState
}

data class AuthUiState(
    val user: FirebaseUser? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class ReminderFormState(
    val title: String = "",
    val description: String = "",
    val categoria: CategoriaRecordatorio = CategoriaRecordatorio.PERSONAL,
    val prioridad: PrioridadRecordatorio = PrioridadRecordatorio.MEDIA,
    val titleError: String? = null,
    val descError: String? = null,
    val isSubmitting: Boolean = false,
    val submitSuccess: Boolean = false,
    val generalError: String? = null
) {
    val isValid: Boolean
        get() = title.trim().length >= 4 &&
                description.length <= 200 &&
                titleError == null &&
                descError == null
}

@OptIn(ExperimentalCoroutinesApi::class)
class ReminderViewModel(
    private val repository: LocalFirstReminderRepository,
    private val preferencesRepository: PreferencesRepository,
    private val authService: FirebaseAuthService
) : ViewModel() {

    private val _authState = MutableStateFlow(AuthUiState(user = authService.currentUser))
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    val userPreferences: StateFlow<UserPreferences> = preferencesRepository.userPreferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferences()
        )

    private val currentUserFlow: StateFlow<FirebaseUser?> = authService.observeAuthState()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = authService.currentUser
        )

    val uiState: StateFlow<ReminderUiState> = currentUserFlow
        .flatMapLatest { user ->
            if (user == null) {
                flowOf(ReminderUiState.Empty)
            } else {
                combine(
                    repository.observeReminders(user.uid),
                    userPreferences,
                    _isSyncing
                ) { reminders, prefs, refreshing ->
                    val filtered = if (prefs.showCompleted) {
                        reminders
                    } else {
                        reminders.filter { !it.isCompleted }
                    }

                    val sorted = when (prefs.sortOrder) {
                        SortOrder.DATE_DESC -> filtered.sortedByDescending { it.createdAt }
                        SortOrder.PRIORITY_DESC -> filtered.sortedByDescending { it.prioridad.ordinal }
                        SortOrder.TITLE_ASC -> filtered.sortedBy { it.title.lowercase() }
                    }

                    if (sorted.isEmpty()) {
                        ReminderUiState.Empty
                    } else {
                        ReminderUiState.Success(
                            reminders = sorted,
                            isRefreshing = refreshing
                        )
                    }
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ReminderUiState.Loading
        )

    private val _formState = MutableStateFlow(ReminderFormState())
    val formState: StateFlow<ReminderFormState> = _formState.asStateFlow()

    init {
        viewModelScope.launch {
            authService.observeAuthState().collect { user ->
                _authState.update { it.copy(user = user) }
                if (user != null) {
                    syncWithRemote()
                }
            }
        }
    }

    // --- Autenticación Firebase ---

    fun signIn(email: String, password: String) {
        if (email.isBlank() || password.length < 6) {
            _authState.update {
                it.copy(errorMessage = "Ingresa un correo válido y una contraseña de al menos 6 caracteres.")
            }
            return
        }
        viewModelScope.launch {
            _authState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authService.signIn(email, password)
            result.fold(
                onSuccess = { user ->
                    _authState.update { it.copy(user = user, isLoading = false, errorMessage = null) }
                },
                onFailure = { error ->
                    _authState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.localizedMessage ?: "Error al iniciar sesión."
                        )
                    }
                }
            )
        }
    }

    fun signUp(email: String, password: String) {
        if (email.isBlank() || password.length < 6) {
            _authState.update {
                it.copy(errorMessage = "Ingresa un correo válido y una contraseña de al menos 6 caracteres.")
            }
            return
        }
        viewModelScope.launch {
            _authState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authService.signUp(email, password)
            result.fold(
                onSuccess = { user ->
                    _authState.update { it.copy(user = user, isLoading = false, errorMessage = null) }
                },
                onFailure = { error ->
                    _authState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.localizedMessage ?: "Error al registrar cuenta."
                        )
                    }
                }
            )
        }
    }

    fun signOut() {
        authService.signOut()
        _authState.update { AuthUiState(user = null) }
        _syncMessage.value = "Sesión cerrada."
    }

    fun clearAuthError() {
        _authState.update { it.copy(errorMessage = null) }
    }

    // --- Recordatorios y Sincronización ---

    fun getReminderById(id: String): Flow<ReminderItem?> {
        val uid = authService.currentUserId ?: return flowOf(null)
        return repository.getReminderById(id, uid)
    }

    fun syncWithRemote() {
        val uid = authService.currentUserId ?: return
        viewModelScope.launch {
            _isSyncing.value = true
            val outcome = repository.syncWithRemote(uid)
            _isSyncing.value = false
            _syncMessage.value = when (outcome) {
                is SyncOutcome.Success -> outcome.message
                is SyncOutcome.Offline -> outcome.message
                is SyncOutcome.Error -> outcome.message
            }
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    fun toggleCompleted(item: ReminderItem) {
        val uid = authService.currentUserId ?: return
        viewModelScope.launch {
            val outcome = repository.toggleCompleted(uid, item)
            if (outcome !is SyncOutcome.Success) {
                _syncMessage.value = when (outcome) {
                    is SyncOutcome.Offline -> outcome.message
                    is SyncOutcome.Error -> outcome.message
                    else -> null
                }
            }
        }
    }

    fun deleteReminder(item: ReminderItem) {
        val uid = authService.currentUserId ?: return
        viewModelScope.launch {
            val outcome = repository.deleteReminder(uid, item)
            _syncMessage.value = when (outcome) {
                is SyncOutcome.Success -> outcome.message
                is SyncOutcome.Offline -> outcome.message
                is SyncOutcome.Error -> outcome.message
            }
        }
    }

    // --- Preferencias persistentes (DataStore) ---

    fun updateDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateDarkMode(enabled)
        }
    }

    fun updateShowCompleted(show: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateShowCompleted(show)
        }
    }

    fun updateSortOrder(sortOrder: SortOrder) {
        viewModelScope.launch {
            preferencesRepository.updateSortOrder(sortOrder)
        }
    }

    // --- Formulario ---

    fun onTitleChanged(newTitle: String) {
        val error = if (newTitle.trim().length < 4 && newTitle.isNotBlank()) {
            "El título debe tener al menos 4 caracteres"
        } else {
            null
        }
        _formState.update { it.copy(title = newTitle, titleError = error) }
    }

    fun onDescriptionChanged(newDesc: String) {
        val error = if (newDesc.length > 200) {
            "La descripción no debe superar los 200 caracteres"
        } else {
            null
        }
        _formState.update { it.copy(description = newDesc, descError = error) }
    }

    fun onCategoriaChanged(newCategoria: CategoriaRecordatorio) {
        _formState.update { it.copy(categoria = newCategoria) }
    }

    fun onPrioridadChanged(newPrioridad: PrioridadRecordatorio) {
        _formState.update { it.copy(prioridad = newPrioridad) }
    }

    fun saveReminder(onSuccessNav: () -> Unit) {
        val uid = authService.currentUserId ?: return
        val currentState = _formState.value
        if (!currentState.isValid) return

        viewModelScope.launch {
            _formState.update { it.copy(isSubmitting = true, generalError = null) }
            try {
                val outcome = repository.addReminder(
                    userId = uid,
                    title = currentState.title.trim(),
                    description = currentState.description.trim(),
                    categoria = currentState.categoria,
                    prioridad = currentState.prioridad
                )
                _syncMessage.value = when (outcome) {
                    is SyncOutcome.Success -> outcome.message
                    is SyncOutcome.Offline -> outcome.message
                    is SyncOutcome.Error -> outcome.message
                }
                _formState.update { it.copy(isSubmitting = false, submitSuccess = true) }
                onSuccessNav()
            } catch (e: Exception) {
                _formState.update {
                    it.copy(isSubmitting = false, generalError = "No se pudo guardar el recordatorio.")
                }
            }
        }
    }

    fun resetForm() {
        _formState.update { ReminderFormState() }
    }
}

class ReminderViewModelFactory(
    private val repository: LocalFirstReminderRepository,
    private val preferencesRepository: PreferencesRepository,
    private val authService: FirebaseAuthService
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ReminderViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ReminderViewModel(repository, preferencesRepository, authService) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}