package com.lovehina13.nflpredictions.system

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Clé API Anthropic, chiffrée avec une clé AES stockée dans l'Android Keystore. */
class ApiKeyStore(context: Context) {
    private val prefs = context.getSharedPreferences("secure", Context.MODE_PRIVATE)

    private fun secretKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return gen.generateKey()
    }

    fun save(key: String?) {
        val cleaned = clean(key)
        if (cleaned.isEmpty()) {
            prefs.edit().remove(PREF).apply()
            return
        }
        val cipher = Cipher.getInstance(TRANSFORM)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val blob = cipher.iv + cipher.doFinal(cleaned.toByteArray())
        prefs.edit().putString(PREF, Base64.encodeToString(blob, Base64.NO_WRAP)).apply()
    }

    fun load(): String? {
        val stored = prefs.getString(PREF, null) ?: return null
        return try {
            val blob = Base64.decode(stored, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORM)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, blob.copyOfRange(0, 12)))
            clean(String(cipher.doFinal(blob.copyOfRange(12, blob.size)))).ifEmpty { null }
        } catch (e: Exception) {
            null
        }
    }

    /** Une clé API ne contient ni espace ni retour à la ligne : on les retire partout (collage sur plusieurs lignes). */
    private fun clean(key: String?): String = key.orEmpty().filter { !it.isWhitespace() && it.code in 33..126 }

    /** Fin de la clé pour l'affichage (« …a1b2 »), jamais la clé entière. */
    fun hint(): String? = load()?.let { "…" + it.takeLast(4) }

    private companion object {
        const val ALIAS = "nflpredictions_api_key"
        const val PREF = "anthropic_key"
        const val TRANSFORM = "AES/GCM/NoPadding"
    }
}
