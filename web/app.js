const $ = (id) => document.getElementById(id);
const stream = $("stream");
const urlInput = $("streamUrl");
const status = $("connectionStatus");
const placeholder = $("streamPlaceholder");
const captureBtn = $("captureBtn");
const analyzeBtn = $("analyzeBtn");
const canvas = $("frameCanvas");
let connected = false;

function connect() {
  const url = urlInput.value.trim();
  if (!/^https?:\/\/[^\s]+$/i.test(url)) {
    status.textContent = "Địa chỉ không hợp lệ. Ví dụ: http://192.168.1.7:8080";
    return;
  }
  connected = false;
  stream.hidden = false;
  placeholder.hidden = true;
  status.textContent = "Đang thử kết nối…";
  stream.onload = () => {
    connected = true;
    status.textContent = "Đã nhận được hình ảnh từ Vivo. Nhận diện AI chưa được bật.";
    captureBtn.disabled = false;
  };
  stream.onerror = () => {
    connected = false;
    stream.hidden = true;
    placeholder.hidden = false;
    status.textContent = "Không tải được luồng. Kiểm tra IP, cổng, Wi-Fi và thử mở URL trực tiếp trong Safari.";
    captureBtn.disabled = true;
  };
  // The existing Android server may expose MJPEG at the root URL.
  // If its stream path differs, change this URL to the exact working path.
  stream.src = url + (url.endsWith("/") ? "" : "/") + "?t=" + Date.now();
}

$("connectBtn").addEventListener("click", connect);

captureBtn.addEventListener("click", () => {
  if (!connected || !stream.naturalWidth) return;
  canvas.width = stream.naturalWidth;
  canvas.height = stream.naturalHeight;
  const ctx = canvas.getContext("2d");
  try {
    ctx.drawImage(stream, 0, 0);
    $("analysisResult").textContent =
      "Đã yêu cầu chụp khung hình. Nếu trình duyệt chặn đọc ảnh do chính sách CORS, cần bổ sung Access-Control-Allow-Origin ở máy chủ Android trước khi bật nhận diện.";
    analyzeBtn.disabled = true;
  } catch (err) {
    $("analysisResult").textContent =
      "Safari chưa cho phép đọc pixel của luồng. Cần cấu hình CORS ở máy chủ Android; hiện không thể phân tích bàn cờ từ ảnh này.";
  }
});

analyzeBtn.addEventListener("click", () => {
  $("analysisResult").textContent = "Bộ nhận diện bàn cờ và bộ xếp hạng nước đi chưa được tích hợp.";
});

if ("serviceWorker" in navigator && location.protocol.startsWith("http")) {
  navigator.serviceWorker.register("./sw.js").catch(() => {});
}
