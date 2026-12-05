package com.chromora.app.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import javax.inject.Inject

data class AccountState(val connected: Boolean = false, val stored: Boolean = false, val verifiedAt: Long? = null, val busy: Boolean = false, val message: String? = null, val verificationError: Boolean = false)

@HiltViewModel
class AccountViewModel @Inject constructor(private val repository: AccountRepository) : ViewModel() {
    private val mutable = MutableStateFlow(AccountState(busy = true))
    val state = mutable.asStateFlow()
    init { refreshStatus() }
    private fun refreshStatus() = viewModelScope.launch {
        try {
            val (connected, stored, timestamp) = withContext(Dispatchers.IO) { Triple(repository.connected(), repository.hasStoredKey(), repository.verifiedAt()) }
            mutable.update { it.copy(connected = connected, stored = stored, verifiedAt = timestamp, busy = false) }
        } catch (_: Exception) { mutable.update { it.copy(busy = false, message = "Could not read the saved key. Remove it or try again.", verificationError = true) } }
    }
    fun verify(key: String) {
        if (mutable.value.busy) return
        val candidate = key.trim()
        if (candidate.isEmpty() || candidate.length > 256 || candidate.any { it.code !in 33..126 }) {
            mutable.update { it.copy(message = "Enter an API key without spaces.", verificationError = true) }; return
        }
        mutable.update { it.copy(busy = true, message = null, verificationError = false) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { repository.verifyAndSave(candidate) }
                val timestamp = withContext(Dispatchers.IO) { repository.verifiedAt() }
                mutable.update { it.copy(connected = true, stored = true, verifiedAt = timestamp, busy = false, message = "Key verified and saved.", verificationError = false) }
            } catch (e: CancellationException) { throw e }
              catch (e: Exception) {
                val message = when {
                    e is HttpException && (e.code() == 401 || e.code() == 403) -> "Wallhaven rejected this key. Check it and try again."
                    e is HttpException && e.code() == 404 -> "Wallhaven could not verify the key (404). Check the key or try again later."
                    e is HttpException && e.code() == 429 -> "Wallhaven is rate limiting requests. Wait and try again."
                    e is java.io.IOException -> "Could not connect to Wallhaven. Check your connection and try again."
                    else -> "Could not verify or securely save the key. Please try again."
                }
                mutable.update { it.copy(busy = false, message = message, verificationError = true) }
            }
        }
    }
    suspend fun readVerifiedKey(): String? = withContext(Dispatchers.IO) { repository.readVerifiedKey() }
    fun savedKeyReadFailed() {
        mutable.update { it.copy(connected = false, verificationError = true, message = "Could not read the saved key. Remove it or try again.") }
    }
    fun recheck() {
        if (mutable.value.busy || !mutable.value.connected) return
        mutable.update { it.copy(busy = true, message = null, verificationError = false) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { repository.recheck() }
                val time = withContext(Dispatchers.IO) { repository.verifiedAt() }
                mutable.update { it.copy(busy = false, verifiedAt = time, message = "Key verified.", verificationError = false) }
            } catch (e: CancellationException) { throw e }
              catch (e: Exception) {
                val message = when {
                    e is HttpException && (e.code() == 401 || e.code() == 403) -> "Wallhaven rejected the saved key. Enter a new key."
                    e is HttpException && e.code() == 404 -> "Wallhaven could not verify the key (404). Check the key or try again later."
                    e is HttpException && e.code() == 429 -> "Wallhaven is rate limiting requests. Wait and try again."
                    e is java.io.IOException -> "Could not connect to Wallhaven. Try again later."
                    else -> "Could not verify the saved key. Please try again."
                }
                val status = withContext(Dispatchers.IO) { runCatching { repository.connected() to repository.hasStoredKey() }.getOrNull() }
                mutable.update { it.copy(connected = status?.first ?: false, stored = status?.second ?: it.stored, busy = false, message = message, verificationError = true) }
            }
        }
    }
    fun clearVerificationError() { mutable.update { if (it.verificationError) it.copy(verificationError = false, message = null) else it } }
    fun message(text: String) { mutable.update { it.copy(message = text) } }
    fun remove() {
        if (mutable.value.busy) return
        mutable.update { it.copy(busy = true, message = null, verificationError = false) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { repository.remove() }
                mutable.value = AccountState(message = "Key removed.")
            } catch (_: Exception) { mutable.update { it.copy(busy = false, message = "Could not remove the key. Please try again.", verificationError = true) } }
        }
    }
}







