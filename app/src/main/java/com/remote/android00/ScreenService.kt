package com.remote.android00

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.RectF
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import org.json.JSONObject
import kotlin.math.hypot

class ScreenService : Service() {

    private var projection: MediaProjection? = null
    private var reader: ImageReader? = null
    private var vd: VirtualDisplay? = null
    private val h = Handler(Looper.getMainLooper())
    private var w = 320
    private var hh = 180
    private var fw = 1080
    private var fh = 1920

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val chId = "ra00_cap"
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel(chId, "Captura", NotificationManager.IMPORTANCE_LOW))
        }
        val n: Notification = if (Build.VERSION.SDK_INT >= 26)
            Notification.Builder(this, chId).setContentTitle("Remote Android 00").setContentText("Captura ativa").setSmallIcon(android.R.drawable.ic_menu_camera).build()
        else
            Notification.Builder(this).setContentTitle("Remote Android 00").setContentText("Captura ativa").setSmallIcon(android.R.drawable.ic_menu_camera).build()
        startForeground(3, n)

        val code = intent?.getIntExtra("code", -1) ?: -1
        val data = intent?.getParcelableExtra<Intent>("data")
        if (code != -1 && data != null) {
            val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = mpm.getMediaProjection(code, data)
            iniciar()
        }
        return START_STICKY
    }

    private fun iniciar() {
        val dm = resources.displayMetrics
        fw = dm.widthPixels
        fh = dm.heightPixels
        hh = (320f * fh / fw).toInt().coerceAtLeast(120)
        reader = ImageReader.newInstance(w, hh, PixelFormat.RGBA_8888, 2)
        reader?.setOnImageAvailableListener({ ir ->
            try {
                val img = ir.acquireLatestImage() ?: return@setOnImageAvailableListener
                val bmp = toBitmap(img)
                img.close()
                if (bmp != null) detectar(bmp)
            } catch (e: Exception) {}
        }, h)
        vd = projection?.createVirtualDisplay(
            "ra00cap", w, hh, dm.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader?.surface, null, h
        )
    }

    private fun toBitmap(img: Image): Bitmap? {
        val plane = img.planes[0]
        val buffer = plane.buffer
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        val rowPadding = rowStride - pixelStride * w
        val bmp = Bitmap.createBitmap(w + rowPadding / pixelStride, hh, Bitmap.Config.ARGB_8888)
        bmp.copyPixelsFromBuffer(buffer)
        return Bitmap.createBitmap(bmp, 0, 0, w, hh)
    }

    private fun detectar(bmp: Bitmap) {
        val prefs = getSharedPreferences("ra00", Context.MODE_PRIVATE)
        var puxada = "Pescoço"
        var fov = 90
        try {
            val o = JSONObject(prefs.getString("funcs", "{}") ?: "{}")
            puxada = o.optString("puxada", "Pescoço")
            fov = o.optInt("tamanho_fov", 90)
        } catch (e: Exception) {}

        val step = 4
        val cols = w / step
        val rows = hh / step
        val grid = BooleanArray(cols * rows)
        for (gy in 0 until rows) {
            for (gx in 0 until cols) {
                val c = bmp.getPixel(gx * step, gy * step)
                val r = Color.red(c); val g = Color.green(c); val b = Color.blue(c)
                val lum = (r * 299 + g * 587 + b * 114) / 1000
                if (lum < 70 || (r > 150 && g < 80 && b < 80)) grid[gy * cols + gx] = true
            }
        }
        val visited = BooleanArray(cols * rows)
        val boxes = ArrayList<RectF>()
        var best: RectF? = null
        var bestDist = Float.MAX_VALUE
        val scaleX = fw.toFloat() / w
        val scaleY = fh.toFloat() / hh
        val cx = fw / 2f
        val cy = fh / 2f

        for (i in grid.indices) {
            if (!grid[i] || visited[i]) continue
            val q = ArrayDeque<Int>()
            q.add(i); visited[i] = true
            var minX = Int.MAX_VALUE; var minY = Int.MAX_VALUE
            var maxX = 0; var maxY = 0; var count = 0
            while (q.isNotEmpty()) {
                val idx = q.removeFirst()
                val gx = idx % cols; val gy = idx / cols
                count++
                if (gx < minX) minX = gx
                if (gx > maxX) maxX = gx
                if (gy < minY) minY = gy
                if (gy > maxY) maxY = gy
                val nb = intArrayOf(idx - 1, idx + 1, idx - cols, idx + cols)
                for (n in nb) {
                    if (n < 0 || n >= grid.size || visited[n]) continue
                    if (n == idx - 1 && gx == 0) continue
                    if (n == idx + 1 && gx == cols - 1) continue
                    if (grid[n]) { visited[n] = true; q.add(n) }
                }
            }
            val bw = (maxX - minX + 1) * step
            val bh = (maxY - minY + 1) * step
            if (count > 30 && bh > bw && bh < hh * 0.85) {
                val r = RectF(
                    minX * step * scaleX,
                    minY * step * scaleY,
                    (maxX + 1) * step * scaleX,
                    (maxY + 1) * step * scaleY
                )
                boxes.add(r)
                val bx = (r.left + r.right) / 2f
                val by = (r.top + r.bottom) / 2f
                val d = hypot(bx - cx, by - cy)
                if (d < bestDist && d <= fov) { bestDist = d; best = r }
            }
        }
        AimState.boxes = boxes
        if (best != null) {
            AimState.hasTarget = true
            val y = when (puxada) {
                "Cabeça" -> best.top + best.height() * 0.12f
                "Peito" -> best.top + best.height() * 0.42f
                else -> best.top + best.height() * 0.26f
            }
            AimState.targetX = (best.left + best.right) / 2f
            AimState.targetY = y
        } else {
            AimState.hasTarget = false
        }
        AimState.lastUpdate = System.currentTimeMillis()
    }

    override fun onDestroy() {
        super.onDestroy()
        try { vd?.release() } catch (e: Exception) {}
        try { reader?.close() } catch (e: Exception) {}
        try { projection?.stop() } catch (e: Exception) {}
    }
}
