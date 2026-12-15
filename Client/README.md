# Mộc Miên Coffee – Client

Ứng dụng Android dành cho khách hàng quán Mộc Miên Coffee. Thành viên 1 phụ trách Client.

## Mục lục

1. [Giới thiệu](#giới-thiệu)
2. [Tính năng và API](#tính-năng-và-api)
3. [Công nghệ](#công-nghệ)
4. [Cấu trúc source](#cấu-trúc-source)
5. [Môi trường](#môi-trường)
6. [BASE_URL](#base_url)
7. [Backend](#backend)
8. [Build và cài](#build-và-cài)
9. [Tải APK](#tải-apk)
10. [Kiểm thử](#kiểm-thử)
11. [Ảnh demo](#ảnh-demo)
12. [Hạn chế](#hạn-chế)
13. [Xử lý sự cố](#xử-lý-sự-cố)

## Giới thiệu

Client Android cho khách: đăng ký/đăng nhập, xem món, quản lý giỏ và đặt hàng, theo dõi đơn, cập nhật tên hồ sơ.

## Tính năng và API

Các endpoint dưới đây lấy từ Retrofit `data/remote/ApiService.java` (base path `/api/`).

| Màn hình / Activity | Chức năng | API backend |
|---|---|---|
| SplashActivity, AuthChoiceActivity | Khởi động, chọn luồng xác thực | — |
| LoginActivity, RegisterActivity | Đăng nhập và đăng ký | `POST auth/login`, `POST auth/register` |
| HomeActivity, MenuActivity, ProductListActivity | Trang chủ, danh mục, danh sách và tìm món | `GET categories`, `GET products` |
| ProductDetailActivity, CartActivity | Chi tiết món, tuỳ chọn và giỏ cục bộ | — |
| CheckoutActivity, OrderSuccessActivity | Tạo đơn và xác nhận | `POST orders` |
| OrdersActivity | Lịch sử đơn khách hàng | `GET orders/my` |
| OrderDetailActivity | Chi tiết và lịch sử trạng thái đơn | `GET orders/{id}/history` |
| ProfileActivity, EditProfileActivity | Xem và cập nhật hồ sơ | `GET users/me`, `PUT users/me` |
| AboutActivity, LegalActivity, FavoritesActivity, SettingsActivity | Giới thiệu, điều khoản, yêu thích, cài đặt | — |

## Công nghệ

Java và XML; minSdk 23, targetSdk 35, compileSdk 37. Thư viện: AppCompat 1.7.0, Material 1.12.0, RecyclerView 1.3.2, SwipeRefreshLayout 1.1.0, Retrofit/Converter Gson 2.11.0, Gson 2.11.0, Glide 4.16.0, ZXing 3.5.3, JUnit 4.13.2, Espresso 3.7.0. OkHttp do Retrofit sử dụng làm HTTP client.

## Cấu trúc source

| Package | Vai trò |
|---|---|
| `adapter` | Adapter danh sách |
| `auth` | Thành phần xác thực |
| `catalog` | Dữ liệu, repository và UI danh mục/món |
| `common` | Thành phần UI dùng chung |
| `data` | Giỏ, địa chỉ, yêu thích và repository |
| `data.remote` | Retrofit API client/service và DTO |
| `model` | Mô hình dữ liệu |
| `payment` | Thành phần thanh toán |
| `session` | Phiên đăng nhập |
| `support` | Thông tin hỗ trợ |
| `ui.auth`, `ui.home`, `ui.splash` | Các màn hình xác thực, chính và khởi động |
| `viewmodel` | Trạng thái giao diện |

## Môi trường

Android Studio và JDK đi kèm (`jbr`), Android SDK 37, backend Spring Boot chạy cổng 8080. Emulator đã dùng để kiểm thử: Pixel_6a, Android API 37.

## BASE_URL

Mặc định emulator dùng `http://10.0.2.2:8080/api/`. Với `adb reverse tcp:8080 tcp:8080`, dùng `http://127.0.0.1:8080/api/`. Điện thoại thật dùng IP LAN của máy backend, ví dụ `http://192.168.1.10:8080/api/`.

```powershell
.\gradlew :client:assembleDebug -PclientBaseUrl=http://192.168.1.10:8080/api/
```

Để Android Studio Run dùng IP tuỳ chỉnh, thêm `clientBaseUrl=http://<IP-LAN>:8080/api/` vào `%USERPROFILE%\.gradle\gradle.properties` trên máy, không ghi vào gradle.properties của repo.

## Backend

Xem [README gốc, mục 8–10](../README.md) và [E2E_SETUP](docs/E2E_SETUP.md). Cấu hình backend dùng các biến môi trường như `DB_PASSWORD`, `JWT_SECRET`; chỉ đặt giá trị trong môi trường cục bộ, không lưu vào tài liệu hoặc Git.

## Build và cài

Debug bằng Android Studio Run hoặc:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio4\jbr'
.\gradlew :client:assembleDebug
```

Release có signing: `.\Client\scripts\build-release.ps1`. Cài APK và chạy checklist/chụp ảnh: `.\Client\scripts\install-smoke.ps1`. Có thể cài thủ công bằng `adb install -r <apk>`. Xem [hướng dẫn phát hành](docs/RELEASE.md).

## Tải APK

[Tải Client v1.0.0](https://github.com/mykle01iu/CoffeeShopApp/releases/tag/client-v1.0.0). Bản release này được cấu hình BASE_URL mặc định cho emulator (`http://10.0.2.2:8080/api/`).

## Kiểm thử

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio4\jbr'
.\gradlew :client:testDebugUnitTest
.\gradlew :client:connectedDebugAndroidTest
.\Client\docs\e2e\api-smoke.ps1
```

Tắt **Don't keep activities** trước Espresso connected test. Kết quả đã đạt: unit **38/38**, Espresso **10/10**, API smoke **18/18**. Xem [E2E_TEST_PLAN](docs/E2E_TEST_PLAN.md), [E2E_REPORT](docs/E2E_REPORT.md), [BUGFIX_REPORT](docs/BUGFIX_REPORT.md).

## Ảnh demo

Đã kiểm trên emulator Pixel_6a API 37 (bản release 1.0.0 đã ký); chưa kiểm máy thật.

| Xác thực | Khám phá món | Giỏ và đặt hàng |
|---|---|---|
| ![Chọn đăng nhập hoặc đăng ký](docs/screenshots/emulator-02_auth_choice.png)<br>Chọn luồng xác thực | ![Trang chủ](docs/screenshots/emulator-05_home.png)<br>Trang chủ | ![Giỏ hàng](docs/screenshots/emulator-08_cart.png)<br>Giỏ hàng |
| ![Đăng ký](docs/screenshots/emulator-03_register.png)<br>Đăng ký | ![Menu](docs/screenshots/emulator-06_menu.png)<br>Menu | ![Checkout](docs/screenshots/emulator-09_checkout.png)<br>Checkout |
| ![Đăng nhập](docs/screenshots/emulator-04_login.png)<br>Đăng nhập | ![Chi tiết món](docs/screenshots/emulator-07_product_detail.png)<br>Chi tiết món và tuỳ chọn | ![Đặt hàng thành công](docs/screenshots/emulator-10_order_success.png)<br>Đặt hàng thành công |
| ![Profile](docs/screenshots/emulator-13_profile.png)<br>Hồ sơ | ![Lịch sử đơn](docs/screenshots/emulator-11_orders.png)<br>Lịch sử đơn | ![Chi tiết đơn](docs/screenshots/emulator-12_order_detail.png)<br>Chi tiết đơn; xem bug [final-01](docs/bugs/final-01.md) về tổng tiền |
| ![Lỗi mạng](docs/screenshots/emulator-14_offline_error.png)<br>Thông báo offline |  |  |
## Hạn chế

- Địa chỉ, ghi chú và tuỳ chọn món lưu cục bộ; không đồng bộ giữa thiết bị.
- Backend chưa hỗ trợ đổi mật khẩu, khách tự huỷ đơn, điểm/hạng thành viên.
- Hồ sơ backend chỉ lưu tên và email; đăng nhập chỉ hỗ trợ email.
- Tổng đơn backend hiện chưa tính size, topping, phí giao hàng hoặc voucher.
- Các kiểm thử giao diện/tình huống được đánh dấu Final QA Ngày 14 chưa xác nhận hết hạn token trên máy.
- Bản demo dùng HTTP cleartext; production phải dùng HTTPS và tắt cleartext traffic.
- Chi tiết: [KNOWN_LIMITATIONS](docs/KNOWN_LIMITATIONS.md).

## Xử lý sự cố

- `localhost` trong emulator trỏ tới emulator; dùng `10.0.2.2`. Với reverse dùng `adb reverse tcp:8080 tcp:8080`.
- Điện thoại không kết nối: cùng Wi-Fi, đúng IP LAN và mở TCP 8080 trên Firewall.
- HTTP 401 hoặc phiên hết hạn: đăng nhập lại; giỏ lưu cục bộ. Token expiry vẫn cần xác nhận Final QA.
- Không tìm thấy Java: đặt `JAVA_HOME` tới thư mục `jbr` của Android Studio.
- Multiple emulators/devices: chạy `adb devices`, chỉ kết nối một máy hoặc chỉ rõ `-Serial`.
- Espresso fail do lifecycle: tắt **Don't keep activities** và chạy lại.
- APK unsigned không cài được: thiết lập đủ biến `MOCMIEN_*` theo [RELEASE.md](docs/RELEASE.md), build lại APK có ký.


