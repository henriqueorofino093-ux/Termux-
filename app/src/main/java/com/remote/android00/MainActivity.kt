package com.remote.android00

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.InputFilter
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
    private lateinit var prefs: SharedPreferences

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private var aba = 0
    private var vinculado = false
    private var siteUrl = ""
    private var keySalva = ""
    private var tokenJwt = ""
    private var rodando = true

    private var lblAimbot: TextView? = null
    private var lblFov: TextView? = null
    private var lblEsp: TextView? = null
    private var lblFire: TextView? = null
    private var lblStatusRede: TextView? = null

    private val ffPackages = listOf("com.dts.freefireth", "com.dts.freefiremax", "com.tencent.ig")

    private fun dp(v: Int): Int {
        return (v * resources.displayMetrics.density).toInt()
    }

    private fun round(color: Int, r: Int, stroke: Int? = null, sw: Int = 1): GradientDrawable {
        val g = GradientDrawable()
        g.shape = GradientDrawable.RECTANGLE
        g.setColor(color)
        g.cornerRadius = dp(r).toFloat()
        if (stroke != null) g.setStroke(dp(sw), stroke)
        return g
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.BLACK
        prefs = getSharedPreferences("ra00", Context.MODE_PRIVATE)
        root = FrameLayout(this)
        root.setBackgroundColor(Color.BLACK)
        setContentView(root)

        siteUrl = prefs.getString("siteUrl", "") ?: ""
        keySalva = prefs.getString("key", "") ?: ""
        tokenJwt = prefs.getString("token", "") ?: ""

        if (keySalva.length > 0) {
            mostrarMain()
            iniciarRede()
        } else {
            mostrarLogin()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        rodando = false
    }

    private fun postJson(url: String, body: JSONObject, token: String? = null): JSONObject {
        return try {
            val rb = body.toString().toRequestBody("application/json".toMediaType())
            val b = Request.Builder().url(url).post(rb)
            if (token != null) b.addHeader("Authorization", "Bearer " + token)
            client.newCall(b.build()).execute().use { resp ->
                JSONObject(resp.body?.string() ?: "{}")
            }
        } catch (e: Exception) {
            JSONObject().put("error", e.message ?: "erro")
        }
    }

    private fun getJson(url: String, token: String? = null): JSONObject {
        return try {
            val b = Request.Builder().url(url)
            if (token != null) b.addHeader("Authorization", "Bearer " + token)
            client.newCall(b.build()).execute().use { resp ->
                JSONObject(resp.body?.string() ?: "{}")
            }
        } catch (e: Exception) {
            JSONObject().put("error", e.message ?: "erro")
        }
    }

    private fun iniciarRede() {
        if (siteUrl.length == 0 || keySalva.length == 0) return
        Thread {
            if (tokenJwt.length == 0) {
                val r = postJson(siteUrl + "/api/login", JSONObject().put("key", keySalva))
                if (r.has("token")) {
                    tokenJwt = r.getString("token")
                    prefs.edit().putString("token", tokenJwt).apply()
                }
            }
            postJson(siteUrl + "/api/sync", JSONObject().put("key", keySalva))
            vinculado = true
            Thread {
                while (rodando) {
                    try {
                        postJson(siteUrl + "/api/heartbeat", JSONObject(), tokenJwt)
                        val f = getJson(siteUrl + "/api/functions", tokenJwt)
                        if (f.has("aimbot")) {
                            runOnUiThread {
                                lblAimbot?.text = "Aimbot: " + (if (f.optBoolean("aimbot")) "ON" else "OFF")
                                lblFov?.text = "FOV: " + f.optInt("tamanho_fov")
                                lblEsp?.text = "ESP: " + (if (f.optBoolean("esp")) "ON" else "OFF")
                                lblFire?.text = "Fire: " + f.optDouble("fire_rate")
                                lblStatusRede?.text = "SINCRONIZADO"
                                lblStatusRede?.setTextColor(Color.parseColor("#2ecc71"))
                            }
                        }
                        Thread.sleep(2000)
                    } catch (e: Exception) {
                        Thread.sleep(5000)
                    }
                }
            }.start()
        }.start()
    }

    private lateinit var keyInput: EditText
    private var keyVisivel = true

    private fun mostrarLogin() {
        root.removeAllViews()
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.gravity = Gravity.CENTER_HORIZONTAL
        c.setPadding(dp(28), dp(70), dp(28), dp(28))

        val titulo = TextView(this)
        titulo.text = "EXTERNAL\nREMOTE"
        titulo.setTextColor(Color.WHITE)
        titulo.textSize = 32f
        titulo.gravity = Gravity.CENTER
        titulo.letterSpacing = 0.18f
        c.addView(titulo, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val spacer = View(this)
        c.addView(spacer, LinearLayout.LayoutParams(1, dp(40)))

        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.background = round(Color.parseColor("#1B1B1B"), 10)
        card.setPadding(dp(20), dp(26), dp(20), dp(26))

        val bemVindo = TextView(this)
        bemVindo.text = "BEM-VINDO"
        bemVindo.setTextColor(Color.WHITE)
        bemVindo.textSize = 22f
        card.addView(bemVindo)

        val spacer2 = View(this)
        card.addView(spacer2, LinearLayout.LayoutParams(1, dp(18)))

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.background = round(Color.parseColor("#0E0E0E"), 10, Color.parseColor("#333333"), 1)
        row.setPadding(dp(14), dp(6), dp(6), dp(6))

        keyInput = EditText(this)
        keyInput.hint = "Digite sua key"
        keyInput.setHintTextColor(Color.parseColor("#555555"))
        keyInput.setTextColor(Color.WHITE)
        keyInput.textSize = 16f
        keyInput.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        keyInput.setBackgroundColor(Color.TRANSPARENT)
        keyInput.isSingleLine = true
        keyInput.setText(keySalva)
        row.addView(keyInput, LinearLayout.LayoutParams(0, dp(52), 1f))

        val btnVer = TextView(this)
        btnVer.text = "VER"
        btnVer.setTextColor(Color.parseColor("#BBBBBB"))
        btnVer.textSize = 13f
        btnVer.gravity = Gravity.CENTER
        btnVer.background = round(Color.parseColor("#161616"), 8, Color.parseColor("#333333"), 1)
        btnVer.setPadding(dp(14), dp(12), dp(14), dp(12))
        btnVer.setOnClickListener {
            keyVisivel = !keyVisivel
            if (keyVisivel) {
                keyInput.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            } else {
                keyInput.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            }
            keyInput.setSelection(keyInput.text.length)
        }
        val lpVer = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lpVer.marginStart = dp(6)
        row.addView(btnVer, lpVer)

        card.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val spacer3 = View(this)
        card.addView(spacer3, LinearLayout.LayoutParams(1, dp(16)))

        val btnAcessar = Button(this)
        btnAcessar.text = "ACESSAR"
        btnAcessar.setTextColor(Color.BLACK)
        btnAcessar.textSize = 16f
        btnAcessar.typeface = Typeface.DEFAULT_BOLD
        btnAcessar.background = round(Color.WHITE, 14)
        btnAcessar.stateListAnimator = null
        btnAcessar.setOnClickListener {
            tentarAcessar()
        }
        card.addView(btnAcessar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(58)))

        c.addView(card, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val spacer4 = View(this)
        c.addView(spacer4, LinearLayout.LayoutParams(1, dp(30)))

        val androidId = Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID)
        val idText = if (androidId == null) "DESCONHECIDO" else androidId.uppercase()

        val idLabel = TextView(this)
        idLabel.text = "Identificador deste aparelho"
        idLabel.setTextColor(Color.parseColor("#888888"))
        idLabel.textSize = 14f
        idLabel.gravity = Gravity.CENTER
        c.addView(idLabel)

        val idVal = TextView(this)
        idVal.text = idText
        idVal.setTextColor(Color.parseColor("#888888"))
        idVal.textSize = 14f
        idVal.gravity = Gravity.CENTER
        c.addView(idVal)

        root.addView(c)
    }

    private fun tentarAcessar() {
        val key = keyInput.text.toString().trim()
        if (key.length == 0) {
            Toast.makeText(this, "Digite sua key", Toast.LENGTH_SHORT).show()
            return
        }
        keySalva = key
        prefs.edit().putString("key", key).apply()
        mostrarMain()
        iniciarRede()
    }

    private fun mostrarMain() {
        root.removeAllViews()
        val container = FrameLayout(this)
        container.setBackgroundColor(Color.BLACK)

        conteudo = FrameLayout(this)
        container.addView(conteudo, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        val nav = LinearLayout(this)
        nav.orientation = LinearLayout.HORIZONTAL
        nav.background = round(Color.parseColor("#141414"), 30, Color.parseColor("#222222"), 1)
        nav.setPadding(dp(8), dp(8), dp(8), dp(8))

        navLaunch = buildNavItem("LAUNCH", "▶")
        navSettings = buildNavItem("SETTINGS", "⚙")

        val lpL = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        lpL.marginEnd = dp(4)
        nav.addView(navLaunch, lpL)

        val lpS = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        lpS.marginStart = dp(4)
        nav.addView(navSettings, lpS)

        val navLp = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM)
        navLp.marginStart = dp(24)
        navLp.marginEnd = dp(24)
        navLp.bottomMargin = dp(24)
        container.addView(nav, navLp)

        root.addView(container)
        selecionarAba(0)
    }

    private fun buildNavItem(label: String, icone: String): LinearLayout {
        val item = LinearLayout(this)
        item.orientation = LinearLayout.VERTICAL
        item.gravity = Gravity.CENTER
        item.setPadding(0, dp(8), 0, dp(8))

        val iv = TextView(this)
        iv.text = icone
        iv.textSize = 18f
        iv.gravity = Gravity.CENTER
        item.addView(iv)

        val tv = TextView(this)
        tv.text = label
        tv.textSize = 11f
        tv.gravity = Gravity.CENTER
        item.addView(tv)

        item.setOnClickListener {
            if (label == "LAUNCH") {
                selecionarAba(0)
            } else {
                selecionarAba(1)
            }
        }
        return item
    }

    private fun selecionarAba(index: Int) {
        aba = index
        atualizarNav()
        conteudo.removeAllViews()
        if (index == 0) {
            mostrarAbaLaunch()
        } else {
            mostrarAbaSettings()
        }
    }

    private fun atualizarNav() {
        aplicarNav(navLaunch, aba == 0)
        aplicarNav(navSettings, aba == 1)
    }

    private fun aplicarNav(item: LinearLayout, ativo: Boolean) {
        val c = if (ativo) Color.WHITE else Color.parseColor("#777777")
        val iv = item.getChildAt(0) as TextView
        val tv = item.getChildAt(1) as TextView
        iv.setTextColor(c)
        tv.setTextColor(c)
    }

    private fun topo(parent: LinearLayout) {
        val t = TextView(this)
        t.text = "EXTERNAL REMOTE"
        t.setTextColor(Color.WHITE)
        t.textSize = 20f
        t.letterSpacing = 0.12f
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(24)
        parent.addView(t, lp)
    }

    private fun mostrarAbaLaunch() {
        val scroll = ScrollView(this)
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(24), dp(48), dp(24), dp(140))
        scroll.addView(col)
        topo(col)

        var pkg: String? = null
        var versao: String? = null
        for (p in ffPackages) {
            try {
                val pi = packageManager.getPackageInfo(p, 0)
                pkg = p
                versao = pi.versionName
                break
            } catch (e: Exception) {
            }
        }

        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.background = round(Color.parseColor("#1B1B1B"), 12, Color.parseColor("#262626"), 1)
        card.setPadding(dp(18), dp(18), dp(18), dp(18))

        val ffTitle = TextView(this)
        ffTitle.text = "FREE FIRE"
        ffTitle.setTextColor(Color.WHITE)
        ffTitle.textSize = 14f
        card.addView(ffTitle)

        val ffStatus = TextView(this)
        if (versao != null) {
            ffStatus.text = "Instalado (" + versao + ")"
            ffStatus.setTextColor(Color.parseColor("#4CAF50"))
        } else {
            ffStatus.text = "Nao instalado"
            ffStatus.setTextColor(Color.parseColor("#D9534F"))
        }
        ffStatus.textSize = 13f
        card.addView(ffStatus)

        col.addView(card, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PAR
