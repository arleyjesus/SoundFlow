package com.example.comarleyaetheraudio.data.local

import androidx.annotation.RequiresApi
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** SFE1: authenticated header, random salt and nonce per document. Parameters fixed by version. */
@RequiresApi(26)
internal object CollectionEnvelope {
    private val magic = "SFE1".toByteArray()
    private const val LIMIT = 5 * 1024 * 1024
    private fun cipher(mode: Int, header: ByteArray, password: String): Cipher {
        require(password.length in 12..256)
        val spec = PBEKeySpec(password.toCharArray(), header.copyOfRange(4, 20), 600000, 256)
        val raw = try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally { spec.clearPassword() }
        try {
            return Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(mode, SecretKeySpec(raw, "AES"), GCMParameterSpec(128, header, 20, 12))
                updateAAD(header)
            }
        } finally { raw.fill(0) }
    }

    fun seal(bytes: ByteArray, password: String): ByteArray {
        require(bytes.size in 1..LIMIT)
        val header = magic + ByteArray(28).also { SecureRandom().nextBytes(it) }
        return header + cipher(Cipher.ENCRYPT_MODE, header, password).doFinal(bytes)
    }

    fun open(bytes: ByteArray, password: String): ByteArray {
        require(bytes.size in 49..(LIMIT + 48) && bytes.copyOf(4).contentEquals(magic))
        val decoder = cipher(Cipher.DECRYPT_MODE, bytes.copyOf(32), password)
        return decoder.doFinal(bytes, 32, bytes.size - 32)
    }
}
