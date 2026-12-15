package com.example.data.remote

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class SupabaseHealthResult(
    val configured: Boolean,
    val reachable: Boolean,
    val schemaReady: Boolean,
    val message: String
)

class SupabaseCloudSyncService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val baseUrl: String get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
    private val anonKey: String get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    fun isConfigured(): Boolean =
        baseUrl.isNotEmpty() &&
            baseUrl != PLACEHOLDER &&
            anonKey.isNotEmpty() &&
            anonKey != PLACEHOLDER &&
            baseUrl.startsWith("http")

    suspend fun checkHealth(): SupabaseHealthResult = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext SupabaseHealthResult(
                configured = false,
                reachable = false,
                schemaReady = false,
                message = "Configure SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets."
            )
        }
        try {
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/ht_sync_pull")
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $anonKey")
                .post(JSONObject().put("p_token", "__health_check__").toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                when {
                    resp.code == 404 || body.contains("PGRST202") || body.contains("Could not find the function") -> {
                        SupabaseHealthResult(
                            configured = true,
                            reachable = true,
                            schemaReady = false,
                            message = "Supabase connected, but database tables & RPCs are not created yet. Run 001_hridoy_telecom_schema.sql in Supabase SQL Editor."
                        )
                    }
                    resp.isSuccessful -> {
                        SupabaseHealthResult(
                            configured = true,
                            reachable = true,
                            schemaReady = true,
                            message = "Supabase cloud database & sync RPCs are active."
                        )
                    }
                    else -> {
                        SupabaseHealthResult(
                            configured = true,
                            reachable = true,
                            schemaReady = false,
                            message = "Supabase responded (HTTP ${resp.code}): $body"
                        )
                    }
                }
            }
        } catch (e: Exception) {
            SupabaseHealthResult(
                configured = true,
                reachable = false,
                schemaReady = false,
                message = "Offline or unreachable: ${e.localizedMessage}"
            )
        }
    }

    suspend fun postRpc(fnName: String, body: JSONObject): Result<JSONObject> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase is not configured."))
        }
        try {
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/$fnName")
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $anonKey")
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}: $raw"))
                }
                val parsed = if (raw.isBlank()) JSONObject() else JSONObject(raw)
                Result.success(parsed)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun adminAuth(username: String, password: String, deviceId: String): Result<JSONObject> =
        postRpc(
            "ht_bootstrap_or_login_admin",
            JSONObject()
                .put("p_username", username)
                .put("p_password", password)
                .put("p_device_id", deviceId)
        )

    suspend fun registerCustomer(
        id: String,
        customerCode: String,
        fullName: String,
        mobileNumber: String,
        password: String,
        address: String,
        companyName: String?,
        email: String?,
        qrToken: String,
        verificationStatus: String,
        deviceId: String
    ): Result<JSONObject> {
        val payload = JSONObject()
            .put("id", id)
            .put("customerCode", customerCode)
            .put("fullName", fullName)
            .put("mobileNumber", mobileNumber)
            .put("password", password)
            .put("address", address)
            .put("companyName", companyName ?: "")
            .put("email", email ?: "")
            .put("qrToken", qrToken)
            .put("verificationStatus", verificationStatus)
            .put("deviceId", deviceId)
        return postRpc("ht_register_customer", JSONObject().put("p_payload", payload))
    }

    suspend fun loginCustomer(identifier: String, password: String, deviceId: String): Result<JSONObject> =
        postRpc(
            "ht_login_customer",
            JSONObject()
                .put("p_identifier", identifier)
                .put("p_password", password)
                .put("p_device_id", deviceId)
        )

    suspend fun changePassword(token: String, newPassword: String): Result<JSONObject> =
        postRpc(
            "ht_change_password",
            JSONObject()
                .put("p_token", token)
                .put("p_new_password", newPassword)
        )

    suspend fun resetCustomerPassword(mobile: String, newPassword: String): Result<JSONObject> =
        postRpc(
            "ht_reset_customer_password",
            JSONObject()
                .put("p_mobile", mobile)
                .put("p_new_password", newPassword)
        )

    suspend fun syncPush(token: String, payload: JSONObject): Result<JSONObject> =
        postRpc(
            "ht_sync_push",
            JSONObject()
                .put("p_token", token)
                .put("p_payload", payload)
        )

    suspend fun syncPull(token: String): Result<JSONObject> =
        postRpc(
            "ht_sync_pull",
            JSONObject().put("p_token", token)
        )

    companion object {
        private const val PLACEHOLDER = "SET_IN_AI_STUDIO_SECRETS"
    }
}
