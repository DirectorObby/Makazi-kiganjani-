package com.example.core

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        FirebaseAuth.getInstance().currentUser
    } catch (_: Exception) {
        null
    }

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun friendlyErrorMessage(throwable: Throwable, lang: AppLang): String {
    val msg = throwable.message.orEmpty()
    val sw = lang == AppLang.SW
    return when {
        msg.contains("Quota exceeded", ignoreCase = true) -> if (sw) {
            "Kikomo cha matumizi ya hifadhidata leo kimefikiwa. Jaribu tena kesho."
        } else {
            "Daily database quota exceeded. Please try again tomorrow."
        }
        msg.contains("PERMISSION_DENIED", ignoreCase = true) -> if (sw) {
            "Huna ruhusa ya kufanya kitendo hiki."
        } else {
            "You do not have permission for this action."
        }
        msg.contains("UNAVAILABLE", ignoreCase = true) -> if (sw) {
            "Mtandao haupatikani kwa sasa. Angalia intaneti yako."
        } else {
            "Network unavailable. Check your internet connection."
        }
        else -> msg.ifBlank {
            if (sw) "Hitilafu imetokea. Jaribu tena." else "An error occurred. Please try again."
        }
    }
}
