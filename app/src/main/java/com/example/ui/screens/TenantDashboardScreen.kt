package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AppLang
import com.example.core.AppStrings
import com.example.core.HOUSE_TYPES
import com.example.core.TANZANIA_REGIONS
import com.example.core.formatDate
import com.example.core.formatDateTime
import com.example.core.formatTzs
import com.example.data.Property
import com.example.data.PropertyReview
import com.example.data.RentInvoice
import com.example.data.RentPayment
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.MetricStatCard
import com.example.ui.components.PropertyListingCard
import com.example.ui.components.SelcomPaymentSheet
import com.example.ui.components.StatusPill
import com.example.ui.components.TopBarActions
import com.example.ui.components.propertyDrawableForKey
import com.example.viewmodel.MakaziViewModel
import com.example.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TenantDashboardScreen(
    vm: MakaziViewModel,
    profile: UserProfile,
    lang: AppLang,
    onSignOut: () -> Unit
) {
    val strings = remember(lang) { AppStrings(lang) }
    val busy by vm.busy.collectAsStateWithLifecycle()
    val propertiesState by vm.approvedProperties.collectAsStateWithLifecycle()
    val reviewsState by vm.publicReviews.collectAsStateWithLifecycle()
    val appsState by vm.tenantApplications.collectAsStateWithLifecycle()
    val leasesState by vm.tenantLeases.collectAsStateWithLifecycle()
    val invoicesState by vm.tenantInvoices.collectAsStateWithLifecycle()
    val paymentsState by vm.tenantPayments.collectAsStateWithLifecycle()
    val maintenanceState by vm.tenantMaintenance.collectAsStateWithLifecycle()
    val messagesState by vm.messages.collectAsStateWithLifecycle()
    val notifsState by vm.notifications.collectAsStateWithLifecycle()
    val settings by vm.platformSettings.collectAsStateWithLifecycle()
    val activeRoleView by vm.activeRoleView.collectAsStateWithLifecycle()

    val notifs = (notifsState as? UiState.Success)?.data.orEmpty()
    val unreadNotifs = notifs.count { !it.read }
    val properties = (propertiesState as? UiState.Success)?.data.orEmpty()
    val reviews = (reviewsState as? UiState.Success)?.data.orEmpty()
    val apps = (appsState as? UiState.Success)?.data.orEmpty()
    val leases = (leasesState as? UiState.Success)?.data.orEmpty()
    val invoices = (invoicesState as? UiState.Success)?.data.orEmpty()
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val maintenance = (maintenanceState as? UiState.Success)?.data.orEmpty()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedProperty by remember { mutableStateOf<Property?>(null) }
    var showNotifs by remember { mutableStateOf(false) }
    var invoiceToPay by remember { mutableStateOf<RentInvoice?>(null) }
    var receiptToView by remember { mutableStateOf<RentPayment?>(null) }
    var showMaintenanceDialog by remember { mutableStateOf(false) }

    if (selectedProperty != null) {
        BackHandler { selectedProperty = null }
        TenantPropertyDetailScreen(
            vm = vm,
            property = selectedProperty!!,
            profile = profile,
            lang = lang,
            reviews = reviews.filter { it.propertyId == selectedProperty!!.id },
            onBack = { selectedProperty = null }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                title = {
                    Column {
                        Text(strings.appName, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (lang == AppLang.SW) "Dashibodi ya Mpangaji" else "Tenant Dashboard",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    TopBarActions(
                        lang = lang,
                        unreadCount = unreadNotifs,
                        onToggleLang = { vm.toggleLanguage() },
                        onOpenNotifications = { showNotifs = true }
                    )
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Filled.Search, contentDescription = strings.tabExplore) },
                    label = { Text(strings.tabExplore, maxLines = 1) }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Filled.Payments, contentDescription = strings.tabRent) },
                    label = { Text(strings.tabRent, maxLines = 1) }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Filled.Description, contentDescription = strings.tabRequests) },
                    label = { Text(strings.tabRequests, maxLines = 1) }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Filled.Forum, contentDescription = strings.tabInbox) },
                    label = { Text(strings.tabInbox, maxLines = 1) }
                )
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    icon = { Icon(Icons.Filled.Person, contentDescription = strings.tabProfile) },
                    label = { Text(strings.tabProfile, maxLines = 1) }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            when (selectedTab) {
                0 -> TenantExploreTab(
                    properties = properties,
                    reviews = reviews,
                    announcement = if (lang == AppLang.SW) settings?.platformAnnouncementSw.orEmpty() else settings?.platformAnnouncementEn.orEmpty(),
                    lang = lang,
                    strings = strings,
                    onSelectProperty = { selectedProperty = it }
                )
                1 -> TenantRentTab(
                    invoices = invoices,
                    payments = payments,
                    leases = leases,
                    lang = lang,
                    strings = strings,
                    onPayInvoice = { invoiceToPay = it },
                    onViewReceipt = { receiptToView = it }
                )
                2 -> TenantRequestsTab(
                    applications = apps,
                    maintenance = maintenance,
                    hasLease = leases.isNotEmpty(),
                    lang = lang,
                    strings = strings,
                    onReportMaintenance = { showMaintenanceDialog = true }
                )
                3 -> MessagesTabContent(
                    currentUserId = vm.currentUserId,
                    messages = messages,
                    lang = lang,
                    onSendReply = { recipientId, propId, propTitle, body ->
                        vm.runAction(if (lang == AppLang.SW) "Ujumbe umetumwa" else "Message sent") {
                            vm.repo.sendMessage(profile.fullName, recipientId, propId, propTitle, body)
                        }
                    }
                )
                4 -> ProfileTabContent(
                    profile = profile,
                    lang = lang,
                    isAdminAccount = vm.isVerifiedBootstrapAdmin,
                    activeRoleView = activeRoleView ?: profile.role,
                    busy = busy,
                    onSwitchRoleView = { vm.setRoleView(it) },
                    onToggleLang = { vm.toggleLanguage() },
                    onUpdateProfile = { name, phone, region, district ->
                        vm.runAction(if (lang == AppLang.SW) "Wasifu umehifadhiwa" else "Profile saved") {
                            vm.repo.updateMyProfile(name, phone, region, district, lang.code)
                        }
                    },
                    onSignOut = onSignOut
                )
            }
        }
    }

    if (showNotifs) {
        NotificationsSheet(
            items = notifs,
            lang = lang,
            onMarkRead = { id -> vm.runAction("") { vm.repo.markNotificationRead(id) } },
            onDismiss = { showNotifs = false }
        )
    }

    if (invoiceToPay != null) {
        val inv = invoiceToPay!!
        SelcomPaymentSheet(
            title = "${inv.propertyTitle} • ${inv.periodLabel}",
            subtitle = if (lang == AppLang.SW) "Kiasi cha Kodi" else "Rent Amount Due",
            amountTzs = inv.amountTzs,
            defaultPhone = profile.phone,
            strings = strings,
            busy = busy,
            onDismiss = { invoiceToPay = null },
            onSubmit = { phone, channel ->
                vm.runAction(
                    if (lang == AppLang.SW) "Ombi la Selcom limetumwa! Linasubiri uthibitisho."
                    else "Selcom request submitted! Awaiting backend verification."
                ) {
                    vm.repo.initiateSelcomRentPayment(inv, phone, channel)
                }
                invoiceToPay = null
            }
        )
    }

    if (receiptToView != null) {
        val p = receiptToView!!
        AlertDialog(
            onDismissRequest = { receiptToView = null },
            title = { Text(if (lang == AppLang.SW) "Risiti ya Malipo (Selcom)" else "Selcom Payment Receipt") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${p.propertyTitle} (${p.periodLabel})", fontWeight = FontWeight.SemiBold)
                    Text("${if (lang == AppLang.SW) "Kiasi" else "Amount"}: ${formatTzs(p.amountTzs)}")
                    Text("${if (lang == AppLang.SW) "Kumbukumbu" else "Reference"}: ${p.reference}")
                    Text("${if (lang == AppLang.SW) "Risiti" else "Receipt"}: ${p.receiptNumber.ifBlank { "-" }}")
                    Text("${if (lang == AppLang.SW) "Njia" else "Channel"}: ${p.channel} (${p.phoneNumber})")
                    Text("${if (lang == AppLang.SW) "Tarehe" else "Date"}: ${formatDateTime(p.createdAt)}")
                    Spacer(Modifier.height(4.dp))
                    StatusPill(status = p.status, lang = lang)
                }
            },
            confirmButton = {
                TextButton(onClick = { receiptToView = null }) { Text(strings.close) }
            }
        )
    }

    if (showMaintenanceDialog && leases.isNotEmpty()) {
        val activeLease = leases.first()
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var priority by remember { mutableStateOf("medium") }
        AlertDialog(
            onDismissRequest = { showMaintenanceDialog = false },
            title = { Text(strings.newMaintenance) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(if (lang == AppLang.SW) "Kichwa (mf. Bomba linavuja)" else "Issue title") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text(if (lang == AppLang.SW) "Maelezo ya tatizo" else "Description") },
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("low", "medium", "high").forEach { p ->
                            FilterChip(
                                selected = priority == p,
                                onClick = { priority = p },
                                label = {
                                    Text(
                                        when (p) {
                                            "low" -> if (lang == AppLang.SW) "Chini" else "Low"
                                            "high" -> if (lang == AppLang.SW) "Haraka" else "High"
                                            else -> if (lang == AppLang.SW) "Kati" else "Med"
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showMaintenanceDialog = false }) { Text(strings.cancel) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.runAction(if (lang == AppLang.SW) "Tatizo limeripotiwa" else "Issue submitted") {
                            vm.repo.submitMaintenance(activeLease, title, desc, priority)
                        }
                        showMaintenanceDialog = false
                    },
                    enabled = title.trim().length >= 3 && desc.trim().length >= 5
                ) { Text(strings.send) }
            }
        )
    }
}

@Composable
private fun TenantExploreTab(
    properties: List<Property>,
    reviews: List<PropertyReview>,
    announcement: String,
    lang: AppLang,
    strings: AppStrings,
    onSelectProperty: (Property) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedRegion by remember { mutableStateOf("ALL") }
    var selectedType by remember { mutableStateOf("ALL") }
    var availableOnly by remember { mutableStateOf(false) }

    val filtered = remember(properties, query, selectedRegion, selectedType, availableOnly) {
        properties.filter { p ->
            val q = query.trim().lowercase()
            val matchesQ = q.isBlank() ||
                p.title.lowercase().contains(q) ||
                p.region.lowercase().contains(q) ||
                p.district.lowercase().contains(q) ||
                p.ward.lowercase().contains(q) ||
                p.locationText.lowercase().contains(q)
            val matchesRegion = selectedRegion == "ALL" || p.region == selectedRegion
            val matchesType = selectedType == "ALL" || p.houseType == selectedType
            val matchesAvail = !availableOnly || p.availableRooms > 0
            matchesQ && matchesRegion && matchesType && matchesAvail
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (announcement.isNotBlank()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = announcement,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.searchHint) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tenant_search_input")
            )
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = availableOnly,
                    onClick = { availableOnly = !availableOnly },
                    label = { Text(strings.availableOnly) }
                )
                FilterChip(
                    selected = selectedRegion == "ALL",
                    onClick = { selectedRegion = "ALL" },
                    label = { Text(strings.all) }
                )
                TANZANIA_REGIONS.take(6).forEach { reg ->
                    FilterChip(
                        selected = selectedRegion == reg,
                        onClick = { selectedRegion = if (selectedRegion == reg) "ALL" else reg },
                        label = { Text(reg) }
                    )
                }
            }
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = selectedType == "ALL", onClick = { selectedType = "ALL" }, label = { Text(if (lang == AppLang.SW) "Aina Zote" else "All Types") })
                HOUSE_TYPES.forEach { t ->
                    FilterChip(selected = selectedType == t, onClick = { selectedType = if (selectedType == t) "ALL" else t }, label = { Text(t) })
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                EmptyStateBox(
                    icon = Icons.Filled.Home,
                    title = strings.noProperties,
                    tip = strings.noPropertiesTip
                )
            }
        } else {
            items(filtered, key = { it.id }) { prop ->
                val propReviews = reviews.filter { it.propertyId == prop.id }
                val avg = if (propReviews.isNotEmpty()) propReviews.map { it.rating }.average() else null
                PropertyListingCard(
                    property = prop,
                    lang = lang,
                    avgRating = avg,
                    onClick = { onSelectProperty(prop) }
                )
            }
        }
    }
}

@Composable
private fun TenantRentTab(
    invoices: List<RentInvoice>,
    payments: List<RentPayment>,
    leases: List<com.example.data.Lease>,
    lang: AppLang,
    strings: AppStrings,
    onPayInvoice: (RentInvoice) -> Unit,
    onViewReceipt: (RentPayment) -> Unit
) {
    val unpaidTotal = invoices.filter { it.status == "unpaid" || it.status == "overdue" }.sumOf { it.amountTzs }
    val paidTotal = payments.filter { it.status == "completed" }.sumOf { it.amountTzs }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricStatCard(
                    title = strings.unpaidLabel,
                    value = formatTzs(unpaidTotal),
                    icon = Icons.Filled.Payments,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                )
                MetricStatCard(
                    title = strings.paidLabel,
                    value = formatTzs(paidTotal),
                    icon = Icons.Filled.TaskAlt,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item { Text(strings.myInvoices, style = MaterialTheme.typography.titleMedium) }
        if (invoices.isEmpty()) {
            item {
                EmptyStateBox(
                    icon = Icons.Filled.ReceiptLong,
                    title = if (lang == AppLang.SW) "Hakuna ankara za kodi" else "No rent invoices yet",
                    tip = if (lang == AppLang.SW) "Mwenye nyumba akitoa ankara, utaiona na kulipa kupitia Selcom hapa." else "When your landlord issues an invoice, pay it with Selcom here."
                )
            }
        } else {
            items(invoices, key = { it.id }) { inv ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(inv.propertyTitle, style = MaterialTheme.typography.titleSmall)
                                Text("${inv.periodLabel} • ${if (lang == AppLang.SW) "Mwisho" else "Due"}: ${inv.dueDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(status = inv.status, lang = lang)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(formatTzs(inv.amountTzs), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            if (inv.status == "unpaid" || inv.status == "overdue") {
                                Button(
                                    onClick = { onPayInvoice(inv) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("pay_invoice_${inv.id}")
                                ) { Text(strings.payRent) }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(4.dp)); Text(strings.myLeases, style = MaterialTheme.typography.titleMedium) }
        if (leases.isEmpty()) {
            item {
                Text(
                    if (lang == AppLang.SW) "Bado huna mkataba ulio hai." else "No active leases yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(leases, key = { it.id }) { l ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(l.propertyTitle, style = MaterialTheme.typography.titleSmall)
                            StatusPill(status = l.status, lang = lang)
                        }
                        Text("${l.startDate} → ${l.endDate} • ${formatTzs(l.monthlyRentTzs)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (l.terms.isNotBlank()) Text(l.terms, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(4.dp)); Text(strings.paymentHistory, style = MaterialTheme.typography.titleMedium) }
        items(payments, key = { it.id }) { p ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${p.periodLabel} • ${p.channel}", style = MaterialTheme.typography.titleSmall)
                        Text("${formatTzs(p.amountTzs)} • ${p.reference}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        StatusPill(status = p.status, lang = lang)
                    }
                    TextButton(onClick = { onViewReceipt(p) }) { Text(strings.viewReceipt) }
                }
            }
        }
    }
}

@Composable
private fun TenantRequestsTab(
    applications: List<com.example.data.RentalApplication>,
    maintenance: List<com.example.data.MaintenanceRequest>,
    hasLease: Boolean,
    lang: AppLang,
    strings: AppStrings,
    onReportMaintenance: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text(strings.myApplications, style = MaterialTheme.typography.titleMedium) }
        if (applications.isEmpty()) {
            item {
                EmptyStateBox(
                    icon = Icons.Filled.Description,
                    title = if (lang == AppLang.SW) "Hujatuma maombi bado" else "No applications yet",
                    tip = if (lang == AppLang.SW) "Chagua nyumba kutoka ukurasa wa Tafuta uombe kupanga." else "Pick a house from Explore to apply."
                )
            }
        } else {
            items(applications, key = { it.id }) { app ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(app.propertyTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            StatusPill(status = app.status, lang = lang)
                        }
                        Text("${formatTzs(app.monthlyRentTzs)} • ${formatDate(app.createdAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (app.message.isNotBlank()) Text(app.message, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(strings.maintenanceTitle, style = MaterialTheme.typography.titleMedium)
                if (hasLease) {
                    OutlinedButton(onClick = onReportMaintenance, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.newMaintenance)
                    }
                }
            }
        }
        items(maintenance, key = { it.id }) { req ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(req.title, style = MaterialTheme.typography.titleSmall)
                        StatusPill(status = req.status, lang = lang)
                    }
                    Text(req.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TenantPropertyDetailScreen(
    vm: MakaziViewModel,
    property: Property,
    profile: UserProfile,
    lang: AppLang,
    reviews: List<PropertyReview>,
    onBack: () -> Unit
) {
    val strings = remember(lang) { AppStrings(lang) }
    val rooms by remember(property.id) { vm.observeRooms(property.id, false) }.collectAsStateWithLifecycle(emptyList())
    var showApplySheet by remember { mutableStateOf(false) }
    var showMessageDialog by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(property.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Image(
                painter = painterResource(id = propertyDrawableForKey(property.imageKey)),
                contentDescription = property.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(230.dp)
            )
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(formatTzs(property.monthlyRentTzs) + if (lang == AppLang.SW) " / mwezi" else " / mo", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(100.dp)) {
                        Text(property.houseType, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(listOf(property.locationText, property.ward, property.district, property.region).filter { it.isNotBlank() }.joinToString(", "), style = MaterialTheme.typography.bodyMedium)
                }
                Text(property.description, style = MaterialTheme.typography.bodyLarge)
                if (property.amenities.isNotBlank()) {
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("${if (lang == AppLang.SW) "Huduma" else "Amenities"}: ${property.amenities}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                    }
                }

                // Landlord contact card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (lang == AppLang.SW) "Mwenye Nyumba" else "Landlord", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(property.ownerName, style = MaterialTheme.typography.titleSmall)
                            if (property.ownerPhone.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                                    Text(property.ownerPhone, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        OutlinedButton(onClick = { showMessageDialog = true }, shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Filled.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.tabInbox)
                        }
                    }
                }

                if (rooms.isNotEmpty()) {
                    Text(if (lang == AppLang.SW) "Vyumba Vinavyopatikana" else "Rooms", style = MaterialTheme.typography.titleMedium)
                    rooms.forEach { room ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("${room.roomNumber} • ${room.title}", style = MaterialTheme.typography.titleSmall)
                                    Text(formatTzs(room.monthlyRentTzs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                                StatusPill(status = if (room.occupied) "suspended" else "active", lang = lang)
                            }
                        }
                    }
                }

                Button(
                    onClick = { showApplySheet = true },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("apply_property_button")
                ) {
                    Text(strings.applyNow, fontWeight = FontWeight.SemiBold)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (lang == AppLang.SW) "Tathmini (${reviews.size})" else "Reviews (${reviews.size})", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { showReviewDialog = true }) { Text(strings.writeReview) }
                }
                reviews.forEach { rev ->
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(rev.tenantName, style = MaterialTheme.typography.titleSmall)
                                Row {
                                    repeat(rev.rating.toInt().coerceIn(1, 5)) {
                                        Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                            Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showApplySheet) {
        var roomTitle by remember { mutableStateOf("") }
        var moveInDate by remember { mutableStateOf("2027-01-01") }
        var message by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { showApplySheet = false }) {
            Column(modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.applyNow, style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = roomTitle, onValueChange = { roomTitle = it }, label = { Text(if (lang == AppLang.SW) "Chumba unachotaka (si lazima)" else "Preferred room (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = moveInDate, onValueChange = { moveInDate = it }, label = { Text(if (lang == AppLang.SW) "Tarehe ya kuhamia" else "Move-in date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text(if (lang == AppLang.SW) "Ujumbe kwa mwenye nyumba" else "Message to landlord") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        vm.runAction(if (lang == AppLang.SW) "Ombi lako limetumwa!" else "Application submitted!") {
                            vm.repo.submitApplication(property, profile.fullName, profile.phone, roomTitle, moveInDate, message)
                        }
                        showApplySheet = false
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text(strings.send) }
            }
        }
    }

    if (showMessageDialog) {
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showMessageDialog = false },
            title = { Text(strings.contactLandlord) },
            text = {
                OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text(if (lang == AppLang.SW) "Ujumbe" else "Message") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            },
            dismissButton = { TextButton(onClick = { showMessageDialog = false }) { Text(strings.cancel) } },
            confirmButton = {
                Button(
                    onClick = {
                        vm.runAction(if (lang == AppLang.SW) "Ujumbe umetumwa" else "Message sent") {
                            vm.repo.sendMessage(profile.fullName, property.ownerId, property.id, property.title, text)
                        }
                        showMessageDialog = false
                    },
                    enabled = text.isNotBlank()
                ) { Text(strings.send) }
            }
        )
    }

    if (showReviewDialog) {
        var rating by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text(strings.writeReview) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { r ->
                            FilterChip(selected = rating == r, onClick = { rating = r }, label = { Text("$r ★") })
                        }
                    }
                    OutlinedTextField(value = comment, onValueChange = { comment = it }, label = { Text(if (lang == AppLang.SW) "Maoni yako" else "Your review") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            dismissButton = { TextButton(onClick = { showReviewDialog = false }) { Text(strings.cancel) } },
            confirmButton = {
                Button(
                    onClick = {
                        vm.runAction(if (lang == AppLang.SW) "Asante kwa tathmini!" else "Review posted!") {
                            vm.repo.submitReview(property.id, profile.fullName, rating, comment)
                        }
                        showReviewDialog = false
                    },
                    enabled = comment.trim().length >= 2
                ) { Text(strings.send) }
            }
        )
    }
}
