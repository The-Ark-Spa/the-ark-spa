package com.thearkspa.owner

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Creates an install-specific marker encrypted by Android Keystore.
 * It is not a website password, account credential, or remote identity token.
 */
internal class DeviceBindingStore(context: Context) {
    private val preferences = context.getSharedPreferences(
        "owner_device_binding_v1",
        Context.MODE_PRIVATE
    )

    fun isBound(): Boolean =
        preferences.contains(KEY_IV) && preferences.contains(KEY_CIPHERTEXT)

    fun bindThisInstall() {
        val marker = ByteArray(MARKER_SIZE).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val ciphertext = cipher.doFinal(marker)
        preferences.edit()
            .putString(KEY_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString(KEY_CIPHERTEXT, Base64.encodeToString(ciphertext, Base64.NO_WRAP))
            .commit()
            .also { saved ->
                marker.fill(0)
                check(saved) { "Could not persist this-device authorization." }
            }
    }

    fun verifyThisInstall(): Boolean {
        val ivText = preferences.getString(KEY_IV, null) ?: return false
        val ciphertextText = preferences.getString(KEY_CIPHERTEXT, null) ?: return false
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                getExistingKey() ?: return false,
                GCMParameterSpec(128, Base64.decode(ivText, Base64.NO_WRAP))
            )
            val marker = cipher.doFinal(Base64.decode(ciphertextText, Base64.NO_WRAP))
            val valid = marker.size == MARKER_SIZE
            marker.fill(0)
            valid
        } catch (_: Exception) {
            false
        }
    }

    private fun getExistingKey(): SecretKey? {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        return keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    }

    private fun getOrCreateKey(): SecretKey {
        getExistingKey()?.let { return it }
        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "the_ark_spa_owner_device_binding_v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val MARKER_SIZE = 32
        const val KEY_IV = "binding_iv"
        const val KEY_CIPHERTEXT = "binding_ciphertext"
    }
}
