package com.remote.android00

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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

    private lateinit var root: FrameLayout
    private lateinit var conteudo: FrameLayout
    private lateinit var navLaunch: LinearLayout
    private lateinit var navSettings: LinearLayout

    private val prefs by lazy { getSharedPreferences("ra00", Context.MODE_PRIVATE) }
    private val client = OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS).build()

    private var logado = false
    private var aba = 0
    private var conectado = false
    private var vinculado = false
    private var siteUrl = ""
    private var keySalva = ""
    private var tokenJwt = ""
    private var running = true

    private val ffPackages = listOf("com.dts.freefireth", "com.dts.freefiremax", "com.tencent.ig")
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun round(color: Int, radiusDp: Int, strokeColor: Int? = null, strokeDp: Int = 1): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE; setColor(color); cornerRadius = dp(radiusDp).toFloat()
            if (strokeColor != null) setStroke(dp(strokeDp), strokeColor)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.BLACK
        root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        setContentView(root)

        siteUrl = prefs.getString("siteUrl", "") ?: ""
        keySalva = prefs.getString("key", "") ?: ""
        tokenJwt = prefs.getString("token", "") ?: ""

        if (keySalva.isNotEmpty()) { logado = true; mostrarMain(); iniciarRede() } else mostrarLogin()
    }

    // ---------- rede ----------
    private fun postJson(url: String, body: JSONObject, token: String? = null): JSONObject {
        return try {
            val rb = body.toString().toRequestBody("application/json".toMediaType())
            val b = Request.Builder().url(url).post(rb)
            if (token != null) b.addHeader("Authorization", "Bearer $token")
            client.newCall(b.build()).execute().use { resp ->
                val t = resp.body?.string() ?: "{}"
                JSONObject(t)
            }
        } catch (e: Exception) { JSONObject().put("error", e.message ?: "erro") }
    }
    private fun getJson(url: String, token: String? = null): JSONObject {
        return try {
            val b = Request.Builder().url(url)
            if (token != null) b.addHeader("Authorization", "Bearer $token")
            client.newCall(b.build()).execute().use { resp ->
                JSONObject(resp.body?.string() ?: "{}")
            }
        } catch (e: Exception) { JSONObject().put("error", e.message ?: "erro") }
    }

    private fun iniciarRede() {
        if (siteUrl.isEmpty() || keySalva.isEmpty()) return
        Thread {
            if (tokenJwt.isEmpty()) {
                val r = postJson("$siteUrl/api/login", JSONObject().put("key", keySalva))
                if (r.has("token")) { tokenJwt = r.getString("token"); prefs.edit().putString("token", tokenJwt).apply() }
            }
            postJson("$siteUrl/api/sync", JSONObject().put("key", keySalva))
            vinculado = true
            Thread {
                while (running) {
                    try {
                        postJson("$siteUrl/api/heartbeat", JSONObject(), tokenJwt)
                        Thread.sleep(5000)
                    } catch (_: Exception) { Thread.sleep(5000) }
                }
            }.start()
        }.start()
    }

    // ---------- login ----------
    private lateinit var keyInput: EditText
    private lateinit var msg: TextView
    private lateinit var msgBox: LinearLayout
    private var keyVisivel = true

    private fun mostrarLogin() {
        root.removeAllViews()
        val c = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(28), dp(70), dp(28), dp(28)) }
        c.addView(TextView(this).apply { text = "EXTERNAL\nREMOTE"; setTextColor(Color.WHITE); textSize = 32f; gravity = Gravity.CENTER; letterSpacing = 0.18f })
        c.addView(View(this), LinearLayout.LayoutParams(1, dp(40)))
        val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = round(Color.parseColor("#1B1B1B"), 10); setPadding(dp(20), dp(26), dp(20), dp(26)) }
        card.addView(TextView(this).apply { text = "BEM-VINDO"; setTextColor(Color.WHITE); textSize = 22f })
        card.addView(View(this), LinearLayout.LayoutParams(1, dp(18)))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; background = round(Color.parseColor("#0E0E0E"), 10, Color.parseColor("#333333"), 1); setPadding(dp(14), dp(6), dp(6), dp(6)) }
        keyInput = EditText(this).apply { hint = "Digite sua key"; setHintTextColor(Color.parseColor("#555555")); setTextColor(Color.WHITE); textSize = 16f; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS; setBackgroundColor(Color.TRANSPARENT); isSingleLine = true; setText(keySalva) }
        row.addView(keyInput, LinearLayout.LayoutParams(0, dp(52), 1f))
        row.addView(TextView(this).apply { text = "VER"; setTextColor(Color.parseColor("#BBBBBB")); textSize = 13f; gravity = Gravity.CENTER; background = round(Color.parseColor("#161616"), 8, Color.parseColor("#333333"), 1); setPadding(dp(14), dp(12), dp(14), dp(12)); setOnClickListener {
            keyVisivel = !keyVisivel
            keyInput.inputType = if (keyVisivel) InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS else InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            keyInput.setSelection(keyInput.text.length)
        } }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(6) })
        card.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        card.addView(View(this), LinearLayout.LayoutParams(1, dp(16)))
        card.addView(Button(this).apply { text = "ACESSAR"; setTextColor(Color.BLACK); textSize = 16f; typeface = Typeface.DEFAULT_BOLD; background = round(Color.WHITE, 14); stateListAnimator = null; setOnClickListener { tentarAcessar() } }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(58)))
        c.addView(card, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        c
