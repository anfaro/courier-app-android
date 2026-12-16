package com.anfaro.courier.feature.customers

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anfaro.courier.core.database.entity.ClusterEntity
import com.anfaro.courier.core.database.entity.CustomerVisitEntity
import com.anfaro.courier.core.designsystem.components.CourierCard
import com.anfaro.courier.core.designsystem.components.EmptyState
import com.anfaro.courier.core.designsystem.components.StatusPill
import com.anfaro.courier.core.designsystem.theme.staggeredEnter
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CustomersRoute(
    openCustomerId: String? = null,
    onOpenCustomerConsumed: () -> Unit = {},
    openNewCustomer: Boolean = false,
    onOpenNewCustomerConsumed: () -> Unit = {},
    viewModel: CustomersViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val editor by viewModel.editorState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val visits by viewModel.visits.collectAsStateWithLifecycle()
    val activeVisit by viewModel.activeVisit.collectAsStateWithLifecycle()

    LaunchedEffect(openCustomerId) {
        if (!openCustomerId.isNullOrBlank()) {
            viewModel.openCustomer(openCustomerId)
            onOpenCustomerConsumed()
        }
    }

    LaunchedEffect(openNewCustomer) {
        if (openNewCustomer) {
            viewModel.openNewCustomer()
            onOpenNewCustomerConsumed()
        }
    }

    CustomersScreen(
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onClusterFilterToggle = viewModel::onClusterFilterToggle,
        onAddCustomer = viewModel::openNewCustomer,
        onEditCustomer = viewModel::openCustomer,
    )

    editor?.let { editorState ->
        CustomerEditorDialog(
            state = editorState,
            clusters = state.clusters,
            visits = visits,
            activeVisit = activeVisit,
            onDismiss = viewModel::dismissEditor,
            onNameChange = viewModel::onNameChange,
            onPhoneChange = viewModel::onPhoneChange,
            onAddressChange = viewModel::onAddressChange,
            onLandmarkChange = viewModel::onLandmarkChange,
            onAccessInfoChange = viewModel::onAccessInfoChange,
            onNotesChange = viewModel::onNotesChange,
            onToggleCluster = viewModel::toggleClusterSelection,
            onCheckIn = viewModel::checkIn,
            onCheckOut = viewModel::checkOut,
            onSave = viewModel::saveCustomer,
            onDelete = viewModel::deleteCustomer,
        )
    }

    message?.let { text ->
        AlertDialog(
            onDismissRequest = viewModel::dismissMessage,
            title = { Text(text) },
            confirmButton = {
                TextButton(onClick = viewModel::dismissMessage) {
                    Text(stringResource(R.string.customer_ok))
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomersScreen(
    state: CustomersUiState,
    onQueryChange: (String) -> Unit,
    onClusterFilterToggle: (String?) -> Unit,
    onAddCustomer: () -> Unit,
    onEditCustomer: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            placeholder = { Text(stringResource(R.string.customer_search_hint)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.cd_customer_search),
                )
            },
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_customer_clear_search),
                        )
                    }
                }
            },
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = state.selectedClusterId == null,
                    onClick = { onClusterFilterToggle(null) },
                    label = { Text(stringResource(R.string.customer_filter_all)) },
                )
            }
            items(state.clusters, key = { it.id }) { cluster ->
                FilterChip(
                    selected = state.selectedClusterId == cluster.id,
                    onClick = { onClusterFilterToggle(cluster.id) },
                    label = {
                        Text(
                            stringResource(
                                R.string.customer_cluster_chip,
                                cluster.name,
                                state.clusterCounts[cluster.id] ?: 0,
                            ),
                        )
                    },
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.customers.isEmpty()) {
                    item {
                        CourierCard(modifier = Modifier.fillMaxWidth()) {
                            EmptyState(
                                title = stringResource(R.string.customer_empty_title),
                                body = stringResource(R.string.customer_empty_body),
                            )
                        }
                    }
                } else {
                    itemsIndexed(state.customers, key = { _, item -> item.customer.id }) { index, item ->
                        CustomerCard(
                            modifier = Modifier.animateItem().staggeredEnter(index),
                            item = item,
                            onClick = { onEditCustomer(item.customer.id) },
                        )
                    }
                }
            }

            FloatingActionButton(
                onClick = onAddCustomer,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.PersonAdd,
                    contentDescription = stringResource(R.string.customer_add),
                )
            }
        }
    }
}

@Composable
private fun CustomerCard(
    modifier: Modifier = Modifier,
    item: CustomerListItem,
    onClick: () -> Unit,
) {
    CourierCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = item.customer.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val phone = item.customer.phoneNumber
                    if (!phone.isNullOrBlank()) {
                        Text(
                            text = phone,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onClick) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.cd_customer_edit),
                    )
                }
            }
            if (item.customer.address.isNotBlank()) {
                Text(
                    text = item.customer.address,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (item.clusterNames.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item.clusterNames.forEach { name ->
                        StatusPill(text = name)
                    }
                }
            }
            val landmark = item.customer.landmark
            if (!landmark.isNullOrBlank()) {
                Text(
                    text = landmark,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerEditorDialog(
    state: CustomerEditorState,
    clusters: List<ClusterEntity>,
    visits: List<CustomerVisitEntity>,
    activeVisit: CustomerVisitEntity?,
    onDismiss: () -> Unit,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onAddressChange: (String) -> Unit,
    onLandmarkChange: (String) -> Unit,
    onAccessInfoChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onToggleCluster: (String) -> Unit,
    onCheckIn: (String, (Result<String>) -> Unit) -> Unit,
    onCheckOut: (String, (Result<Unit>) -> Unit) -> Unit,
    onSave: () -> Unit,
    onDelete: (String) -> Unit,
) {
    var confirmDelete by remember(state.customerId) { mutableStateOf(false) }
    var showCheckInDialog by remember(state.customerId) { mutableStateOf(false) }
    var checkInNotes by remember(state.customerId) { mutableStateOf("") }
    var checkInBusy by remember(state.customerId) { mutableStateOf(false) }
    var checkOutBusy by remember(state.customerId) { mutableStateOf(false) }
    var visitMessage by remember(state.customerId) { mutableStateOf<String?>(null) }
    val visitRecordedText = stringResource(R.string.customer_visit_recorded)
    val checkedOutText = stringResource(R.string.customer_checked_out)
    val checkInFailedText = stringResource(R.string.customer_check_in_failed)
    val checkOutFailedText = stringResource(R.string.customer_check_out_failed)
    val visitOkText = stringResource(R.string.customer_ok)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(
                            if (state.isExisting) R.string.customer_edit_title else R.string.customer_new_title,
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss, enabled = !state.isSaving) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_customer_close),
                        )
                    }
                }

                if (state.isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedTextField(
                            value = state.name,
                            onValueChange = onNameChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.customer_name)) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                        )
                        OutlinedTextField(
                            value = state.phoneNumber,
                            onValueChange = onPhoneChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.customer_phone)) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                        )
                        OutlinedTextField(
                            value = state.address,
                            onValueChange = onAddressChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.customer_address)) },
                            shape = MaterialTheme.shapes.medium,
                        )
                        OutlinedTextField(
                            value = state.landmark,
                            onValueChange = onLandmarkChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.customer_landmark)) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                        )
                        OutlinedTextField(
                            value = state.accessInfo,
                            onValueChange = onAccessInfoChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.customer_access_info)) },
                            shape = MaterialTheme.shapes.medium,
                        )
                        OutlinedTextField(
                            value = state.notes,
                            onValueChange = onNotesChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.customer_notes)) },
                            shape = MaterialTheme.shapes.medium,
                        )

                        Text(
                            text = stringResource(R.string.customer_clusters),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        if (clusters.isEmpty()) {
                            Text(
                                text = stringResource(R.string.customer_no_clusters),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                clusters.forEach { cluster ->
                                    FilterChip(
                                        selected = cluster.id in state.selectedClusterIds,
                                        onClick = { onToggleCluster(cluster.id) },
                                        label = { Text(cluster.name) },
                                    )
                                }
                            }
                        }

                        val existingCustomer = state.existing
                        if (existingCustomer != null) {
                            val photos = com.anfaro.courier.core.data.sync.housePhotoUrls(existingCustomer)
                                .filter { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
                            if (photos.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.customer_house_photos),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    photos.take(12).forEach { url ->
                                        Surface(
                                            modifier = Modifier.size(72.dp),
                                            shape = MaterialTheme.shapes.medium,
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                        ) {
                                            coil3.compose.AsyncImage(
                                                model = url,
                                                contentDescription = null,
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (state.isExisting) {
                            Spacer(Modifier.height(4.dp))
                            VisitHistorySection(
                                visits = visits,
                                activeVisit = activeVisit,
                                checkOutBusy = checkOutBusy,
                                onCheckInClick = { showCheckInDialog = true },
                                onCheckOut = { visit ->
                                    checkOutBusy = true
                                    onCheckOut(visit.id) { result ->
                                        checkOutBusy = false
                                        result.onSuccess {
                                            visitMessage = checkedOutText
                                        }.onFailure { error ->
                                            visitMessage = error.message ?: checkOutFailedText
                                        }
                                    }
                                },
                            )
                        }

                        val error = state.error
                        if (!error.isNullOrBlank()) {
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (state.isExisting) {
                            TextButton(
                                onClick = { confirmDelete = true },
                                enabled = !state.isSaving,
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.customer_delete))
                            }
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = onDismiss,
                                enabled = !state.isSaving,
                            ) {
                                Text(stringResource(R.string.customer_cancel))
                            }
                            Button(
                                onClick = onSave,
                                enabled = !state.isSaving,
                            ) {
                                if (state.isSaving) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Text(stringResource(R.string.customer_save))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.customer_delete_title)) },
            text = { Text(stringResource(R.string.customer_delete_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete(state.customerId)
                    },
                ) {
                    Text(
                        text = stringResource(R.string.customer_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.customer_cancel))
                }
            },
        )
    }

    if (showCheckInDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!checkInBusy) showCheckInDialog = false
            },
            title = { Text(stringResource(R.string.customer_check_in)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.customer_visit_notes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = checkInNotes,
                        onValueChange = { checkInNotes = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        shape = MaterialTheme.shapes.medium,
                        placeholder = {
                            Text(stringResource(R.string.customer_visit_notes_placeholder))
                        },
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !checkInBusy,
                    onClick = {
                        checkInBusy = true
                        onCheckIn(checkInNotes) { result ->
                            checkInBusy = false
                            result.onSuccess {
                                showCheckInDialog = false
                                checkInNotes = ""
                                visitMessage = visitRecordedText
                            }.onFailure { error ->
                                visitMessage = error.message ?: checkInFailedText
                            }
                        }
                    },
                ) {
                    if (checkInBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(stringResource(R.string.customer_check_in))
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !checkInBusy,
                    onClick = {
                        showCheckInDialog = false
                        checkInNotes = ""
                    },
                ) {
                    Text(stringResource(R.string.customer_cancel))
                }
            },
        )
    }

    visitMessage?.let { text ->
        AlertDialog(
            onDismissRequest = { visitMessage = null },
            title = { Text(text) },
            confirmButton = {
                TextButton(onClick = { visitMessage = null }) {
                    Text(visitOkText)
                }
            },
        )
    }
}

@Composable
private fun VisitHistorySection(
    visits: List<CustomerVisitEntity>,
    activeVisit: CustomerVisitEntity?,
    checkOutBusy: Boolean,
    onCheckInClick: () -> Unit,
    onCheckOut: (CustomerVisitEntity) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.customer_visit_history),
                style = MaterialTheme.typography.titleMedium,
            )
            if (activeVisit == null) {
                TextButton(onClick = onCheckInClick) {
                    Text(stringResource(R.string.customer_check_in))
                }
            }
        }

        if (activeVisit != null) {
            ActiveVisitCard(
                visit = activeVisit,
                checkOutBusy = checkOutBusy,
                onCheckOut = { onCheckOut(activeVisit) },
            )
        } else {
            visits.firstOrNull()?.let { lastVisit ->
                LastVisitCard(visit = lastVisit)
            }
        }

        if (visits.isEmpty()) {
            Text(
                text = stringResource(R.string.customer_no_visits),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                visits.forEach { visit ->
                    key(visit.id) {
                        VisitHistoryRow(visit = visit)
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveVisitCard(
    visit: CustomerVisitEntity,
    checkOutBusy: Boolean,
    onCheckOut: () -> Unit,
) {
    var now by remember(visit.id) { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(visit.id) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.customer_checked_in),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = formatVisitElapsed(now - visit.visitedAt),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = formatVisitDate(visit.visitedAt),
                style = MaterialTheme.typography.bodySmall,
            )
            val notes = visit.notes
            if (!notes.isNullOrBlank()) {
                Text(
                    text = "“$notes”",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Button(
                onClick = onCheckOut,
                enabled = !checkOutBusy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (checkOutBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(stringResource(R.string.customer_check_out))
                }
            }
        }
    }
}

@Composable
private fun LastVisitCard(visit: CustomerVisitEntity) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "${stringResource(R.string.customer_last_visited)}: ${formatVisitDate(visit.visitedAt)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
            )
            val checkedOutAt = visit.checkedOutAt
            if (checkedOutAt != null) {
                Text(
                    text = "${stringResource(R.string.customer_duration)}: ${formatVisitDuration(visit.visitedAt, checkedOutAt)}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            val userName = visit.userName
            if (!userName.isNullOrBlank()) {
                Text(
                    text = "${stringResource(R.string.customer_visited_by)} $userName",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            val notes = visit.notes
            if (!notes.isNullOrBlank()) {
                Text(
                    text = notes,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun VisitHistoryRow(visit: CustomerVisitEntity) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Surface(
                modifier = Modifier.size(32.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = visit.userName?.firstOrNull()?.uppercase() ?: "?",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = formatVisitDate(visit.visitedAt),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val userName = visit.userName
                if (!userName.isNullOrBlank()) {
                    Text(
                        text = "${stringResource(R.string.customer_visited_by)} $userName",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val checkedOutAt = visit.checkedOutAt
                if (checkedOutAt != null) {
                    Text(
                        text = "${stringResource(R.string.customer_duration)}: ${formatVisitDuration(visit.visitedAt, checkedOutAt)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                val notes = visit.notes
                if (!notes.isNullOrBlank()) {
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private val VISIT_TIME_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))

private fun formatVisitDate(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.of("Asia/Jakarta"))
        .format(VISIT_TIME_FORMATTER)

private fun formatVisitElapsed(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L)
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return when {
        hours > 0 -> "${hours}h ${minutes}m ${seconds}s"
        minutes > 0 -> "${minutes}m ${seconds}s"
        else -> "${seconds}s"
    }
}

private fun formatVisitDuration(visitedAt: Long, checkedOutAt: Long): String {
    val totalMin = ((checkedOutAt - visitedAt).coerceAtLeast(0L)) / 60_000L
    if (totalMin < 1L) return "<1m"
    val hours = totalMin / 60L
    val minutes = totalMin % 60L
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}
