package com.litedirts.launcher.auth

import com.litedirts.launcher.core.model.Account
import com.litedirts.launcher.core.model.AccountType
import com.litedirts.launcher.core.network.ApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class DeviceCodeAuth(
    val userCode: String,
    val deviceCode: String,
    val verificationUri: String,
    val expiresIn: Int,
    val interval: Int
)

data class MsaTokenResult(
    val accessToken: String,
    val refreshToken: String?
)

object MicrosoftAuth {
    private const val CLIENT_ID = "00000000402b5328"
    private const val SCOPE = "service::user.auth.xboxlive.com::MBI_SSL"

    private const val MSA_DEVICE_URL = "https://login.microsoftonline.com/consumers/oauth2/v2.0/devicecode"
    private const val MSA_TOKEN_URL = "https://login.microsoftonline.com/consumers/oauth2/v2.0/token"
    private const val XBL_AUTH_URL = "https://user.auth.xboxlive.com/user/authenticate"
    private const val XSTS_AUTH_URL = "https://xsts.auth.xboxlive.com/xsts/authorize"
    private const val MC_LOGIN_URL = "https://api.minecraftservices.com/authentication/login_with_xbox"
    private const val MC_ENTITLEMENTS_URL = "https://api.minecraftservices.com/entitlements/mcstore"
    private const val MC_PROFILE_URL = "https://api.minecraftservices.com/minecraft/profile"

    suspend fun startDeviceCodeFlow(): Result<DeviceCodeAuth> = withContext(Dispatchers.IO) {
        val params = mapOf(
            "client_id" to CLIENT_ID,
            "scope" to SCOPE
        )
        ApiClient.postForm(MSA_DEVICE_URL, params).mapCatching { json ->
            if (json.has("error")) {
                throw Exception(json.optString("error_description", json.getString("error")))
            }
            DeviceCodeAuth(
                userCode = json.getString("user_code"),
                deviceCode = json.getString("device_code"),
                verificationUri = json.optString("verification_uri", "https://microsoft.com/link"),
                expiresIn = json.optInt("expires_in", 900),
                interval = json.optInt("interval", 5)
            )
        }
    }

    suspend fun pollTokenOnce(deviceCode: String): Result<MsaTokenResult> = withContext(Dispatchers.IO) {
        val params = mapOf(
            "client_id" to CLIENT_ID,
            "grant_type" to "urn:ietf:params:oauth:grant-type:device_code",
            "device_code" to deviceCode
        )
        ApiClient.postForm(MSA_TOKEN_URL, params).mapCatching { json ->
            if (json.has("access_token")) {
                MsaTokenResult(
                    accessToken = json.getString("access_token"),
                    refreshToken = json.optString("refresh_token").takeIf { it.isNotBlank() }
                )
            } else {
                throw Exception(json.optString("error", "authorization_pending"))
            }
        }
    }

    suspend fun refreshAccessToken(refreshToken: String): Result<MsaTokenResult> = withContext(Dispatchers.IO) {
        val params = mapOf(
            "client_id" to CLIENT_ID,
            "grant_type" to "refresh_token",
            "refresh_token" to refreshToken,
            "scope" to SCOPE
        )
        ApiClient.postForm(MSA_TOKEN_URL, params).mapCatching { json ->
            if (json.has("access_token")) {
                MsaTokenResult(
                    accessToken = json.getString("access_token"),
                    refreshToken = json.optString("refresh_token").takeIf { it.isNotBlank() } ?: refreshToken
                )
            } else {
                throw Exception(json.optString("error_description", json.optString("error", "Token refresh failed")))
            }
        }
    }

    /**
     * Polls Microsoft OAuth until authorization succeeds, expires, or fails, then completes
     * the official Xbox Live -> XSTS -> Minecraft Services authentication chain.
     */
    suspend fun awaitAndCompleteSignIn(
        deviceAuth: DeviceCodeAuth,
        onStatusUpdate: (String) -> Unit
    ): Result<Account> = withContext(Dispatchers.IO) {
        val deadline = System.currentTimeMillis() + (deviceAuth.expiresIn * 1000L)
        var pollDelayMs = (deviceAuth.interval.coerceAtLeast(3)) * 1000L

        var msaToken: MsaTokenResult? = null
        while (System.currentTimeMillis() < deadline) {
            delay(pollDelayMs)
            val pollRes = pollTokenOnce(deviceAuth.deviceCode)
            if (pollRes.isSuccess) {
                msaToken = pollRes.getOrThrow()
                break
            } else {
                val err = pollRes.exceptionOrNull()?.message ?: "authorization_pending"
                when (err) {
                    "authorization_pending" -> Unit
                    "slow_down" -> pollDelayMs += 2000L
                    else -> return@withContext Result.failure(Exception("Microsoft OAuth error: $err"))
                }
            }
        }

        val token = msaToken ?: return@withContext Result.failure(Exception("Device code expired before sign-in completed."))
        completeXboxToMinecraftChain(token, onStatusUpdate)
    }

    suspend fun refreshAccountSession(
        refreshToken: String,
        onStatusUpdate: (String) -> Unit = {}
    ): Result<Account> = withContext(Dispatchers.IO) {
        onStatusUpdate("Refreshing Microsoft session...")
        val refreshed = refreshAccessToken(refreshToken).getOrElse {
            return@withContext Result.failure(it)
        }
        completeXboxToMinecraftChain(refreshed, onStatusUpdate)
    }

    private suspend fun completeXboxToMinecraftChain(
        token: MsaTokenResult,
        onStatusUpdate: (String) -> Unit
    ): Result<Account> {
        onStatusUpdate("Authenticating with Xbox Live...")
        val xblResult = authenticateXboxLive(token.accessToken).getOrElse {
            return Result.failure(it)
        }

        onStatusUpdate("Obtaining XSTS security token...")
        val xstsResult = authorizeXsts(xblResult.first).getOrElse {
            return Result.failure(it)
        }

        onStatusUpdate("Exchanging XSTS token with Minecraft Services...")
        val mcAccessToken = loginWithXbox(xstsResult.second, xstsResult.first).getOrElse {
            return Result.failure(it)
        }

        onStatusUpdate("Verifying Minecraft Java Edition ownership...")
        val hasGame = checkEntitlements(mcAccessToken).getOrElse { false }
        if (!hasGame) {
            return Result.failure(Exception("This Microsoft account does not own Minecraft: Java Edition."))
        }

        onStatusUpdate("Loading Minecraft player profile...")
        val profile = fetchMinecraftProfile(mcAccessToken).getOrElse {
            return Result.failure(it)
        }

        return Result.success(
            Account(
                id = "msa_${profile.uuid}",
                username = profile.username,
                uuid = profile.uuid,
                type = AccountType.MICROSOFT,
                accessToken = mcAccessToken,
                refreshToken = token.refreshToken,
                skinUrl = profile.skinUrl ?: "https://minotar.net/helm/${profile.username}/128.png",
                isSelected = true
            )
        )
    }

    private suspend fun authenticateXboxLive(msaAccessToken: String): Result<Pair<String, String>> {
        val payload = JSONObject().apply {
            put("Properties", JSONObject().apply {
                put("AuthMethod", "RPS")
                put("SiteName", "user.auth.xboxlive.com")
                put("RpsTicket", "d=$msaAccessToken")
            })
            put("RelyingParty", "http://auth.xboxlive.com")
            put("TokenType", "JWT")
        }
        return ApiClient.postJson(XBL_AUTH_URL, payload).mapCatching { json ->
            val token = json.getString("Token")
            val uhs = json.getJSONObject("DisplayClaims")
                .getJSONArray("xui")
                .getJSONObject(0)
                .getString("uhs")
            token to uhs
        }
    }

    private suspend fun authorizeXsts(xblToken: String): Result<Pair<String, String>> {
        val payload = JSONObject().apply {
            put("Properties", JSONObject().apply {
                put("SandboxId", "RETAIL")
                put("UserTokens", JSONArray().put(xblToken))
            })
            put("RelyingParty", "rp://api.minecraftservices.com/")
            put("TokenType", "JWT")
        }
        return ApiClient.postJson(XSTS_AUTH_URL, payload).mapCatching { json ->
            val token = json.getString("Token")
            val uhs = json.getJSONObject("DisplayClaims")
                .getJSONArray("xui")
                .getJSONObject(0)
                .getString("uhs")
            token to uhs
        }
    }

    private suspend fun loginWithXbox(uhs: String, xstsToken: String): Result<String> {
        val payload = JSONObject().apply {
            put("identityToken", "XBL3.0 x=$uhs;$xstsToken")
        }
        return ApiClient.postJson(MC_LOGIN_URL, payload).mapCatching { json ->
            json.getString("access_token")
        }
    }

    private suspend fun checkEntitlements(mcAccessToken: String): Result<Boolean> {
        return ApiClient.fetchJson(
            MC_ENTITLEMENTS_URL,
            headers = mapOf("Authorization" to "Bearer $mcAccessToken")
        ).mapCatching { json ->
            val items = json.optJSONArray("items") ?: JSONArray()
            var owned = false
            for (i in 0 until items.length()) {
                val name = items.getJSONObject(i).optString("name", "")
                if (name == "game_minecraft" || name == "product_minecraft") {
                    owned = true
                    break
                }
            }
            owned
        }
    }

    private data class McProfile(val uuid: String, val username: String, val skinUrl: String?)

    private suspend fun fetchMinecraftProfile(mcAccessToken: String): Result<McProfile> {
        return ApiClient.fetchJson(
            MC_PROFILE_URL,
            headers = mapOf("Authorization" to "Bearer $mcAccessToken")
        ).mapCatching { json ->
            val rawId = json.getString("id")
            val formattedUuid = if (rawId.length == 32) {
                "${rawId.substring(0, 8)}-${rawId.substring(8, 12)}-${rawId.substring(12, 16)}-${rawId.substring(16, 20)}-${rawId.substring(20)}"
            } else rawId
            val name = json.getString("name")
            val skins = json.optJSONArray("skins")
            val skinUrl = if (skins != null && skins.length() > 0) {
                skins.getJSONObject(0).optString("url").takeIf { it.isNotBlank() }
            } else null
            McProfile(formattedUuid, name, skinUrl)
        }
    }

    fun redactTokens(text: String): String {
        return text
            .replace(Regex("--accessToken\\s+\\S+"), "--accessToken [REDACTED]")
            .replace(Regex("eyJ[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+"), "[JWT_REDACTED]")
    }
}
