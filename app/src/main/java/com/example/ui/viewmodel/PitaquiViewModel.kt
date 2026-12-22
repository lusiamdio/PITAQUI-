package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PitaquiDatabase
import com.example.data.local.UserPreferences
import com.example.data.model.AdminRole
import com.example.data.model.AiMessage
import com.example.data.model.AuditLogEntity
import com.example.data.model.CorporateRequestEntity
import com.example.data.model.MenuItemEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.PromotionEntity
import com.example.data.model.ReservationEntity
import com.example.data.model.ReservationStatus
import com.example.data.model.RestaurantEntity
import com.example.data.model.ReviewEntity
import com.example.data.model.SubscriptionConfigEntity
import com.example.data.model.UserProfile
import com.example.data.repository.AiRepository
import com.example.data.repository.AppRole
import com.example.data.repository.CloudSyncRepository
import com.example.data.repository.GeminiAiRepository
import com.example.data.repository.PitaquiRepository
import com.example.location.DeviceCoordinates
import com.example.location.calculateDistanceKm
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "PitaquiViewModel"

class PitaquiViewModel(application: Application) : AndroidViewModel(application) {
    private val db = PitaquiDatabase.getInstance(application)
    private val prefs = UserPreferences(application)
    private val repository = PitaquiRepository(db.pitaquiDao(), prefs)
    private val cloudSync by lazy { CloudSyncRepository(application) }
    private val aiRepository: AiRepository = GeminiAiRepository()

    private val _deviceCoordinates = MutableStateFlow<DeviceCoordinates?>(null)
    val deviceCoordinates: StateFlow<DeviceCoordinates?> = _deviceCoordinates.asStateFlow()

    val restaurants: StateFlow<List<RestaurantEntity>> = combine(
        repository.restaurants,
        _deviceCoordinates
    ) { list, coords ->
        if (coords == null) list
        else list.map { r ->
            r.copy(distanceKm = calculateDistanceKm(coords.latitude, coords.longitude, r.latitude, r.longitude))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val menuItems: StateFlow<List<MenuItemEntity>> = repository.menuItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reservations: StateFlow<List<ReservationEntity>> = repository.reservations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val promotions: StateFlow<List<PromotionEntity>> = repository.promotions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reviews: StateFlow<List<ReviewEntity>> = repository.reviews
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteIds: StateFlow<Set<Long>> = repository.favoriteIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val notifications: StateFlow<List<NotificationEntity>> = repository.notifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val corporateRequests: StateFlow<List<CorporateRequestEntity>> = repository.corporateRequests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = repository.auditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subscriptionConfigs: StateFlow<List<SubscriptionConfigEntity>> = repository.subscriptionConfigs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userProfile: StateFlow<UserProfile> = repository.userProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfile())

    private val _currentRole = MutableStateFlow(AppRole.CONSUMER)
    val currentRole: StateFlow<AppRole> = _currentRole.asStateFlow()

    private val _isCloudSignedIn = MutableStateFlow(false)
    val isCloudSignedIn: StateFlow<Boolean> = _isCloudSignedIn.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Todos")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _compareDishIds = MutableStateFlow<List<Long>>(emptyList())
    val compareDishIds: StateFlow<List<Long>> = _compareDishIds.asStateFlow()

    private val _selectedDishPhotoUri = MutableStateFlow<Uri?>(null)
    val selectedDishPhotoUri: StateFlow<Uri?> = _selectedDishPhotoUri.asStateFlow()

    private val _aiMessages = MutableStateFlow(
        listOf(
            AiMessage(
                id = "welcome",
                isUser = false,
                text = "Olá! Sou o PITAQUI AI (Gemini). Diga-me o que lhe apetece comer em Luanda, o seu orçamento em Kz ou se procura mesa para hoje.",
                isPlaceholderResponse = false
            )
        )
    )
    val aiMessages: StateFlow<List<AiMessage>> = _aiMessages.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _activeAdminRole = MutableStateFlow(AdminRole.SUPER_ADMIN)
    val activeAdminRole: StateFlow<AdminRole> = _activeAdminRole.asStateFlow()

    init {
        refreshCloudSession()
    }

    private var lastSyncedUid: String? = null
    private var syncingUid: String? = null
    private var profileSyncJob: Job? = null

    fun refreshCloudSession() {
        val user = try {
            Firebase.auth.currentUser
        } catch (_: Exception) {
            null
        }
        _isCloudSignedIn.value = user != null
        if (user == null) {
            profileSyncJob?.cancel()
            profileSyncJob = null
            syncingUid = null
            lastSyncedUid = null
            _currentRole.value = AppRole.CONSUMER
            return
        }
        val uid = user.uid
        if (uid == lastSyncedUid || (profileSyncJob?.isActive == true && syncingUid == uid)) {
            return
        }
        profileSyncJob?.cancel()
        syncingUid = uid
        profileSyncJob = viewModelScope.launch {
            try {
                val result = cloudSync.ensureUserProfile()
                result.onSuccess { cloud ->
                    lastSyncedUid = uid
                    _currentRole.value = AppRole.fromRaw(cloud.role)
                    repository.signInProfile(
                        fullName = cloud.fullName.ifBlank { user.displayName ?: "Cliente PITAQUI" },
                        email = cloud.email.ifBlank { user.email ?: "" },
                        phone = cloud.phone.ifBlank { "+244 " }
                    )
                }.onFailure { err ->
                    Log.w(TAG, "Cloud profile sync skipped: ${err.message}")
                    if (cloudSync.isBootstrapAdmin()) {
                        _currentRole.value = AppRole.ADMIN
                    }
                }
            } finally {
                if (syncingUid == uid) syncingUid = null
            }
        }
    }

    fun canAccessBusinessPortal(): Boolean =
        _currentRole.value in listOf(AppRole.BUSINESS, AppRole.ADMIN)

    fun canAccessCorporatePortal(): Boolean =
        _currentRole.value in listOf(AppRole.CORPORATE, AppRole.ADMIN)

    fun canAccessAdminDashboard(): Boolean =
        _currentRole.value == AppRole.ADMIN

    fun updateDeviceCoordinates(coords: DeviceCoordinates) {
        _deviceCoordinates.value = coords
        viewModelScope.launch {
            repository.setLocation("GPS activo (${coords.latitude.toString().take(6)}, ${coords.longitude.toString().take(6)})")
        }
        _snackbarMessage.value = "Distâncias recalculadas pela sua localização GPS."
    }

    fun setSelectedDishPhoto(uri: Uri?) {
        _selectedDishPhotoUri.value = uri
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun clearAiError() {
        _aiError.value = null
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategory(category: String) {
        _selectedCategory.value = category
    }

    fun toggleCompareDish(dishId: Long) {
        val current = _compareDishIds.value.toMutableList()
        if (dishId in current) {
            current.remove(dishId)
        } else if (current.size < 3) {
            current.add(dishId)
        } else {
            _snackbarMessage.value = "Pode comparar até 3 pratos em simultâneo."
        }
        _compareDishIds.value = current
    }

    fun clearCompareDishes() {
        _compareDishIds.value = emptyList()
    }

    fun completeOnboardingAsGuest() {
        viewModelScope.launch { repository.completeOnboardingAsGuest() }
    }

    fun onGoogleAuthComplete() {
        refreshCloudSession()
        _snackbarMessage.value = "Sessão Google iniciada e perfil sincronizado!"
    }

    fun onSignedOut() {
        profileSyncJob?.cancel()
        profileSyncJob = null
        syncingUid = null
        lastSyncedUid = null
        _isCloudSignedIn.value = false
        _currentRole.value = AppRole.CONSUMER
        viewModelScope.launch {
            repository.completeOnboardingAsGuest()
            _snackbarMessage.value = "Sessão terminada com segurança."
        }
    }

    fun updateProfile(name: String, email: String, phone: String, location: String, prefsText: String) {
        viewModelScope.launch {
            repository.updateProfile(name, email, phone, location, prefsText)
            _snackbarMessage.value = "Perfil actualizado."
        }
    }

    fun setLocation(location: String) {
        _deviceCoordinates.value = null
        viewModelScope.launch { repository.setLocation(location) }
    }

    fun setNotificationPrefs(res: Boolean, daily: Boolean, promos: Boolean) {
        viewModelScope.launch { repository.setNotificationPrefs(res, daily, promos) }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { repository.setDarkMode(enabled) }
    }

    fun deleteAccount(onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.deleteAccount()
            _isCloudSignedIn.value = false
            _currentRole.value = AppRole.CONSUMER
            _snackbarMessage.value = "Dados locais eliminados."
            onComplete()
        }
    }

    fun toggleFavorite(restaurantId: Long) {
        viewModelScope.launch {
            val isFav = restaurantId in favoriteIds.value
            repository.toggleFavorite(restaurantId, isFav)
            if (_isCloudSignedIn.value) {
                cloudSync.toggleCloudFavorite(restaurantId, !isFav)
            }
            _snackbarMessage.value = if (isFav) "Removido dos favoritos." else "Guardado nos favoritos!"
        }
    }

    fun recordRestaurantView(restaurantId: Long) {
        viewModelScope.launch { repository.recordRestaurantView(restaurantId) }
    }

    fun createReservation(
        restaurant: RestaurantEntity,
        guestName: String,
        guestPhone: String,
        dateLabel: String,
        timeSlot: String,
        partySize: Int,
        notes: String,
        onResult: (Result<ReservationEntity>) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.createReservation(
                restaurant, guestName, guestPhone, dateLabel, timeSlot, partySize, notes
            )
            result.onSuccess { res ->
                if (_isCloudSignedIn.value) {
                    cloudSync.syncReservationCreate(res)
                }
                _snackbarMessage.value = "Pedido ${res.code} enviado! Aguarde confirmação."
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Não foi possível criar a reserva."
            }
            onResult(result)
        }
    }

    fun updateReservationStatus(
        reservation: ReservationEntity,
        newStatus: ReservationStatus,
        proposedTime: String? = null
    ) {
        viewModelScope.launch {
            repository.updateReservationStatus(reservation, newStatus, proposedTime)
            _snackbarMessage.value = "Reserva ${reservation.code}: ${newStatus.label}."
        }
    }

    fun submitReview(
        restaurantId: Long,
        food: Int,
        service: Int,
        ambiance: Int,
        value: Int,
        comment: String
    ) {
        viewModelScope.launch {
            val author = userProfile.value.fullName.ifBlank { "Cliente Verificado" }
            repository.submitReview(restaurantId, author, food, service, ambiance, value, comment)
            if (_isCloudSignedIn.value) {
                val overall = ((food + service + ambiance + value) / 4.0)
                cloudSync.syncReviewCreate(
                    ReviewEntity(
                        restaurantId = restaurantId,
                        authorName = author,
                        foodRating = food,
                        serviceRating = service,
                        ambianceRating = ambiance,
                        valueRating = value,
                        overallRating = overall,
                        comment = comment
                    )
                )
            }
            _snackbarMessage.value = "Obrigado pela sua avaliação verificada!"
        }
    }

    fun askAi(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        _aiError.value = null
        _aiMessages.value = _aiMessages.value + AiMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = trimmed
        )
        viewModelScope.launch {
            _aiLoading.value = true
            try {
                val response = aiRepository.askAssistant(
                    query = trimmed,
                    restaurants = restaurants.value,
                    dishes = menuItems.value,
                    promotions = promotions.value
                )
                _aiMessages.value = _aiMessages.value + response
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini AI request timed out", e)
                _aiError.value = "O pedido ao Gemini expirou. Verifique a ligação e tente novamente."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini AI request failed", e)
                _aiError.value = e.localizedMessage ?: "Não foi possível obter resposta do Gemini."
            } finally {
                _aiLoading.value = false
            }
        }
    }

    // Business Portal Operations (RBAC-checked)
    fun addMenuItem(item: MenuItemEntity) {
        if (!canAccessBusinessPortal()) return
        viewModelScope.launch {
            repository.addMenuItem(item)
            _selectedDishPhotoUri.value = null
            _snackbarMessage.value = if (item.isDailyDish) "Prato do Dia publicado!" else "Prato adicionado ao menu!"
        }
    }

    fun updateMenuItem(item: MenuItemEntity) {
        if (!canAccessBusinessPortal()) return
        viewModelScope.launch { repository.updateMenuItem(item) }
    }

    fun deleteMenuItem(item: MenuItemEntity) {
        if (!canAccessBusinessPortal()) return
        viewModelScope.launch {
            repository.deleteMenuItem(item)
            _snackbarMessage.value = "Prato removido."
        }
    }

    fun addPromotion(promo: PromotionEntity) {
        if (!canAccessBusinessPortal()) return
        viewModelScope.launch {
            repository.addPromotion(promo)
            _snackbarMessage.value = "Promoção publicada!"
        }
    }

    fun registerRestaurant(restaurant: RestaurantEntity) {
        if (!canAccessBusinessPortal()) return
        viewModelScope.launch {
            repository.registerRestaurant(restaurant)
            _snackbarMessage.value = "Restaurante submetido para aprovação do Super Admin."
        }
    }

    // Corporate B2B Operations (RBAC-checked)
    fun submitCorporateRequest(req: CorporateRequestEntity) {
        if (!canAccessCorporatePortal()) return
        viewModelScope.launch {
            repository.submitCorporateRequest(req)
            if (_isCloudSignedIn.value) {
                cloudSync.syncCorporateRequest(req)
            }
            _snackbarMessage.value = "Solicitação empresarial enviada aos restaurantes parceiros!"
        }
    }

    // Admin Operations (RBAC-checked)
    fun setAdminRole(role: AdminRole) {
        if (!canAccessAdminDashboard()) return
        _activeAdminRole.value = role
    }

    fun approveRestaurant(restaurant: RestaurantEntity) {
        if (!canAccessAdminDashboard()) return
        viewModelScope.launch {
            repository.approveRestaurant(restaurant, _activeAdminRole.value.label)
            cloudSync.logAdminAction(_activeAdminRole.value.label, "Aprovar restaurante", restaurant.name)
            _snackbarMessage.value = "${restaurant.name} aprovado e publicado!"
        }
    }

    fun toggleSuspendRestaurant(restaurant: RestaurantEntity) {
        if (!canAccessAdminDashboard()) return
        viewModelScope.launch {
            repository.toggleSuspendRestaurant(restaurant, _activeAdminRole.value.label)
            cloudSync.logAdminAction(
                _activeAdminRole.value.label,
                if (!restaurant.isSuspended) "Suspender restaurante" else "Reactivar restaurante",
                restaurant.name
            )
            _snackbarMessage.value = if (!restaurant.isSuspended) "Restaurante suspenso." else "Restaurante reactivado."
        }
    }

    fun toggleFlagReview(review: ReviewEntity) {
        if (!canAccessAdminDashboard()) return
        viewModelScope.launch {
            repository.toggleFlagReview(review, _activeAdminRole.value.label)
            cloudSync.logAdminAction(_activeAdminRole.value.label, "Moderar avaliação", review.authorName)
            _snackbarMessage.value = if (!review.flagged) "Avaliação ocultada." else "Avaliação restaurada."
        }
    }

    fun updateSubscriptionConfig(config: SubscriptionConfigEntity) {
        if (!canAccessAdminDashboard()) return
        viewModelScope.launch {
            repository.updateSubscriptionConfig(config, _activeAdminRole.value.label)
            cloudSync.logAdminAction(_activeAdminRole.value.label, "Actualizar plano", config.displayName)
            _snackbarMessage.value = "Plano ${config.displayName} actualizado."
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch { repository.markAllNotificationsRead() }
    }

    fun markNotificationRead(id: Long) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }
}
