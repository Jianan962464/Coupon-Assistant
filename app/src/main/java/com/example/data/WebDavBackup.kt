package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class WebDavConfig(
    val server: String = DEFAULT_SERVER,
    val account: String = "",
    val autoBackup: Boolean = false,
    val lastBackupAt: Long = 0L,
    val direction: String = "both"
) {
    companion object { const val DEFAULT_SERVER = "https://dav.jianguoyun.com/dav/" }
}

data class RemoteBackup(val json: String, val modifiedAt: Long)

/** WebDAV backup (v3.2.9): config in prefs, app password AES-GCM
 *  encrypted with an AndroidKeyStore key, never in the backup file. */
object WebDavStore {
    private const val PREFS = "webdav_backup"
    private const val KEY_ALIAS = "coupon_webdav_password"

    fun load(context: Context): Pair<WebDavConfig, String> {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val config = WebDavConfig(
            server = p.getString("server", WebDavConfig.DEFAULT_SERVER) ?: WebDavConfig.DEFAULT_SERVER,
            account = p.getString("account", "") ?: "",
            autoBackup = p.getBoolean("auto", false),
            lastBackupAt = p.getLong("last_backup", 0L),
            direction = p.getString("direction", "both") ?: "both"
        )
        val password = p.getString("password_enc", null)?.let { decrypt(it) } ?: ""
        return config to password
    }

    fun save(context: Context, config: WebDavConfig, password: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("server", config.server)
            .putString("account", config.account)
            .putBoolean("auto", config.autoBackup)
            .putLong("last_backup", config.lastBackupAt)
            .putString("direction", config.direction)
            .putString("password_enc", if (password.isEmpty()) null else encrypt(password))
            .apply()
    }

    fun markBackedUp(context: Context, at: Long) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong("last_backup", at).apply()
    }

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return gen.generateKey()
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val iv = cipher.iv
        val body = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(iv + body, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String = try {
        val raw = Base64.decode(encoded, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, raw.copyOfRange(0, 12)))
        String(cipher.doFinal(raw.copyOfRange(12, raw.size)), Charsets.UTF_8)
    } catch (_: Exception) { "" }
}

object WebDavClient {
    private const val DIR = "CouponAssistant"
    private const val FILE = "coupon_backup.json"

    private fun base(server: String): String =
        if (server.endsWith("/")) server else "$server/"

    private fun open(url: String, method: String, account: String, password: String): HttpURLConnection {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = 15000
        conn.readTimeout = 30000
        val auth = Base64.encodeToString("$account:$password".toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        conn.setRequestProperty("Authorization", "Basic $auth")
        return conn
    }

    private fun check(conn: HttpURLConnection, ok: IntRange) {
        val code = conn.responseCode
        if (code !in ok) throw IOException(
            when (code) {
                401, 403 -> "账号或应用密码不对，请检查坚果云应用密码"
                404 -> "云端还没有备份文件"
                507 -> "云盘空间不足"
                else -> "服务器返回 $code，请稍后重试"
            }
        )
    }

    suspend fun test(server: String, account: String, password: String) = withContext(Dispatchers.IO) {
        val conn = open(base(server), "PROPFIND", account, password)
        conn.setRequestProperty("Depth", "0")
        try { check(conn, 200..299) } finally { conn.disconnect() }
    }

    suspend fun upload(server: String, account: String, password: String, json: String) =
        withContext(Dispatchers.IO) {
            // Ensure directory exists (405 = already there).
            val mk = open(base(server) + DIR, "MKCOL", account, password)
            try {
                val code = mk.responseCode
                if (code !in 200..299 && code != 405) check(mk, 200..299)
            } finally { mk.disconnect() }
            val bytes = json.toByteArray(Charsets.UTF_8)
            val put = open(base(server) + "$DIR/$FILE", "PUT", account, password)
            put.doOutput = true
            put.setRequestProperty("Content-Type", "application/json")
            put.setFixedLengthStreamingMode(bytes.size)
            try {
                put.outputStream.use { it.write(bytes) }
                check(put, 200..299)
            } finally { put.disconnect() }
        }

    suspend fun download(server: String, account: String, password: String): RemoteBackup =
        withContext(Dispatchers.IO) {
            val conn = open(base(server) + "$DIR/$FILE", "GET", account, password)
            try {
                check(conn, 200..299)
                val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                RemoteBackup(text, conn.lastModified)
            } finally { conn.disconnect() }
        }
}
