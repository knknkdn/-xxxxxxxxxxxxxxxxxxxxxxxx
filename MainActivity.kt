package com.khazina.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import android.os.SystemClock
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    private lateinit var store: Store
    private lateinit var vault: Vault
    private var away = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // يمنع لقطات الشاشة ويُخفي المحتوى في قائمة التطبيقات الأخيرة
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        store = Store(this)
        vault = Vault(store)
        setContent { KhazinaTheme { App() } }
    }

    override fun onStop() {
        super.onStop()
        away = SystemClock.elapsedRealtime()
    }

    override fun onStart() {
        super.onStart()
        if (vault.unlocked && away > 0 && SystemClock.elapsedRealtime() - away > 30_000) vault.lock()
    }

    private fun say(t: String) = Toast.makeText(this, t, Toast.LENGTH_SHORT).show()

    private fun copy(t: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("pw", t)
        if (Build.VERSION.SDK_INT >= 33) {
            clip.description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
        }
        cm.setPrimaryClip(clip)
        Handler(Looper.getMainLooper()).postDelayed({ cm.setPrimaryClip(ClipData.newPlainText("", "")) }, 20_000)
        say("نُسخت كلمة المرور، وستُمسح بعد ٢٠ ثانية")
    }

    @Composable
    private fun App() {
        val scope = rememberCoroutineScope()
        var busy by remember { mutableStateOf(false) }
        var err by remember { mutableStateOf("") }
        var bioOn by remember { mutableStateOf(store.hello() != null) }
        val bioAvail = remember { Bio.available(this@MainActivity) }

        fun openWith(pw: String) {
            busy = true; err = ""
            scope.launch {
                if (!vault.open(pw)) err = "الكلمة غير صحيحة"
                busy = false
            }
        }
        fun tryBio() {
            Bio.unlock(this@MainActivity, store, { pw -> openWith(pw) }, { m -> if (m.isNotEmpty()) err = m })
        }
        LaunchedEffect(Unit) { if (bioOn && bioAvail && store.exists()) tryBio() }

        if (vault.unlocked) {
            Home(
                list = vault.items, bioAvail = bioAvail, bioOn = bioOn,
                onBio = {
                    if (bioOn) {
                        Bio.disable(store); bioOn = false; say("أُوقف الدخول بالبصمة")
                    } else {
                        Bio.enable(this@MainActivity, store, vault.password) { ok ->
                            bioOn = ok
                            say(if (ok) "فُعّل الدخول بالبصمة" else "لم يكتمل التحقق")
                        }
                    }
                },
                onLock = { vault.lock() },
                onCopy = { copy(it) },
                onSave = { item ->
                    val cur = vault.items
                    vault.save(if (cur.any { it.id == item.id }) cur.map { if (it.id == item.id) item else it } else listOf(item) + cur)
                },
                onDelete = { item -> vault.save(vault.items.filter { it.id != item.id }) }
            )
        } else {
            val first = !store.exists()
            Gate(
                first = first, bioReady = bioOn && bioAvail, busy = busy, error = err,
                onSubmit = { p1, p2 ->
                    if (first) {
                        if (p1.length < 8) err = "استخدم ٨ أحرف على الأقل"
                        else if (p1 != p2) err = "الكلمتان غير متطابقتين"
                        else { busy = true; err = ""; scope.launch { vault.create(p1); busy = false } }
                    } else openWith(p1)
                },
                onBio = { tryBio() }
            )
        }
    }
}
