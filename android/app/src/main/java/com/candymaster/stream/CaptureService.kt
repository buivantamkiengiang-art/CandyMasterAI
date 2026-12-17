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
            THAY THẾ RIÊNG NHÁNH `else { ... }` HIỂN THỊ HTML TRONG `handleClient()`
Không thay đổi các phần khác của CaptureService.kt.

Dán đoạn Kotlin dưới đây thay cho nhánh `else` hiện tại (đoạn bắt đầu khoảng dòng 158):

        } else {
            val html = """
                <!doctype html>
                <html lang="vi">
                <head>
                  <meta charset="utf-8">
                  <meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
                  <meta name="theme-color" content="#111a49">
                  <title>Candy Master AI</title>
                  <style>
                    * { box-sizing: border-box; }
                    body {
                      margin: 0; padding: 16px; color: #f5f6ff;
                      background: #0d153d;
                      font: 16px system-ui, -apple-system, sans-serif;
                    }
                    header { padding: 12px 4px 18px; }
                    h1 { margin: 0; font-size: 25px; }
                    .sub { color: #bdc8f5; margin-top: 5px; }
                    .panel {
                      margin: 12px 0; padding: 16px;
                      background: #18245d; border: 1px solid #39488d;
                      border-radius: 16px;
                    }
                    h2 { margin: 0 0 12px; font-size: 18px; }
                    img {
                      display: block; width: 100%; height: auto;
                      min-height: 180px; object-fit: contain;
                      background: #080d27; border-radius: 12px;
                    }
                    .status { color: #c8d2ff; font-size: 14px; line-height: 1.5; }
                    .notice {
                      padding: 12px; border-radius: 10px;
                      background: #493b1c; color: #fff0bd;
                      line-height: 1.45; font-size: 14px;
                    }
                    button {
                      padding: 11px 15px; border: 0; border-radius: 10px;
                      background: #f1c34b; color: #1c2040;
                      font-weight: 700; font-size: 15px;
                    }
                    canvas { display: none; }
                  </style>
                </head>
                <body>
                  <header>
                    <h1>🍬 Candy Master AI</h1>
                    <div class="sub">Phân tích bàn cờ từ Vivo</div>
                  </header>

                  <section class="panel">
                    <h2>1. Màn hình game trực tiếp</h2>
                    <img id="live" src="/stream" alt="Luồng màn hình Vivo">
                    <p id="streamStatus" class="status">
                      Đang tải luồng màn hình từ Candy Stream...
                    </p>
                  </section>

                  <section class="panel">
                    <h2>2. Phân tích bàn cờ</h2>
                    <div class="notice">
                      Chức năng nhận diện 64 ô kẹo và tính toán chuỗi sát thương
                      chưa được tích hợp. Hiện tại đây là bản kiểm tra kết nối
                      cùng máy chủ, chưa phải AI gợi ý nước đi.
                    </div>
                    <p>
                      <button id="capture">Chụp khung hình</button>
                    </p>
                    <p id="captureStatus" class="status">
                      Chưa chụp khung hình.
                    </p>
                    <canvas id="frame"></canvas>
                  </section>

                  <script>
                    const live = document.getElementById('live');
                    const streamStatus = document.getElementById('streamStatus');
                    const captureStatus = document.getElementById('captureStatus');
                    live.onload = () => {
                      streamStatus.textContent =
                        'Đã nhận luồng hình ảnh trực tiếp từ Vivo.';
                    };
                    live.onerror = () => {
                      streamStatus.textContent =
                        'Không tải được /stream. Hãy kiểm tra Candy Stream trên Vivo.';
                    };
                    document.getElementById('capture').addEventListener('click', () => {
                      const canvas = document.getElementById('frame');
                      if (!live.naturalWidth) {
                        captureStatus.textContent = 'Chưa có hình ảnh để chụp.';
                        return;
                      }
                      canvas.width = live.naturalWidth;
                      canvas.height = live.naturalHeight;
                      try {
                        canvas.getContext('2d').drawImage(live, 0, 0);
                        captureStatus.textContent =
                          'Đã chụp khung hình vào bộ nhớ trang. Bộ nhận diện AI chưa được tích hợp.';
                      } catch (e) {
                        captureStatus.textContent =
                          'Safari không cho phép đọc khung hình này; cần kiểm tra cấu hình máy chủ.';
                      }
                    });
                  </script>
                </body>
                </html>
            """.trimIndent().toByteArray(Charsets.UTF_8)

            output.write(
                ("HTTP/1.1 200 OK\r\n" +
                 "Content-Type: text/html; charset=utf-8\r\n" +
                 "Content-Length: ${html.size}\r\n" +
                 "Cache-Control: no-store\r\n" +
                 "Connection: close\r\n\r\n").toByteArray()
            )
            output.write(html)
            output.flush()
        }

LƯU Ý:
- Giữ nguyên nhánh `if (firstLine.contains("GET /stream")) { ... }`.
- Giữ nguyên các dấu ngoặc đóng của `try`, `finally`, `handleClient()` và class.
- Đây là trang kiểm tra luồng cùng nguồn; chưa tích hợp nhận diện kẹo hoặc thuật toán xếp hạng nước đi.
- Sau khi thay, build bằng GitHub Actions. Chỉ cài APK mới sau khi workflow báo thành công; giữ APK cũ để quay lại nếu cần.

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
