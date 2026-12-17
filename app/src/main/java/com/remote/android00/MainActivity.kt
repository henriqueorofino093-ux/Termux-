package com.remote.android00

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var root: LinearLayout
    private lateinit var prefs: SharedPreferences
    private var siteUrl = ""
    private var keySalva = ""
    private var tela = 0

    private val ffPackages = listOf("com.dts.freefireth", "com.dts.freefiremax", "com.tencent.ig")
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        prefs = getSharedPreferences("ra00", Context.MODE_PRIVATE)
        siteUrl = prefs.getString("siteUrl", "") ?: ""
        keySalva = prefs.getString("key", "") ?: ""
        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Color.BLACK)
        setContentView(root)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 10)
        }
        if (keySalva.length > 0) mostrarMain() else mostrarLogin()
    }

    private fun iniciarRede() {
        if (siteUrl.isEmpty() || keySalva.isEmpty()) return
        val i = Intent(this, RedeService::class.java)
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
    }

    private fun iniciarOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        val i = Intent(this, OverlayService::class.java)
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
        Toast.makeText(this, "Overlay ativo", Toast.LENGTH_SHORT).show()
    }

    private fun iniciarCaptura() {
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(mpm.createScreenCaptureIntent(), 100)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 100 && resultCode == RESULT_OK && data != null) {
            val i = Intent(this, ScreenService::class.java)
            i.putExtra("code", resultCode)
            i.putExtra("data", data)
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
            Toast.makeText(this, "Captura ativa", Toast.LENGTH_SHORT).show()
        }
    }

    private fun mostrarLogin() {
        root.removeAllViews()
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(28), dp(80), dp(28), dp(28))
        val tit = TextView(this); tit.text = "EXTERNAL REMOTE"; tit.setTextColor(Color.WHITE); tit.textSize = 28f; tit.gravity = Gravity.CENTER
        box.addView(tit)
        box.addView(View(this), LinearLayout.LayoutParams(1, dp(30)))
        val et = EditText(this); et.hint = "Digite sua key"; et.setHintTextColor(Color.parseColor("#555555")); et.setTextColor(Color.WHITE); et.setText(keySalva)
        box.addView(et)
        val bt = Button(this); bt.text = "ACESSAR"
        bt.setOnClickListener {
            val k = et.text.toString().trim()
            if (k.isEmpty()) { Toast.makeText(this, "Digite sua key", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
            keySalva = k; prefs.edit().putString("key", k).apply(); mostrarMain()
        }
        box.addView(bt)
        root.addView(box)
    }

    private fun mostrarMain() {
        root.removeAllViews()
        val top = LinearLayout(this); top.orientation = LinearLayout.HORIZONTAL; top.setPadding(dp(16), dp(40), dp(16), dp(8))
        val b1 = Button(this); b1.text = "LAUNCH"
        val b2 = Button(this); b2.text = "SETTINGS"
        b1.setOnClickListener { tela = 0; mostrarMain() }
        b2.setOnClickListener { tela = 1; mostrarMain() }
        top.addView(b1, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(b2, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(top)

        val body = LinearLayout(this); body.orientation = LinearLayout.VERTICAL; body.setPadding(dp(16), dp(8), dp(16), dp(16))
        root.addView(body)

        if (tela == 0) {
            var pkg: String? = null; var ver: String? = null
            for (p in ffPackages) { try { val pi = packageManager.getPackageInfo(p, 0); pkg = p; ver = pi.versionName; break } catch (e: Exception) {} }
            val t = TextView(this)
            t.text = if (ver != null) "FREE FIRE — Instalado ($ver)" else "FREE FIRE — Nao instalado"
            t.setTextColor(if (ver != null) Color.parseColor("#4CAF50") else Color.parseColor("#D9534F"))
            body.addView(t)
            val bt = Button(this); bt.text = "LAUNCH"
            bt.setOnClickListener { if (pkg != null) { val i = packageManager.getLaunchIntentForPackage(pkg); if (i != null) startActivity(i) } }
            body.addView(bt)
        } else {
            val u = EditText(this); u.hint = "URL do site"; u.setHintTextColor(Color.parseColor("#555555")); u.setTextColor(Color.WHITE); u.setText(siteUrl)
            body.addView(u)
            val sync = Button(this); sync.text = "SINCRONIZAR REDE"
            sync.setOnClickListener {
                siteUrl = u.text.toString().trim().trimEnd('/')
                prefs.edit().putString("siteUrl", siteUrl).apply()
                iniciarRede()
                Toast.makeText(this, "Rede iniciada", Toast.LENGTH_SHORT).show()
            }
            body.addView(sync)
            val ov = Button(this); ov.text = "ATIVAR OVERLAY (FOV/ESP)"
            ov.setOnClickListener { iniciarOverlay() }
            body.addView(ov)
            val cap = Button(this); cap.text = "ATIVAR CAPTURA (AIMBOT)"
            cap.setOnClickListener { iniciarCaptura() }
            body.addView(cap)
            val ac = Button(this); ac.text = "ATIVAR ACESSIBILIDADE (AIMBOT)"
            ac.setOnClickListener {
                Toast.makeText(this, "Ative Remote Android 00 em Acessibilidade", Toast.LENGTH_LONG).show()
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
            body.addView(ac)
            val out = Button(this); out.text = "SAIR DA CONTA"
            out.setOnClickListener { prefs.edit().remove("key").remove("token").apply(); keySalva = ""; mostrarLogin() }
            body.addView(out)
            iniciarRede()
        }
    }
}
