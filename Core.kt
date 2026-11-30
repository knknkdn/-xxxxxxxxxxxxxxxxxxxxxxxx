package com.khazina.app

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class Item(val id: Long, val name: String, val user: String, val pass: String, val cat: String)

/** التشفير: PBKDF2 لاشتقاق المفتاح + AES-256-GCM */
object Crypto {
    private val rnd = SecureRandom()
    fun b64(b: ByteArray): String = Base64.encodeToString(b, Base64.NO_WRAP)
    fun unb(s: String): ByteArray = Base64.decode(s, Base64.NO_WRAP)
    fun randomBytes(n: Int): ByteArray = ByteArray(n).also { rnd.nextBytes(it) }

    fun derive(pw: String, salt: ByteArray): SecretKey {
        val spec = PBEKeySpec(pw.toCharArray(), salt, 310_000, 256)
        val raw = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(raw, "AES")
    }

    fun encrypt(key: SecretKey, data: ByteArray): Pair<ByteArray, ByteArray> {
        val iv = randomBytes(12)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        return Pair(iv, c.doFinal(data))
    }

    fun decrypt(key: SecretKey, iv: ByteArray, data: ByteArray): ByteArray {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return c.doFinal(data)
    }

    fun generate(len: Int = 20): String {
        val cs = "abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789!@#\$%&*?"
        val sb = StringBuilder()
        repeat(len) { sb.append(cs[rnd.nextInt(cs.length)]) }
        return sb.toString()
    }
}

/** التخزين: ملف الخزانة المشفّر + بيانات البصمة */
class Store(private val ctx: Context) {
    private val file: File get() = File(ctx.filesDir, "vault.json")
    private val prefs get() = ctx.getSharedPreferences("khazina", Context.MODE_PRIVATE)

    fun exists(): Boolean = file.exists()
    fun read(): JSONObject? = try { JSONObject(file.readText()) } catch (e: Exception) { null }
    fun write(j: JSONObject) {
        val tmp = File(ctx.filesDir, "vault.tmp")
        tmp.writeText(j.toString())
        tmp.renameTo(file)
    }

    fun hello(): Pair<String, String>? {
        val i = prefs.getString("h_iv", null)
        val c = prefs.getString("h_ct", null)
        return if (i != null && c != null) Pair(i, c) else null
    }
    fun setHello(iv: String, ct: String) { prefs.edit().putString("h_iv", iv).putString("h_ct", ct).apply() }
    fun clearHello() { prefs.edit().remove("h_iv").remove("h_ct").apply() }
}

/** حالة الخزانة أثناء التشغيل */
class Vault(private val store: Store) {
    var unlocked by mutableStateOf(false)
    var items by mutableStateOf(listOf<Item>())
    var password: String = ""
        private set
    private var key: SecretKey? = null
    private var salt: ByteArray = ByteArray(0)

    suspend fun create(pw: String) {
        val s = Crypto.randomBytes(16)
        val k = withContext(Dispatchers.Default) { Crypto.derive(pw, s) }
        salt = s; key = k; items = emptyList(); password = pw
        persist()
        unlocked = true
    }

    suspend fun open(pw: String): Boolean {
        val j = store.read() ?: return false
        val r = withContext(Dispatchers.Default) {
            try {
                val s = Crypto.unb(j.getString("s"))
                val k = Crypto.derive(pw, s)
                val plain = Crypto.decrypt(k, Crypto.unb(j.getString("i")), Crypto.unb(j.getString("d")))
                Triple(s, k, String(plain, Charsets.UTF_8))
            } catch (e: Exception) { null }
        } ?: return false
        salt = r.first; key = r.second; items = parse(r.third); password = pw
        unlocked = true
        return true
    }

    fun lock() { unlocked = false; key = null; items = emptyList(); password = "" }
    fun save(list: List<Item>) { items = list; persist() }

    private fun persist() {
        val k = key ?: return
        val arr = JSONArray()
        for (it in items) {
            arr.put(JSONObject().put("id", it.id).put("n", it.name).put("u", it.user).put("p", it.pass).put("c", it.cat))
        }
        val enc = Crypto.encrypt(k, arr.toString().toByteArray(Charsets.UTF_8))
        store.write(JSONObject().put("s", Crypto.b64(salt)).put("i", Crypto.b64(enc.first)).put("d", Crypto.b64(enc.second)))
    }

    private fun parse(s: String): List<Item> {
        val a = JSONArray(s)
        val out = ArrayList<Item>()
        for (n in 0 until a.length()) {
            val o = a.getJSONObject(n)
            out.add(Item(o.getLong("id"), o.getString("n"), o.getString("u"), o.getString("p"), o.getString("c")))
        }
        return out
    }
}

/** البصمة: مفتاح داخل Android Keystore لا يعمل إلا بعد نجاح البصمة */
object Bio {
    private const val ALIAS = "khazina_bio"
    private const val AUTH = BiometricManager.Authenticators.BIOMETRIC_STRONG

    fun available(ctx: Context): Boolean =
        BiometricManager.from(ctx).canAuthenticate(AUTH) == BiometricManager.BIOMETRIC_SUCCESS

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = ks.getKey(ALIAS, null)
        if (existing is SecretKey) return existing
        val b = KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)
        if (Build.VERSION.SDK_INT >= 30) {
            b.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        } else {
            @Suppress("DEPRECATION")
            b.setUserAuthenticationValidityDurationSeconds(-1)
        }
        val g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        g.init(b.build())
        return g.generateKey()
    }

    private fun remove() {
        try { KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(ALIAS) } catch (e: Exception) { }
    }

    private fun prompt(a: FragmentActivity, c: Cipher, ok: (Cipher) -> Unit, fail: (String) -> Unit) {
        val cb = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                val cc = result.cryptoObject?.cipher
                if (cc != null) ok(cc) else fail("تعذّر التحقق")
            }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON || errorCode == BiometricPrompt.ERROR_USER_CANCELED) fail("")
                else fail(errString.toString())
            }
        }
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("خزانة")
            .setSubtitle("تحقق من بصمتك")
            .setNegativeButtonText("استخدام الكلمة الكبرى")
            .setAllowedAuthenticators(AUTH)
            .build()
        BiometricPrompt(a, ContextCompat.getMainExecutor(a), cb).authenticate(info, BiometricPrompt.CryptoObject(c))
    }

    fun enable(a: FragmentActivity, store: Store, pw: String, done: (Boolean) -> Unit) {
        try {
            remove()
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.ENCRYPT_MODE, key())
            prompt(a, c, { cc ->
                try {
                    val ct = cc.doFinal(pw.toByteArray(Charsets.UTF_8))
                    store.setHello(Crypto.b64(cc.iv), Crypto.b64(ct))
                    done(true)
                } catch (e: Exception) { remove(); done(false) }
            }, { _ -> remove(); done(false) })
        } catch (e: Exception) { remove(); done(false) }
    }

    fun unlock(a: FragmentActivity, store: Store, ok: (String) -> Unit, fail: (String) -> Unit) {
        val h = store.hello()
        if (h == null) { fail(""); return }
        try {
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, Crypto.unb(h.first)))
            prompt(a, c, { cc ->
                try { ok(String(cc.doFinal(Crypto.unb(h.second)), Charsets.UTF_8)) }
                catch (e: Exception) { fail("تعذّر الفتح، استخدم الكلمة الكبرى") }
            }, fail)
        } catch (e: KeyPermanentlyInvalidatedException) {
            disable(store)
            fail("تغيّرت بصماتك المسجلة، فعّل الدخول بالبصمة من جديد")
        } catch (e: Exception) { fail("") }
    }

    fun disable(store: Store) { store.clearHello(); remove() }
}
