package com.example.data.remote

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

enum class SubscriptionPlan(
    val code: String,
    val title: String,
    val pricePkr: Int,
    val maxDevices: Int,
    val validityLabel: String
) {
    ONE_MOBILE(
        code = "1_MOBILE",
        title = "1 MOBILE",
        pricePkr = 1500,
        maxDevices = 1,
        validityLabel = "Rs.1500 - 99999 DIN"
    ),
    FOUR_MOBILE(
        code = "4_MOBILE",
        title = "4 MOBILE",
        pricePkr = 5000,
        maxDevices = 4,
        validityLabel = "Rs.5000 - 99999 DIN"
    )
}

enum class PaymentMethodOption(val label: String) {
    JAZZCASH("JazzCash"),
    EASYPAISA("Easypaisa"),
    BANK("Bank")
}

data class SupabaseAuthSession(
    val accessToken: String,
    val refreshToken: String,
    val email: String
)

data class SignupOtpChallenge(
    val email: String,
    val verifyType: String
)

data class DeviceRow(
    val email: String,
    val deviceId: String,
    val plan: String,
    val createdAt: String
)

data class AdminPaymentRequest(
    val id: String,
    val email: String,
    val deviceId: String,
    val plan: String,
    val amountPkr: Int,
    val paymentMethod: String,
    val senderNumber: String,
    val trxId: String,
    val status: String,
    val createdAt: String
)

data class AdminUserRecord(
    val email: String,
    val plan: String,
    val isPro: Boolean,
    val isBlocked: Boolean,
    val isAdmin: Boolean,
    val createdAt: String,
    val devices: List<DeviceRow>
)

data class AdminDashboardData(
    val totalUsers: Int,
    val pendingPaymentsCount: Int,
    val proUsersCount: Int,
    val pendingPayments: List<AdminPaymentRequest>,
    val allPayments: List<AdminPaymentRequest>,
    val users: List<AdminUserRecord>
)

sealed interface AccessEvaluation {
    data class Unlocked(
        val plan: String,
        val isAdmin: Boolean,
        val activeDeviceCount: Int,
        val maxDevices: Int
    ) : AccessEvaluation

    data class PaymentRequired(
        val plan: String,
        val hasPendingPayment: Boolean
    ) : AccessEvaluation

    data class DeviceBlocked(
        val plan: String,
        val message: String
    ) : AccessEvaluation

    data class AccountBlocked(
        val message: String
    ) : AccessEvaluation

    data class Error(val message: String) : AccessEvaluation
}

object DeviceIdProvider {
    @SuppressLint("HardwareIds")
    fun getUniqueDeviceId(context: Context): String {
        val androidId = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        ) ?: "unknown-device"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(androidId.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }.take(16).uppercase()
        return "AFMIR-$hex"
    }
}

class SupabaseClient {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val supabaseUrl: String
        get() = BuildConfig.NEXT_PUBLIC_SUPABASE_URL.trim().trimEnd('/')

    private val supabaseKey: String
        get() = BuildConfig.NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY.trim()

    fun isConfigured(): Boolean {
        return supabaseUrl.startsWith("https://") &&
            !supabaseUrl.contains("YOUR_SUPABASE_URL") &&
            supabaseKey.isNotBlank() &&
            !supabaseKey.contains("YOUR_SUPABASE_PUBLISHABLE_KEY")
    }

    suspend fun signUpWithEmailPassword(
        email: String,
        password: String
    ): Result<SignupOtpChallenge> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("Supabase Secrets missing. Add NEXT_PUBLIC_SUPABASE_URL & NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY in AI Studio Secrets.")
            )
        }
        val cleanEmail = email.trim().lowercase()
        val body = JSONObject().apply {
            put("email", cleanEmail)
            put("password", password)
        }.toString()

        val request = Request.Builder()
            .url("$supabaseUrl/auth/v1/signup")
            .addHeader("apikey", supabaseKey)
            .addHeader("Authorization", "Bearer $supabaseKey")
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody(jsonMediaType))
            .build()

        runCatching {
            var verifyType = "signup"
            httpClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(parseSupabaseError(raw, "Signup failed (${response.code})"))
                }
                val json = JSONObject(raw)
                // If Supabase project has Confirm Email turned OFF, signup returns access_token immediately.
                // Send a real 6-digit email OTP explicitly so the user still completes OTP verification.
                val immediateToken = json.optString("access_token")
                if (immediateToken.isNotBlank()) {
                    verifyType = "email"
                } else {
                    // Check if user already existed (Supabase returns empty identities array without sending email)
                    val identities = json.optJSONArray("identities")
                    if (identities != null && identities.length() == 0) {
                        throw IllegalStateException("Ye Email pehle se registered hai. Login karein ya Forget Password use karein.")
                    }
                }
            }
            if (verifyType == "email") {
                sendEmailOtpInternal(cleanEmail, createUser = false)
            }
            SignupOtpChallenge(email = cleanEmail, verifyType = verifyType)
        }
    }

    suspend fun verifySignupOtp(
        email: String,
        otpCode: String,
        preferredType: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase Secrets missing."))
        }
        val cleanEmail = email.trim().lowercase()
        val cleanOtp = otpCode.trim()

        runCatching {
            val session = runCatching {
                verifyOtpWithType(cleanEmail, cleanOtp, preferredType)
            }.getOrElse { firstErr ->
                val fallbackType = if (preferredType == "signup") "email" else "signup"
                runCatching {
                    verifyOtpWithType(cleanEmail, cleanOtp, fallbackType)
                }.getOrElse {
                    throw firstErr
                }
            }

            // Create initial non-PRO user profile row in public.users
            val createBody = JSONObject().apply {
                put("email", cleanEmail)
                put("plan", SubscriptionPlan.ONE_MOBILE.code)
                put("is_pro", false)
                put("is_blocked", false)
                put("is_admin", false)
            }.toString()
            val createReq = Request.Builder()
                .url("$supabaseUrl/rest/v1/users")
                .addHeader("apikey", supabaseKey)
                .addHeader("Authorization", "Bearer ${session.accessToken}")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "resolution=ignore-duplicates,return=minimal")
                .post(createBody.toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(createReq).execute().close()

            // Sign out temporary verification token so user signs in cleanly on Login Screen
            revokeTokenQuietly(session.accessToken)
        }
    }

    suspend fun signInUserWithPassword(
        email: String,
        password: String
    ): Result<SupabaseAuthSession> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("Supabase Secrets missing. Add NEXT_PUBLIC_SUPABASE_URL & NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY in AI Studio Secrets.")
            )
        }
        val cleanEmail = email.trim().lowercase()
        val body = JSONObject().apply {
            put("email", cleanEmail)
            put("password", password)
        }.toString()

        val request = Request.Builder()
            .url("$supabaseUrl/auth/v1/token?grant_type=password")
            .addHeader("apikey", supabaseKey)
            .addHeader("Authorization", "Bearer $supabaseKey")
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody(jsonMediaType))
            .build()

        runCatching {
            httpClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val lower = raw.lowercase()
                    val friendly = when {
                        lower.contains("email not confirmed") ->
                            "Pehle apni Email par aaya OTP verify karein."
                        lower.contains("invalid_grant") ||
                            lower.contains("invalid login credentials") ||
                            response.code == 400 ->
                            "Password Galat Hai, Dobara Likho"
                        else -> parseSupabaseError(raw, "Password Galat Hai, Dobara Likho")
                    }
                    throw IllegalStateException(friendly)
                }
                parseAuthSession(raw, cleanEmail)
            }
        }
    }

    suspend fun sendPasswordRecoveryOtp(email: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase Secrets missing."))
        }
        val cleanEmail = email.trim().lowercase()
        val body = JSONObject().apply {
            put("email", cleanEmail)
        }.toString()

        val request = Request.Builder()
            .url("$supabaseUrl/auth/v1/recover")
            .addHeader("apikey", supabaseKey)
            .addHeader("Authorization", "Bearer $supabaseKey")
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody(jsonMediaType))
            .build()

        runCatching {
            httpClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(parseSupabaseError(raw, "Failed to send recovery OTP (${response.code})"))
                }
            }
        }
    }

    suspend fun verifyRecoveryOtp(email: String, otpCode: String): Result<String> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) {
                return@withContext Result.failure(IllegalStateException("Supabase Secrets missing."))
            }
            val cleanEmail = email.trim().lowercase()
            val cleanOtp = otpCode.trim()

            runCatching {
                val session = runCatching {
                    verifyOtpWithType(cleanEmail, cleanOtp, "recovery")
                }.getOrElse { firstErr ->
                    runCatching {
                        verifyOtpWithType(cleanEmail, cleanOtp, "email")
                    }.getOrElse {
                        throw firstErr
                    }
                }
                session.accessToken
            }
        }

    suspend fun updatePasswordWithRecoveryToken(
        recoveryAccessToken: String,
        newPassword: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase Secrets missing."))
        }
        val body = JSONObject().apply {
            put("password", newPassword)
        }.toString()

        val request = Request.Builder()
            .url("$supabaseUrl/auth/v1/user")
            .addHeader("apikey", supabaseKey)
            .addHeader("Authorization", "Bearer $recoveryAccessToken")
            .addHeader("Content-Type", "application/json")
            .put(body.toRequestBody(jsonMediaType))
            .build()

        runCatching {
            httpClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(parseSupabaseError(raw, "Password update failed (${response.code})"))
                }
            }
            revokeTokenQuietly(recoveryAccessToken)
        }
    }

    private fun sendEmailOtpInternal(cleanEmail: String, createUser: Boolean) {
        val body = JSONObject().apply {
            put("email", cleanEmail)
            put("create_user", createUser)
        }.toString()

        val request = Request.Builder()
            .url("$supabaseUrl/auth/v1/otp")
            .addHeader("apikey", supabaseKey)
            .addHeader("Authorization", "Bearer $supabaseKey")
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody(jsonMediaType))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException(parseSupabaseError(raw, "Failed to send OTP (${response.code})"))
            }
        }
    }

    private fun verifyOtpWithType(
        cleanEmail: String,
        cleanOtp: String,
        type: String
    ): SupabaseAuthSession {
        val body = JSONObject().apply {
            put("email", cleanEmail)
            put("token", cleanOtp)
            put("type", type)
        }.toString()

        val request = Request.Builder()
            .url("$supabaseUrl/auth/v1/verify")
            .addHeader("apikey", supabaseKey)
            .addHeader("Authorization", "Bearer $supabaseKey")
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody(jsonMediaType))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException(parseSupabaseError(raw, "Invalid or expired OTP (${response.code})"))
            }
            return parseAuthSession(raw, cleanEmail)
        }
    }

    private fun revokeTokenQuietly(token: String) {
        runCatching {
            val logoutReq = Request.Builder()
                .url("$supabaseUrl/auth/v1/logout")
                .addHeader("apikey", supabaseKey)
                .addHeader("Authorization", "Bearer $token")
                .post("{}".toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(logoutReq).execute().close()
        }
    }

    suspend fun sendEmailOtp(email: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("Supabase Secrets missing. Add NEXT_PUBLIC_SUPABASE_URL & NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY in AI Studio Secrets.")
            )
        }
        val cleanEmail = email.trim().lowercase()
        runCatching {
            sendEmailOtpInternal(cleanEmail, createUser = true)
        }
    }

    suspend fun verifyEmailOtp(email: String, otpCode: String): Result<SupabaseAuthSession> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) {
                return@withContext Result.failure(IllegalStateException("Supabase Secrets missing."))
            }
            val cleanEmail = email.trim().lowercase()
            runCatching {
                verifyOtpWithType(cleanEmail, otpCode.trim(), "email")
            }
        }

    suspend fun signInAdminWithPassword(email: String, password: String): Result<SupabaseAuthSession> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) {
                return@withContext Result.failure(IllegalStateException("Supabase Secrets missing."))
            }
            val cleanEmail = email.trim().lowercase()
            val body = JSONObject().apply {
                put("email", cleanEmail)
                put("password", password)
            }.toString()

            val request = Request.Builder()
                .url("$supabaseUrl/auth/v1/token?grant_type=password")
                .addHeader("apikey", supabaseKey)
                .addHeader("Authorization", "Bearer $supabaseKey")
                .addHeader("Content-Type", "application/json")
                .post(body.toRequestBody(jsonMediaType))
                .build()

            runCatching {
                val session = httpClient.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IllegalStateException(parseSupabaseError(raw, "Invalid Admin credentials (${response.code})"))
                    }
                    parseAuthSession(raw, cleanEmail)
                }

                // Verify user has is_admin = true in public.users
                val encodedEmail = urlEncode(cleanEmail)
                val checkReq = Request.Builder()
                    .url("$supabaseUrl/rest/v1/users?email=eq.$encodedEmail&select=email,is_admin")
                    .addHeader("apikey", supabaseKey)
                    .addHeader("Authorization", "Bearer ${session.accessToken}")
                    .get()
                    .build()

                httpClient.newCall(checkReq).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException(parseSupabaseError(raw, "Admin check failed (${resp.code})"))
                    }
                    val arr = JSONArray(raw)
                    val isAdmin = arr.length() > 0 && arr.getJSONObject(0).optBoolean("is_admin", false)
                    if (!isAdmin) {
                        throw IllegalStateException("Ye account Admin nahi hai (is_admin = false).")
                    }
                }
                session
            }
        }

    suspend fun refreshSession(refreshToken: String): Result<SupabaseAuthSession> =
        withContext(Dispatchers.IO) {
            if (!isConfigured() || refreshToken.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Cannot refresh session."))
            }
            val body = JSONObject().apply {
                put("refresh_token", refreshToken)
            }.toString()

            val request = Request.Builder()
                .url("$supabaseUrl/auth/v1/token?grant_type=refresh_token")
                .addHeader("apikey", supabaseKey)
                .addHeader("Authorization", "Bearer $supabaseKey")
                .addHeader("Content-Type", "application/json")
                .post(body.toRequestBody(jsonMediaType))
                .build()

            runCatching {
                httpClient.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IllegalStateException(parseSupabaseError(raw, "Session expired (${response.code})"))
                    }
                    parseAuthSession(raw, "")
                }
            }
        }

    /**
     * Strict Lock Gate:
     * 1. Ensures row exists in `users`.
     * 2. Checks `is_blocked` -> AccountBlocked.
     * 3. Checks `is_pro` (or approved payment_requests) -> if false, returns PaymentRequired (NO keyboard access!).
     * 4. If PRO approved -> checks `devices` count against plan (1_MOBILE or 4_MOBILE) and registers `device_id`.
     */
    suspend fun evaluateUserAccess(
        accessToken: String,
        email: String,
        deviceId: String
    ): AccessEvaluation = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext AccessEvaluation.Error("Supabase Secrets not configured.")
        }

        val cleanEmail = email.trim().lowercase()
        val encodedEmail = urlEncode(cleanEmail)

        // 1. Fetch or create user profile in `users`
        var userProfile = fetchUserProfile(accessToken, encodedEmail)
        if (userProfile == null) {
            val createBody = JSONObject().apply {
                put("email", cleanEmail)
                put("plan", SubscriptionPlan.ONE_MOBILE.code)
                put("is_pro", false)
                put("is_blocked", false)
                put("is_admin", false)
            }.toString()
            val createReq = Request.Builder()
                .url("$supabaseUrl/rest/v1/users")
                .addHeader("apikey", supabaseKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "resolution=ignore-duplicates,return=representation")
                .post(createBody.toRequestBody(jsonMediaType))
                .build()

            try {
                httpClient.newCall(createReq).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        return@withContext AccessEvaluation.Error(
                            parseSupabaseError(raw, "Users table check failed (${resp.code})")
                        )
                    }
                }
                userProfile = fetchUserProfile(accessToken, encodedEmail)
            } catch (e: Exception) {
                return@withContext AccessEvaluation.Error(e.message ?: "Failed to verify user profile")
            }
        }

        // 2. Fetch payment requests for this email
        val userPayments = fetchUserPaymentRequests(accessToken, encodedEmail)
        val approvedPayment = userPayments.firstOrNull { it.status.equals("approved", ignoreCase = true) }
        val hasPendingPayment = userPayments.any { it.status.equals("pending", ignoreCase = true) }

        val isBlocked = userProfile?.isBlocked == true
        if (isBlocked) {
            return@withContext AccessEvaluation.AccountBlocked(
                "Aapka Account Admin ki taraf se BLOCK hai. WhatsApp par Ateeq Rahman se rabta karein."
            )
        }

        val isAdmin = userProfile?.isAdmin == true
        if (isAdmin) {
            return@withContext AccessEvaluation.Unlocked(
                plan = SubscriptionPlan.FOUR_MOBILE.code,
                isAdmin = true,
                activeDeviceCount = 0,
                maxDevices = 4
            )
        }
        val isProApproved = userProfile?.isPro == true || approvedPayment != null
        val resolvedPlanCode = when {
            userProfile?.plan == SubscriptionPlan.FOUR_MOBILE.code -> SubscriptionPlan.FOUR_MOBILE.code
            approvedPayment?.plan == SubscriptionPlan.FOUR_MOBILE.code -> SubscriptionPlan.FOUR_MOBILE.code
            else -> SubscriptionPlan.ONE_MOBILE.code
        }

        // Strict Lock: Without Admin-approved PRO, app stays locked on Payment Screen!
        if (!isProApproved) {
            return@withContext AccessEvaluation.PaymentRequired(
                plan = resolvedPlanCode,
                hasPendingPayment = hasPendingPayment
            )
        }

        // 3. Enforce Device Lock on `devices` table
        val devicesReq = Request.Builder()
            .url("$supabaseUrl/rest/v1/devices?email=eq.$encodedEmail&select=email,device_id,plan,created_at")
            .addHeader("apikey", supabaseKey)
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()

        val existingDevices = try {
            httpClient.newCall(devicesReq).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext AccessEvaluation.Error(
                        parseSupabaseError(raw, "Devices table error (${resp.code})")
                    )
                }
                parseDeviceRows(raw)
            }
        } catch (e: Exception) {
            return@withContext AccessEvaluation.Error(e.message ?: "Network error reading devices")
        }

        val maxLimit = if (resolvedPlanCode == SubscriptionPlan.FOUR_MOBILE.code) 4 else 1
        val alreadyRegistered = existingDevices.any { it.deviceId == deviceId }

        if (alreadyRegistered) {
            return@withContext if (existingDevices.size <= maxLimit) {
                AccessEvaluation.Unlocked(
                    plan = resolvedPlanCode,
                    isAdmin = isAdmin,
                    activeDeviceCount = existingDevices.size,
                    maxDevices = maxLimit
                )
            } else {
                AccessEvaluation.DeviceBlocked(
                    plan = resolvedPlanCode,
                    message = blockMessageForPlan(maxLimit)
                )
            }
        }

        if (existingDevices.size >= maxLimit) {
            return@withContext AccessEvaluation.DeviceBlocked(
                plan = resolvedPlanCode,
                message = blockMessageForPlan(maxLimit)
            )
        }

        // Register this device_id
        val insertBody = JSONObject().apply {
            put("email", cleanEmail)
            put("device_id", deviceId)
            put("plan", resolvedPlanCode)
        }.toString()

        val insertReq = Request.Builder()
            .url("$supabaseUrl/rest/v1/devices")
            .addHeader("apikey", supabaseKey)
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=minimal")
            .post(insertBody.toRequestBody(jsonMediaType))
            .build()

        try {
            httpClient.newCall(insertReq).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext AccessEvaluation.Error(
                        parseSupabaseError(raw, "Could not register device (${resp.code})")
                    )
                }
            }
            AccessEvaluation.Unlocked(
                plan = resolvedPlanCode,
                isAdmin = isAdmin,
                activeDeviceCount = existingDevices.size + 1,
                maxDevices = maxLimit
            )
        } catch (e: Exception) {
            AccessEvaluation.Error(e.message ?: "Failed to register device")
        }
    }

    suspend fun logoutDevice(
        accessToken: String,
        email: String,
        deviceId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext Result.success(Unit)
        val encodedEmail = urlEncode(email.trim().lowercase())
        val encodedDevice = urlEncode(deviceId)

        val deleteReq = Request.Builder()
            .url("$supabaseUrl/rest/v1/devices?email=eq.$encodedEmail&device_id=eq.$encodedDevice")
            .addHeader("apikey", supabaseKey)
            .addHeader("Authorization", "Bearer $accessToken")
            .delete()
            .build()

        val res = runCatching {
            httpClient.newCall(deleteReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val raw = resp.body?.string().orEmpty()
                    throw IllegalStateException(parseSupabaseError(raw, "Failed to logout device (${resp.code})"))
                }
            }
        }

        runCatching {
            val logoutReq = Request.Builder()
                .url("$supabaseUrl/auth/v1/logout")
                .addHeader("apikey", supabaseKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .post("{}".toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(logoutReq).execute().close()
        }

        res
    }

    suspend fun submitPaymentRequest(
        accessToken: String,
        email: String,
        deviceId: String,
        plan: SubscriptionPlan,
        method: PaymentMethodOption,
        senderNumber: String,
        trxId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase Secrets missing."))
        }
        val authHeader = if (accessToken.isNotBlank()) "Bearer $accessToken" else "Bearer $supabaseKey"
        val body = JSONObject().apply {
            put("email", email.trim().lowercase())
            put("device_id", deviceId)
            put("plan", plan.code)
            put("amount_pkr", plan.pricePkr)
            put("payment_method", method.label)
            put("sender_number", senderNumber.trim())
            put("trx_id", trxId.trim())
            put("status", "pending")
        }.toString()

        val request = Request.Builder()
            .url("$supabaseUrl/rest/v1/payment_requests")
            .addHeader("apikey", supabaseKey)
            .addHeader("Authorization", authHeader)
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=minimal")
            .post(body.toRequestBody(jsonMediaType))
            .build()

        runCatching {
            httpClient.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException(parseSupabaseError(raw, "Payment request failed (${resp.code})"))
                }
            }
        }
    }

    // ==================== ADMIN APIs ====================

    suspend fun fetchAdminDashboard(accessToken: String): Result<AdminDashboardData> =
        withContext(Dispatchers.IO) {
            runCatching {
                val usersArr = getJsonArray(
                    accessToken,
                    "$supabaseUrl/rest/v1/users?select=email,plan,is_pro,is_blocked,is_admin,created_at&order=created_at.desc"
                )
                val paymentsArr = getJsonArray(
                    accessToken,
                    "$supabaseUrl/rest/v1/payment_requests?select=id,email,device_id,plan,amount_pkr,payment_method,sender_number,trx_id,status,created_at&order=created_at.desc"
                )
                val devicesArr = getJsonArray(
                    accessToken,
                    "$supabaseUrl/rest/v1/devices?select=email,device_id,plan,created_at&order=created_at.desc"
                )

                val allDevices = parseDeviceRows(devicesArr.toString())
                val devicesByEmail = allDevices.groupBy { it.email.lowercase() }

                val allPayments = parsePaymentRequests(paymentsArr)
                val pendingPayments = allPayments.filter { it.status.equals("pending", ignoreCase = true) }

                val users = mutableListOf<AdminUserRecord>()
                for (i in 0 until usersArr.length()) {
                    val obj = usersArr.getJSONObject(i)
                    val uEmail = obj.optString("email")
                    users.add(
                        AdminUserRecord(
                            email = uEmail,
                            plan = obj.optString("plan", SubscriptionPlan.ONE_MOBILE.code),
                            isPro = obj.optBoolean("is_pro", false),
                            isBlocked = obj.optBoolean("is_blocked", false),
                            isAdmin = obj.optBoolean("is_admin", false),
                            createdAt = obj.optString("created_at"),
                            devices = devicesByEmail[uEmail.lowercase()].orEmpty()
                        )
                    )
                }

                AdminDashboardData(
                    totalUsers = users.size,
                    pendingPaymentsCount = pendingPayments.size,
                    proUsersCount = users.count { it.isPro },
                    pendingPayments = pendingPayments,
                    allPayments = allPayments,
                    users = users
                )
            }
        }

    suspend fun approvePaymentRequest(
        accessToken: String,
        payment: AdminPaymentRequest
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val patchPaymentBody = JSONObject().apply {
                put("status", "approved")
            }.toString()
            executePatch(
                accessToken = accessToken,
                url = "$supabaseUrl/rest/v1/payment_requests?id=eq.${urlEncode(payment.id)}",
                jsonBody = patchPaymentBody
            )

            val upsertUserBody = JSONObject().apply {
                put("email", payment.email.trim().lowercase())
                put("plan", payment.plan)
                put("is_pro", true)
                put("is_blocked", false)
            }.toString()
            val req = Request.Builder()
                .url("$supabaseUrl/rest/v1/users")
                .addHeader("apikey", supabaseKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
                .post(upsertUserBody.toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException(parseSupabaseError(resp.body?.string().orEmpty(), "Failed to activate PRO"))
                }
            }
        }
    }

    suspend fun rejectPaymentRequest(accessToken: String, paymentId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = JSONObject().apply { put("status", "rejected") }.toString()
                executePatch(
                    accessToken = accessToken,
                    url = "$supabaseUrl/rest/v1/payment_requests?id=eq.${urlEncode(paymentId)}",
                    jsonBody = body
                )
            }
        }

    suspend fun setUserProStatus(accessToken: String, email: String, isPro: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = JSONObject().apply { put("is_pro", isPro) }.toString()
                executePatch(
                    accessToken = accessToken,
                    url = "$supabaseUrl/rest/v1/users?email=eq.${urlEncode(email.lowercase())}",
                    jsonBody = body
                )
            }
        }

    suspend fun setUserPlan(accessToken: String, email: String, planCode: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = JSONObject().apply { put("plan", planCode) }.toString()
                val encodedEmail = urlEncode(email.lowercase())
                executePatch(
                    accessToken = accessToken,
                    url = "$supabaseUrl/rest/v1/users?email=eq.$encodedEmail",
                    jsonBody = body
                )
                executePatch(
                    accessToken = accessToken,
                    url = "$supabaseUrl/rest/v1/devices?email=eq.$encodedEmail",
                    jsonBody = body
                )
            }
        }

    suspend fun setUserBlocked(accessToken: String, email: String, isBlocked: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = JSONObject().apply { put("is_blocked", isBlocked) }.toString()
                executePatch(
                    accessToken = accessToken,
                    url = "$supabaseUrl/rest/v1/users?email=eq.${urlEncode(email.lowercase())}",
                    jsonBody = body
                )
            }
        }

    suspend fun adminDeleteDevice(accessToken: String, email: String, deviceId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("$supabaseUrl/rest/v1/devices?email=eq.${urlEncode(email.lowercase())}&device_id=eq.${urlEncode(deviceId)}")
                    .addHeader("apikey", supabaseKey)
                    .addHeader("Authorization", "Bearer $accessToken")
                    .delete()
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException(parseSupabaseError(resp.body?.string().orEmpty(), "Failed to delete device"))
                    }
                }
            }
        }

    suspend fun adminResetUserPassword(
        accessToken: String,
        targetEmail: String,
        newPassword: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject().apply {
                put("target_email", targetEmail.trim().lowercase())
                put("new_password", newPassword)
            }.toString()
            val req = Request.Builder()
                .url("$supabaseUrl/rest/v1/rpc/admin_reset_user_password")
                .addHeader("apikey", supabaseKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .addHeader("Content-Type", "application/json")
                .post(body.toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException(
                        parseSupabaseError(
                            raw,
                            "Direct RPC reset unavailable. Send Reset OTP Email instead."
                        )
                    )
                }
            }
        }
    }

    // ==================== HELPERS ====================

    private data class UserProfileRow(
        val email: String,
        val plan: String,
        val isPro: Boolean,
        val isBlocked: Boolean,
        val isAdmin: Boolean
    )

    private fun fetchUserProfile(accessToken: String, encodedEmail: String): UserProfileRow? {
        val req = Request.Builder()
            .url("$supabaseUrl/rest/v1/users?email=eq.$encodedEmail&select=email,plan,is_pro,is_blocked,is_admin")
            .addHeader("apikey", supabaseKey)
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()

        return runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val arr = JSONArray(resp.body?.string().orEmpty())
                if (arr.length() == 0) return@use null
                val obj = arr.getJSONObject(0)
                UserProfileRow(
                    email = obj.optString("email"),
                    plan = obj.optString("plan", SubscriptionPlan.ONE_MOBILE.code),
                    isPro = obj.optBoolean("is_pro", false),
                    isBlocked = obj.optBoolean("is_blocked", false),
                    isAdmin = obj.optBoolean("is_admin", false)
                )
            }
        }.getOrNull()
    }

    private fun fetchUserPaymentRequests(accessToken: String, encodedEmail: String): List<AdminPaymentRequest> {
        val req = Request.Builder()
            .url("$supabaseUrl/rest/v1/payment_requests?email=eq.$encodedEmail&select=id,email,device_id,plan,amount_pkr,payment_method,sender_number,trx_id,status,created_at&order=created_at.desc")
            .addHeader("apikey", supabaseKey)
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()

        return runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                parsePaymentRequests(JSONArray(resp.body?.string().orEmpty()))
            }
        }.getOrDefault(emptyList())
    }

    private fun getJsonArray(accessToken: String, url: String): JSONArray {
        val req = Request.Builder()
            .url(url)
            .addHeader("apikey", supabaseKey)
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()
        httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseSupabaseError(raw, "Supabase query error (${resp.code})"))
            }
            return JSONArray(raw)
        }
    }

    private fun executePatch(accessToken: String, url: String, jsonBody: String) {
        val req = Request.Builder()
            .url(url)
            .addHeader("apikey", supabaseKey)
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=minimal")
            .patch(jsonBody.toRequestBody(jsonMediaType))
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseSupabaseError(resp.body?.string().orEmpty(), "Update failed (${resp.code})"))
            }
        }
    }

    private fun parseAuthSession(raw: String, fallbackEmail: String): SupabaseAuthSession {
        val json = JSONObject(raw)
        val accessToken = json.optString("access_token")
        val refreshToken = json.optString("refresh_token")
        val userEmail = json.optJSONObject("user")?.optString("email")
            ?.takeIf { it.isNotBlank() } ?: fallbackEmail
        if (accessToken.isBlank()) {
            throw IllegalStateException("Supabase did not return an access token.")
        }
        return SupabaseAuthSession(
            accessToken = accessToken,
            refreshToken = refreshToken,
            email = userEmail
        )
    }

    private fun parseDeviceRows(rawJson: String): List<DeviceRow> {
        val arr = JSONArray(rawJson)
        val list = mutableListOf<DeviceRow>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            list.add(
                DeviceRow(
                    email = obj.optString("email"),
                    deviceId = obj.optString("device_id"),
                    plan = obj.optString("plan", SubscriptionPlan.ONE_MOBILE.code),
                    createdAt = obj.optString("created_at")
                )
            )
        }
        return list
    }

    private fun parsePaymentRequests(arr: JSONArray): List<AdminPaymentRequest> {
        val list = mutableListOf<AdminPaymentRequest>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            list.add(
                AdminPaymentRequest(
                    id = obj.optString("id"),
                    email = obj.optString("email"),
                    deviceId = obj.optString("device_id"),
                    plan = obj.optString("plan", SubscriptionPlan.ONE_MOBILE.code),
                    amountPkr = obj.optInt("amount_pkr", 1500),
                    paymentMethod = obj.optString("payment_method"),
                    senderNumber = obj.optString("sender_number"),
                    trxId = obj.optString("trx_id"),
                    status = obj.optString("status", "pending"),
                    createdAt = obj.optString("created_at")
                )
            )
        }
        return list
    }

    private fun blockMessageForPlan(maxDevices: Int): String {
        return if (maxDevices <= 1) {
            "Ye Account pehle se 1 Mobile me open hai, pehle wale se Logout karo"
        } else {
            "Ye Account pehle se $maxDevices Mobiles me open hai, pehle kisi aik device se Logout karo"
        }
    }

    private fun parseSupabaseError(raw: String, fallback: String): String {
        return runCatching {
            val obj = JSONObject(raw)
            obj.optString("msg")
                .ifBlank { obj.optString("error_description") }
                .ifBlank { obj.optString("message") }
                .ifBlank { obj.optString("error") }
                .ifBlank { fallback }
        }.getOrDefault(fallback)
    }

    private fun urlEncode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
