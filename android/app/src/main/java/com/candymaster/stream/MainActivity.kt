package com.candymaster.stream

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.view.Gravity
import android.graphics.Color
import android.os.Handler
import android.os.Looper

class MainActivity : Activity() {
    private val requestCapture = 4101
    private lateinit var status: TextView
    private lateinit var address: TextView
    private val handler = Handler(Looper.getMainLooper())
    private val refresh = object : Runnable {
        override fun run() {
            val url = getSharedPreferences("stream", MODE_PRIVATE).getString("url", null)
            if (!url.isNullOrBlank()) {
                status.text = "Đang phát màn hình. Mở địa chỉ này trên iPhone:"
                address.text = url
            }
            handler.postDelayed(this, 700)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        status = TextView(this).apply { text = "Sẵn sàng. Kết nối hai máy cùng Wi‑Fi."; textSize = 17f; setTextColor(Color.DKGRAY) }
        address = TextView(this).apply { text = "Địa chỉ xem sẽ xuất hiện sau khi bắt đầu."; textSize = 16f; setTextColor(Color.BLUE) }
        val start = Button(this).apply {
            text = "BẮT ĐẦU CHIA SẺ MÀN HÌNH"
            setOnClickListener {
                val mgr = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                startActivityForResult(mgr.createScreenCaptureIntent(), requestCapture)
            }
        }
        val stop = Button(this).apply {
            text = "DỪNG CHIA SẺ"
            setOnClickListener {
                stopService(Intent(this@MainActivity, CaptureService::class.java))
                getSharedPreferences("stream", MODE_PRIVATE).edit().remove("url").apply()
                status.text = "Đã dừng chia sẻ màn hình."
                address.text = ""
            }
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(28, 36, 28, 36); setBackgroundColor(Color.WHITE)
            addView(TextView(this@MainActivity).apply { text = "CANDY STREAM"; textSize = 26f; setTextColor(Color.rgb(35,55,120)) })
            addView(status); addView(start); addView(stop); addView(address)
            addView(TextView(this@MainActivity).apply { text = "Bản thử nghiệm 0.1 – truyền hình ảnh trong Wi‑Fi nội bộ."; textSize = 13f; setTextColor(Color.GRAY) })
        }
        setContentView(layout)
    }

    override fun onResume() { super.onResume(); handler.post(refresh) }
    override fun onPause() { handler.removeCallbacks(refresh); super.onPause() }

    @Deprecated("Legacy activity result API retained for this starter")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == requestCapture && resultCode == RESULT_OK && data != null) {
            val svc = Intent(this, CaptureService::class.java).apply {
                putExtra(CaptureService.EXTRA_RESULT_CODE, resultCode)
                putExtra(CaptureService.EXTRA_RESULT_DATA, data)
            }
            startForegroundService(svc)
            status.text = "Đã cấp quyền. Đang khởi động luồng hình ảnh…"
        } else if (requestCode == requestCapture) {
            status.text = "Bạn chưa cấp quyền chia sẻ màn hình."
        }
    }
}
