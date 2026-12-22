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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.CardMembership
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Verified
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AppLang
import com.example.core.AppStrings
import com.example.core.formatDate
import com.example.core.formatDateTime
import com.example.core.formatTzs
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.MetricStatCard
import com.example.ui.components.StatusPill
import com.example.ui.components.TopBarActions
import com.example.viewmodel.MakaziViewModel
import com.example.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    vm: MakaziViewModel,
    profile: UserProfile,
    lang: AppLang,
    onSignOut: () -> Unit
) {
    val strings = remember(lang) { AppStrings(lang) }
    val busy by vm.busy.collectAsStateWithLifecycle()
    val usersState by vm.adminUsers.collectAsStateWithLifecycle()
    val propsState by vm.adminProperties.collectAsStateWithLifecycle()
    val rentPayState by vm.adminRentPayments.collectAsStateWithLifecycle()
    val subTxState by vm.adminSubTransactions.collectAsStateWithLifecycle()
    val plansState by vm.adminPlans.collectAsStateWithLifecycle()
    val subsState by vm.adminSubscriptions.collectAsStateWithLifecycle()
    val logsState by vm.adminAuditLogs.collectAsStateWithLifecycle()
    val notifsState by vm.notifications.collectAsStateWithLifecycle()
    val settings by vm.platformSettings.collectAsStateWithLifecycle()
    val activeRoleView by vm.activeRoleView.collectAsStateWithLifecycle()

    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val props = (propsState as? UiState.Success)?.data.orEmpty()
    val rentPayments = (rentPayState as? UiState.Success)?.data.orEmpty()
    val subTxs = (subTxState as? UiState.Success)?.data.orEmpty()
    val plans = (plansState as? UiState.Success)?.data.orEmpty()
    val subs = (subsState as? UiState.Success)?.data.orEmpty()
    val logs = (logsState as? UiState.Success)?.data.orEmpty()
    val notifs = (notifsState as? UiState.Success)?.data.orEmpty()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreatePlanDialog by remember { mutableStateOf(false) }
    var showNotifs by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                title = {
                    Column {
                        Text(strings.appName, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        Text(strings.adminPanelTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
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
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 }, icon = { Icon(Icons.Filled.Dashboard, null) }, label = { Text(strings.tabOverview, maxLines = 1) })
                NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 }, icon = { Icon(Icons.Filled.People, null) }, label = { Text(strings.tabUsers, maxLines = 1) })
                NavigationBarItem(selected = selectedTab == 2, onClick = { selectedTab = 2 }, icon = { Icon(Icons.Filled.Apartment, null) }, label = { Text(strings.tabProperties, maxLines = 1) })
                NavigationBarItem(selected = selectedTab == 3, onClick = { selectedTab = 3 }, icon = { Icon(Icons.Filled.Payments, null) }, label = { Text(strings.tabPayments, maxLines = 1) })
                NavigationBarItem(selected = selectedTab == 4, onClick = { selectedTab = 4 }, icon = { Icon(Icons.Filled.Settings, null) }, label = { Text(strings.tabSystem, maxLines = 1) })
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            when (selectedTab) {
                0 -> {
                    val rentRevenue = rentPayments.filter { it.status == "completed" }.sumOf { it.amountTzs }
                    val subRevenue = subTxs.filter { it.status == "completed" }.sumOf { it.amountTzs }
                    val pendingApprovals = props.count { it.approvalStatus == "pending" }
                    val pendingPayments = rentPayments.count { it.status == "awaiting_verification" } + subTxs.count { it.status == "awaiting_verification" }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Filled.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(if (lang == AppLang.SW) "Badili Dashibodi ya Majaribio" else "Preview Other Dashboards", style = MaterialTheme.typography.titleSmall)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            FilterChip(selected = (activeRoleView ?: "admin") == "admin", onClick = { vm.setRoleView("admin") }, label = { Text("Admin") })
                                            FilterChip(selected = activeRoleView == "landlord", onClick = { vm.setRoleView("landlord") }, label = { Text(strings.roleLandlord) })
                                            FilterChip(selected = activeRoleView == "tenant", onClick = { vm.setRoleView("tenant") }, label = { Text(strings.roleTenant) })
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MetricStatCard(if (lang == AppLang.SW) "Wapangaji" else "Tenants", "${users.count { it.role == "tenant" }}", Icons.Filled.People, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                MetricStatCard(if (lang == AppLang.SW) "Wenye Nyumba" else "Landlords", "${users.count { it.role == "landlord" }}", Icons.Filled.Apartment, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MetricStatCard(if (lang == AppLang.SW) "Kodi (Selcom)" else "Rent Volume", formatTzs(rentRevenue), Icons.Filled.Payments, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                                MetricStatCard(if (lang == AppLang.SW) "Usajili" else "Sub Revenue", formatTzs(subRevenue), Icons.Filled.CardMembership, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MetricStatCard(if (lang == AppLang.SW) "Nyumba Zinasubiri" else "Pending Listings", "$pendingApprovals", Icons.Filled.Apartment, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                                MetricStatCard(if (lang == AppLang.SW) "Selcom Inasubiri" else "Pending Selcom", "$pendingPayments", Icons.Filled.Payments, MaterialTheme.colorScheme.error, Modifier.weight(1f))
                            }
                        }
                        item {
                            Text(strings.auditLogs, style = MaterialTheme.typography.titleMedium)
                        }
                        items(logs.take(10), key = { it.id }) { log ->
                            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("${log.action} • ${log.targetType}", style = MaterialTheme.typography.titleSmall)
                                    Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${log.actorEmail} • ${formatDateTime(log.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(users, key = { it.id }) { u ->
                            val sub = subs.firstOrNull { it.landlordId == u.userId }
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${u.fullName} (${u.role})", style = MaterialTheme.typography.titleSmall)
                                            Text("${u.email} • ${u.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        StatusPill(status = u.status, lang = lang)
                                    }
                                    if (sub != null) {
                                        Text("${sub.planName} • ${if (lang == AppLang.SW) "Inaisha" else "Exp"}: ${formatDate(sub.expiresAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    if (u.userId != profile.userId) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    val next = if (u.status == "active") "suspended" else "active"
                                                    vm.runAction("Status -> $next") { vm.adminRepo.setUserStatus(u.userId, next) }
                                                },
                                                shape = RoundedCornerShape(10.dp)
                                            ) { Text(if (u.status == "active") strings.suspend else strings.activate) }
                                            if (u.role == "landlord" && sub != null) {
                                                Button(
                                                    onClick = {
                                                        vm.runAction("+30 days active") { vm.adminRepo.setLandlordSubscriptionStatus(u.userId, "active", 30L) }
                                                    },
                                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                                    shape = RoundedCornerShape(10.dp)
                                                ) { Text(if (lang == AppLang.SW) "Washa Siku 30" else "Extend 30d") }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (props.isEmpty()) {
                            item {
                                EmptyStateBox(Icons.Filled.Apartment, strings.noProperties, if (lang == AppLang.SW) "Nyumba mpya zitakazotumwa na wenye nyumba zitaonekana hapa." else "Submitted property listings appear here for review.")
                            }
                        } else {
                            items(props, key = { it.id }) { p ->
                                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(p.title, style = MaterialTheme.typography.titleSmall)
                                                Text("${p.ownerName} • ${p.region} • ${formatTzs(p.monthlyRentTzs)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            StatusPill(status = p.approvalStatus, lang = lang)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            if (p.approvalStatus != "approved") {
                                                Button(onClick = { vm.runAction("Imeidhinishwa") { vm.adminRepo.approveOrRejectProperty(p.id, "approved") } }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary), modifier = Modifier.weight(1f)) { Text(strings.approve) }
                                            }
                                            if (p.approvalStatus != "rejected") {
                                                OutlinedButton(onClick = { vm.runAction("Imekataliwa") { vm.adminRepo.approveOrRejectProperty(p.id, "rejected") } }, modifier = Modifier.weight(1f)) { Text(strings.reject) }
                                            }
                                            IconButton(onClick = { vm.runAction("Imefutwa") { vm.adminRepo.deletePropertyAdmin(p.id) } }) {
                                                Icon(Icons.Filled.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item { Text(if (lang == AppLang.SW) "Malipo ya Kodi (Selcom)" else "Tenant Rent Payments (Selcom)", style = MaterialTheme.typography.titleMedium) }
                        if (rentPayments.isEmpty()) {
                            item { Text(if (lang == AppLang.SW) "Hakuna miamala ya kodi bado." else "No rent transactions yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        } else {
                            items(rentPayments, key = { it.id }) { pay ->
                                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${pay.tenantName} • ${pay.reference}", style = MaterialTheme.typography.titleSmall)
                                                Text("${pay.propertyTitle} (${pay.periodLabel}) • ${formatTzs(pay.amountTzs)} • ${pay.channel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            StatusPill(status = pay.status, lang = lang)
                                        }
                                        if (pay.status == "awaiting_verification") {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(onClick = { vm.runAction("Malipo yamethibitishwa!") { vm.adminRepo.verifyRentPayment(pay, true) } }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary), modifier = Modifier.weight(1f)) { Text(strings.verifyPayment) }
                                                OutlinedButton(onClick = { vm.runAction("Yamewekwa imefeli") { vm.adminRepo.verifyRentPayment(pay, false) } }, modifier = Modifier.weight(1f)) { Text(strings.markFailed) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(6.dp)); Text(if (lang == AppLang.SW) "Malipo ya Usajili wa Wenye Nyumba" else "Landlord Subscription Payments", style = MaterialTheme.typography.titleMedium) }
                        items(subTxs, key = { it.id }) { tx ->
                            val planDays = plans.firstOrNull { it.id == tx.planId }?.durationDays ?: 30L
                            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${tx.landlordName} • ${tx.planName}", style = MaterialTheme.typography.titleSmall)
                                            Text("${formatTzs(tx.amountTzs)} • ${tx.reference}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        StatusPill(status = tx.status, lang = lang)
                                    }
                                    if (tx.status == "awaiting_verification") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { vm.runAction("Usajili umewashwa!") { vm.adminRepo.verifySubscriptionPayment(tx, true, planDays) } }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary), modifier = Modifier.weight(1f)) { Text(strings.verifyPayment) }
                                            OutlinedButton(onClick = { vm.runAction("Yamewekwa imefeli") { vm.adminRepo.verifySubscriptionPayment(tx, false, planDays) } }, modifier = Modifier.weight(1f)) { Text(strings.markFailed) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                4 -> {
                    var trialDaysText by remember(settings?.trialDurationDays) { mutableStateOf((settings?.trialDurationDays ?: 14L).toString()) }
                    var annSw by remember(settings?.platformAnnouncementSw) { mutableStateOf(settings?.platformAnnouncementSw.orEmpty()) }
                    var annEn by remember(settings?.platformAnnouncementEn) { mutableStateOf(settings?.platformAnnouncementEn.orEmpty()) }
                    var selcomMode by remember(settings?.selcomMode) { mutableStateOf(settings?.selcomMode ?: "sandbox") }
                    var supportPhone by remember(settings?.supportPhone) { mutableStateOf(settings?.supportPhone ?: "255700000000") }

                    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(if (lang == AppLang.SW) "Mipangilio ya Jukwaa & Selcom" else "Platform & Selcom Settings", style = MaterialTheme.typography.titleMedium)
                                    OutlinedTextField(value = trialDaysText, onValueChange = { trialDaysText = it.filter(Char::isDigit) }, label = { Text(strings.trialDuration) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = supportPhone, onValueChange = { supportPhone = it }, label = { Text(strings.phoneLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = annSw, onValueChange = { annSw = it }, label = { Text("${strings.announcement} (SW)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = annEn, onValueChange = { annEn = it }, label = { Text("${strings.announcement} (EN)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(selected = selcomMode == "sandbox", onClick = { selcomMode = "sandbox" }, label = { Text("Selcom Sandbox") })
                                        FilterChip(selected = selcomMode == "production", onClick = { selcomMode = "production" }, label = { Text("Selcom Production") })
                                    }
                                    Button(
                                        onClick = {
                                            vm.runAction(if (lang == AppLang.SW) "Mipangilio imehifadhiwa" else "Settings saved") {
                                                vm.adminRepo.savePlatformSettings(trialDaysText.toLongOrNull() ?: 14L, annSw, annEn, selcomMode, supportPhone)
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text(strings.save) }
                                }
                            }
                        }
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(if (lang == AppLang.SW) "Vifurushi vya Usajili" else "Subscription Plans", style = MaterialTheme.typography.titleMedium)
                                Button(onClick = { showCreatePlanDialog = true }, shape = RoundedCornerShape(12.dp), modifier = Modifier.testTag("admin_add_plan_button")) {
                                    Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.addPlan)
                                }
                            }
                        }
                        items(plans, key = { it.id }) { plan ->
                            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${plan.nameSw} / ${plan.nameEn}", style = MaterialTheme.typography.titleSmall)
                                        Text("${formatTzs(plan.priceTzs)} • ${plan.durationDays}d • Max ${plan.maxProperties}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    TextButton(onClick = { vm.runAction("Plan updated") { vm.adminRepo.togglePlanActive(plan.id, !plan.active) } }) {
                                        Text(if (plan.active) (if (lang == AppLang.SW) "Zima" else "Disable") else (if (lang == AppLang.SW) "Washa" else "Enable"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlanDialog) {
        var nameSw by remember { mutableStateOf("") }
        var nameEn by remember { mutableStateOf("") }
        var price by remember { mutableStateOf("25000") }
        var days by remember { mutableStateOf("30") }
        var maxProps by remember { mutableStateOf("5") }
        var features by remember { mutableStateOf("Tangaza nyumba, Ankara za kodi, Ripoti") }
        AlertDialog(
            onDismissRequest = { showCreatePlanDialog = false },
            title = { Text(strings.addPlan) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nameSw, onValueChange = { nameSw = it }, label = { Text("Jina (Kiswahili)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("Name (English)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = price, onValueChange = { price = it.filter(Char::isDigit) }, label = { Text("Bei (TZS)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = days, onValueChange = { days = it.filter(Char::isDigit) }, label = { Text("Siku") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(0.6f))
                    }
                    OutlinedTextField(value = maxProps, onValueChange = { maxProps = it.filter(Char::isDigit) }, label = { Text("Idadi ya Nyumba") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = features, onValueChange = { features = it }, label = { Text("Vipengele") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            dismissButton = { TextButton(onClick = { showCreatePlanDialog = false }) { Text(strings.cancel) } },
            confirmButton = {
                Button(
                    onClick = {
                        vm.runAction("Kifurushi kimeongezwa!") {
                            vm.adminRepo.createSubscriptionPlan(
                                nameSw, nameEn,
                                price.toLongOrNull() ?: 25000L,
                                days.toLongOrNull() ?: 30L,
                                maxProps.toLongOrNull() ?: 5L,
                                features
                            )
                        }
                        showCreatePlanDialog = false
                    },
                    enabled = nameSw.trim().length >= 2 && nameEn.trim().length >= 2
                ) { Text(strings.save) }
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
