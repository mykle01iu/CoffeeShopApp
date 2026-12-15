# Phát hành Client Mộc Miên Coffee

## Tạo keystore một lần

Lưu keystore ngoài repository, ví dụ `C:\Users\PC\keystores\mocmien-release.jks`:

```powershell
& 'C:\Program Files\Android\Android Studio4\jbr\bin\keytool.exe' -genkeypair -v -keystore 'C:\Users\PC\keystores\mocmien-release.jks' -alias mocmien -keyalg RSA -keysize 2048 -validity 10000
```

Mất keystore hoặc mật khẩu đồng nghĩa không thể phát hành bản cập nhật cùng chữ ký. Sao lưu ở nơi an toàn; không gửi qua nhóm chat và không commit vào repo.

## Thiết lập signing trong PowerShell

Nhập các giá trị bảo mật tương tác, không gõ mật khẩu trực tiếp thành lệnh để tránh lưu vào lịch sử:

```powershell
$env:MOCMIEN_KEYSTORE = 'C:\Users\PC\keystores\mocmien-release.jks'
$env:MOCMIEN_KEY_ALIAS = 'mocmien'
$secureStore = Read-Host 'Keystore password' -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secureStore)
try { $env:MOCMIEN_KEYSTORE_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr) }
finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr); $secureStore.Dispose() }
$secureKey = Read-Host 'Key password' -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secureKey)
try { $env:MOCMIEN_KEY_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr) }
finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr); $secureKey.Dispose() }
```

## Build

Với emulator (mặc định `10.0.2.2`):

```powershell
.\Client\scripts\build-release.ps1
```

Với điện thoại thật, lấy IPv4 của máy backend bằng `ipconfig`, rồi truyền IP LAN:

```powershell
.\Client\scripts\build-release.ps1 -BaseUrl 'http://<IP-LAN>:8080/api/'
```

Script chạy unit test, build debug/release, xác minh chữ ký và xuất hai APK cùng `BUILD_INFO.txt` trong `Client/dist/`.

## Cài và chạy trên điện thoại thật

Điện thoại và máy tính cần cùng Wi-Fi, backend đang chạy và Windows Firewall cho phép cổng 8080. Trong PowerShell Administrator:

```powershell
New-NetFirewallRule -DisplayName 'CoffeeShop 8080' -Direction Inbound -Protocol TCP -LocalPort 8080 -Action Allow
```

Sau demo, gỡ rule:

```powershell
Remove-NetFirewallRule -DisplayName 'CoffeeShop 8080'
```

Bật Developer options và USB debugging. Trên trình duyệt điện thoại, mở `http://<IP-LAN>:8080/api/products` để kiểm tra kết nối backend. Cài và thu smoke test:

```powershell
.\Client\scripts\install-smoke.ps1 -DeviceLabel phone
```

Debug (`com.coffeeshop.client.debug`) và release (`com.coffeeshop.client`) cài song song được; dữ liệu đăng nhập và giỏ riêng nhau nên cần đăng nhập lại trên release. Khi chưa có keystore, Gradle tạo APK unsigned; APK đó không thể cài như bản phát hành đã ký.

## Checklist smoke trên release

| Mục | Đạt/Không đạt | Ghi chú |
|---|---|---|
| Cài mới → Splash → chọn Đăng nhập/Đăng ký |  |  |
| Đăng ký và đăng nhập |  |  |
| Home tải món và ảnh; Menu lọc/tìm |  |  |
| Chi tiết món, tuỳ chọn, thêm vào giỏ |  |  |
| Giỏ: chọn món, sửa số lượng, xoá có xác nhận |  |  |
| Checkout → đặt hàng thành công |  |  |
| Lịch sử đơn, kéo làm mới, chi tiết đơn |  |  |
| Profile sửa tên, đăng xuất |  |  |
| Tắt mạng: có thông báo, app không crash |  |  |
| Xoay màn tại Giỏ/Checkout không mất dữ liệu |  |  |
| `adb logcat -b crash`: không có crash của app |  |  |

## GitHub Release (sau khi PR đã merge)

Trong GitHub chọn **Releases → Draft a new release**, tag `client-v1.0.0`, target `develop`, title `Client v1.0.0`; đính kèm hai APK và `BUILD_INFO.txt`, ghi tính năng cùng hạn chế chính trong release notes. APK chỉ tải lên GitHub Release, không commit vào repository.

Có thể dùng GitHub CLI:

```powershell
gh release create client-v1.0.0 <debug.apk> <release.apk> <BUILD_INFO.txt> --target develop --title 'Client v1.0.0' --notes-file <release-notes.md>
```
