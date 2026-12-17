package com.remote.android00

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private val http = OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS).build()

private fun hPost(url: String, body: JSONObject, tok: String?): JSONObject {
    return try {
        val rb = body.toString().toRequestBody("application/json".toMediaType())
        val rq = Request.Builder().url(url).post(rb)
        if (tok != null) rq.addHeader("Authorization", "Bearer $tok")
        http.newCall(rq.build()).execute().use { r -> JSONObject(r.body?.string() ?: "{}") }
    } catch (e: Exception) { JSONObject().put("error", e.message ?: "erro") }
}

private fun hGet(url: String, tok: String?): JSONObject {
    return try {
        val rq = Request.Builder().url(url)
        if (tok != null) rq.addHeader("Authorization", "Bearer $tok")
        http.newCall(rq.build()).execute().use { r -> JSONObject(r.body?.string() ?: "{}") }
    } catch (e: Exception) { JSONObject().put("error", e.message ?: "erro") }
}

class RedeService : Service() {
    private var rodando = true
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val chId = "ra00_rede"
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel(chId, "Remote Android 00", NotificationManager.IMPORTANCE_LOW))
        }
        val n: Notification = if (Build.VERSION.SDK_INT >= 26)
            Notification.Builder(this, chId).setContentTitle("Remote Android 00").setContentText("Rede ativa").setSmallIcon(android.R.drawable.stat_sys_data_bluetooth).build()
        else
            Notification.Builder(this).setContentTitle("Remote Android 00").setContentText("Rede ativa").setSmallIcon(android.R.drawable.stat_sys_data_bluetooth).build()
        startForeground(1, n)
        Thread {
            val p = getSharedPreferences("ra00", Context.MODE_PRIVATE)
            val url = p.getString("siteUrl", "") ?: ""
            val key = p.getString("key", "") ?: ""
            var tok = p.getString("token", "") ?: ""
            if (url.isEmpty() || key.isEmpty()) return@Thread
            if (tok.isEmpty()) {
                val r = hPost("$url/api/login", JSONObject().put("key", key), null)
                if (r.has("token")) { tok = r.getString("token"); p.edit().putString("token", tok).apply() }
            }
            hPost("$url/api/sync", JSONObject().put("key", key), null)
            while (rodando) {
                try {
                    hPost("$url/api/heartbeat", JSONObject(), tok)
                    val f = hGet("$url/api/functions", tok)
                    if (f.has("aimbot")) p.edit().putString("funcs", f.toString()).apply()
                    Thread.sleep(3000)
                } catch (e: Exception) { Thread.sleep(5000) }
            }
        }.start()
    }

    override fun onDestroy() { super.onDestroy(); rodando = false }
}

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var view: FovView
    private val h = Handler(Looper.getMainLooper())
    private var rodando = true

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val chId = "ra00_ov"
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel(chId, "Overlay", NotificationManager.IMPORTANCE_LOW))
        }
        val n: Notification = if (Build.VERSION.SDK_INT >= 26)
            Notification.Builder(this, chId).setContentTitle("Remote Android 00").setContentText("Overlay ativo").setSmallIcon(android.R.drawable.ic_menu_compass).build()
        else
            Notification.Builder(this).setContentTitle("Remote Android 00").setContentText("Overlay ativo").setSmallIcon(android.R.drawable.ic_menu_compass).build()
        startForeground(2, n)

        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        view = FovView(this)
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        wm.addView(view, lp)
        loop()
    }

    private fun loop() {
        h.postDelayed({
            if (!rodando) return@postDelayed
            val p = getSharedPreferences("ra00", Context.MODE_PRIVATE)
            try {
                val o = JSONObject(p.getString("funcs", "{}") ?: "{}")
                view.mostrar = o.optBoolean("mostrar_fov", false)
                view.fov = o.optInt("tamanho_fov", 90).toFloat()
            } catch (e: Exception) {}
            view.invalidate()
            loop()
        }, 300)
    }

    override fun onDestroy() { super.onDestroy(); rodando = false; try { wm.removeView(view) } catch (e: Exception) {} }

    class FovView(c: Context) : View(c) {
        var mostrar = false
        var fov = 90f
        private val paint = Paint().apply { color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = 4f; isAntiAlias = true }
        private val boxPaint = Paint().apply { color = Color.parseColor("#00FFAA"); style = Paint.Style.STROKE; strokeWidth = 4f; isAntiAlias = true }
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (mostrar) canvas.drawCircle(width / 2f, height / 2f, fov, paint)
            for (b in AimState.boxes) canvas.drawRect(b, boxPaint)
        }
    }
}

class AimbotService : AccessibilityService() {
    private val h = Handler(Looper.getMainLooper())
    private var rodando = true

    override fun onServiceConnected() {
        super.onServiceConnected()
        loop()
    }

    private fun loop() {
        var delay = 90L
        try {
            val p = getSharedPreferences("ra00", Context.MODE_PRIVATE)
            val o = JSONObject(p.getString("funcs", "{}") ?: "{}")
            val aim = o.optBoolean("aimbot", false)
            val suav = o.optInt("suavidade_aim", 0)
            if (aim && AimState.hasTarget && System.currentTimeMillis() - AimState.lastUpdate < 400) {
                val dm = resources.displayMetrics
                val cx = dm.widthPixels / 2f
                val cy = dm.heightPixels / 2f
                val tx = AimState.targetX
                val ty = AimState.targetY
                val dur = (30 + suav).toLong()
                val path = Path()
                path.moveTo(cx, cy)
                path.lineTo(cx + (tx - cx) * 0.7f, cy + (ty - cy) * 0.7f)
                val g = GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path, 0, dur)).build()
                dispatchGesture(g, null, null)
                delay = dur + 20
            }
        } catch (e: Exception) {}
        h.postDelayed({ if (rodando) loop() }, delay)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}
    override fun onDestroy() { super.onDestroy(); rodando = false }
}
