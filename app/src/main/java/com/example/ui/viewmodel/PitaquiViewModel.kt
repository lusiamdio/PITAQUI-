package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PitaquiDatabase
import com.example.data.local.UserPreferences
import com.example.data.model.AdminRole
import com.example.data.model.AiAssistantMode
import com.example.data.model.AiMessage
import com.example.data.model.AuditLogEntity
import com.example.data.model.CartItem
import com.example.data.model.CorporateRequestEntity
import com.example.data.model.DishReviewEntity
import com.example.data.model.DocumentAnalysisResult
import com.example.data.model.DocumentsReviewStatus
import com.example.data.model.FoodOrder
import com.example.data.model.FulfillmentType
import com.example.data.model.MenuItemEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.OrderStatus
import com.example.data.model.PARTNER_CONTRACT_VERSION
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.PayoutMethod
import com.example.data.model.PayoutRequest
import com.example.data.model.PayoutStatus
import com.example.data.model.PromotionEntity
import com.example.data.model.RankingEngine
import com.example.data.model.ReservationEntity
import com.example.data.model.ReservationStatus
import com.example.data.model.RestaurantEntity
import com.example.data.model.ReviewEntity
import com.example.data.model.SubscriptionConfigEntity
import com.example.data.model.UserProfile
import com.example.data.model.buildItemsSummary
import com.example.data.model.computeOrderTotals
import com.example.data.model.estimateEtaMinutes
import com.example.data.model.isStorefrontComplianceReady
import com.example.data.repository.AiRepository
import com.example.data.repository.AppRole
import com.example.data.repository.BackendApiClient
import com.example.data.repository.BackendHealth
import com.example.data.repository.CloudCatalogRepository
import com.example.data.repository.CloudOrdersRepository
import com.example.data.repository.CloudReservation
import com.example.data.repository.CloudSyncRepository
import com.example.data.repository.CloudUserProfile
import com.example.data.repository.GeminiAiRepository
import com.example.data.repository.PitaquiRepository
import com.example.location.DeviceCoordinates
import com.example.location.calculateDistanceKm
import com.example.location.fetchCurrentCoordinates
import com.example.location.forwardGeocodeCity
import com.example.location.reverseGeocodeLocation
import com.example.util.AppLanguage
import com.example.util.CurrencyCode
import com.example.util.DocumentExtractor
import com.example.util.LoadedDocument
import com.example.util.trLang
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private const val TAG = "PitaquiViewModel"

@OptIn(ExperimentalCoroutinesApi::class)
class PitaquiViewModel(application: Application) : AndroidViewModel(application) {
    private val db = PitaquiDatabase.getInstance(application)
    private val prefs = UserPreferences(application)
    private val repository = PitaquiRepository(db.pitaquiDao(), prefs)
    private val cloudSync by lazy { CloudSyncRepository(application) }
    private val cloudCatalog by lazy { CloudCatalogRepository(application) }
    private val cloudOrders by lazy { CloudOrdersRepository(application) }
    private val backendApi by lazy { BackendApiClient() }
    private val aiRepository: AiRepository = GeminiAiRepository()

    private val _backendHealth = MutableStateFlow<BackendHealth?>(null)
    val backendHealth: StateFlow<BackendHealth?> = _backendHealth.asStateFlow()

    private val _backendHealthError = MutableStateFlow<String?>(null)
    val backendHealthError: StateFlow<String?> = _backendHealthError.asStateFlow()

    val isBackendConfigured: Boolean
        get() = backendApi.isBackendConfigured

    private val _currentRole = MutableStateFlow(AppRole.CONSUMER)
    val currentRole: StateFlow<AppRole> = _currentRole.asStateFlow()

    private val _isCloudSignedIn = MutableStateFlow(false)
    val isCloudSignedIn: StateFlow<Boolean> = _isCloudSignedIn.asStateFlow()

    private val _currentCloudUid = MutableStateFlow("")
    val currentCloudUid: StateFlow<String> = _currentCloudUid.asStateFlow()

    private val _deviceCoordinates = MutableStateFlow<DeviceCoordinates?>(null)
    val deviceCoordinates: StateFlow<DeviceCoordinates?> = _deviceCoordinates.asStateFlow()

    private val cloudRestaurantsFlow = combine(_currentRole, _isCloudSignedIn) { role, signedIn ->
        role to signedIn
    }.flatMapLatest { (role, signedIn) ->
        when {
            signedIn && role == AppRole.ADMIN -> cloudCatalog.observeAllRestaurantsForAdmin()
            signedIn && role == AppRole.BUSINESS -> {
                val uid = try {
                    Firebase.auth.currentUser?.uid.orEmpty()
                } catch (_: Exception) {
                    ""
                }
                combine(
                    cloudCatalog.observeApprovedRestaurants(),
                    cloudCatalog.observeOwnedRestaurants(uid)
                ) { approved, owned ->
                    (owned + approved).distinctBy { it.id }
                }
            }
            else -> cloudCatalog.observeApprovedRestaurants()
        }
    }

    val restaurants: StateFlow<List<RestaurantEntity>> = combine(
        repository.restaurants,
        cloudRestaurantsFlow,
        _deviceCoordinates
    ) { localList, cloudList, coords ->
        val merged = (cloudList + localList).distinctBy { it.id }
        if (coords == null) merged
        else merged.map { r ->
            r.copy(distanceKm = calculateDistanceKm(coords.latitude, coords.longitude, r.latitude, r.longitude))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val menuItems: StateFlow<List<MenuItemEntity>> = combine(
        repository.menuItems,
        cloudCatalog.observeMenuItems()
    ) { localList, cloudList ->
        (cloudList + localList).distinctBy { it.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reservations: StateFlow<List<ReservationEntity>> = repository.reservations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val promotions: StateFlow<List<PromotionEntity>> = combine(
        repository.promotions,
        cloudCatalog.observePromotions()
    ) { localList, cloudList ->
        (cloudList + localList).distinctBy { it.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reviews: StateFlow<List<ReviewEntity>> = combine(
        repository.reviews,
        cloudCatalog.observeReviews()
    ) { localList, cloudList ->
        (cloudList + localList).distinctBy { it.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dishReviews: StateFlow<List<DishReviewEntity>> = combine(
        repository.dishReviews,
        cloudCatalog.observeDishReviews()
    ) { localList, cloudList ->
        (cloudList + localList).distinctBy { it.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val restaurantPayouts: StateFlow<List<PayoutRequest>> = combine(
        _currentRole,
        _isCloudSignedIn
    ) { role, signedIn ->
        role to signedIn
    }.flatMapLatest { (role, signedIn) ->
        val uid = if (signedIn) {
            try { Firebase.auth.currentUser?.uid.orEmpty() } catch (_: Exception) { "" }
        } else ""
        when {
            signedIn && role == AppRole.ADMIN -> cloudCatalog.observeAllPayoutsForAdmin()
            signedIn && role == AppRole.BUSINESS && uid.isNotBlank() -> cloudCatalog.observeRestaurantPayouts(uid)
            else -> flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPayoutsForAdmin: StateFlow<List<PayoutRequest>> = combine(
        _currentRole,
        _isCloudSignedIn
    ) { role, signedIn ->
        signedIn && role == AppRole.ADMIN
    }.flatMapLatest { isAdmin ->
        if (isAdmin) cloudCatalog.observeAllPayoutsForAdmin()
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _likedRestaurantIds = MutableStateFlow<Set<Long>>(emptySet())
    val likedRestaurantIds: StateFlow<Set<Long>> = _likedRestaurantIds.asStateFlow()

    private val _likedDishIds = MutableStateFlow<Set<Long>>(emptySet())
    val likedDishIds: StateFlow<Set<Long>> = _likedDishIds.asStateFlow()

    private val _recommendedDishIds = MutableStateFlow<Set<Long>>(emptySet())
    val recommendedDishIds: StateFlow<Set<Long>> = _recommendedDishIds.asStateFlow()

    val cloudUsers: StateFlow<List<CloudUserProfile>> = combine(
        _currentRole,
        _isCloudSignedIn
    ) { role, signedIn ->
        signedIn && role == AppRole.ADMIN
    }.flatMapLatest { isAdmin ->
        if (isAdmin) cloudCatalog.observeAllUsersForAdmin()
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customerOrders: StateFlow<List<FoodOrder>> = _isCloudSignedIn.flatMapLatest { signedIn ->
        val uid = if (signedIn) {
            try { Firebase.auth.currentUser?.uid.orEmpty() } catch (_: Exception) { "" }
        } else ""
        if (uid.isNotBlank()) cloudOrders.observeCustomerOrders(uid)
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val restaurantOrders: StateFlow<List<FoodOrder>> = combine(
        _currentRole,
        _isCloudSignedIn
    ) { role, signedIn ->
        role to signedIn
    }.flatMapLatest { (role, signedIn) ->
        val uid = if (signedIn) {
            try { Firebase.auth.currentUser?.uid.orEmpty() } catch (_: Exception) { "" }
        } else ""
        when {
            signedIn && role == AppRole.ADMIN -> cloudOrders.observeAllOrdersForAdmin()
            signedIn && role == AppRole.BUSINESS && uid.isNotBlank() -> cloudOrders.observeRestaurantOrders(uid)
            else -> flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val incomingReservations: StateFlow<List<CloudReservation>> = combine(
        _currentRole,
        _isCloudSignedIn
    ) { role, signedIn ->
        role to signedIn
    }.flatMapLatest { (role, signedIn) ->
        val uid = if (signedIn) {
            try { Firebase.auth.currentUser?.uid.orEmpty() } catch (_: Exception) { "" }
        } else ""
        if (signedIn && role in listOf(AppRole.BUSINESS, AppRole.ADMIN) && uid.isNotBlank()) {
            cloudSync.observeRestaurantReservations(uid)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customerCloudReservations: StateFlow<List<CloudReservation>> = _isCloudSignedIn.flatMapLatest { signedIn ->
        if (signedIn) cloudSync.observeMyReservations()
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Live shopping cart scoped to one restaurant storefront
    private val _cartRestaurantId = MutableStateFlow<Long?>(null)
    val cartRestaurantId: StateFlow<Long?> = _cartRestaurantId.asStateFlow()

    private val _cartItems = MutableStateFlow<Map<Long, CartItem>>(emptyMap())
    val cartItems: StateFlow<Map<Long, CartItem>> = _cartItems.asStateFlow()

    val favoriteIds: StateFlow<Set<Long>> = repository.favoriteIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val notifications: StateFlow<List<NotificationEntity>> = repository.notifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val corporateRequests: StateFlow<List<CorporateRequestEntity>> = combine(
        repository.corporateRequests,
        combine(_currentRole, _isCloudSignedIn) { r, s -> r to s }.flatMapLatest { (role, signedIn) ->
            val uid = if (signedIn) {
                try { Firebase.auth.currentUser?.uid.orEmpty() } catch (_: Exception) { "" }
            } else ""
            when {
                signedIn && role == AppRole.ADMIN -> cloudSync.observeCorporateRequests(isAdmin = true, uid = uid)
                signedIn && uid.isNotBlank() -> cloudSync.observeCorporateRequests(isAdmin = false, uid = uid)
                else -> flowOf(emptyList())
            }
        }
    ) { localList, cloudList ->
        (cloudList + localList).distinctBy { it.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = combine(
        repository.auditLogs,
        combine(_currentRole, _isCloudSignedIn) { r, s -> r to s }.flatMapLatest { (role, signedIn) ->
            if (signedIn && role == AppRole.ADMIN) cloudSync.observeAuditLogsForAdmin()
            else flowOf(emptyList())
        }
    ) { localList, cloudList ->
        (cloudList + localList).distinctBy { it.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subscriptionConfigs: StateFlow<List<SubscriptionConfigEntity>> = combine(
        repository.subscriptionConfigs,
        cloudSync.observeSubscriptionConfigs()
    ) { localList, cloudList ->
        val merged = linkedMapOf<String, SubscriptionConfigEntity>()
        localList.forEach { merged[it.planKey] = it }
        cloudList.forEach { merged[it.planKey] = it }
        merged.values.toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _pendingCheckoutUrls = MutableStateFlow<Map<String, String>>(emptyMap())
    val pendingCheckoutUrls: StateFlow<Map<String, String>> = _pendingCheckoutUrls.asStateFlow()

    val userProfile: StateFlow<UserProfile> = repository.userProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfile())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Todos")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _compareDishIds = MutableStateFlow<List<Long>>(emptyList())
    val compareDishIds: StateFlow<List<Long>> = _compareDishIds.asStateFlow()

    private val _selectedDishPhotoUri = MutableStateFlow<Uri?>(null)
    val selectedDishPhotoUri: StateFlow<Uri?> = _selectedDishPhotoUri.asStateFlow()

    private val _aiMode = MutableStateFlow(AiAssistantMode.CATALOG)
    val aiMode: StateFlow<AiAssistantMode> = _aiMode.asStateFlow()

    private val _aiMessages = MutableStateFlow(
        listOf(
            AiMessage(
                id = "welcome",
                isUser = false,
                text = "Hello! I'm PITAQUI AI (Gemini). Tell me what you're craving, your budget, or switch to Google Maps or Docs above.",
                isPlaceholderResponse = false
            )
        )
    )
    val aiMessages: StateFlow<List<AiMessage>> = _aiMessages.asStateFlow()

    private val _aiMapsMessages = MutableStateFlow(
        listOf(
            AiMessage(
                id = "maps_welcome",
                isUser = false,
                text = "Ask about nearby places, cafes, sunset terraces, pharmacies, or directions — grounded in live Google Maps data.",
                isPlaceholderResponse = false
            )
        )
    )
    val aiMapsMessages: StateFlow<List<AiMessage>> = _aiMapsMessages.asStateFlow()

    private val _loadedDocument = MutableStateFlow<LoadedDocument?>(null)
    val loadedDocument: StateFlow<LoadedDocument?> = _loadedDocument.asStateFlow()

    private val _documentAnalysis = MutableStateFlow<DocumentAnalysisResult?>(null)
    val documentAnalysis: StateFlow<DocumentAnalysisResult?> = _documentAnalysis.asStateFlow()

    private val _aiDocMessages = MutableStateFlow<List<AiMessage>>(emptyList())
    val aiDocMessages: StateFlow<List<AiMessage>> = _aiDocMessages.asStateFlow()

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
        refreshBackendHealth()
    }

    fun refreshBackendHealth() {
        if (!backendApi.isBackendConfigured) {
            _backendHealth.value = null
            _backendHealthError.value = "Backend URL not configured (PITAQUI_API_BASE_URL)."
            return
        }
        viewModelScope.launch {
            backendApi.fetchHealth()
                .onSuccess { health ->
                    _backendHealth.value = health
                    _backendHealthError.value = null
                }
                .onFailure { err ->
                    _backendHealth.value = null
                    _backendHealthError.value = err.message ?: "Backend unreachable."
                }
        }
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
        _currentCloudUid.value = user?.uid.orEmpty()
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
                        phone = cloud.phone.ifBlank { "" }
                    )
                    if (cloud.currency.isNotBlank()) {
                        repository.setCurrency(CurrencyCode.fromRaw(cloud.currency).name)
                    }
                    if (cloud.apdConsentAt != null) {
                        repository.setConsentAccepted(true)
                    }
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
            val resolved = reverseGeocodeLocation(getApplication(), coords)
            val fallbackLabel = "GPS (${String.format(java.util.Locale.US, "%.4f", coords.latitude)}, ${String.format(java.util.Locale.US, "%.4f", coords.longitude)})"
            val label = resolved ?: fallbackLabel
            repository.setLocation(label)
            val lang = activeLanguage()
            _snackbarMessage.value = trLang(
                lang,
                en = "Location detected: $label",
                pt = "Localização detectada: $label",
                fr = "Position détectée : $label"
            )
        }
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

    fun onGoogleAuthComplete(
        fullName: String = "",
        phone: String = "",
        location: String = "",
        asPartner: Boolean = false,
        acceptConsent: Boolean = false,
        onResolved: ((AppRole, Boolean) -> Unit)? = null
    ) {
        val user = try {
            Firebase.auth.currentUser
        } catch (_: Exception) {
            null
        }
        _isCloudSignedIn.value = user != null
        _currentCloudUid.value = user?.uid.orEmpty()
        if (user == null) {
            refreshCloudSession()
            return
        }
        profileSyncJob?.cancel()
        syncingUid = user.uid
        profileSyncJob = viewModelScope.launch {
            try {
                val result = cloudSync.ensureUserProfile(
                    preferredDisplayName = fullName,
                    preferredPhone = phone,
                    preferredLocation = location,
                    preferBusinessRole = asPartner,
                    acceptConsent = acceptConsent
                )
                result.onSuccess { cloud ->
                    lastSyncedUid = user.uid
                    val role = AppRole.fromRaw(cloud.role)
                    _currentRole.value = role
                    repository.signInProfile(
                        fullName = cloud.fullName.ifBlank { user.displayName ?: "Cliente PITAQUI" },
                        email = cloud.email.ifBlank { user.email ?: "" },
                        phone = cloud.phone.ifBlank { "" }
                    )
                    if (location.isNotBlank()) repository.setLocation(location)
                    if (cloud.currency.isNotBlank()) {
                        repository.setCurrency(CurrencyCode.fromRaw(cloud.currency).name)
                    }
                    if (acceptConsent || cloud.apdConsentAt != null) {
                        repository.setConsentAccepted(true)
                    }
                    val hasVenue = restaurants.value.any { it.ownerUid == user.uid }
                    _snackbarMessage.value = if (asPartner) {
                        "Restaurant Partner account ready!"
                    } else {
                        "Signed in with Google and synced!"
                    }
                    onResolved?.invoke(role, hasVenue)
                }.onFailure { err ->
                    Log.w(TAG, "Cloud profile sync after sign-in failed: ${err.message}")
                    val fallbackRole = if (cloudSync.isBootstrapAdmin()) AppRole.ADMIN else _currentRole.value
                    _currentRole.value = fallbackRole
                    onResolved?.invoke(fallbackRole, false)
                }
            } finally {
                if (syncingUid == user.uid) syncingUid = null
            }
        }
    }

    fun completeRestaurantOnboarding(
        restaurant: RestaurantEntity,
        onComplete: (Result<Long>) -> Unit
    ) {
        val user = try {
            Firebase.auth.currentUser
        } catch (_: Exception) {
            null
        }
        if (user == null) {
            val err = IllegalStateException("Please sign in with Google before launching your storefront.")
            _snackbarMessage.value = err.message
            onComplete(Result.failure(err))
            return
        }
        viewModelScope.launch {
            val upgradeResult = cloudSync.upgradeToBusinessPartner(
                displayName = restaurant.ownerName.ifBlank { user.displayName ?: "Restaurant Partner" },
                phone = restaurant.phone,
                preferredLocation = restaurant.neighborhood
            )
            upgradeResult.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Could not activate partner account."
                onComplete(Result.failure(err))
                return@launch
            }
            val verifiedRole = upgradeResult.getOrNull() ?: AppRole.BUSINESS
            _currentRole.value = verifiedRole
            _isCloudSignedIn.value = true
            _currentCloudUid.value = user.uid
            lastSyncedUid = user.uid
            repository.signInProfile(
                fullName = restaurant.ownerName.ifBlank { user.displayName ?: "Restaurant Partner" },
                email = restaurant.email.ifBlank { user.email ?: "" },
                phone = restaurant.phone
            )
            repository.setConsentAccepted(true)
            val ownedDraft = restaurant.copy(ownerUid = user.uid, isApproved = false, isSuspended = false)
            cloudCatalog.createRestaurant(ownedDraft)
                .onSuccess { numId ->
                    repository.registerRestaurant(ownedDraft.copy(id = numId))
                    _snackbarMessage.value = "Storefront launched! Welcome to your Management Dashboard."
                    onComplete(Result.success(numId))
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Could not create storefront in the cloud."
                    onComplete(Result.failure(err))
                }
        }
    }

    fun onSignedOut() {
        profileSyncJob?.cancel()
        profileSyncJob = null
        syncingUid = null
        lastSyncedUid = null
        _isCloudSignedIn.value = false
        _currentCloudUid.value = ""
        _currentRole.value = AppRole.CONSUMER
        viewModelScope.launch {
            repository.completeOnboardingAsGuest()
            _snackbarMessage.value = "Sessão terminada com segurança."
        }
    }

    fun updateProfile(name: String, email: String, phone: String, location: String, prefsText: String) {
        viewModelScope.launch {
            repository.updateProfile(name, email, phone, location, prefsText)
            if (_isCloudSignedIn.value) {
                cloudSync.updateCloudUserProfile(name, email, phone, location, prefsText)
                    .onFailure { err ->
                        Log.w(TAG, "Profile cloud sync failed: ${err.message}")
                        _snackbarMessage.value = "Saved locally; cloud sync pending: ${err.message}"
                        return@launch
                    }
            }
            _snackbarMessage.value = "Perfil actualizado."
        }
    }

    fun setLocation(location: String) {
        setManualLocation(location, null)
    }

    fun setManualLocation(location: String, presetCoords: DeviceCoordinates? = null) {
        val clean = location.trim()
        if (clean.isEmpty()) return
        if (presetCoords != null) {
            _deviceCoordinates.value = presetCoords
        }
        viewModelScope.launch {
            if (presetCoords != null) {
                repository.setLocation(clean)
            } else {
                // Save immediately so UI updates cleanly, then refine with forward-geocoded coordinates
                repository.setLocation(clean)
                val geocoded = forwardGeocodeCity(getApplication(), clean)
                if (geocoded != null) {
                    val (resolvedLabel, coords) = geocoded
                    _deviceCoordinates.value = coords
                    repository.setLocation(resolvedLabel)
                } else {
                    _deviceCoordinates.value = null
                }
            }
            val lang = activeLanguage()
            _snackbarMessage.value = trLang(
                lang,
                en = "Location set to $clean.",
                pt = "Localização definida para $clean.",
                fr = "Position définie sur $clean."
            )
        }
    }

    fun setNotificationPrefs(res: Boolean, daily: Boolean, promos: Boolean) {
        viewModelScope.launch { repository.setNotificationPrefs(res, daily, promos) }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { repository.setDarkMode(enabled) }
    }

    fun setCurrency(currency: CurrencyCode) {
        viewModelScope.launch {
            repository.setCurrency(currency.name)
            if (_isCloudSignedIn.value) {
                cloudCatalog.updateCurrencyPreference(currency.name)
            }
            val lang = activeLanguage()
            _snackbarMessage.value = trLang(
                lang,
                en = "Currency updated to ${currency.displayName}.",
                pt = "Moeda actualizada para ${currency.displayName}.",
                fr = "Devise mise à jour : ${currency.displayName}."
            )
        }
    }

    fun activeLanguage(): AppLanguage {
        val raw = userProfile.value.language
        return if (raw.isBlank()) AppLanguage.systemDefault() else AppLanguage.fromRaw(raw)
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.setLanguage(language.code)
            if (_isCloudSignedIn.value) {
                cloudCatalog.updateLanguagePreference(language.code)
            }
            _snackbarMessage.value = trLang(
                language,
                en = "Language set to English.",
                pt = "Idioma definido para Português.",
                fr = "Langue définie sur Français."
            )
        }
    }

    fun acceptConsent() {
        viewModelScope.launch {
            repository.setConsentAccepted(true)
            if (_isCloudSignedIn.value) {
                cloudCatalog.recordConsent().onFailure { err ->
                    Log.w(TAG, "Consent cloud sync failed: ${err.message}")
                }
            }
            _snackbarMessage.value = "Privacy & data consent recorded."
        }
    }

    fun deleteAccount(onComplete: () -> Unit) {
        viewModelScope.launch {
            if (_isCloudSignedIn.value) {
                val cloudResult = cloudSync.deleteCloudAccount()
                if (cloudResult.isFailure) {
                    _snackbarMessage.value = cloudResult.exceptionOrNull()?.message
                        ?: "Could not delete cloud account. Please try again."
                    return@launch
                }
            }
            syncingUid = null
            lastSyncedUid = null
            repository.deleteAccount()
            _isCloudSignedIn.value = false
            _currentCloudUid.value = ""
            _currentRole.value = AppRole.CONSUMER
            _snackbarMessage.value = "Account and personal data deleted."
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

    fun setTouristMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setTouristMode(enabled)
            if (_isCloudSignedIn.value) {
                cloudCatalog.updateTouristModePreference(enabled)
            }
            val lang = activeLanguage()
            _snackbarMessage.value = trLang(
                lang,
                en = if (enabled) "Tourist Guide mode enabled." else "Tourist Guide mode disabled.",
                pt = if (enabled) "Modo Turista activado." else "Modo Turista desactivado.",
                fr = if (enabled) "Mode Guide Touristique activé." else "Mode Guide Touristique désactivé."
            )
        }
    }

    fun recordRestaurantView(restaurantId: Long) {
        viewModelScope.launch {
            val rest = restaurants.value.find { it.id == restaurantId }
            val currentCsv = rest?.peakHoursCsv.orEmpty()
            val updatedCsv = RankingEngine.recordPeakSlot(currentCsv, RankingEngine.currentHourOfDay())
            repository.recordRestaurantView(restaurantId, currentCsv)
            if (_isCloudSignedIn.value) {
                cloudCatalog.adjustRestaurantEngagement(
                    numericId = restaurantId,
                    viewIncrement = true,
                    peakHoursCsv = updatedCsv
                )
            }
        }
    }

    fun toggleRestaurantLike(restaurantId: Long) {
        val current = _likedRestaurantIds.value.toMutableSet()
        val nowLiked = if (restaurantId in current) {
            current.remove(restaurantId)
            false
        } else {
            current.add(restaurantId)
            true
        }
        _likedRestaurantIds.value = current
        viewModelScope.launch {
            repository.adjustRestaurantLikes(restaurantId, nowLiked)
            if (_isCloudSignedIn.value) {
                cloudCatalog.adjustRestaurantEngagement(numericId = restaurantId, likeDelta = if (nowLiked) 1 else -1)
            }
        }
    }

    fun shareRestaurant(restaurant: RestaurantEntity) {
        viewModelScope.launch {
            repository.incrementRestaurantShares(restaurant.id)
            if (_isCloudSignedIn.value) {
                cloudCatalog.adjustRestaurantEngagement(numericId = restaurant.id, shareIncrement = true)
            }
            val lang = activeLanguage()
            _snackbarMessage.value = trLang(
                lang,
                en = "Thanks for sharing ${restaurant.name}!",
                pt = "Obrigado por partilhar ${restaurant.name}!",
                fr = "Merci d'avoir partagé ${restaurant.name} !"
            )
        }
    }

    fun toggleDishLike(dishId: Long) {
        val current = _likedDishIds.value.toMutableSet()
        val nowLiked = if (dishId in current) {
            current.remove(dishId)
            false
        } else {
            current.add(dishId)
            true
        }
        _likedDishIds.value = current
        viewModelScope.launch {
            repository.adjustMenuItemLikes(dishId, nowLiked)
            if (_isCloudSignedIn.value) {
                cloudCatalog.adjustMenuItemEngagement(numericId = dishId, likeDelta = if (nowLiked) 1 else -1)
            }
        }
    }

    fun toggleDishRecommend(dishId: Long) {
        val current = _recommendedDishIds.value.toMutableSet()
        val nowRecommended = if (dishId in current) {
            current.remove(dishId)
            false
        } else {
            current.add(dishId)
            true
        }
        _recommendedDishIds.value = current
        viewModelScope.launch {
            repository.adjustMenuItemRecommendations(dishId, nowRecommended)
            if (_isCloudSignedIn.value) {
                cloudCatalog.adjustMenuItemEngagement(numericId = dishId, recommendDelta = if (nowRecommended) 1 else -1)
            }
        }
    }

    fun shareDish(dish: MenuItemEntity) {
        viewModelScope.launch {
            repository.incrementMenuItemShares(dish.id)
            if (_isCloudSignedIn.value) {
                cloudCatalog.adjustMenuItemEngagement(numericId = dish.id, shareIncrement = true)
            }
            val lang = activeLanguage()
            _snackbarMessage.value = trLang(
                lang,
                en = "Shared ${dish.name}!",
                pt = "Partilhou ${dish.name}!",
                fr = "${dish.name} partagé !"
            )
        }
    }

    fun submitDishReview(
        dish: MenuItemEntity,
        rating: Int,
        comment: String,
        recommended: Boolean,
        bestTimeSlot: String
    ) {
        viewModelScope.launch {
            val author = userProfile.value.fullName.ifBlank { "Cliente Verificado" }
            val review = DishReviewEntity(
                dishId = dish.id,
                restaurantId = dish.restaurantId,
                authorName = author,
                rating = rating.coerceIn(1, 5),
                comment = comment.trim(),
                recommended = recommended,
                bestTimeSlot = bestTimeSlot
            )
            repository.submitDishReview(review)
            if (_isCloudSignedIn.value) {
                cloudCatalog.createDishReview(review)
            }
            val lang = activeLanguage()
            _snackbarMessage.value = trLang(
                lang,
                en = "Dish review published!",
                pt = "Avaliação do prato publicada!",
                fr = "Avis sur le plat publié !"
            )
        }
    }

    fun submitPartnerContractAndDocuments(
        restaurant: RestaurantEntity,
        contractVersion: String = PARTNER_CONTRACT_VERSION,
        submittedDocsJson: String,
        onComplete: (Result<Unit>) -> Unit = {}
    ) {
        if (!canAccessBusinessPortal()) {
            onComplete(Result.failure(SecurityException("Business account required.")))
            return
        }
        viewModelScope.launch {
            val nowMs = System.currentTimeMillis()
            val updated = restaurant.copy(
                contractAccepted = true,
                contractVersion = contractVersion,
                contractAcceptedAtMs = nowMs,
                submittedDocsJson = submittedDocsJson,
                documentsStatus = DocumentsReviewStatus.PENDING_REVIEW.name
            )
            repository.updateRestaurant(updated)
            val result = if (_isCloudSignedIn.value) {
                cloudCatalog.submitPartnerContractAndDocs(
                    numericId = restaurant.id,
                    contractVersion = contractVersion,
                    contractAcceptedAtMs = nowMs,
                    submittedDocsJson = submittedDocsJson
                )
            } else {
                Result.success(Unit)
            }
            result.onSuccess {
                val lang = activeLanguage()
                _snackbarMessage.value = trLang(
                    lang,
                    en = "Contract acknowledged & documents submitted for review!",
                    pt = "Contrato aceite e documentos submetidos para revisão!",
                    fr = "Contrat accepté et documents soumis pour vérification !"
                )
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Failed to submit compliance documents."
            }
            onComplete(result)
        }
    }

    fun requestPayout(
        restaurant: RestaurantEntity,
        amountKz: Int,
        method: PayoutMethod,
        accountHint: String,
        notes: String,
        availableBalanceKz: Int,
        onComplete: (Result<String>) -> Unit = {}
    ) {
        if (!canAccessBusinessPortal()) {
            onComplete(Result.failure(SecurityException("Business account required.")))
            return
        }
        val lang = activeLanguage()
        val activeCurrency = com.example.util.CurrencyCode.fromRaw(userProfile.value.currency)
        if (amountKz <= 0 || amountKz > availableBalanceKz) {
            val formattedAvail = com.example.util.formatCurrencyAmount(availableBalanceKz, activeCurrency)
            val msg = trLang(
                lang,
                en = "Enter an amount within your available balance ($formattedAvail).",
                pt = "Indique um valor dentro do seu saldo disponível ($formattedAvail).",
                fr = "Saisissez un montant dans votre solde disponible ($formattedAvail)."
            )
            _snackbarMessage.value = msg
            onComplete(Result.failure(IllegalArgumentException(msg)))
            return
        }
        if (accountHint.trim().length < 6) {
            val msg = trLang(
                lang,
                en = "Provide a valid SA EFT account, NIB, IBAN, M-Pesa, or e-Mola number.",
                pt = "Indique uma conta EFT, NIB, IBAN, M-Pesa ou e-Mola válida.",
                fr = "Indiquez un compte EFT, NIB, IBAN, M-Pesa ou e-Mola valide."
            )
            _snackbarMessage.value = msg
            onComplete(Result.failure(IllegalArgumentException(msg)))
            return
        }
        viewModelScope.launch {
            // Authoritative server-side balance & overdraft check when backend is configured
            if (backendApi.isBackendConfigured) {
                val idemKey = "po_${restaurant.id}_${amountKz}_${System.currentTimeMillis() / 10000}"
                val serverCheck = backendApi.requestServerVerifiedPayout(
                    restaurantId = restaurant.id,
                    restaurantName = restaurant.name,
                    amountKz = amountKz,
                    method = method,
                    accountHint = accountHint,
                    notes = notes,
                    idempotencyKey = idemKey
                )
                if (serverCheck.isFailure) {
                    val err = serverCheck.exceptionOrNull()
                        ?: IllegalStateException("Server rejected payout request.")
                    _snackbarMessage.value = err.message ?: "Could not verify payout balance on server."
                    onComplete(Result.failure(err))
                    return@launch
                }
            }
            val res = cloudCatalog.createPayoutRequest(restaurant, amountKz, method, accountHint, notes)
            res.onSuccess {
                _snackbarMessage.value = trLang(
                    lang,
                    en = "Payout request sent to PITAQUI Admin!",
                    pt = "Pedido de pagamento enviado à Administração PITAQUI!",
                    fr = "Demande de versement envoyée à l'administration PITAQUI !"
                )
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Could not submit payout request."
            }
            onComplete(res)
        }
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

    fun updateCloudReservationStatus(
        reservationId: String,
        code: String,
        newStatus: ReservationStatus,
        proposedTime: String? = null
    ) {
        viewModelScope.launch {
            cloudSync.updateCloudReservationStatus(reservationId, newStatus, proposedTime)
                .onSuccess {
                    _snackbarMessage.value = "Booking $code updated to ${newStatus.label}."
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Failed to update booking."
                }
        }
    }

    // --- Cart & Real-Time Food Ordering ---
    fun addToCart(restaurantId: Long, dish: MenuItemEntity) {
        val currentRest = _cartRestaurantId.value
        val currentMap = if (currentRest == restaurantId) {
            _cartItems.value.toMutableMap()
        } else {
            _cartRestaurantId.value = restaurantId
            mutableMapOf()
        }
        val existing = currentMap[dish.id]
        currentMap[dish.id] = CartItem(dish = dish, quantity = (existing?.quantity ?: 0) + 1)
        _cartItems.value = currentMap
    }

    fun removeFromCart(dishId: Long) {
        val currentMap = _cartItems.value.toMutableMap()
        val existing = currentMap[dishId] ?: return
        if (existing.quantity <= 1) {
            currentMap.remove(dishId)
        } else {
            currentMap[dishId] = existing.copy(quantity = existing.quantity - 1)
        }
        _cartItems.value = currentMap
        if (currentMap.isEmpty()) {
            _cartRestaurantId.value = null
        }
    }

    fun clearCart() {
        _cartItems.value = emptyMap()
        _cartRestaurantId.value = null
    }

    fun placeOrder(
        restaurant: RestaurantEntity,
        customerName: String,
        customerPhone: String,
        fulfillmentType: FulfillmentType,
        deliveryAddress: String,
        deliveryCoords: DeviceCoordinates?,
        paymentMethod: PaymentMethod,
        paymentReference: String,
        notes: String,
        onResult: (Result<FoodOrder>) -> Unit
    ) {
        viewModelScope.launch {
            val items = _cartItems.value.values.toList()
            val totals = computeOrderTotals(items, fulfillmentType, restaurant.deliveryFeeKz)
            if (totals.itemCount <= 0) {
                val err = Result.failure<FoodOrder>(IllegalStateException("Add at least one item to your cart."))
                _snackbarMessage.value = err.exceptionOrNull()?.message
                onResult(err)
                return@launch
            }
            if (restaurant.minOrderKz > 0 && totals.subtotalKz < restaurant.minOrderKz) {
                val cur = com.example.util.CurrencyCode.fromRaw(userProfile.value.currency)
                val formattedMin = com.example.util.formatCurrencyAmount(restaurant.minOrderKz, cur)
                val err = Result.failure<FoodOrder>(IllegalStateException("Minimum order for ${restaurant.name} is $formattedMin."))
                _snackbarMessage.value = err.exceptionOrNull()?.message
                onResult(err)
                return@launch
            }
            val distKm = if (deliveryCoords != null && (restaurant.latitude != 0.0 || restaurant.longitude != 0.0)) {
                calculateDistanceKm(restaurant.latitude, restaurant.longitude, deliveryCoords.latitude, deliveryCoords.longitude)
            } else {
                restaurant.distanceKm.takeIf { it > 0.0 }
            }
            val eta = estimateEtaMinutes(
                distanceKm = if (fulfillmentType == FulfillmentType.DELIVERY) distKm else null,
                basePrepMinutes = restaurant.etaMinutes.coerceAtLeast(10)
            )
            var resolvedPaymentRef = paymentReference.trim()
            var pendingRedirectUrl = ""
            if (backendApi.isBackendConfigured && paymentMethod in setOf(
                    PaymentMethod.CARD,
                    PaymentMethod.PAYFAST,
                    PaymentMethod.OZOW,
                    PaymentMethod.MPESA,
                    PaymentMethod.EMOLA,
                    PaymentMethod.MULTICAIXA_EXPRESS
                )
            ) {
                val tempOrderId = "ord_${restaurant.id}_${System.currentTimeMillis()}"
                val activeCur = com.example.util.CurrencyCode.fromRaw(userProfile.value.currency)
                val gatewayResult: Result<Pair<String, String>> = when (paymentMethod) {
                    PaymentMethod.CARD -> backendApi.createStripePaymentIntent(
                        orderId = tempOrderId,
                        restaurantId = restaurant.id,
                        restaurantOwnerUid = restaurant.ownerUid,
                        amountKz = totals.totalKz,
                        currency = activeCur.name.lowercase()
                    ).map { it.paymentIntentId to "" }
                    PaymentMethod.PAYFAST -> backendApi.initiatePayFast(
                        orderId = tempOrderId,
                        restaurantId = restaurant.id,
                        restaurantOwnerUid = restaurant.ownerUid,
                        amountKz = totals.totalKz,
                        itemName = "PITAQUI — ${restaurant.name}"
                    ).map { it.paymentReference to it.redirectUrl }
                    PaymentMethod.OZOW -> backendApi.initiateOzow(
                        orderId = tempOrderId,
                        restaurantId = restaurant.id,
                        restaurantOwnerUid = restaurant.ownerUid,
                        amountKz = totals.totalKz
                    ).map { it.paymentReference to it.redirectUrl }
                    PaymentMethod.MPESA -> backendApi.initiateMpesa(
                        orderId = tempOrderId,
                        restaurantId = restaurant.id,
                        restaurantOwnerUid = restaurant.ownerUid,
                        amountKz = totals.totalKz,
                        customerPhone = customerPhone
                    ).map { it.paymentReference to it.redirectUrl }
                    PaymentMethod.EMOLA -> backendApi.initiateEmola(
                        orderId = tempOrderId,
                        restaurantId = restaurant.id,
                        restaurantOwnerUid = restaurant.ownerUid,
                        amountKz = totals.totalKz,
                        customerPhone = customerPhone
                    ).map { it.paymentReference to it.redirectUrl }
                    PaymentMethod.MULTICAIXA_EXPRESS -> backendApi.initiateMulticaixaExpress(
                        orderId = tempOrderId,
                        restaurantId = restaurant.id,
                        restaurantOwnerUid = restaurant.ownerUid,
                        amountKz = totals.totalKz,
                        customerPhone = customerPhone
                    ).map { it.paymentReference to "" }
                    else -> Result.success(resolvedPaymentRef to "")
                }
                if (gatewayResult.isFailure) {
                    val err = gatewayResult.exceptionOrNull()
                        ?: IllegalStateException("Payment gateway failed.")
                    _snackbarMessage.value = err.message ?: "Live payment initiation failed."
                    onResult(Result.failure(err))
                    return@launch
                }
                val (ref, url) = gatewayResult.getOrDefault(resolvedPaymentRef to "")
                resolvedPaymentRef = ref
                pendingRedirectUrl = url
            }
            val result = cloudOrders.createOrder(
                restaurantId = restaurant.id,
                restaurantOwnerUid = restaurant.ownerUid,
                restaurantName = restaurant.name,
                restaurantLat = restaurant.latitude.takeIf { it != 0.0 },
                restaurantLng = restaurant.longitude.takeIf { it != 0.0 },
                customerName = customerName,
                customerPhone = customerPhone,
                fulfillmentType = fulfillmentType,
                deliveryAddress = deliveryAddress,
                deliveryLat = deliveryCoords?.latitude ?: _deviceCoordinates.value?.latitude,
                deliveryLng = deliveryCoords?.longitude ?: _deviceCoordinates.value?.longitude,
                itemsSummary = buildItemsSummary(items),
                itemCount = totals.itemCount,
                subtotalKz = totals.subtotalKz,
                deliveryFeeKz = totals.deliveryFeeKz,
                paymentMethod = paymentMethod,
                paymentReference = resolvedPaymentRef,
                etaMinutes = eta,
                notes = notes
            )
            result.onSuccess { order ->
                clearCart()
                if (pendingRedirectUrl.startsWith("https://")) {
                    _pendingCheckoutUrls.value = _pendingCheckoutUrls.value + (order.id to pendingRedirectUrl)
                }
                _snackbarMessage.value = if (pendingRedirectUrl.startsWith("https://")) {
                    "Order ${order.orderCode} created — tap Complete Payment Now to finish checkout."
                } else {
                    "Order ${order.orderCode} sent in real time!"
                }
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Sign in with Google to place live orders."
            }
            onResult(result)
        }
    }

    fun observeOrderLive(orderId: String) = cloudOrders.observeOrder(orderId)

    fun submitPaymentReference(orderId: String, reference: String) {
        viewModelScope.launch {
            cloudOrders.submitPaymentReference(orderId, reference)
                .onSuccess {
                    _snackbarMessage.value = "Payment reference sent! Waiting for restaurant confirmation."
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Could not submit payment reference."
                }
        }
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            cloudOrders.cancelCustomerOrder(orderId)
                .onSuccess { _snackbarMessage.value = "Order cancelled." }
                .onFailure { err -> _snackbarMessage.value = err.message ?: "Order could not be cancelled." }
        }
    }

    fun advanceOrderStatus(order: FoodOrder, nextStatus: OrderStatus, etaMinutes: Int? = null) {
        if (!canAccessBusinessPortal()) return
        viewModelScope.launch {
            cloudOrders.updateOrderStatus(order.id, nextStatus, etaMinutes)
                .onSuccess {
                    _snackbarMessage.value = "${order.orderCode}: ${nextStatus.label}"
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Failed to update order status."
                }
        }
    }

    fun confirmOrderPayment(order: FoodOrder, status: PaymentStatus = PaymentStatus.PAID) {
        if (!canAccessBusinessPortal()) return
        viewModelScope.launch {
            cloudOrders.updatePaymentStatus(order.id, status)
                .onSuccess {
                    _snackbarMessage.value = "Payment for ${order.orderCode}: ${status.label}."
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Failed to update payment status."
                }
        }
    }

    fun updateCourierDispatch(
        order: FoodOrder,
        courierName: String,
        courierPhone: String,
        etaMinutes: Int,
        courierCoords: DeviceCoordinates?,
        markOutForDelivery: Boolean
    ) {
        if (!canAccessBusinessPortal()) return
        viewModelScope.launch {
            cloudOrders.updateCourierDispatch(
                orderId = order.id,
                courierName = courierName,
                courierPhone = courierPhone,
                etaMinutes = etaMinutes,
                courierLat = courierCoords?.latitude,
                courierLng = courierCoords?.longitude,
                markOutForDelivery = markOutForDelivery
            ).onSuccess {
                _snackbarMessage.value = if (courierCoords != null) {
                    "Live GPS & courier updated for ${order.orderCode}!"
                } else {
                    "Courier dispatch updated for ${order.orderCode}."
                }
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Failed to update courier location."
            }
        }
    }

    fun updateStorefront(restaurant: RestaurantEntity) {
        if (!canAccessBusinessPortal()) return
        viewModelScope.launch {
            if (_isCloudSignedIn.value) {
                cloudCatalog.updateStorefront(restaurant)
                    .onSuccess {
                        repository.updateRestaurant(restaurant)
                        _snackbarMessage.value = "Storefront published live!"
                    }
                    .onFailure { err ->
                        _snackbarMessage.value = err.message ?: "Failed to publish storefront."
                    }
            } else {
                repository.updateRestaurant(restaurant)
                _snackbarMessage.value = "Storefront saved locally."
            }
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

    fun setAiMode(mode: AiAssistantMode) {
        _aiError.value = null
        _aiMode.value = mode
    }

    private fun currentLangCode(): String = userProfile.value.language.ifBlank { "en" }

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
                    promotions = promotions.value,
                    languageCode = currentLangCode()
                )
                _aiMessages.value = _aiMessages.value + response
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini AI request timed out", e)
                _aiError.value = "Gemini request timed out. Please check your connection and try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini AI request failed", e)
                _aiError.value = e.localizedMessage ?: "Could not get a response from Gemini."
            } finally {
                _aiLoading.value = false
            }
        }
    }

    fun askAiWithGoogleMaps(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        _aiError.value = null
        _aiMapsMessages.value = _aiMapsMessages.value + AiMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = trimmed
        )
        viewModelScope.launch {
            _aiLoading.value = true
            try {
                val market = com.example.util.MarketRegion.fromCurrency(
                    com.example.util.CurrencyCode.fromRaw(userProfile.value.currency)
                )
                val coords = fetchCurrentCoordinates(getApplication())
                    ?: DeviceCoordinates(latitude = market.defaultLat, longitude = market.defaultLng)
                val response = aiRepository.askWithGoogleMaps(
                    query = trimmed,
                    latitude = coords.latitude,
                    longitude = coords.longitude,
                    languageCode = currentLangCode()
                )
                _aiMapsMessages.value = _aiMapsMessages.value + response
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Google Maps grounding request timed out", e)
                _aiError.value = "Google Maps lookup timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Google Maps grounding failed", e)
                _aiError.value = e.localizedMessage ?: "Could not query Google Maps grounding."
            } finally {
                _aiLoading.value = false
            }
        }
    }

    fun pickAndAnalyzeDocument(uri: Uri) {
        _aiError.value = null
        viewModelScope.launch {
            _aiLoading.value = true
            try {
                val loaded = withContext(Dispatchers.IO) {
                    DocumentExtractor.loadFromUri(getApplication(), uri).getOrThrow()
                }
                _loadedDocument.value = loaded
                _documentAnalysis.value = null
                _aiDocMessages.value = emptyList()
                val analysis = aiRepository.analyzeDocument(
                    document = loaded,
                    languageCode = currentLangCode()
                )
                _documentAnalysis.value = analysis
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Document analysis timed out", e)
                _aiError.value = "Document analysis timed out. Please try a smaller file or retry."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Document analysis failed", e)
                _aiError.value = e.localizedMessage ?: "Could not analyze the selected file."
            } finally {
                _aiLoading.value = false
            }
        }
    }

    fun askAboutCurrentDocument(question: String) {
        val doc = _loadedDocument.value ?: return
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        _aiError.value = null
        _aiDocMessages.value = _aiDocMessages.value + AiMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = trimmed
        )
        viewModelScope.launch {
            _aiLoading.value = true
            try {
                val answer = aiRepository.askAboutDocument(
                    document = doc,
                    question = trimmed,
                    languageCode = currentLangCode()
                )
                _aiDocMessages.value = _aiDocMessages.value + answer
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Document Q&A timed out", e)
                _aiError.value = "Document question timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Document Q&A failed", e)
                _aiError.value = e.localizedMessage ?: "Could not answer that question from the file."
            } finally {
                _aiLoading.value = false
            }
        }
    }

    fun clearCurrentDocument() {
        _loadedDocument.value = null
        _documentAnalysis.value = null
        _aiDocMessages.value = emptyList()
        _aiError.value = null
    }

    // Business Portal Operations (RBAC-checked)
    fun addMenuItem(item: MenuItemEntity) {
        if (!canAccessBusinessPortal()) return
        viewModelScope.launch {
            var enrichedItem = item
            val photoUri = _selectedDishPhotoUri.value
            if (photoUri != null && backendApi.isBackendConfigured && _isCloudSignedIn.value) {
                val app = getApplication<Application>()
                val mime = app.contentResolver.getType(photoUri)?.lowercase() ?: "image/jpeg"
                val safeName = "dish_${item.restaurantId}_${System.currentTimeMillis()}.${when (mime) { "image/png" -> "png"; "image/webp" -> "webp"; else -> "jpg" }}"
                backendApi.uploadMediaPhoto(
                    context = app,
                    uri = photoUri,
                    restaurantId = item.restaurantId,
                    fileName = safeName,
                    mimeType = mime
                ).onSuccess { cloudUrl ->
                    enrichedItem = enrichedItem.copy(imageKey = cloudUrl)
                }.onFailure { err ->
                    Log.w(TAG, "Dish photo upload failed: ${err.message}")
                    _snackbarMessage.value = "Photo upload failed (${err.message}); publishing with default image."
                }
            }
            if (_isCloudSignedIn.value) {
                cloudCatalog.createMenuItem(enrichedItem)
                    .onSuccess { numId ->
                        repository.addMenuItem(enrichedItem.copy(id = numId))
                        _selectedDishPhotoUri.value = null
                        _snackbarMessage.value = if (enrichedItem.isDailyDish) "Prato do Dia publicado na nuvem!" else "Prato publicado no catálogo global!"
                    }
                    .onFailure { err ->
                        _snackbarMessage.value = err.message ?: "Não foi possível publicar o prato na nuvem."
                    }
            } else {
                repository.addMenuItem(enrichedItem)
                _selectedDishPhotoUri.value = null
                _snackbarMessage.value = if (enrichedItem.isDailyDish) "Prato do Dia guardado localmente!" else "Prato adicionado ao menu local!"
            }
        }
    }

    fun updateMenuItem(item: MenuItemEntity) {
        if (!canAccessBusinessPortal()) return
        viewModelScope.launch {
            repository.updateMenuItem(item)
            if (_isCloudSignedIn.value) {
                cloudCatalog.updateMenuItem(item).onFailure { err ->
                    Log.w(TAG, "Menu item cloud update failed: ${err.message}")
                }
            }
        }
    }

    fun deleteMenuItem(item: MenuItemEntity) {
        if (!canAccessBusinessPortal()) return
        viewModelScope.launch {
            if (_isCloudSignedIn.value) {
                cloudCatalog.deleteMenuItem(item.id)
                    .onFailure { err ->
                        _snackbarMessage.value = err.message ?: "Erro ao remover prato da nuvem."
                        return@launch
                    }
            }
            repository.deleteMenuItem(item)
            _snackbarMessage.value = "Prato removido."
        }
    }

    fun addPromotion(promo: PromotionEntity) {
        if (!canAccessBusinessPortal()) return
        viewModelScope.launch {
            if (_isCloudSignedIn.value) {
                cloudCatalog.createPromotion(promo)
                    .onSuccess { numId ->
                        repository.addPromotion(promo.copy(id = numId))
                        _snackbarMessage.value = "Promoção publicada no catálogo global!"
                    }
                    .onFailure { err ->
                        _snackbarMessage.value = err.message ?: "Não foi possível publicar a promoção."
                    }
            } else {
                repository.addPromotion(promo)
                _snackbarMessage.value = "Promoção guardada localmente!"
            }
        }
    }

    fun registerRestaurant(restaurant: RestaurantEntity) {
        if (!canAccessBusinessPortal()) return
        viewModelScope.launch {
            if (_isCloudSignedIn.value) {
                cloudCatalog.createRestaurant(restaurant)
                    .onSuccess { numId ->
                        repository.registerRestaurant(restaurant.copy(id = numId))
                        _snackbarMessage.value = "Restaurante submetido na nuvem para aprovação do Super Admin."
                    }
                    .onFailure { err ->
                        _snackbarMessage.value = err.message ?: "Não foi possível submeter o restaurante na nuvem."
                    }
            } else {
                repository.registerRestaurant(restaurant)
                _snackbarMessage.value = "Restaurante guardado localmente para aprovação."
            }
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

    fun updateUserRole(targetUid: String, newRole: AppRole) {
        if (!canAccessAdminDashboard()) return
        viewModelScope.launch {
            cloudCatalog.updateUserRole(targetUid, newRole)
                .onSuccess {
                    cloudSync.logAdminAction(_activeAdminRole.value.label, "Alterar papel para ${newRole.name}", targetUid)
                    _snackbarMessage.value = "Role updated to ${newRole.label}."
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Failed to update user role."
                }
        }
    }

    fun approveRestaurant(restaurant: RestaurantEntity) {
        if (!canAccessAdminDashboard()) return
        val lang = activeLanguage()
        if (!isStorefrontComplianceReady(restaurant)) {
            _snackbarMessage.value = trLang(
                lang,
                en = "Cannot publish until partner contract is accepted and all required documents are uploaded.",
                pt = "Não é possível publicar sem contrato aceite e todos os documentos obrigatórios enviados.",
                fr = "Publication impossible sans contrat accepté et tous les documents requis soumis."
            )
            return
        }
        viewModelScope.launch {
            if (_isCloudSignedIn.value) {
                cloudCatalog.adminReviewRestaurantContract(
                    numericId = restaurant.id,
                    approveAndPublish = true,
                    documentsStatus = DocumentsReviewStatus.VERIFIED.name,
                    adminNote = "Verified and published by Admin."
                ).onFailure { err ->
                    Log.w(TAG, "Cloud approve failed: ${err.message}")
                }
            }
            repository.approveRestaurant(
                restaurant.copy(documentsStatus = DocumentsReviewStatus.VERIFIED.name),
                _activeAdminRole.value.label
            )
            cloudSync.logAdminAction(_activeAdminRole.value.label, "Aprovar contrato e restaurante", restaurant.name)
            _snackbarMessage.value = "${restaurant.name} aprovado e publicado!"
        }
    }

    fun requestRestaurantChanges(restaurant: RestaurantEntity, note: String) {
        if (!canAccessAdminDashboard()) return
        viewModelScope.launch {
            val cleanNote = note.trim().ifBlank { "Please re-upload clearer compliance documents." }
            if (_isCloudSignedIn.value) {
                cloudCatalog.adminReviewRestaurantContract(
                    numericId = restaurant.id,
                    approveAndPublish = false,
                    documentsStatus = DocumentsReviewStatus.CHANGES_REQUESTED.name,
                    adminNote = cleanNote
                ).onFailure { err ->
                    Log.w(TAG, "Cloud request changes failed: ${err.message}")
                }
            }
            repository.updateRestaurant(
                restaurant.copy(
                    documentsStatus = DocumentsReviewStatus.CHANGES_REQUESTED.name,
                    adminReviewNote = cleanNote
                )
            )
            cloudSync.logAdminAction(_activeAdminRole.value.label, "Solicitar alterações nos documentos", restaurant.name)
            _snackbarMessage.value = trLang(
                activeLanguage(),
                en = "Changes requested from ${restaurant.name}.",
                pt = "Alterações solicitadas a ${restaurant.name}.",
                fr = "Modifications demandées à ${restaurant.name}."
            )
        }
    }

    fun adminUpdatePayout(
        payout: PayoutRequest,
        newStatus: PayoutStatus,
        payoutReference: String,
        adminNote: String
    ) {
        if (!canAccessAdminDashboard()) return
        viewModelScope.launch {
            cloudCatalog.adminUpdatePayoutStatus(payout.id, newStatus, payoutReference, adminNote)
                .onSuccess {
                    cloudSync.logAdminAction(
                        _activeAdminRole.value.label,
                        "Payout ${newStatus.name} (${com.example.util.formatCurrencyAmount(payout.amountKz, com.example.util.CurrencyCode.fromRaw(userProfile.value.currency))})",
                        payout.restaurantName
                    )
                    _snackbarMessage.value = trLang(
                        activeLanguage(),
                        en = "Payout updated to ${newStatus.labelEn}.",
                        pt = "Pagamento actualizado para ${newStatus.labelPt}.",
                        fr = "Versement mis à jour : ${newStatus.labelFr}."
                    )
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Failed to update payout."
                }
        }
    }

    fun toggleSuspendRestaurant(restaurant: RestaurantEntity) {
        if (!canAccessAdminDashboard()) return
        viewModelScope.launch {
            val nextSuspended = !restaurant.isSuspended
            if (_isCloudSignedIn.value) {
                cloudCatalog.toggleSuspendRestaurant(restaurant.id, nextSuspended).onFailure { err ->
                    Log.w(TAG, "Cloud suspend toggle failed: ${err.message}")
                }
            }
            repository.toggleSuspendRestaurant(restaurant, _activeAdminRole.value.label)
            cloudSync.logAdminAction(
                _activeAdminRole.value.label,
                if (nextSuspended) "Suspender restaurante" else "Reactivar restaurante",
                restaurant.name
            )
            _snackbarMessage.value = if (nextSuspended) "Restaurante suspenso." else "Restaurante reactivado."
        }
    }

    fun toggleFlagReview(review: ReviewEntity) {
        if (!canAccessAdminDashboard()) return
        viewModelScope.launch {
            val nextFlagged = !review.flagged
            repository.toggleFlagReview(review, _activeAdminRole.value.label)
            if (_isCloudSignedIn.value) {
                cloudCatalog.updateReviewFlag(review.id, nextFlagged).onFailure { err ->
                    Log.w(TAG, "Cloud review flag update failed: ${err.message}")
                }
            }
            cloudSync.logAdminAction(_activeAdminRole.value.label, "Moderar avaliação", review.authorName)
            _snackbarMessage.value = if (nextFlagged) "Review hidden in real time." else "Review restored in real time."
        }
    }

    fun updateSubscriptionConfig(config: SubscriptionConfigEntity) {
        if (!canAccessAdminDashboard()) return
        viewModelScope.launch {
            repository.updateSubscriptionConfig(config, _activeAdminRole.value.label)
            if (_isCloudSignedIn.value) {
                cloudSync.upsertSubscriptionConfig(config).onFailure { err ->
                    Log.w(TAG, "Cloud subscription config sync failed: ${err.message}")
                    _snackbarMessage.value = "Plan saved locally; cloud sync failed: ${err.message}"
                    return@launch
                }
            }
            cloudSync.logAdminAction(_activeAdminRole.value.label, "Actualizar plano", config.displayName)
            _snackbarMessage.value = "Plano ${config.displayName} actualizado em tempo real."
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch { repository.markAllNotificationsRead() }
    }

    fun markNotificationRead(id: Long) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }
}
