package com.anfaro.courier.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anfaro.courier.core.data.repository.CustomerRepository
import com.anfaro.courier.core.data.repository.SessionRepository
import com.anfaro.courier.core.data.repository.SettingsRepository
import com.anfaro.courier.core.data.repository.SyncRepository
import com.anfaro.courier.core.database.entity.IncomingEntity
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.anfaro.courier.core.data.repository.SyncUiState
import com.anfaro.courier.core.database.entity.OutboxMutationEntity
import com.anfaro.courier.core.database.entity.ProfileEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private data class ProfileFormState(
    val name: String = "",
    val rate: String = "1500",
    val targetSystem: Boolean = true,
    val getGeocode: Boolean = true,
    val isSaving: Boolean = false,
    val error: String? = null,
)

private data class SyncInfo(
    val pendingCount: Int = 0,
    val pendingByType: List<com.anfaro.courier.core.database.dao.PendingTypeCount> = emptyList(),
    /** Human-readable label per pending mutation (customer · date · …). */
    val pendingLabels: List<String> = emptyList(),
    /** Human-readable label per issue mutation, keyed by outbox item id. */
    val issueLabels: Map<String, String> = emptyMap(),
    val issueCount: Int = 0,
    val issues: List<OutboxMutationEntity> = emptyList(),
)

private data class SyncMeta(
    val cursor: Long? = null,
    val lastSyncAt: Long? = null,
    val state: SyncUiState = SyncUiState(),
)

data class SettingsUiState(
    val profile: ProfileEntity? = null,
    val email: String = "",
    val role: String = "",
    val name: String = "",
    val rate: String = "1500",
    val targetSystem: Boolean = true,
    val getGeocode: Boolean = true,
    val isSaving: Boolean = false,
    val formError: String? = null,
    val pendingCount: Int = 0,
    val pendingByType: List<com.anfaro.courier.core.database.dao.PendingTypeCount> = emptyList(),
    val issueCount: Int = 0,
    val issues: List<OutboxMutationEntity> = emptyList(),
    val cursor: Long? = null,
    val lastSyncAt: Long? = null,
    val syncState: SyncUiState = SyncUiState(),
    val serverBaseUrl: String = "",
    val connectionTesting: Boolean = false,
    val connectionResult: com.anfaro.courier.core.network.ConnectionTestResult? = null,
    val message: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val syncRepository: SyncRepository,
    customerRepository: CustomerRepository,
    sessionRepository: SessionRepository,
) : ViewModel() {

    private data class ItemLabels(
        val pending: List<String>,
        val issues: Map<String, String>,
    )

    /** Resolved labels so pending/issue rows identify their entity. */
    private val itemLabels = combine(
        syncRepository.pendingMutations,
        syncRepository.issues,
        customerRepository.observeCustomersIncludingSystem(),
        sessionRepository.observeSessions(),
        sessionRepository.observeAllIncomings(),
    ) { pending, issues, customers, sessions, incomings ->
        val names = customers.associate { it.id to it.name }
        val dates = sessions.associate { it.id to it.date }
        val incomingById = incomings.associateBy { it.id }
        ItemLabels(
            pending = pending.map { resolveMutationLabel(it, names, dates, incomingById) },
            issues = issues.associate { it.id to resolveMutationLabel(it, names, dates, incomingById) },
        )
    }
    private val _connectionTest = MutableStateFlow<Pair<Boolean, com.anfaro.courier.core.network.ConnectionTestResult?>>(false to null)
    private val _formState = MutableStateFlow<ProfileFormState?>(null)
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val profileAndForm = combine(
        settingsRepository.observeProfile(),
        _formState,
    ) { profile, form -> profile to form }

    private val syncInfo = combine(
        syncRepository.pendingCount,
        syncRepository.issueCount,
        syncRepository.issues,
    ) { pending, issueCount, issues ->
        SyncInfo(pendingCount = pending, issueCount = issueCount, issues = issues)
    }

    private val syncMeta = combine(
        syncRepository.cursor,
        syncRepository.lastSyncAt,
        syncRepository.state,
    ) { cursor, lastSyncAt, state ->
        SyncMeta(cursor = cursor, lastSyncAt = lastSyncAt, state = state)
    }

    @Suppress("UNCHECKED_CAST")
    val uiState: StateFlow<SettingsUiState> = combine(
        profileAndForm,
        syncInfo,
        syncMeta,
        _message,
        syncRepository.pendingByType,
        _connectionTest,
        itemLabels,
    ) { values ->
        val (profile, form) = values[0] as Pair<ProfileEntity?, ProfileFormState?>
        val info = values[1] as SyncInfo
        val meta = values[2] as SyncMeta
        val message = values[3] as String?
        val pendingByType = values[4] as List<com.anfaro.courier.core.database.dao.PendingTypeCount>
        val connectionTest = values[5] as Pair<Boolean, com.anfaro.courier.core.network.ConnectionTestResult?>
        val labels = values[6] as ItemLabels
        val effectiveForm = form ?: profile?.let { formFromProfile(it) }
        SettingsUiState(
            profile = profile,
            email = profile?.email.orEmpty(),
            role = profile?.role.orEmpty(),
            name = effectiveForm?.name ?: profile?.name.orEmpty(),
            rate = effectiveForm?.rate ?: (profile?.rate ?: 1500).toString(),
            targetSystem = effectiveForm?.targetSystem ?: profile?.targetSystem ?: true,
            getGeocode = effectiveForm?.getGeocode ?: profile?.getGeocode ?: true,
            isSaving = form?.isSaving ?: false,
            formError = form?.error,
            pendingCount = info.pendingCount,
            pendingByType = pendingByType,
            pendingLabels = labels.pending,
            issueLabels = labels.issues,
            issueCount = info.issueCount,
            issues = info.issues,
            cursor = meta.cursor,
            lastSyncAt = meta.lastSyncAt,
            syncState = meta.state,
            serverBaseUrl = syncRepository.serverBaseUrl,
            connectionTesting = connectionTest.first,
            connectionResult = connectionTest.second,
            message = message,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    init {
        viewModelScope.launch {
            settingsRepository.observeProfile().collect { profile ->
                if (profile != null) {
                    _formState.update { current ->
                        current ?: formFromProfile(profile)
                    }
                }
            }
        }
    }

    private fun formFromProfile(profile: ProfileEntity) = ProfileFormState(
        name = profile.name,
        rate = profile.rate.toString(),
        targetSystem = profile.targetSystem,
        getGeocode = profile.getGeocode,
    )

    private fun updateForm(transform: (ProfileFormState) -> ProfileFormState) {
        _formState.update { current ->
            transform(current ?: ProfileFormState())
        }
    }

    fun onNameChange(value: String) = updateForm { it.copy(name = value, error = null) }

    fun onRateChange(value: String) {
        if (value.isNotEmpty() && !value.all { it.isDigit() }) return
        updateForm { it.copy(rate = value, error = null) }
    }

    fun onTargetSystemChange(value: Boolean) = updateForm { it.copy(targetSystem = value, error = null) }

    fun onGetGeocodeChange(value: Boolean) = updateForm { it.copy(getGeocode = value, error = null) }

    fun dismissMessage() {
        _message.value = null
    }

    fun testConnection() {
        if (_connectionTest.value.first) return
        viewModelScope.launch {
            _connectionTest.value = true to null
            val result = runCatching { syncRepository.testConnection() }.getOrNull()
            _connectionTest.value = false to result
        }
    }

    fun saveProfile() {
        val current = _formState.value ?: uiState.value.let { state ->
            ProfileFormState(
                name = state.name,
                rate = state.rate,
                targetSystem = state.targetSystem,
                getGeocode = state.getGeocode,
            )
        }
        if (current.isSaving) return
        if (current.name.isBlank()) {
            _formState.value = current.copy(error = "Name is required")
            return
        }
        val rate = current.rate.toIntOrNull()
        if (rate == null || rate < 0) {
            _formState.value = current.copy(error = "Enter a valid rate")
            return
        }
        viewModelScope.launch {
            _formState.update { it?.copy(isSaving = true, error = null) }
            val result = settingsRepository.saveProfile(
                name = current.name,
                rate = rate,
                targetSystem = current.targetSystem,
                getGeocode = current.getGeocode,
            )
            result.onSuccess {
                _formState.update { it?.copy(isSaving = false, error = null) }
                _message.value = "Profile saved"
            }
            result.onFailure { error ->
                _formState.update {
                    it?.copy(
                        isSaving = false,
                        error = error.message ?: "Unable to save profile",
                    )
                }
            }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            syncRepository.sync(fullPull = false, forceRepair = true)
        }
    }

    fun fullResync() {
        viewModelScope.launch {
            syncRepository.sync(fullPull = true, forceRepair = true)
        }
    }
}

/**
 * One-line human label for an outbox mutation, resolved from its payload
 * plus local customer/session/incoming lookups — e.g. a delivery becomes
 * "Teguh Adhi · delivered · Fri, 01 Jan 2027 · 1 pkg" instead of a bare
 * type/id. Falls back to "<type> <entityId>".
 */
internal fun resolveMutationLabel(
    item: OutboxMutationEntity,
    customerNameById: Map<String, String>,
    sessionDateById: Map<String, String>,
    incomingById: Map<String, IncomingEntity>,
): String {
    val payload = runCatching {
        Json.parseToJsonElement(item.payloadJson).jsonObject
    }.getOrNull()
    fun s(key: String): String? =
        payload?.get(key)?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }

    val sessionId = s("sessionId")
        ?: incomingById[item.entityId]?.sessionId
        ?: s("incomingId")?.let { incomingById[it]?.sessionId }
    val date = sessionDateById[sessionId.orEmpty()]
        ?: s("date")
    val parts = mutableListOf<String>()
    when {
        item.type.startsWith("session_delivery") -> {
            customerNameById[s("customerId").orEmpty()]?.let { parts += it }
            s("status")?.let { parts += it }
        }
        item.type.startsWith("incoming") -> parts += "Incoming"
        item.type.startsWith("customer") -> s("name")?.let { parts += it }
        item.type.startsWith("photo") ->
            customerNameById[s("customerId").orEmpty()]?.let { parts += it }
    }
    date?.let { parts += formatMutationDate(it) }
    s("packages")?.toIntOrNull()?.let { parts += "$it pkg" }
    return if (parts.isEmpty()) "${item.type} ${item.entityId}" else parts.joinToString(" · ")
}

private fun formatMutationDate(raw: String): String = runCatching {
    LocalDate.parse(raw.take(10)).format(
        DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.getDefault()),
    )
}.getOrDefault(raw)
