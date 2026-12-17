package com.candymaster.stream

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.WindowManager
import java.io.ByteArrayOutputStream
import java.net.ServerSocket
import java.net.Socket
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicReference

class CaptureService : Service() {
    companion object {
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
        private const val CHANNEL = "candy_stream"
    }

    private var projection: MediaProjection? = null
    private var reader: ImageReader? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var server: ServerSocket? = null
    private val latestJpeg = AtomicReference<ByteArray?>(null)
    private val clients = CopyOnWriteArrayList<Socket>()
    @Volatile private var running = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createNotificationChannel()
        val notification = Notification.Builder(this, CHANNEL)
            .setContentTitle("Candy Stream đang chia sẻ màn hình")
            .setContentText("Mở địa chỉ Wi‑Fi trên iPhone để xem.")
            .setSmallIcon(android.R.drawable.presence_video_online)
            .build()

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(7, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(7, notification)
        }

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED) ?: Activity.RESULT_CANCELED
        val data: Intent? = if (Build.VERSION.SDK_INT >= 33) {
            intent?.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(EXTRA_RESULT_DATA)
        }
        if (data == null || resultCode != Activity.RESULT_OK) {
            stopSelf()
            return START_NOT_STICKY
        }

        try {
            val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = mgr.getMediaProjection(resultCode, data)
            projection?.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() { stopSelf() }
            }, Handler(mainLooper))

            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            (getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
            val scale = minOf(1.0, 720.0 / metrics.widthPixels)
            val width = (metrics.widthPixels * scale).toInt().coerceAtLeast(320)
            val height = (metrics.heightPixels * scale).toInt().coerceAtLeast(320)

            reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
            reader?.setOnImageAvailableListener({ ir ->
                val image = ir.acquireLatestImage() ?: return@setOnImageAvailableListener
                try { latestJpeg.set(imageToJpeg(image)) } catch (_: Exception) { } finally { image.close() }
            }, Handler(mainLooper))

            virtualDisplay = projection?.createVirtualDisplay(
                "CandyStreamDisplay", width, height, metrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader?.surface, null, null
            )
            running = true
            startHttpServer()
        } catch (_: Exception) {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun imageToJpeg(image: Image): ByteArray {
        val plane = image.planes[0]
        val buffer = plane.buffer
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        val rowPadding = rowStride - pixelStride * image.width
        val padded = Bitmap.createBitmap(image.width + rowPadding / pixelStride, image.height, Bitmap.Config.ARGB_8888)
        padded.copyPixelsFromBuffer(buffer)
        val bitmap = Bitmap.createBitmap(padded, 0, 0, image.width, image.height)
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 60, out)
        bitmap.recycle()
        padded.recycle()
        return out.toByteArray()
    }

    private fun startHttpServer() {
        Thread {
            try {
                server = ServerSocket(8080)
                val ip = getLocalIp()
                getSharedPreferences("stream", MODE_PRIVATE).edit().putString("url", "http://$ip:8080").apply()
                while (running) {
                    val client = server!!.accept()
                    clients.add(client)
                    Thread { handleClient(client) }.start()
                }
            } catch (_: Exception) { }
        }.start()
    }

    private fun handleClient(socket: Socket) {
        try {
            val input = socket.getInputStream()
            val request = ByteArray(2048)
            input.read(request)
            val firstLine = String(request).lineSequence().firstOrNull() ?: ""
            val output = socket.getOutputStream()

            if (firstLine.contains("GET /stream")) {
                output.write(("HTTP/1.1 200 OK\r\nContent-Type: multipart/x-mixed-replace; boundary=frame\r\nCache-Control: no-cache\r\nConnection: close\r\nAccess-Control-Allow-Origin: *\r\n\r\n").toByteArray())
                while (running && !socket.isClosed) {
                    val jpeg = latestJpeg.get()
                    if (jpeg != null) {
                        output.write("--frame\r\nContent-Type: image/jpeg\r\nContent-Length: ${jpeg.size}\r\n\r\n".toByteArray())
                        output.write(jpeg)
                        output.write("\r\n".toByteArray())
                        output.flush()
                    }
                    Thread.sleep(200)
                }
            } else {
                val html = ("<!doctype html><html lang='vi'><meta name='viewport' content='width=device-width,initial-scale=1'>" +
                    "<title>Candy Stream</title><body style='margin:0;background:#101747;color:white;font:16px sans-serif;text-align:center'>" +
                    "<h2>CANDY STREAM</h2><p>Luồng màn hình Vivo đang truyền trực tiếp</p>" +
                    "<img src='/stream' style='width:100%;height:auto'></body></html>").toByteArray()
                output.write(("HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: ${html.size}\r\nConnection: close\r\n\r\n").toByteArray())
                output.write(html)
                output.flush()
            }
        } catch (_: Exception) {
        } finally {
            try { socket.close() } catch (_: Exception) { }
            clients.remove(socket)
        }
    }

    private fun getLocalIp(): String {
        val interfaces = NetworkInterface.getNetworkInterfaces()
        while (interfaces.hasMoreElements()) {
            val addresses = interfaces.nextElement().inetAddresses
            while (addresses.hasMoreElements()) {
                val addr = addresses.nextElement()
                if (!addr.isLoopbackAddress && addr is Inet4Address) {
                    val host = addr.hostAddress
                    if (host.startsWith("192.168.") || host.startsWith("10.") || host.startsWith("172.")) return host
                }
            }
        }
        return "127.0.0.1"
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL, "Candy Stream", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        running = false
        try { server?.close() } catch (_: Exception) { }
        clients.forEach { try { it.close() } catch (_: Exception) { } }
        virtualDisplay?.release()
        reader?.close()
        projection?.stop()
        super.onDestroy()
    }
}
