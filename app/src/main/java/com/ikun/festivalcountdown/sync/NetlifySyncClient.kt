package com.ikun.festivalcountdown.sync

import android.util.Base64
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import javax.net.ssl.HttpsURLConnection
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Talks only to the user's Netlify Function. The backup is encrypted before it
 * leaves the phone, so the GitHub file contains ciphertext rather than personal dates.
 */
class NetlifySyncClient {
    fun upload(endpoint: String, secret: String, backup: JSONObject): String {
        val encrypted = encryptBackup(backup, secret)
        val payloadJson = JSONObject()
            .put("schemaVersion", 1)
            .put("updatedAt", System.currentTimeMillis())
            .put("backup", encrypted)
        val response = request(endpoint, secret, "POST", payloadJson.toString())
        return response.optString("message", "备份已上传到 GitHub")
    }

    fun download(endpoint: String, secret: String): JSONObject {
        val response = request(endpoint, secret, "GET", null)
        val encrypted = response.optJSONObject("backup")
            ?: throw IllegalStateException("云端没有找到有效备份")
        return decryptBackup(encrypted, secret)
    }

    private fun request(
        endpoint: String,
        secret: String,
        method: String,
        body: String?,
    ): JSONObject {
        require(endpoint.startsWith("https://", ignoreCase = true)) { "同步地址必须使用 HTTPS" }
        val opened = URL(endpoint).openConnection()
        require(opened is HttpsURLConnection) { "同步地址必须使用安全 HTTPS 连接" }
        val connection = (opened as HttpURLConnection).apply {
            instanceFollowRedirects = false
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 25_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Authorization", "Bearer $secret")
            setRequestProperty("User-Agent", "FestivalCountdown-Android")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }
        try {
            if (body != null) {
                connection.outputStream.use { output ->
                    output.write(body.toByteArray(StandardCharsets.UTF_8))
                }
            }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val message = runCatching { JSONObject(responseText).optString("error") }.getOrNull()
                throw IllegalStateException(message?.takeIf { it.isNotBlank() } ?: "同步请求失败（HTTP $status）")
            }
            return JSONObject(responseText)
        } finally {
            connection.disconnect()
        }
    }

    private fun encryptBackup(backup: JSONObject, password: String): JSONObject {
        val random = SecureRandom()
        val salt = ByteArray(16).also(random::nextBytes)
        val iv = ByteArray(12).also(random::nextBytes)
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(backup.toString().toByteArray(StandardCharsets.UTF_8))
        return JSONObject()
            .put("schemaVersion", 1)
            .put("algorithm", "AES-256-GCM")
            .put("kdf", "PBKDF2WithHmacSHA256")
            .put("iterations", KDF_ITERATIONS)
            .put("salt", encode(salt))
            .put("iv", encode(iv))
            .put("ciphertext", encode(ciphertext))
    }

    private fun decryptBackup(envelope: JSONObject, password: String): JSONObject {
        require(envelope.optInt("schemaVersion", -1) == 1) { "云端备份版本不受支持" }
        require(envelope.optString("algorithm") == "AES-256-GCM") { "云端备份加密格式不受支持" }
        val iterations = envelope.optInt("iterations", KDF_ITERATIONS)
        require(iterations in 100_000..500_000) { "云端备份参数无效" }
        val salt = decode(envelope.getString("salt"))
        val iv = decode(envelope.getString("iv"))
        val ciphertext = decode(envelope.getString("ciphertext"))
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(password, salt, iterations), GCMParameterSpec(128, iv))
        val plaintext = cipher.doFinal(ciphertext)
        return JSONObject(String(plaintext, StandardCharsets.UTF_8))
    }

    private fun deriveKey(password: String, salt: ByteArray, iterations: Int = KDF_ITERATIONS): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, 256)
        return try {
            val encoded = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            SecretKeySpec(encoded, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    private fun encode(value: ByteArray): String = Base64.encodeToString(value, Base64.NO_WRAP)
    private fun decode(value: String): ByteArray = Base64.decode(value, Base64.NO_WRAP)

    companion object {
        private const val KDF_ITERATIONS = 180_000
    }
}
