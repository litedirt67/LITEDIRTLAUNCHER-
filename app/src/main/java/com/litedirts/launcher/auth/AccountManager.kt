package com.litedirts.launcher.auth

import android.content.Context
import com.litedirts.launcher.core.database.AccountEntity
import com.litedirts.launcher.core.database.LauncherDatabase
import com.litedirts.launcher.core.model.Account
import com.litedirts.launcher.core.model.AccountType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.UUID

class AccountManager(context: Context) {
    private val db = LauncherDatabase.getDatabase(context).launcherDao()

    private val _accounts = MutableStateFlow<List<Account>>(emptyList())
    val accounts: StateFlow<List<Account>> = _accounts.asStateFlow()

    suspend fun loadAccounts(): List<Account> = withContext(Dispatchers.IO) {
        val entities = db.getAllAccounts()
        val list = if (entities.isEmpty()) {
            val defaultAcc = Account(
                id = "default_offline",
                username = "LiteDirtPlayer",
                uuid = UUID.nameUUIDFromBytes("OfflinePlayer:LiteDirtPlayer".toByteArray()).toString(),
                type = AccountType.OFFLINE,
                isSelected = true
            )
            db.insertAccount(defaultAcc.toEntity())
            listOf(defaultAcc)
        } else {
            entities.map { it.toDomain() }
        }
        _accounts.value = list
        list
    }

    suspend fun createOfflineAccount(username: String): Account = withContext(Dispatchers.IO) {
        val trimmed = username.trim().ifBlank { "Player" }
        val uuid = UUID.nameUUIDFromBytes("OfflinePlayer:$trimmed".toByteArray()).toString()
        val acc = Account(
            id = "offline_${System.currentTimeMillis()}",
            username = trimmed,
            uuid = uuid,
            type = AccountType.OFFLINE,
            accessToken = "offline_token",
            skinUrl = "https://minotar.net/helm/$trimmed/128.png",
            isSelected = true
        )
        db.insertAccount(acc.toEntity())
        db.selectAccount(acc.id)
        loadAccounts()
        acc
    }

    suspend fun saveAccount(account: Account) = withContext(Dispatchers.IO) {
        db.insertAccount(account.toEntity())
        if (account.isSelected) {
            db.selectAccount(account.id)
        }
        loadAccounts()
    }

    suspend fun selectAccount(accountId: String) = withContext(Dispatchers.IO) {
        db.selectAccount(accountId)
        loadAccounts()
    }

    suspend fun refreshMicrosoftAccount(
        account: Account,
        onStatusUpdate: (String) -> Unit = {}
    ): Result<Account> = withContext(Dispatchers.IO) {
        if (account.type != AccountType.MICROSOFT) {
            return@withContext Result.failure(IllegalArgumentException("Only Microsoft accounts support OAuth token refresh."))
        }
        val rt = account.refreshToken
        if (rt.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("No refresh token saved for ${account.username}. Please sign in again."))
        }
        val res = MicrosoftAuth.refreshAccountSession(rt, onStatusUpdate)
        res.onSuccess { updated ->
            saveAccount(updated.copy(isSelected = account.isSelected))
        }
        res
    }

    suspend fun logoutAndRemove(account: Account) = withContext(Dispatchers.IO) {
        val wasSelected = account.isSelected
        db.deleteAccount(account.toEntity())
        val remaining = db.getAllAccounts()
        if (wasSelected && remaining.isNotEmpty()) {
            db.selectAccount(remaining.first().id)
        }
        loadAccounts()
    }

    suspend fun deleteAccount(account: Account) = logoutAndRemove(account)

    private fun Account.toEntity() = AccountEntity(
        id = id,
        username = username,
        uuid = uuid,
        type = type.name,
        accessToken = accessToken,
        refreshToken = refreshToken,
        skinUrl = skinUrl,
        isSelected = isSelected
    )

    private fun AccountEntity.toDomain() = Account(
        id = id,
        username = username,
        uuid = uuid,
        type = if (type == "MICROSOFT") AccountType.MICROSOFT else AccountType.OFFLINE,
        accessToken = accessToken,
        refreshToken = refreshToken,
        skinUrl = skinUrl,
        isSelected = isSelected
    )
}
