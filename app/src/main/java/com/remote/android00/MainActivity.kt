package com.remote.android00

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    private lateinit var root: LinearLayout
    private lateinit var prefs: SharedPreferences
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private var siteUrl = ""
    private var keySalva = ""
    private var token = ""
    private var rodando = true
    private var tela = 0

    private var lblStatus: TextView? = null
    private var lblAimbot: TextView? = null
    private var lblFov: TextView? = null
    private var lblEsp: TextView? = null
    private var lblFire: TextView? = null

    private val ffPackages = listOf("com.dts.freefireth", "com.dts.freefiremax", "com.tencent.ig")

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        prefs = getSharedPreferences("ra00", Context.MODE_PRIVATE)
        siteUrl = prefs.getString("siteUrl", "") ?: ""
        keySalva = prefs.getString("key", "") ?: ""
        token = prefs.getString("token", "") ?: ""
        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Color.BLACK)
        setContentView(root)
        if (keySalva.length > 0) mostrarMain() else mostrarLogin()
    }

    override fun onDestroy() {
        super.onDestroy()
        rodando = false
    }

    private fun post(url: String, body: JSONObject, tok: String?): JSONObject {
        return try {
            val rb = body.toString().toRequestBody("application/json".toMediaType())
            val rq = Request.Builder().url(url).post(rb)
            if (tok != null) rq.addHeader("Authorization", "Bearer $tok")
            client.newCall(rq.build()).execute().use { r -> JSONObject(r.body?.string() ?: "{}") }
        } catch (e: Exception) { JSONObject().put("error", e.message ?: "erro") }
    }

    private fun get(url: String, tok: String?): JSONObject {
        return try {
            val rq = Request.Builder().url(url)
            if (tok != null) rq.addHeader("Authorization", "Bearer $tok")
            client.newCall(rq.build()).execute().use { r -> JSONObject(r.body?.string() ?: "{}") }
        } catch (e: Exception) { JSONObject().put("error", e.message ?: "erro") }
    }

    private fun iniciarRede() {
        if (siteUrl.length == 0 || keySalva.length == 0) return
        Thread {
            if (token.length == 0) {
                val r = post("$siteUrl/api/login", JSONObject().put("key", keySalva), null)
                if (r.has("token")) { token = r.getString("token"); prefs.edit().putString("token", token).apply() }
            }
            post("$siteUrl/api/sync", JSONObject().put("key", keySalva), null)
            Thread {
                while (rodando) {
                    try {
                        post("$siteUrl/api/heartbeat", JSONObject(), token)
                        val f = get("$siteUrl/api/functions", token)
                        if (f.has("aimbot")) {
                            runOnUiThread {
                                lblStatus?.text = "● SINCRONIZADO"
                                lblStatus?.setTextColor(Color.parseColor("#2ecc71"))
                                lblAimbot?.text = "Aimbot: " + (if (f.optBoolean("aimbot")) "ON" else "OFF")
                                lblFov?.text = "FOV: " + f.optInt("tamanho_fov")
                                lblEsp?.text = "ESP: " + (if (f.optBoolean("esp")) "ON" else "OFF")
                                lblFire?.text = "Fire: " + f.optDouble("fire_rate")
                            }
                        }
                        Thread.sleep(2000)
                    } catch (e: Exception) { Thread.sleep(5000) }
                }
            }.start()
        }.start()
    }

    private fun mostrarLogin() {
        root.removeAllViews()
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(28), dp(80), dp(28), dp(28))
        val tit = TextView(this)
        tit.text = "EXTERNAL REMOTE"
        tit.setTextColor(Color.WHITE)
        tit.textSize = 28f
        tit.gravity = Gravity.CENTER
        box.addView(tit)

        val sp = View(this); box.addView(sp, LinearLayout.LayoutParams(1, dp(30)))

        val et = EditText(this)
        et.hint = "Digite sua key"
        et.setHintTextColor(Color.parseColor("#555555"))
        et.setTextColor(Color.WHITE)
        et.setText(keySalva)
        box.addView(et)

        val bt = Button(this)
        bt.text = "ACESSAR"
        bt.setOnClickListener {
            val k = et.text.toString().trim()
            if (k.length == 0) { Toast.makeText(this, "Digite sua key", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
            keySalva = k
            prefs.edit().putString("key", k).apply()
            mostrarMain()
        }
        box.addView(bt)

        val idt = TextView(this)
        val aid = Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID)
        idt.text = "ID: " + (aid ?: "?")
        idt.setTextColor(Color.parseColor("#888888"))
        idt.textSize = 12f
        box.addView(idt)

        root.addView(box)
    }

    private fun mostrarMain() {
        root.removeAllViews()
        val top = LinearLayout(this)
        top.orientation = LinearLayout.HORIZONTAL
        top.setPadding(dp(16), dp(40), dp(16), dp(8))
        val b1 = Button(this); b1.text = "LAUNCH"
        val b2 = Button(this); b2.text = "SETTINGS"
        b1.setOnClickListener { tela = 0; mostrarMain() }
        b2.setOnClickListener { tela = 1; mostrarMain() }
        top.addView(b1, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(b2, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(top)

        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(16), dp(8), dp(16), dp(16))
        root.addView(body)

        if (tela == 0) {
            var pkg: String? = null
            var ver: String? = null
            for (p in ffPackages) {
                try { val pi = packageManager.getPackageInfo(p, 0); pkg = p; ver = pi.versionName; break } catch (e: Exception) {}
            }
            val t = TextView(this)
            t.text = if (ver != null) "FREE FIRE — Instalado ($ver)" else "FREE FIRE — Nao instalado"
            t.setTextColor(if (ver != null) Color.parseColor("#4CAF50") else Color.parseColor("#D9534F"))
            body.addView(t)

            val bt = Button(this)
            bt.text = "LAUNCH"
            bt.setOnClickListener {
                if (pkg != null) {
                    val i = packageManager.getLaunchIntentForPackage(pkg)
                    if (i != null) startActivity(i)
                }
            }
            body.addView(bt)
        } else {
            val u = EditText(this)
            u.hint = "URL do site (https://...onrender.com)"
            u.setHintTextColor(Color.parseColor("#555555"))
            u.setTextColor(Color.WHITE)
            u.setText(siteUrl)
            body.addView(u)

            val sync = Button(this)
            sync.text = "SINCRONIZAR REDE"
            sync.setOnClickListener {
                siteUrl = u.text.toString().trim().trimEnd('/')
                prefs.edit().putString("siteUrl", siteUrl).apply()
                iniciarRede()
            }
            body.addView(sync)

            lblStatus = TextView(this)
            lblStatus?.text = "○ DESCONECTADO"
            lblStatus?.setTextColor(Color.parseColor("#e14b4b"))
            body.addView(lblStatus)

            lblAimbot = TextView(this); lblAimbot?.text = "Aimbot: —"; body.addView(lblAimbot)
            lblFov = TextView(this); lblFov?.text = "FOV: —"; body.addView(lblFov)
            lblEsp = TextView(this); lblEsp?.text = "ESP: —"; body.addView(lblEsp)
            lblFire = TextView(this); lblFire?.text = "Fire: —"; body.addView(lblFire)

            val out = Button(this)
            out.text = "SAIR DA CONTA"
            out.setOnClickListener {
                prefs.edit().remove("key").remove("token").apply()
                keySalva = ""; token = ""
                mostrarLogin()
            }
            body.addView(out)

            iniciarRede()
        }
    }
}
