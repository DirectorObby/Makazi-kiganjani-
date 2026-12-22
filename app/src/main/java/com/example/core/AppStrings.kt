package com.example.core

import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppLang(val code: String) {
    SW("sw"),
    EN("en");

    companion object {
        fun fromCode(code: String?): AppLang = if (code == "en") EN else SW
    }
}

fun formatTzs(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US)
    return "TZS ${formatter.format(amount)}"
}

fun formatDate(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "-"
    return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(date)
}

fun formatDateTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "-"
    return SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(date)
}

fun currentPeriodLabel(lang: AppLang): String {
    val monthFormat = SimpleDateFormat("MMMM yyyy", if (lang == AppLang.SW) Locale("sw", "TZ") else Locale.ENGLISH)
    return monthFormat.format(Date())
}

val TANZANIA_REGIONS = listOf(
    "Dar es Salaam",
    "Arusha",
    "Dodoma",
    "Mwanza",
    "Mbeya",
    "Morogoro",
    "Tanga",
    "Kilimanjaro",
    "Zanzibar",
    "Iringa",
    "Pwani",
    "Tabora"
)

val HOUSE_TYPES = listOf(
    "Apartment",
    "Nyumba Nzima",
    "Bungalow",
    "Studio / Self-Contained",
    "Chumba Kimoja",
    "Sebule & Chumba"
)

class AppStrings(val lang: AppLang) {
    private fun t(sw: String, en: String) = if (lang == AppLang.SW) sw else en

    val appName = "Makazi Kiganjani"
    val tagline = t(
        "Pata nyumba, lipa kodi na simamia mali zako kwa usalama popote Tanzania.",
        "Find homes, pay rent, and manage properties securely across Tanzania."
    )
    val signInGoogle = t("Ingia na Google", "Sign in with Google")
    val signingIn = t("Inaingia...", "Signing in...")
    val signOut = t("Toka", "Sign out")
    val cancel = t("Ghairi", "Cancel")
    val save = t("Hifadhi", "Save")
    val confirm = t("Thibitisha", "Confirm")
    val close = t("Funga", "Close")
    val delete = t("Futa", "Delete")
    val edit = t("Hariri", "Edit")
    val loading = t("Inapakia...", "Loading...")
    val retry = t("Jaribu tena", "Retry")
    val all = t("Zote", "All")
    val send = t("Tuma", "Send")

    // Roles
    val chooseRoleTitle = t("Chagua Aina ya Akaunti", "Choose Your Account Role")
    val chooseRoleSub = t(
        "Kwa usalama, akaunti mpya zinaweza kuwa Mpangaji au Mwenye Nyumba pekee.",
        "For security, public registration allows Tenant or Landlord roles only."
    )
    val roleTenant = t("Mpangaji", "Tenant")
    val roleTenantDesc = t(
        "Tafuta nyumba, tuma maombi, angalia mikataba na lipa kodi kupitia Selcom.",
        "Browse houses, apply for rooms, view leases, and pay rent via Selcom."
    )
    val roleLandlord = t("Mwenye Nyumba", "Landlord")
    val roleLandlordDesc = t(
        "Tangaza nyumba, simamia wapangaji, toa ankara na kusanya kodi kidijitali.",
        "List properties, manage tenants, issue invoices, and track rent."
    )
    val roleAdmin = t("Msimamizi Mkuu", "Super Admin")
    val fullNameLabel = t("Jina Kamili", "Full Name")
    val phoneLabel = t("Namba ya Simu (Mfano: 255712...)", "Phone Number (e.g. 255712...)")
    val regionLabel = t("Mkoa", "Region")
    val districtLabel = t("Wilaya", "District")
    val wardLabel = t("Kata", "Ward")
    val locationLabel = t("Eneo / Mtaa", "Area / Street")
    val createAccount = t("Kamilisha Usajili", "Complete Setup")

    // Tabs
    val tabExplore = t("Tafuta", "Explore")
    val tabRent = t("Kodi", "Rent")
    val tabRequests = t("Maombi", "Requests")
    val tabInbox = t("Ujumbe", "Inbox")
    val tabProfile = t("Wasifu", "Profile")
    val tabOverview = t("Muhtasari", "Overview")
    val tabProperties = t("Nyumba", "Properties")
    val tabTenants = t("Wapangaji", "Tenants")
    val tabSubscription = t("Usajili", "Subscription")
    val tabUsers = t("Watumiaji", "Users")
    val tabPayments = t("Malipo", "Payments")
    val tabSystem = t("Mfumo", "System")

    // Tenant
    val searchHint = t("Tafuta mkoa, wilaya, kata au jina...", "Search region, district, ward or name...")
    val maxPrice = t("Kodi ya Juu", "Max Rent")
    val availableOnly = t("Zinazopatikana", "Available")
    val applyNow = t("Omba Kupanga", "Apply to Rent")
    val contactLandlord = t("Mwasiliane na Mwenye Nyumba", "Contact Landlord")
    val writeReview = t("Andika Tathmini", "Write Review")
    val payRent = t("LIPA KODI", "PAY RENT")
    val viewReceipt = t("Angalia Risiti", "View Receipt")
    val noProperties = t("Hakuna nyumba zilizoidhinishwa bado.", "No approved listings yet.")
    val noPropertiesTip = t(
        "Mwenye nyumba akiongeza nyumba na msimamizi akaidhinisha, zitaonekana hapa.",
        "Once a landlord lists a property and Admin approves it, it appears here."
    )
    val myApplications = t("Maombi Yangu", "My Applications")
    val myLeases = t("Mikataba Yangu", "My Leases")
    val myInvoices = t("Ankara za Kodi", "Rent Invoices")
    val paymentHistory = t("Historia ya Malipo", "Payment History")
    val maintenanceTitle = t("Maombi ya Matengenezo", "Maintenance Requests")
    val newMaintenance = t("Ripoti Tatizo", "Report Issue")

    // Landlord
    val addProperty = t("Ongeza Nyumba", "Add Property")
    val editProperty = t("Hariri Nyumba", "Edit Property")
    val addRoom = t("Ongeza Chumba", "Add Room")
    val publish = t("Chapisha", "Publish")
    val unpublish = t("Ficha", "Unpublish")
    val approve = t("Kubali", "Approve")
    val reject = t("Kataa", "Reject")
    val createInvoice = t("Toa Ankara ya Kodi", "Issue Rent Invoice")
    val incomeReport = t("Ripoti ya Mapato", "Income Summary")
    val paidLabel = t("Imelipwa", "Paid")
    val unpaidLabel = t("Haijalipwa", "Unpaid")
    val pendingLabel = t("Inasubiri", "Pending")
    val overdueLabel = t("Imechelewa", "Overdue")
    val expiredTitle = t("Muda wa Usajili Umeisha", "Subscription Expired")
    val expiredMessage = t(
        "Usajili au majaribio yako yameisha. Chagua kifurushi na lipa kupitia Selcom ili kurejesha huduma zote.",
        "Your free trial or plan has expired. Select a plan and pay via Selcom to restore full access."
    )
    val freeTrialLabel = t("Majaribio Bure", "Free Trial")
    val choosePlan = t("Chagua Kifurushi", "Select Plan")

    // Selcom
    val selcomTitle = t("Malipo kwa Selcom", "Pay with Selcom")
    val selcomSecurityNote = t(
        "Kwa usalama, namba ya siri ya Selcom haipo kwenye simu. Ombi hili linahifadhiwa na kumbukumbu ya kipekee na kuthibitishwa na seva/webhook ya Selcom au msimamizi.",
        "For security, Selcom API secrets are never stored in the app. This request gets a unique reference and is marked Paid only after backend webhook or Admin verification."
    )
    val paymentChannel = t("Njia ya Malipo", "Payment Channel")
    val initiateSelcom = t("Tuma Ombi la Selcom", "Send Selcom Request")
    val awaitingVerification = t("Inasubiri Uthibitisho wa Selcom", "Awaiting Selcom Verification")

    // Admin
    val adminPanelTitle = t("Dashibodi ya Msimamizi", "Admin Control Panel")
    val verifyPayment = t("Thibitisha Malipo", "Verify Payment")
    val markFailed = t("Weka Imefeli", "Mark Failed")
    val suspend = t("Simamisha", "Suspend")
    val activate = t("Rejesha", "Activate")
    val addPlan = t("Ongeza Kifurushi", "Add Plan")
    val trialDuration = t("Siku za Majaribio Bure", "Free Trial Duration (Days)")
    val announcement = t("Tangazo la Jukwaa", "Platform Announcement")
    val auditLogs = t("Kumbukumbu za Mfumo", "System Audit Logs")
    val switchView = t("Badili Mwonekano", "Switch View")
}

fun statusLabel(status: String, lang: AppLang): String {
    val sw = lang == AppLang.SW
    return when (status.lowercase()) {
        "active" -> if (sw) "Hai" else "Active"
        "trial" -> if (sw) "Majaribio" else "Trial"
        "expired" -> if (sw) "Imeisha" else "Expired"
        "suspended" -> if (sw) "Imesimamishwa" else "Suspended"
        "pending" -> if (sw) "Inasubiri" else "Pending"
        "pending_payment" -> if (sw) "Inasubiri Selcom" else "Pending Selcom"
        "awaiting_verification" -> if (sw) "Inasubiri Uthibitisho" else "Awaiting Verification"
        "approved" -> if (sw) "Imeidhinishwa" else "Approved"
        "rejected" -> if (sw) "Imekataliwa" else "Rejected"
        "cancelled" -> if (sw) "Imeghairiwa" else "Cancelled"
        "paid" -> if (sw) "Imelipwa" else "Paid"
        "completed" -> if (sw) "Imekamilika" else "Completed"
        "unpaid" -> if (sw) "Haijalipwa" else "Unpaid"
        "overdue" -> if (sw) "Imechelewa" else "Overdue"
        "failed" -> if (sw) "Imefeli" else "Failed"
        "open" -> if (sw) "Wazi" else "Open"
        "in_progress" -> if (sw) "Inashughulikiwa" else "In Progress"
        "resolved" -> if (sw) "Imetatuliwa" else "Resolved"
        "ended" -> if (sw) "Imemalizika" else "Ended"
        else -> status
    }
}
