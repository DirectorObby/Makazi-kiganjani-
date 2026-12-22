package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CardMembership
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AppLang
import com.example.core.AppStrings
import com.example.core.HOUSE_TYPES
import com.example.core.TANZANIA_REGIONS
import com.example.core.currentPeriodLabel
import com.example.core.formatDate
import com.example.core.formatTzs
import com.example.data.Lease
import com.example.data.Property
import com.example.data.SubscriptionPlan
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.MetricStatCard
import com.example.ui.components.PropertyListingCard
import com.example.ui.components.SelcomPaymentSheet
import com.example.ui.components.StatusPill
import com.example.ui.components.TopBarActions
import com.example.viewmodel.MakaziViewModel
import com.example.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LandlordDashboardScreen(
    vm: MakaziViewModel,
    profile: UserProfile,
    lang: AppLang,
    onSignOut: () -> Unit
) {
    val strings = remember(lang) { AppStrings(lang) }
    val busy by vm.busy.collectAsStateWithLifecycle()
    val propertiesState by vm.landlordProperties.collectAsStateWithLifecycle()
    val appsState by vm.landlordApplications.collectAsStateWithLifecycle()
    val leasesState by vm.landlordLeases.collectAsStateWithLifecycle()
    val invoicesState by vm.landlordInvoices.collectAsStateWithLifecycle()
    val paymentsState by vm.landlordPayments.collectAsStateWithLifecycle()
    val maintenanceState by vm.landlordMaintenance.collectAsStateWithLifecycle()
    val subState by vm.mySubscription.collectAsStateWithLifecycle()
    val plansState by vm.activePlans.collectAsStateWithLifecycle()
    val subTxState by vm.mySubTransactions.collectAsStateWithLifecycle()
    val messagesState by vm.messages.collectAsStateWithLifecycle()
    val notifsState by vm.notifications.collectAsStateWithLifecycle()
    val settings by vm.platformSettings.collectAsStateWithLifecycle()
    val activeRoleView by vm.activeRoleView.collectAsStateWithLifecycle()

    val properties = (propertiesState as? UiState.Success)?.data.orEmpty()
    val apps = (appsState as? UiState.Success)?.data.orEmpty()
    val leases = (leasesState as? UiState.Success)?.data.orEmpty()
    val invoices = (invoicesState as? UiState.Success)?.data.orEmpty()
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val maintenance = (maintenanceState as? UiState.Success)?.data.orEmpty()
    val mySub = (subState as? UiState.Success)?.data
    val plans = (plansState as? UiState.Success)?.data.orEmpty()
    val subTxs = (subTxState as? UiState.Success)?.data.orEmpty()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val notifs = (notifsState as? UiState.Success)?.data.orEmpty()

    val subActive = vm.isSubscriptionActive(mySub) || vm.isVerifiedBootstrapAdmin
    var selectedTab by remember(subActive) { mutableIntStateOf(if (subActive) 0 else 4) }
    var showAddProperty by remember { mutableStateOf(false) }
    var propertyForRoom by remember { mutableStateOf<Property?>(null) }
    var leaseForInvoice by remember { mutableStateOf<Lease?>(null) }
    var planToPay by remember { mutableStateOf<SubscriptionPlan?>(null) }
    var showNotifs by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                title = {
                    Column {
                        Text(strings.appName, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (lang == AppLang.SW) "Mwenye Nyumba" else "Landlord Portal",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    TopBarActions(
                        lang = lang,
                        unreadCount = notifs.count { !it.read },
                        onToggleLang = { vm.toggleLanguage() },
                        onOpenNotifications = { showNotifs = true },
                        extraAction = {
                            TextButton(onClick = { showProfileSheet = true }) {
                                Icon(Icons.Filled.Person, contentDescription = strings.tabProfile, modifier = Modifier.size(18.dp))
                            }
                        }
                    )
                }
            )
        },
        floatingActionButton = {
            if (selectedTab == 1 && subActive) {
                FloatingActionButton(
                    onClick = { showAddProperty = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_add_property")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = strings.addProperty)
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(selected = selectedTab == 0, onClick = { if (subActive) selectedTab = 0 }, enabled = subActive, icon = { Icon(Icons.Filled.Dashboard, null) }, label = { Text(strings.tabOverview, maxLines = 1) })
                NavigationBarItem(selected = selectedTab == 1, onClick = { if (subActive) selectedTab = 1 }, enabled = subActive, icon = { Icon(Icons.Filled.Apartment, null) }, label = { Text(strings.tabProperties, maxLines = 1) })
                NavigationBarItem(selected = selectedTab == 2, onClick = { if (subActive) selectedTab = 2 }, enabled = subActive, icon = { Icon(Icons.Filled.People, null) }, label = { Text(strings.tabTenants, maxLines = 1) })
                NavigationBarItem(selected = selectedTab == 3, onClick = { if (subActive) selectedTab = 3 }, enabled = subActive, icon = { Icon(Icons.Filled.Forum, null) }, label = { Text(strings.tabInbox, maxLines = 1) })
                NavigationBarItem(selected = selectedTab == 4, onClick = { selectedTab = 4 }, icon = { Icon(Icons.Filled.CardMembership, null) }, label = { Text(strings.tabSubscription, maxLines = 1) })
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            if (!subActive && selectedTab != 4) {
                selectedTab = 4
            }
            when (selectedTab) {
                0 -> {
                    val collected = payments.filter { it.status == "completed" }.sumOf { it.amountTzs }
                    val unpaid = invoices.filter { it.status == "unpaid" || it.status == "overdue" }.sumOf { it.amountTzs }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            if (mySub != null) {
                                Surface(
                                    color = if (mySub.status == "trial") MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(mySub.planName, style = MaterialTheme.typography.titleSmall)
                                            Text("${if (lang == AppLang.SW) "Inaisha" else "Expires"}: ${formatDate(mySub.expiresAt)}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        StatusPill(status = mySub.status, lang = lang)
                                    }
                                }
                            }
                        }
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MetricStatCard(strings.incomeReport, formatTzs(collected), Icons.Filled.Payments, MaterialTheme.colorScheme.secondary, Modifier.weight(1f), strings.paidLabel)
                                MetricStatCard(strings.unpaidLabel, formatTzs(unpaid), Icons.Filled.ReceiptLong, MaterialTheme.colorScheme.error, Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MetricStatCard(strings.tabProperties, "${properties.size}", Icons.Filled.Apartment, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                MetricStatCard(strings.tabTenants, "${leases.count { it.status == "active" }}", Icons.Filled.People, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                            }
                        }
                        item {
                            Button(onClick = { showAddProperty = true }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(50.dp)) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.addProperty)
                            }
                        }
                        item { Text(strings.myApplications, style = MaterialTheme.typography.titleMedium) }
                        if (apps.isEmpty()) {
                            item {
                                Text(if (lang == AppLang.SW) "Hakuna maombi mapya ya wapangaji." else "No tenant applications yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            items(apps.take(5), key = { it.id }) { app ->
                                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(app.tenantName, style = MaterialTheme.typography.titleSmall)
                                            Text(app.propertyTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        StatusPill(status = app.status, lang = lang)
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (properties.isEmpty()) {
                            item {
                                EmptyStateBox(
                                    icon = Icons.Filled.Apartment,
                                    title = if (lang == AppLang.SW) "Hujatangaza nyumba bado" else "No properties listed yet",
                                    tip = if (lang == AppLang.SW) "Ongeza nyumba yako ya kwanza ili wapangaji waione." else "Add your first rental listing to reach tenants.",
                                    actionLabel = strings.addProperty,
                                    onAction = { showAddProperty = true }
                                )
                            }
                        } else {
                            items(properties, key = { it.id }) { prop ->
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PropertyListingCard(property = prop, lang = lang, showStatusBadge = true, onClick = { propertyForRoom = prop })
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { propertyForRoom = prop }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                                            Icon(Icons.Filled.MeetingRoom, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(strings.addRoom)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                vm.runAction(if (prop.published) "Imefichwa" else "Imechapishwa") {
                                                    vm.repo.togglePropertyPublished(prop.id, !prop.published)
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text(if (prop.published) strings.unpublish else strings.publish)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item { Text(strings.myApplications, style = MaterialTheme.typography.titleMedium) }
                        items(apps, key = { it.id }) { app ->
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${app.tenantName} • ${app.propertyTitle}", style = MaterialTheme.typography.titleSmall)
                                            Text("${app.tenantPhone} • ${formatTzs(app.monthlyRentTzs)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        StatusPill(status = app.status, lang = lang)
                                    }
                                    if (app.message.isNotBlank()) Text(app.message, style = MaterialTheme.typography.bodySmall)
                                    if (app.status == "pending") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = {
                                                    vm.runAction(if (lang == AppLang.SW) "Ombi limekubaliwa & mkataba umeundwa!" else "Approved & lease created!") {
                                                        vm.repo.decideApplication(app, true, profile.fullName)
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f)
                                            ) { Text(strings.approve) }
                                            OutlinedButton(
                                                onClick = {
                                                    vm.runAction(if (lang == AppLang.SW) "Ombi limekataliwa" else "Application rejected") {
                                                        vm.repo.decideApplication(app, false, profile.fullName)
                                                    }
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f)
                                            ) { Text(strings.reject) }
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(4.dp)); Text(if (lang == AppLang.SW) "Mikataba & Ankara" else "Leases & Invoices", style = MaterialTheme.typography.titleMedium) }
                        items(leases, key = { it.id }) { lease ->
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(lease.tenantName, style = MaterialTheme.typography.titleSmall)
                                        Text("${lease.propertyTitle} • ${formatTzs(lease.monthlyRentTzs)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Button(onClick = { leaseForInvoice = lease }, shape = RoundedCornerShape(12.dp)) {
                                        Text(if (lang == AppLang.SW) "Toa Ankara" else "Invoice")
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(4.dp)); Text(strings.maintenanceTitle, style = MaterialTheme.typography.titleMedium) }
                        items(maintenance, key = { it.id }) { req ->
                            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${req.title} • ${req.propertyTitle}", style = MaterialTheme.typography.titleSmall)
                                            Text(req.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        StatusPill(status = req.status, lang = lang)
                                    }
                                    if (req.status != "resolved") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (req.status == "open") {
                                                OutlinedButton(onClick = { vm.runAction("Inashughulikiwa") { vm.repo.updateMaintenanceStatus(req.id, "in_progress") } }) {
                                                    Icon(Icons.Filled.Build, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp))
                                                    Text(if (lang == AppLang.SW) "Anza" else "Start")
                                                }
                                            }
                                            Button(onClick = { vm.runAction("Imetatuliwa") { vm.repo.updateMaintenanceStatus(req.id, "resolved") } }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)) {
                                                Icon(Icons.Filled.CheckCircle, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp))
                                                Text(if (lang == AppLang.SW) "Kamilisha" else "Resolve")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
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
                4 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!subActive) {
                            item {
                                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                                        Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                        Column {
                                            Text(strings.expiredTitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                                            Text(strings.expiredMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                                        }
                                    }
                                }
                            }
                        }
                        if (mySub != null) {
                            item {
                                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(mySub.planName, style = MaterialTheme.typography.titleLarge)
                                            StatusPill(status = mySub.status, lang = lang)
                                        }
                                        Text("${if (lang == AppLang.SW) "Ilianza" else "Started"}: ${formatDate(mySub.startedAt)} • ${if (lang == AppLang.SW) "Inaisha" else "Expires"}: ${formatDate(mySub.expiresAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        } else {
                            item {
                                Button(
                                    onClick = {
                                        vm.runAction(if (lang == AppLang.SW) "Majaribio bure yamewashwa!" else "Free trial started!") {
                                            vm.adminRepo.ensureFreeTrial(profile.userId, settings?.trialDurationDays ?: 14L, lang == AppLang.EN)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(50.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("${strings.freeTrialLabel} (${settings?.trialDurationDays ?: 14} ${if (lang == AppLang.SW) "siku" else "days"})")
                                }
                            }
                        }
                        item { Text(strings.choosePlan, style = MaterialTheme.typography.titleMedium) }
                        if (plans.isEmpty()) {
                            item {
                                EmptyStateBox(
                                    icon = Icons.Filled.CardMembership,
                                    title = if (lang == AppLang.SW) "Hakuna vifurushi vilivyowekwa bado" else "No active plans yet",
                                    tip = if (lang == AppLang.SW) "Msimamizi mkuu ataweka vifurushi vya usajili hivi karibuni." else "The Super Admin will publish subscription plans here."
                                )
                            }
                        } else {
                            items(plans, key = { it.id }) { plan ->
                                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(if (lang == AppLang.SW) plan.nameSw else plan.nameEn, style = MaterialTheme.typography.titleLarge)
                                            Text(formatTzs(plan.priceTzs), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                        }
                                        Text("${plan.durationDays} ${if (lang == AppLang.SW) "siku" else "days"} • ${if (lang == AppLang.SW) "Hadi nyumba" else "Up to"} ${plan.maxProperties}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                        if (plan.features.isNotBlank()) Text(plan.features, style = MaterialTheme.typography.bodySmall)
                                        Button(onClick = { planToPay = plan }, shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary), modifier = Modifier.fillMaxWidth()) {
                                            Text(strings.selcomTitle)
                                        }
                                    }
                                }
                            }
                        }
                        item { Text(strings.paymentHistory, style = MaterialTheme.typography.titleMedium) }
                        items(subTxs, key = { it.id }) { tx ->
                            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(tx.planName, style = MaterialTheme.typography.titleSmall)
                                        Text("${formatTzs(tx.amountTzs)} • ${tx.reference}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusPill(status = tx.status, lang = lang)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddProperty) {
        AddPropertySheet(
            ownerName = profile.fullName,
            ownerPhone = profile.phone,
            lang = lang,
            strings = strings,
            isAdmin = vm.isVerifiedBootstrapAdmin,
            onDismiss = { showAddProperty = false },
            onSubmit = { title, desc, region, district, ward, location, type, rent, rooms, open, imgKey, amenities ->
                vm.runAction(
                    if (vm.isVerifiedBootstrapAdmin) "Nyumba imeongezwa na kuidhinishwa!" else "Nyumba imetumwa! Inasubiri idhini ya msimamizi."
                ) {
                    vm.repo.createProperty(profile.fullName, profile.phone, title, desc, region, district, ward, location, type, rent, rooms, open, imgKey, amenities, vm.isVerifiedBootstrapAdmin)
                }
                showAddProperty = false
            }
        )
    }

    if (propertyForRoom != null) {
        val prop = propertyForRoom!!
        var number by remember { mutableStateOf("") }
        var title by remember { mutableStateOf("") }
        var rent by remember { mutableStateOf(prop.monthlyRentTzs.toString()) }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { propertyForRoom = null },
            title = { Text("${strings.addRoom} • ${prop.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = number, onValueChange = { number = it }, label = { Text(if (lang == AppLang.SW) "Namba ya chumba (mf. A1)" else "Room number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(if (lang == AppLang.SW) "Jina la chumba" else "Room title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rent, onValueChange = { rent = it.filter(Char::isDigit) }, label = { Text("Kodi (TZS)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(if (lang == AppLang.SW) "Maelezo" else "Notes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            dismissButton = { TextButton(onClick = { propertyForRoom = null }) { Text(strings.cancel) } },
            confirmButton = {
                Button(
                    onClick = {
                        vm.runAction("Chumba kimeongezwa!") {
                            vm.repo.addRoom(prop.id, number, title, rent.toLongOrNull() ?: prop.monthlyRentTzs, desc)
                        }
                        propertyForRoom = null
                    },
                    enabled = number.isNotBlank() && title.isNotBlank()
                ) { Text(strings.save) }
            }
        )
    }

    if (leaseForInvoice != null) {
        val lease = leaseForInvoice!!
        var period by remember { mutableStateOf(currentPeriodLabel(lang)) }
        var dueDate by remember { mutableStateOf("2027-01-05") }
        var amount by remember { mutableStateOf(lease.monthlyRentTzs.toString()) }
        AlertDialog(
            onDismissRequest = { leaseForInvoice = null },
            title = { Text(strings.createInvoice) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${lease.tenantName} • ${lease.propertyTitle}", fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(value = period, onValueChange = { period = it }, label = { Text(if (lang == AppLang.SW) "Mwezi / Kipindi" else "Billing period") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text(if (lang == AppLang.SW) "Tarehe ya mwisho" else "Due date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = amount, onValueChange = { amount = it.filter(Char::isDigit) }, label = { Text("Kiasi (TZS)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            dismissButton = { TextButton(onClick = { leaseForInvoice = null }) { Text(strings.cancel) } },
            confirmButton = {
                Button(
                    onClick = {
                        vm.runAction("Ankara imetolewa!") {
                            vm.repo.createRentInvoice(lease, period, dueDate, amount.toLongOrNull() ?: lease.monthlyRentTzs)
                        }
                        leaseForInvoice = null
                    },
                    enabled = period.isNotBlank() && (amount.toLongOrNull() ?: 0L) > 0L
                ) { Text(strings.save) }
            }
        )
    }

    if (planToPay != null) {
        val plan = planToPay!!
        SelcomPaymentSheet(
            title = if (lang == AppLang.SW) plan.nameSw else plan.nameEn,
            subtitle = if (lang == AppLang.SW) "Malipo ya Usajili" else "Subscription Fee",
            amountTzs = plan.priceTzs,
            defaultPhone = profile.phone,
            strings = strings,
            busy = busy,
            onDismiss = { planToPay = null },
            onSubmit = { phone, channel ->
                vm.runAction(if (lang == AppLang.SW) "Ombi la malipo ya usajili limetumwa!" else "Subscription payment request submitted!") {
                    vm.adminRepo.initiateSelcomSubscriptionPayment(profile.fullName, plan, phone, channel)
                }
                planToPay = null
            }
        )
    }

    if (showNotifs) {
        NotificationsSheet(notifs, lang, onMarkRead = { id -> vm.runAction("") { vm.repo.markNotificationRead(id) } }, onDismiss = { showNotifs = false })
    }

    if (showProfileSheet) {
        ModalBottomSheet(onDismissRequest = { showProfileSheet = false }) {
            Box(modifier = Modifier.height(540.dp)) {
                ProfileTabContent(
                    profile = profile,
                    lang = lang,
                    isAdminAccount = vm.isVerifiedBootstrapAdmin,
                    activeRoleView = activeRoleView ?: profile.role,
                    busy = busy,
                    onSwitchRoleView = { showProfileSheet = false; vm.setRoleView(it) },
                    onToggleLang = { vm.toggleLanguage() },
                    onUpdateProfile = { name, phone, region, district ->
                        vm.runAction("Wasifu umehifadhiwa") {
                            vm.repo.updateMyProfile(name, phone, region, district, lang.code)
                        }
                    },
                    onSignOut = { showProfileSheet = false; onSignOut() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPropertySheet(
    ownerName: String,
    ownerPhone: String,
    lang: AppLang,
    strings: AppStrings,
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (title: String, desc: String, region: String, district: String, ward: String, location: String, type: String, rent: Long, rooms: Long, open: Long, imgKey: String, amenities: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var region by remember { mutableStateOf(TANZANIA_REGIONS.first()) }
    var district by remember { mutableStateOf("Kinondoni") }
    var ward by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var houseType by remember { mutableStateOf(HOUSE_TYPES.first()) }
    var rent by remember { mutableStateOf("450000") }
    var rooms by remember { mutableStateOf("2") }
    var amenities by remember { mutableStateOf("Maji, Umeme (LUKU), Maegesho") }
    var imgKey by remember { mutableStateOf("apt") }
    var regionExpanded by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(strings.addProperty, style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(if (lang == AppLang.SW) "Jina la Nyumba" else "Property Title") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("prop_title_input"))
            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(if (lang == AppLang.SW) "Maelezo ya Nyumba" else "Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            ExposedDropdownMenuBox(expanded = regionExpanded, onExpandedChange = { regionExpanded = !regionExpanded }) {
                OutlinedTextField(
                    value = region,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.regionLabel) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = regionExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(expanded = regionExpanded, onDismissRequest = { regionExpanded = false }) {
                    TANZANIA_REGIONS.forEach { r ->
                        DropdownMenuItem(text = { Text(r) }, onClick = { region = r; regionExpanded = false })
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text(strings.districtLabel) }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = ward, onValueChange = { ward = it }, label = { Text(strings.wardLabel) }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text(strings.locationLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = rent, onValueChange = { rent = it.filter(Char::isDigit) }, label = { Text("Kodi (TZS)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = rooms, onValueChange = { rooms = it.filter(Char::isDigit) }, label = { Text(if (lang == AppLang.SW) "Vyumba" else "Rooms") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(0.6f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("apt" to "Apartment", "bungalow" to "Bungalow", "studio" to "Studio").forEach { (k, label) ->
                    FilterChip(selected = imgKey == k, onClick = { imgKey = k; houseType = label }, label = { Text(label) })
                }
            }
            OutlinedTextField(value = amenities, onValueChange = { amenities = it }, label = { Text(if (lang == AppLang.SW) "Huduma" else "Amenities") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    val rCount = rooms.toLongOrNull()?.coerceAtLeast(1L) ?: 1L
                    onSubmit(title, desc, region, district, ward, location, houseType, rent.toLongOrNull() ?: 100000L, rCount, rCount, imgKey, amenities)
                },
                enabled = title.trim().length >= 3 && desc.trim().length >= 5 && (rent.toLongOrNull() ?: 0L) > 0L,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_property_button")
            ) {
                Text(if (isAdmin) strings.publish else strings.save)
            }
        }
    }
}
