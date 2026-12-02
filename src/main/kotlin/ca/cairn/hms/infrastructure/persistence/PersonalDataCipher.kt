package ca.cairn.hms.infrastructure.persistence

import jakarta.persistence.AttributeConverter
import jakarta.persistence.Converter
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Chiffrement AES-256-GCM des informations personnelles des randonneurs (attribut de qualité :
 * confidentialité). La clé provient de la configuration (variable d'environnement), jamais de la base de données.
 */
@Component
class PersonalDataCipher(
    @Value("\${cairn.security.personal-data-key}") base64Key: String,
) {
    private val key: SecretKey

    init {
        val bytes = Base64.getDecoder().decode(base64Key)
        require(bytes.size == KEY_BYTES) { "cairn.security.personal-data-key doit contenir une clé AES de 256 bits encodée en Base64" }
        key = SecretKeySpec(bytes, "AES")
        instance = this
    }

    fun encrypt(plain: String): String {
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv)) }
        return PREFIX + Base64.getEncoder().encodeToString(iv + cipher.doFinal(plain.toByteArray(Charsets.UTF_8)))
    }

    fun decrypt(stored: String): String {
        if (!stored.startsWith(PREFIX)) return stored
        val bytes = Base64.getDecoder().decode(stored.removePrefix(PREFIX))
        val cipher =
            Cipher.getInstance(TRANSFORMATION).apply {
                init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, bytes, 0, IV_BYTES))
            }
        return String(cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES), Charsets.UTF_8)
    }

    companion object {
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val KEY_BYTES = 32
        private const val IV_BYTES = 12
        private const val TAG_BITS = 128
        private const val PREFIX = "enc:v1:"
        private val random = SecureRandom()

        /** Instance utilisée par le convertisseur JPA, que Hibernate instancie lui-même. */
        @Volatile
        lateinit var instance: PersonalDataCipher
    }
}

/** Chiffre la colonne à l'écriture et la déchiffre à la lecture. */
@Converter
class EncryptedStringConverter : AttributeConverter<String?, String?> {
    override fun convertToDatabaseColumn(attribute: String?): String? = attribute?.let { PersonalDataCipher.instance.encrypt(it) }

    override fun convertToEntityAttribute(dbData: String?): String? = dbData?.let { PersonalDataCipher.instance.decrypt(it) }
}
