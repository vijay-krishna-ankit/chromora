package com.chromora.app.account

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/** The AES key remains in Android Keystore; only IV and ciphertext are stored in app-private preferences. */
@Singleton
class SecureKeyStore @Inject constructor(@param:ApplicationContext context: Context) {
    private val preferences = context.getSharedPreferences("wallhaven_credentials", Context.MODE_PRIVATE)
    private val alias = "chromora.wallhaven.key.v1"
    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
        return generator.generateKey()
    }
    @Synchronized fun read(): String? {
        val encoded = preferences.getString("ciphertext", null) ?: return null
        val bytes = Base64.decode(encoded, Base64.NO_WRAP)
        require(bytes.size > 12) { "Invalid credential storage" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
        return cipher.doFinal(bytes.copyOfRange(12, bytes.size)).toString(Charsets.UTF_8)
    }
    @Synchronized fun save(value: String, verifiedAt: Long) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encoded = Base64.encodeToString(cipher.iv + cipher.doFinal(value.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
        check(preferences.edit().putString("ciphertext", encoded).putLong("verified_at", verifiedAt).putBoolean("verified", true).commit()) { "Could not save credentials" }
    }
    @Synchronized fun readVerified(): String? = if (isVerified()) read() else null
    @Synchronized fun hasStoredKey(): Boolean = preferences.contains("ciphertext")
    @Synchronized fun isVerified(): Boolean = preferences.getBoolean("verified", false)
    @Synchronized fun markRejected() { check(preferences.edit().putBoolean("verified", false).commit()) { "Could not update credential status" } }
    @Synchronized fun verifiedAt(): Long? = preferences.getLong("verified_at", 0).takeIf { it > 0 }
    @Synchronized fun remove() { check(preferences.edit().clear().commit()) { "Could not remove credentials" } }
}


