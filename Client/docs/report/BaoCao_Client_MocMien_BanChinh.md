# BÁO CÁO BÀI TẬP LỚN / ĐỒ ÁN CUỐI KỲ

**XÂY DỰNG ỨNG DỤNG ĐẶT ĐỒ UỐNG MỘC MIÊN – PHẦN ỨNG DỤNG KHÁCH HÀNG (CLIENT ANDROID)**

Trường: [ĐIỀN] · Khoa: [ĐIỀN] · Học phần: [ĐIỀN]

Giảng viên hướng dẫn: [ĐIỀN] · Sinh viên: [ĐIỀN: họ tên – MSSV] · Lớp: [ĐIỀN]

# LỜI CẢM ƠN

Trong suốt quá trình thực hiện đề tài "Xây dựng ứng dụng đặt đồ uống Mộc Miên – Phần ứng dụng khách hàng (Client Android)", em đã nhận được nhiều sự hướng dẫn, hỗ trợ quý báu để hoàn thiện sản phẩm và báo cáo này.

Trước hết, em xin gửi lời cảm ơn chân thành tới thầy/cô [ĐIỀN: Họ và tên giảng viên hướng dẫn] đã tận tình định hướng, góp ý về mặt chuyên môn cũng như phương pháp trình bày đồ án trong suốt thời gian qua. Những nhận xét của thầy/cô đã giúp em nhìn nhận rõ hơn các vấn đề kỹ thuật khi xây dựng một ứng dụng di động kết nối với hệ thống máy chủ thực tế.

Em cũng xin cảm ơn các thành viên trong nhóm, gồm bạn [ĐIỀN: Tên thành viên Backend] phụ trách phần Backend và bạn [ĐIỀN: Tên thành viên Admin] phụ trách phần Admin, đã phối hợp chặt chẽ cùng em trong việc thống nhất đặc tả API, kiểm thử tích hợp trên môi trường Railway và xử lý các lỗi phát sinh trong quá trình phát triển.

Cuối cùng, em xin bày tỏ lòng biết ơn đến gia đình và bạn bè đã luôn động viên, tạo điều kiện thuận lợi để em hoàn thành đồ án đúng tiến độ.

Do kiến thức và thời gian còn hạn chế, báo cáo không tránh khỏi thiếu sót, em rất mong nhận được sự góp ý của thầy/cô để hoàn thiện hơn.



# DANH MỤC TỪ VIẾT TẮT

| Từ viết tắt | Tên đầy đủ | Ý nghĩa |
| --- | --- | --- |
| API | Application Programming Interface | Giao diện lập trình ứng dụng |
| APK | Android Package | Tệp cài đặt ứng dụng Android |
| DTO | Data Transfer Object | Đối tượng truyền dữ liệu |
| FAQ | Frequently Asked Questions | Câu hỏi thường gặp |
| GMT | Greenwich Mean Time | Giờ trung bình Greenwich (Việt Nam: GMT+7) |
| HTTP/HTTPS | HyperText Transfer Protocol (Secure) | Giao thức truyền tải siêu văn bản (bảo mật) |
| IDE | Integrated Development Environment | Môi trường phát triển tích hợp |
| JDK | Java Development Kit | Bộ công cụ phát triển Java |
| JSON | JavaScript Object Notation | Định dạng trao đổi dữ liệu dạng văn bản |
| JVM | Java Virtual Machine | Máy ảo Java |
| JWT | JSON Web Token | Chuỗi mã xác thực phiên đăng nhập |
| OTP | One-Time Password | Mật khẩu dùng một lần |
| QR | Quick Response | Mã phản hồi nhanh |
| REST | Representational State Transfer | Kiểu kiến trúc cho dịch vụ web |
| SDK | Software Development Kit | Bộ công cụ phát triển phần mềm |
| SĐT | – | Số điện thoại |
| UI/UX | User Interface / User Experience | Giao diện / trải nghiệm người dùng |
| XML | Extensible Markup Language | Ngôn ngữ đánh dấu mở rộng |

# LỜI MỞ ĐẦU

Trong những năm gần đây, thói quen tiêu dùng đồ uống tại các cửa hàng cà phê đang dần dịch chuyển sang đặt hàng trực tuyến qua điện thoại thông minh. Khách hàng mong muốn có thể xem thực đơn, tuỳ chỉnh hương vị theo sở thích cá nhân, áp dụng ưu đãi thành viên và theo dõi trạng thái đơn hàng một cách thuận tiện mà không cần chờ đợi lâu tại quầy.

Xuất phát từ nhu cầu thực tế đó, nhóm em lựa chọn đề tài xây dựng hệ thống **CoffeeShopApp** cho quán cà phê thương hiệu **"Mộc Miên"**. Hệ thống hoàn chỉnh gồm ba phân hệ: ứng dụng khách hàng trên nền tảng Android (**Client**), máy chủ xử lý nghiệp vụ (**Backend** sử dụng Spring Boot triển khai trên Railway) và giao diện quản trị dành cho nhân viên cửa hàng (**Admin**). Trong phân công của nhóm, em đảm nhận toàn bộ phần **Client Android** với mục tiêu tạo ra một ứng dụng dễ dùng, giao diện tiếng Việt ấm áp theo thương hiệu Mộc Miên và lấy dữ liệu từ Backend.

Báo cáo này tập trung trình bày quá trình phân tích, thiết kế, cài đặt và kiểm thử ứng dụng **Client Android**, được tổ chức thành 6 chương như sau:
- **Chương 1. Tổng quan đề tài**: Trình bày lý do chọn đề tài, mục tiêu, phạm vi, đối tượng sử dụng và các công nghệ, thư viện thực tế được sử dụng trong module Client.
- **Chương 2. Khảo sát và phân tích yêu cầu**: Mô tả quy trình đặt hàng, tác nhân, danh sách yêu cầu chức năng – phi chức năng, biểu đồ use case tổng quát và đặc tả các use case chính.
- **Chương 3. Thiết kế ứng dụng Client**: Trình bày kiến trúc tổng thể, kiến trúc phân tầng bên trong Client, cơ chế giao tiếp API, luồng màn hình, biểu đồ tuần tự, thiết kế giao diện và cách lưu dữ liệu cục bộ.
- **Chương 4. Xây dựng chương trình và kết quả giao diện**: Giới thiệu môi trường phát triển, kết quả từng màn hình thực tế của ứng dụng và phân tích một số đoạn xử lý tiêu biểu.
- **Chương 5. Kiểm thử ứng dụng**: Trình bày kết quả kiểm thử đơn vị (Unit Test), kịch bản kiểm thử chức năng và các lỗi thực tế đã khắc phục qua lịch sử phát triển.
- **Chương 6. Kết luận và hướng phát triển**: Tổng kết kết quả đạt được, bài học kinh nghiệm, những hạn chế hiện tại và định hướng mở rộng trong tương lai.



# CHƯƠNG 1. TỔNG QUAN ĐỀ TÀI

Chương này trình bày lý do lựa chọn đề tài, các mục tiêu cụ thể mà ứng dụng Client hướng tới, phạm vi công việc giữa Client với Backend và Admin, đối tượng người dùng mục tiêu cũng như danh mục công nghệ, thư viện thực tế được sử dụng để xây dựng ứng dụng Android.

## 1.1. Lý do chọn đề tài

Trong mô hình kinh doanh đồ uống hiện đại, việc đặt món trực tiếp tại quầy thường gây ra tình trạng ùn ứ vào các khung giờ cao điểm, đồng thời khách hàng khó theo dõi được chính xác các tuỳ chọn pha chế (như lượng đường, lượng đá, size ly hoặc topping đi kèm) hay các ưu đãi thành viên hiện có. Bên cạnh đó, các chương trình tích điểm đổi quà nếu chỉ thực hiện thủ công bằng thẻ giấy hoặc ghi chú rời rạc sẽ dễ thất lạc và thiếu tính minh bạch.

Từ thực tiễn đó, nhóm em quyết định xây dựng hệ thống **CoffeeShopApp** cho thương hiệu cà phê **"Mộc Miên"**. Đối với phần **Client Android**, em mong muốn phát triển một ứng dụng di động gần gũi với người dùng Việt Nam, cho phép khách hàng xem thực đơn mọi lúc, tuỳ chỉnh đồ uống chi tiết, xem thông báo và trạng thái đơn hàng và tích lũy **Hạt Mộc** để đổi voucher ưu đãi. Việc tự tay xây dựng phần Client kết nối với Backend thật triển khai trên Railway cũng giúp em rèn luyện kỹ năng lập trình Android, xử lý bất đồng bộ qua mạng và quản lý mã nguồn theo nhóm.

## 1.2. Mục tiêu của ứng dụng Client

Dựa trên các chức năng đã cài đặt trong mã nguồn thư mục `Client/`, ứng dụng hướng tới các mục tiêu cụ thể sau:


– **Xây dựng quy trình xác thực rõ ràng**: Hỗ trợ người dùng đăng ký tài khoản mới, đăng nhập bằng email hoặc số điện thoại, xác thực mã OTP (One-Time Password – mật khẩu dùng một lần) cho luồng quên mật khẩu và tự động xử lý hết hạn phiên đăng nhập thông qua JWT (JSON Web Token).

– **Cung cấp trải nghiệm duyệt thực đơn và tuỳ chỉnh đồ uống chi tiết**: Cho phép cả khách chưa đăng nhập xem danh mục đồ uống, chi tiết sản phẩm và đánh giá từ khách hàng khác; hỗ trợ chọn size, mức đường (0%, 25%, 50%, 75%, 100%), mức đá, topping và ghi chú riêng cho từng ly.

– **Hiển thị giá và khuyến mãi theo Backend**: Tạm tính, phí giao hàng, số tiền giảm giá từ voucher và tổng thanh toán tại màn hình Thanh toán (Checkout) đều được lấy trực tiếp từ API (Application Programming Interface – giao diện lập trình ứng dụng) `POST /api/orders/preview` của Backend, Client không tự quyết định phí giao hàng và số tiền giảm.

– **Tích hợp hệ thống thành viên Hạt Mộc và Voucher**: Hiển thị số dư Hạt Mộc, 4 hạng thành viên (*Hạt Mầm*, *Chồi Non*, *Lá Xanh*, *Hoa Gạo*), lịch sử giao dịch Hạt Mộc, mục Ưu đãi, Kho voucher của tôi và chức năng đổi Hạt Mộc lấy voucher.

– **Hỗ trợ theo dõi đơn hàng, đánh giá và thông báo**: Cho phép xem lịch sử đơn hàng, chi tiết và lịch sử trạng thái, huỷ đơn khi đơn chờ xác nhận, đặt lại đơn cũ, đánh giá đơn hàng đã hoàn thành để nhận thưởng Hạt Mộc và đồng bộ thông báo phân nhóm theo ngày, theo múi giờ Việt Nam (GMT+7).

– **Xây dựng giao diện nhất quán theo bản sắc Mộc Miên**: Sử dụng tông màu nâu – be ấm áp kết hợp các màn hình theo chủ đề mùa lễ hội (Noel, Tết) với hiệu ứng vẽ bằng `Canvas`, đồng thời tôn trọng tuỳ chọn tắt hoạt ảnh hệ thống của người dùng.

## 1.3. Phạm vi đề tài

Hệ thống CoffeeShopApp được chia làm ba phần độc lập giao tiếp qua giao thức HTTP/HTTPS với định dạng JSON (JavaScript Object Notation):


– **Phần Client (phạm vi của báo cáo này)**: Là ứng dụng Android viết bằng Java, đảm nhận toàn bộ phần hiển thị giao diện, kiểm tra tính hợp lệ đầu vào phía người dùng, gọi API tới Backend thông qua Retrofit2, đính kèm JWT token qua `AuthInterceptor`, lưu trữ tạm thời bộ nhớ đệm (cache) theo từng tài khoản bằng `SharedPreferences` và hiển thị các trạng thái tải dữ liệu, rỗng hoặc lỗi mạng.

– **Phần Backend (do [ĐIỀN: Tên thành viên Backend] phụ trách)**: Triển khai bằng Spring Boot trên nền tảng đám mây Railway, đảm nhận xác thực tài khoản, lưu trữ cơ sở dữ liệu, tính toán giá đơn hàng, áp dụng voucher, cộng/trừ Hạt Mộc và quản lý thông báo.

– **Phần Admin (do [ĐIỀN: Tên thành viên Admin] phụ trách)**: Đảm nhận việc quản lý danh mục sản phẩm, topping, duyệt và cập nhật trạng thái đơn hàng, tạo sự kiện, phát hành voucher trên hệ thống.

## 1.4. Đối tượng sử dụng ứng dụng

Ứng dụng Client phục vụ hai nhóm đối tượng người dùng chính với phân quyền rõ ràng trong mã nguồn:


– **Khách chưa đăng nhập (Guest)**: Có thể xem màn hình giới thiệu (`OnboardingActivity`), xem trước menu bằng ảnh, vào Trang chủ (`HomeActivity`), xem danh sách và chi tiết sản phẩm (`ProductListActivity`, `ProductDetailActivity`), đọc đánh giá sản phẩm công khai và thêm món vào giỏ hàng cục bộ. Khi thực hiện các thao tác yêu cầu định danh (như đặt hàng, xem ví voucher, xem thông báo hoặc mở hồ sơ), ứng dụng sẽ điều hướng sang màn hình Đăng nhập.

– **Khách hàng đã đăng nhập**: Có đầy đủ quyền sử dụng toàn bộ chức năng của ứng dụng gồm quản lý sổ địa chỉ giao hàng lấy từ Backend, xem trước giá và đặt hàng, nhận và đổi Hạt Mộc lấy voucher, theo dõi và đánh giá đơn hàng, xem thông báo cá nhân và chỉnh sửa thông tin hồ sơ (họ tên, ngày sinh, giới tính, ảnh đại diện).

## 1.5. Công nghệ và công cụ sử dụng

Qua quá trình khảo sát cấu hình tại các tệp `Client/build.gradle`, `settings.gradle` và `gradle/wrapper/gradle-wrapper.properties`, em tổng hợp toàn bộ công nghệ và thư viện thực tế được sử dụng trong module `:client` ở Bảng 1.1 dưới đây.

**Bảng 1.1. Công nghệ và thư viện sử dụng trong ứng dụng Client**

| STT | Công nghệ / Thư viện | Phiên bản | Vai trò trong dự án |
| :--- | :--- | :--- | :--- |
| 1 | Ngôn ngữ Java (Android SDK) | `compileSdk 37`, `minSdk 23`, `targetSdk 35` | Ngôn ngữ lập trình chính cho toàn bộ logic và thành phần giao diện Client |
| 2 | Gradle Wrapper | `9.6.0` | Công cụ quản lý phụ thuộc, biên dịch APK và chạy kiểm thử tự động |
| 3 | AndroidX AppCompat (`androidx.appcompat:appcompat`) | `1.7.0` | Hỗ trợ tương thích giao diện Activity và thành phần UI trên nhiều phiên bản Android |
| 4 | Material Components (`com.google.android.material:material`) | `1.12.0` | Cung cấp BottomSheetDialog, MaterialCardView, TextInput, TabLayout và Snackbar |
| 5 | AndroidX RecyclerView (`androidx.recyclerview:recyclerview`) | `1.3.2` | Hiển thị danh sách cuộn hiệu quả cho thực đơn, đơn hàng, thông báo và đánh giá |
| 6 | AndroidX SwipeRefreshLayout (`androidx.swiperefreshlayout:swiperefreshlayout`) | `1.1.0` | Hỗ trợ thao tác kéo để làm mới dữ liệu ở Trang chủ, Ưu đãi, Đơn hàng và Thông báo |
| 7 | Retrofit2 (`com.squareup.retrofit2:retrofit`) | `2.11.0` | Xây dựng lớp giao tiếp RESTful API bất đồng bộ tới Backend Railway |
| 8 | Converter Gson (`com.squareup.retrofit2:converter-gson`) & Gson (`com.google.code.gson:gson`) | `2.11.0` | Tự động ánh xạ dữ liệu JSON từ Backend sang các lớp DTO (Data Transfer Object) trong Java |
| 9 | Glide (`com.github.bumptech.glide:glide`) | `4.16.0` | Tải, bo tròn và lưu đệm hình ảnh sản phẩm, sự kiện, banner và ảnh đại diện từ URL |
| 10 | ZXing Core (`com.google.zxing:core`) | `3.5.3` | Tạo mã QR của mã đơn ở màn Đặt hàng thành công |
| 11 | JUnit (`junit:junit`) | `4.13.2` | Viết và chạy các ca kiểm thử đơn vị (Unit Test) trong `Client/src/test` |
| 12 | AndroidX Test & Espresso (`junit:1.2.1`, `runner:1.6.2`, `rules:1.6.1`, `espresso-core/contrib:3.7.0`) | `1.2.1` / `1.6.x` / `3.7.0` | Hỗ trợ cấu hình kiểm thử giao diện (UI Test / Instrumentation Test) |
| 13 | Android Studio, Git và GitHub | [ĐIỀN: phiên bản Android Studio] | Môi trường phát triển tích hợp (IDE), quản lý phiên bản theo nhánh (`client/*`) |

Nhóm lựa chọn ngôn ngữ **Java** kết hợp với cấu trúc thư viện nhẹ gồm **Retrofit2**, **Gson**, **Glide** và **Material Components** vì đây là các thư viện phổ biến, có tài liệu đầy đủ, dễ gỡ lỗi khi làm việc với API và hỗ trợ từ Android 6.0 (`minSdk 23`) trở lên. Trong `Client/build.gradle`, cấu hình `buildTypes.release` giữ `minifyEnabled false` nhằm tránh lỗi phản chiếu (reflection) của Gson khi ánh xạ các lớp DTO trong quá trình trình diễn sản phẩm, đồng thời đọc địa chỉ máy chủ linh hoạt qua thuộc tính Gradle `clientBaseUrl` (mặc định `http://10.0.2.2:8080/api/` khi chạy nội bộ, truyền tham số `-PclientBaseUrl` khi kết nối Backend trên Railway).

## 1.6. Tiểu kết chương 1

Chương 1 đã trình bày tổng quan về bối cảnh hình thành đề tài CoffeeShopApp, xác định rõ 6 mục tiêu trọng tâm của ứng dụng Client Android, phân định ranh giới trách nhiệm với hai phần Backend và Admin, cũng như liệt kê các thư viện, phiên bản SDK và công cụ phát triển được khai báo trong dự án. Đây là nền tảng kỹ thuật để nhóm tiến hành khảo sát và phân tích yêu cầu chi tiết ở Chương 2.



# CHƯƠNG 2. KHẢO SÁT VÀ PHÂN TÍCH YÊU CẦU

Chương này mô tả quy trình nghiệp vụ đặt đồ uống tại quán cà phê Mộc Miên, xác định các tác nhân tương tác với phần mềm, liệt kê đầy đủ các yêu cầu chức năng và phi chức năng dựa trên mã nguồn thực tế, đồng thời xây dựng biểu đồ use case tổng quát và đặc tả 4 use case trọng tâm.

## 2.1. Mô tả bài toán

Tại quán cà phê Mộc Miên, khách hàng có nhu cầu xem trước thực đơn và đặt đồ uống trực tuyến qua điện thoại để giao tận nơi hoặc chuẩn bị sẵn trước khi đến quán. Khi mở ứng dụng lần đầu, khách hàng được giới thiệu ngắn gọn về thương hiệu và có thể xem trước danh sách món mà không bắt buộc phải đăng nhập ngay. Khi có nhu cầu đặt hàng, khách hàng thực hiện đăng ký tài khoản hoặc đăng nhập để hệ thống định danh và đồng bộ dữ liệu cá nhân.

Trong quá trình chọn món, khách hàng có thể lọc đồ uống theo danh mục (như *Cà phê phin*, *Moka pot*, *French press*, *Topping*...), xem mô tả chi tiết cùng các đánh giá thực tế từ những người mua trước, rồi lựa chọn size (M/L), mức đường (0%, 25%, 50%, 75%, 100%), mức đá, topping kèm theo và nhập ghi chú pha chế riêng cho từng ly. Các món đã chọn được đưa vào giỏ hàng để người dùng có thể điều chỉnh số lượng hoặc chỉnh sửa lại tuỳ chọn trước khi chuyển sang màn hình Thanh toán (Checkout).

Tại bước Thanh toán, khách hàng chọn địa chỉ giao hàng đã lưu hoặc nhập mới (có thể dùng vị trí hiện tại để gợi ý), chọn phương thức thanh toán và chọn voucher từ ví ưu đãi cá nhân. Toàn bộ tạm tính, phí giao hàng, số tiền giảm giá và tổng thanh toán được hệ thống gửi sang Backend để tính toán. Sau khi đặt hàng thành công và đơn được cửa hàng xác nhận hoàn thành, khách hàng được cộng Hạt Mộc tương ứng để thăng hạng thành viên (*Hạt Mầm*, *Chồi Non*, *Lá Xanh*, *Hoa Gạo*), có thể đánh giá đơn hàng để nhận thêm điểm thưởng và dùng Hạt Mộc đổi các voucher mới trong mục Ưu đãi.

## 2.2. Tác nhân của hệ thống

Đối chiếu với quyền truy cập trong `AndroidManifest.xml`, `AuthInterceptor.java` và các màn hình giao diện, ứng dụng Client tương tác với ba tác nhân được trình bày ở Bảng 2.1.

**Bảng 2.1. Các tác nhân của hệ thống Client Mộc Miên**

| STT | Tác nhân | Mô tả | Quyền trong ứng dụng Client |
| :--- | :--- | :--- | :--- |
| 1 | Khách chưa đăng nhập | Người dùng mở ứng dụng nhưng chưa thực hiện đăng nhập hoặc đã đăng xuất | Xem màn Giới thiệu, xem trước menu, xem chi tiết sản phẩm, đọc đánh giá sản phẩm công khai, thao tác giỏ hàng cục bộ, thực hiện đăng nhập hoặc đăng ký |
| 2 | Khách hàng đã đăng nhập | Người dùng đã xác thực thành công và có JWT token lưu trong `SessionManager` | Đặt hàng, xem trước giá, quản lý sổ địa chỉ, nhận/đổi voucher, xem lịch sử & đánh giá đơn, nhận thông báo, quản lý hồ sơ và thẻ thành viên |
| 3 | Backend API (Railway) | Hệ thống máy chủ bên ngoài cung cấp dữ liệu và xử lý nghiệp vụ cho Client | Tiếp nhận yêu cầu HTTP/HTTPS từ Client, xác thực token, trả dữ liệu menu, tính giá đơn hàng, lưu đơn và đồng bộ Hạt Mộc, voucher, thông báo |

## 2.3. Yêu cầu chức năng

Qua quá trình rà soát toàn bộ các Activity, Fragment và Repository trong `Client/src/main/java`, các yêu cầu chức năng của ứng dụng Client được hệ thống hoá theo 9 nhóm chính và đánh mã từ CN01 đến CN26 trong Bảng 2.2.

**Bảng 2.2. Danh sách chức năng của ứng dụng Client**

| Mã | Nhóm chức năng | Tên chức năng | Mô tả ngắn | Tác nhân |
| :--- | :--- | :--- | :--- | :--- |
| CN01 | Xác thực | Xem giới thiệu và menu mẫu | Lướt màn hình Onboarding (4 trang) và mở hộp thoại xem trước thực đơn | Khách chưa ĐN |
| CN02 | Xác thực | Đăng nhập tài khoản | Đăng nhập bằng email hoặc số điện thoại và mật khẩu; kiểm tra hợp lệ đầu vào | Khách chưa ĐN |
| CN03 | Xác thực | Đăng ký tài khoản mới | Nhập xưng hô (Anh/Chị), họ tên, ngày sinh, email, SĐT (tuỳ chọn), mật khẩu | Khách chưa ĐN |
| CN04 | Xác thực | Quên mật khẩu & OTP | Nhập email hoặc SĐT để nhận mã OTP 6 số và đặt mật khẩu mới | Khách chưa ĐN |
| CN05 | Xác thực | Đăng xuất & hết hạn phiên | Đăng xuất sẽ xoá token và bộ nhớ đệm theo tài khoản; gặp lỗi HTTP 401 thì xoá phiên và yêu cầu đăng nhập lại | Khách hàng |
| CN06 | Trang chủ | Hiển thị Trang chủ tổng hợp | Hiển thị lời chào theo giờ Việt Nam, số voucher, thông báo chưa đọc, banner, món bán chạy, món gợi ý, Sự kiện và Tuyển dụng | Khách hàng / Khách |
| CN07 | Trang chủ | Xem chi tiết Sự kiện / Tuyển dụng | Bấm vào thẻ Sự kiện (hiển thị `content`) hoặc Tuyển dụng để mở BottomSheet chi tiết | Khách hàng / Khách |
| CN08 | Thực đơn & Món | Duyệt danh mục và tìm kiếm món | Hiển thị danh sách sản phẩm từ API, lọc theo danh mục (Phin, Moka pot, French press, Topping...) và tìm kiếm theo tên | Khách hàng / Khách |
| CN09 | Thực đơn & Món | Xem chi tiết món & đánh giá | Xem ảnh, mô tả, giá, điểm sao trung bình, tổng số đánh giá, bình luận phân trang (load more) | Khách hàng / Khách |
| CN10 | Thực đơn & Món | Yêu thích món | Đánh dấu và xem lại danh sách món yêu thích (`FavoritesActivity`) | Khách hàng |
| CN11 | Đặt hàng | Chọn tuỳ chọn đồ uống | Chọn size (M/L), mức đường (0–100%), mức đá, danh sách topping và ghi chú món | Khách hàng / Khách |
| CN12 | Đặt hàng | Quản lý giỏ hàng | Thêm món, tăng/giảm số lượng, chọn/bỏ chọn món thanh toán, chỉnh sửa tuỳ chọn món | Khách hàng / Khách |
| CN13 | Địa chỉ | Quản lý sổ địa chỉ giao hàng | Tải sổ địa chỉ từ Backend; thêm, sửa, xoá, đặt mặc định; gợi ý địa chỉ từ vị trí hiện tại | Khách hàng |
| CN14 | Thanh toán | Xem trước giá (Preview) | Gọi `POST /api/orders/preview` mỗi khi đổi địa chỉ, phương thức thanh toán, voucher hoặc giỏ hàng | Khách hàng |
| CN15 | Thanh toán | Áp dụng voucher khi thanh toán | Mở danh sách voucher khả dụng từ ví cá nhân, chọn hoặc bỏ chọn `userVoucherId` | Khách hàng |
| CN16 | Thanh toán | Đặt hàng & xác nhận đổi giá | Kiểm tra lại preview trước khi tạo đơn, xác nhận nếu giá đổi, gửi `POST /api/orders` kèm `Idempotency-Key` | Khách hàng |
| CN17 | Đơn hàng | Theo dõi và huỷ đơn | Xem danh sách, chi tiết, lịch sử trạng thái; huỷ đơn từ danh sách khi đơn chờ xác nhận | Khách hàng |
| CN18 | Đơn hàng | Đặt lại đơn hàng cũ (Reorder) | Đưa lại các món của đơn cũ còn bán vào giỏ hàng | Khách hàng |
| CN19 | Đơn hàng | Đánh giá đơn hàng nhận Hạt Mộc | Gửi số sao (1–5) và nhận xét qua `POST /api/orders/my/{id}/review`, hiển thị số Hạt Mộc thưởng do Backend trả về | Khách hàng |
| CN20 | Thành viên & Ưu đãi | Xem thẻ thành viên & hạng | Hiển thị thẻ thành viên, tiến độ 4 hạng và quyền lợi từng hạng | Khách hàng |
| CN21 | Thành viên & Ưu đãi | Lịch sử giao dịch Hạt Mộc | Xem biến động cộng/trừ Hạt Mộc (mua hàng, đánh giá, hoàn tiền, đổi voucher) được Việt hoá | Khách hàng |
| CN22 | Thành viên & Ưu đãi | Mục Ưu đãi & Kho voucher | Xem danh sách voucher công khai, Kho voucher của tôi (khả dụng / đã dùng / hết hạn) | Khách hàng |
| CN23 | Thành viên & Ưu đãi | Nhận và đổi Hạt Mộc lấy voucher | Nhận voucher hoặc dùng Hạt Mộc đổi voucher qua dialog xác nhận, cập nhật lại ví và số dư | Khách hàng |
| CN24 | Thông báo | Xem và đánh dấu đã đọc | Phân nhóm thông báo theo ngày (Hôm nay, Hôm qua, Trước đó), đánh dấu đọc từng tin hoặc đọc tất cả, đồng bộ badge chuông | Khách hàng |
| CN25 | Hồ sơ & Tiện ích | Xem và chỉnh sửa hồ sơ cá nhân | Xem họ tên, SĐT, email, ngày sinh, giới tính từ Backend; cập nhật họ tên, ngày sinh, giới tính | Khách hàng |
| CN26 | Hồ sơ & Tiện ích | Cài đặt, Hỗ trợ, Giới thiệu, Pháp lý | Xem thông tin thương hiệu, câu hỏi thường gặp (FAQ), xem kênh liên hệ, điều khoản và đổi ngôn ngữ | Khách hàng / Khách |

## 2.4. Yêu cầu phi chức năng

Ngoài các chức năng nghiệp vụ, mã nguồn Client còn đáp ứng các yêu cầu phi chức năng sau:


– **Ngôn ngữ và bản địa hoá**: Giao diện mặc định, nhãn nút và thông báo lỗi từ Backend (qua `ApiErrors.java` và `ErrorMessages.java`) được hiển thị bằng tiếng Việt; người dùng có thể chuyển sang tiếng Anh ở tab Khác cho các chuỗi đã được dịch.

– **Định dạng tiền tệ và múi giờ**: Số tiền hiển thị thống nhất theo định dạng Việt Nam có dấu chấm phân cách hàng nghìn và hậu tố `đ` (ví dụ `15.000đ`, xử lý qua `MoneyFormat.java`); toàn bộ ngày giờ (hạn sử dụng voucher, thời gian thông báo, đánh giá sản phẩm) được quy đổi theo múi giờ Việt Nam `Asia/Ho_Chi_Minh` (GMT+7).

– **Không hiển thị dữ liệu giả**: Dữ liệu nghiệp vụ (sản phẩm, topping, giá, phí giao hàng, voucher, Hạt Mộc, thông báo, ngày sinh, giới tính) lấy từ Backend; khi Backend trả về `null` hoặc danh sách rỗng, giao diện hiển thị `"Chưa cập nhật"` hoặc trạng thái rỗng tương ứng.

– **Bảo mật và quản lý phiên**: Token JWT được lưu trong `SessionManager` và tự động gắn vào header `Authorization: Bearer <token>` bởi `AuthInterceptor`; khi gặp mã lỗi HTTP 401 ở các endpoint cần xác thực, Client xoá phiên, xoá bộ nhớ đệm đơn hàng và yêu cầu đăng nhập lại.

– **Khả năng tương thích và trợ năng**: Hỗ trợ thiết bị Android từ API level 23 (Android 6.0) trở lên (`targetSdk 35`); các hiệu ứng vẽ bằng `Canvas` (`SnowView`, `PetalsView`, `FireworksView`) và `ObjectAnimator` trong `OnboardingActivity` tự động tắt khi người dùng bật chế độ tắt hoạt ảnh hệ thống (`ANIMATOR_DURATION_SCALE == 0`).

– **Trải nghiệm khi mất mạng hoặc phản hồi chậm**: Kiểm tra trạng thái mạng trước khi gọi API qua `NetworkUtils.isOnline()`, hiển thị trạng thái đang tải, thông báo lỗi rõ ràng kèm nút "Thử lại", khoá nút khi đang gửi yêu cầu và bỏ qua phản hồi xem trước giá đã cũ.

## 2.5. Biểu đồ use case

### 2.5.1. Use case tổng quát

Nhằm khái quát hoá các tương tác giữa hai nhóm người dùng với ứng dụng Client và hệ thống Backend Railway, em xây dựng biểu đồ use case tổng quát như thể hiện ở Hình 2.1 dưới đây.

![Hình 2.1. Biểu đồ use case tổng quát ứng dụng Client Mộc Miên](figures/hinh_2_1_use_case.png)

*Hình 2.1. Biểu đồ use case tổng quát ứng dụng Client Mộc Miên*

### 2.5.2. Đặc tả các use case chính

Dưới đây là đặc tả chi tiết 4 use case chính (từ Bảng 2.3 đến Bảng 2.6), các bước được đối chiếu với mã nguồn Client.

**Bảng 2.3. Đặc tả use case UC01 – Đăng nhập**

| Mục | Nội dung đặc tả |
| :--- | :--- |
| **Tên use case** | UC01 – Đăng nhập tài khoản |
| **Tác nhân** | Khách chưa đăng nhập, Backend API |
| **Mô tả** | Cho phép người dùng đăng nhập vào ứng dụng bằng email hoặc số điện thoại và mật khẩu đã đăng ký. |
| **Tiền điều kiện** | Thiết bị có kết nối mạng; người dùng đang ở màn hình Đăng nhập (`EmailLoginActivity`). |
| **Luồng sự kiện chính** | 1. Người dùng nhập email hoặc số điện thoại và mật khẩu, nhấn nút "Đăng nhập".<br>2. Client kiểm tra định dạng hợp lệ bằng `AuthValidation`.<br>3. `AuthRepository.login()` gọi `POST /api/auth/login`.<br>4. Backend xác thực thành công và trả về `AuthResponseDto` chứa `token`, `name`, `email`, `role`.<br>5. Client lưu token vào `SessionManager`, gọi ngầm `GET /api/users/me` (đồng bộ hồ sơ) và `GET /api/me/addresses` (đồng bộ sổ địa chỉ).<br>6. Ứng dụng chuyển sang màn hình chính `HomeActivity`. |
| **Luồng thay thế / Ngoại lệ** | – Dữ liệu nhập sai định dạng: hiển thị lỗi ngay dưới ô nhập liệu và không gửi API.<br>– Sai mật khẩu / tài khoản (HTTP 401/403): hiển thị "Email/SĐT hoặc mật khẩu chưa đúng" dưới ô nhập.<br>– Mất mạng: hiển thị thông báo "Không kết nối được, thử lại nhé". |
| **Hậu điều kiện** | Phiên đăng nhập được thiết lập; các màn hình sau đó sử dụng JWT token hợp lệ để gọi API. |

**Bảng 2.4. Đặc tả use case UC02 – Đăng ký tài khoản và xác thực OTP**

| Mục | Nội dung đặc tả |
| :--- | :--- |
| **Tên use case** | UC02 – Đăng ký tài khoản và xác thực OTP |
| **Tác nhân** | Khách chưa đăng nhập, Backend API |
| **Mô tả** | Người dùng tạo tài khoản mới trên ứng dụng kèm thông tin cá nhân. Bước xác thực OTP hiện được dùng cho luồng quên mật khẩu; OTP khi đăng ký đang chờ Backend cung cấp API. |
| **Tiền điều kiện** | Thiết bị có kết nối mạng; người dùng đồng ý điều khoản sử dụng. |
| **Luồng sự kiện chính** | 1. Tại `RegisterActivity`, người dùng chọn xưng hô (`Anh`/`Chị`), chọn ngày sinh qua `BirthdayWheelSheet`, nhập họ tên, email, số điện thoại (tuỳ chọn), mật khẩu và tích chọn đồng ý điều khoản.<br>2. Client kiểm tra hợp lệ và gọi `AuthRepository.register()` gửi `POST /api/auth/register` (kèm `birthday`, `gender`).<br>3. Backend tạo tài khoản thành công (HTTP 200/201).<br>4. Client tự động gọi `AuthRepository.login()` để lấy JWT token, sau đó gọi `ProfileRepository.fetchMe()` (`GET /api/users/me`) và chuyển vào `HomeActivity`.<br>5. Với luồng quên mật khẩu: tại `ForgotPasswordSheet`, Client gọi `POST /api/auth/forgot-password`, mở `PasswordActivity` nhập mã OTP 6 chữ số rồi chuyển sang `SetNewPasswordActivity` gọi `POST /api/auth/reset-password`. |
| **Luồng thay thế / Ngoại lệ** | – Email đã tồn tại: hiển thị lỗi và cho chuyển sang màn hình Đăng nhập.<br>– Mã OTP sai hoặc hết hạn: Backend trả lỗi, `OtpViewModel` đếm ngược thời gian gửi lại và hiển thị thông báo tiếng Việt. |
| **Hậu điều kiện** | Tài khoản mới được tạo trên Backend và khách đã đăng nhập trên thiết bị. |

**Bảng 2.5. Đặc tả use case UC03 – Đặt hàng có áp dụng voucher**

| Mục | Nội dung đặc tả |
| :--- | :--- |
| **Tên use case** | UC03 – Đặt hàng có áp dụng voucher |
| **Tác nhân** | Khách hàng đã đăng nhập, Backend API |
| **Mô tả** | Khách hàng xem lại giỏ hàng, chọn địa chỉ, chọn voucher giảm giá, xem trước tổng thanh toán từ Backend và xác nhận đặt đơn. |
| **Tiền điều kiện** | Khách hàng đã đăng nhập và có ít nhất 1 món được chọn trong `CartRepository`. |
| **Luồng sự kiện chính** | 1. Khách mở `CheckoutActivity`; Client hiển thị `"Đang tính phí..."`, khoá nút Đặt hàng và gọi `POST /api/orders/preview`.<br>2. Khách chọn địa chỉ giao hàng (nếu chưa có thì thêm mới) và mở `VoucherPickerBottomSheet` chọn 1 voucher (lấy `userVoucherId`).<br>3. Mỗi lần thay đổi địa chỉ, phương thức thanh toán hoặc voucher, Client tăng `previewRequestSeq`, huỷ lời gọi preview cũ và gọi lại `POST /api/orders/preview`.<br>4. Nhận kết quả mới nhất từ Backend, Client hiển thị `subtotal`, `shippingFee`, `discountAmount`, `totalAmount` và mở khoá nút Đặt hàng.<br>5. Khách bấm "Đặt hàng"; Client kiểm tra lại preview một lần nữa. Nếu giá không đổi, Client gọi `POST /api/orders` kèm header `Idempotency-Key`.<br>6. Đặt hàng thành công: Client xoá các món đã đặt khỏi giỏ, đồng bộ lại Kho voucher và Hạt Mộc (`RemoteLoyaltySync`), rồi mở `OrderSuccessActivity`. |
| **Luồng thay thế / Ngoại lệ** | – Preview lỗi / mất mạng: hiển thị `"Lỗi tính phí · Thử lại"`, giữ khoá nút Đặt hàng.<br>– Voucher không hợp lệ khi preview: thông báo lỗi từ Backend và tự động bỏ chọn voucher.<br>– Giá thay đổi khi bấm Đặt hàng: hiển thị hộp thoại yêu cầu khách xác nhận tổng tiền mới trước khi gửi đơn. |
| **Hậu điều kiện** | Đơn hàng mới được lưu trên Backend; giỏ hàng và ví voucher được cập nhật. |

**Bảng 2.6. Đặc tả use case UC04 – Đổi Hạt Mộc lấy voucher**

| Mục | Nội dung đặc tả |
| :--- | :--- |
| **Tên use case** | UC04 – Đổi Hạt Mộc lấy voucher |
| **Tác nhân** | Khách hàng đã đăng nhập, Backend API |
| **Mô tả** | Khách hàng sử dụng số dư Hạt Mộc tích lũy được để đổi lấy voucher ưu đãi trong mục Ưu đãi. |
| **Tiền điều kiện** | Khách hàng đã đăng nhập; mở tab Ưu đãi (`DealsFragment`). |
| **Luồng sự kiện chính** | 1. Client gọi API lấy danh sách voucher có thể đổi (`GET /api/vouchers/redeemable`), ví voucher (`GET /api/me/vouchers`) và thông tin thành viên (`GET /api/me/membership`).<br>2. Khách hàng xem giá trị giảm, điều kiện đơn tối thiểu, hạn sử dụng (`dd/MM/yyyy` theo GMT+7) và số Hạt Mộc cần đổi trên từng thẻ voucher.<br>3. Với voucher đủ điều kiện (`eligible == true` và đủ số dư), khách bấm "Đổi ngay"; `RedeemConfirmDialog` hiện ra yêu cầu xác nhận.<br>4. Khách xác nhận, Client gọi `POST /api/me/vouchers/redeem` kèm `Idempotency-Key`.<br>5. Đổi thành công: Client hiển thị `MmToast` thông báo và tải lại danh sách ưu đãi, Kho voucher của tôi cùng số dư Hạt Mộc mới. |
| **Luồng thay thế / Ngoại lệ** | – Không đủ Hạt Mộc hoặc voucher đã có trong ví: nút hiển thị lý do tiếng Việt tương ứng ("Chưa đủ Hạt Mộc", "Đã có trong ví") và không cho bấm.<br>– Backend trả lỗi khi đổi: hiển thị thông báo lỗi tiếng Việt từ `ApiErrors`. |
| **Hậu điều kiện** | Số dư Hạt Mộc giảm theo Backend và voucher mới xuất hiện trong Kho voucher của tôi. |

## 2.6. Tiểu kết chương 2

Chương 2 đã phân tích bài toán đặt đồ uống Mộc Miên, xác định rõ 3 tác nhân chính và hệ thống hoá 26 chức năng (CN01–CN26) cùng các yêu cầu phi chức năng quan trọng về bản địa hoá, múi giờ, bảo mật và tính nhất quán dữ liệu. Bên cạnh đó, biểu đồ use case tổng quát và 4 bảng đặc tả use case chính đã làm rõ luồng nghiệp vụ để làm đầu vào cho bước thiết kế kiến trúc ở Chương 3.



# CHƯƠNG 3. THIẾT KẾ ỨNG DỤNG CLIENT

Chương này trình bày thiết kế tổng thể hệ thống dưới góc nhìn của Client, cấu trúc phân tầng và package thực tế bên trong mã nguồn Android, thiết kế giao tiếp RESTful API với Backend Railway, sơ đồ luồng điều hướng các màn hình, biểu đồ tuần tự cho các nghiệp vụ chính, định hướng giao diện UI/UX theo thương hiệu Mộc Miên cùng cơ chế lưu trữ bộ nhớ đệm cục bộ.

## 3.1. Kiến trúc tổng thể hệ thống

Hệ thống CoffeeShopApp được xây dựng theo mô hình Client – Server tách biệt hoàn toàn giữa tầng trình diễn trên thiết bị di động và tầng xử lý nghiệp vụ tập trung tại máy chủ. Sơ đồ khối tổng thể hệ thống được minh hoạ tại Hình 3.1.

![Hình 3.1. Kiến trúc tổng thể hệ thống CoffeeShopApp](figures/hinh_3_1_kien_truc_tong_the.png)

*Hình 3.1. Kiến trúc tổng thể hệ thống CoffeeShopApp*

Trong kiến trúc trên, ứng dụng **Client Android** đóng vai trò tiếp nhận thao tác người dùng, kiểm tra hợp lệ đầu vào cơ bản và gửi yêu cầu HTTPS kèm JSON tới **Backend Spring Boot** triển khai trên Railway. **Backend là nguồn dữ liệu và tính giá duy nhất (Single Source of Truth)**: thực đơn, giá bán, phụ thu size/topping, phí giao hàng, mức giảm giá, số dư Hạt Mộc và trạng thái đơn hàng do Backend quyết định và trả về qua các DTO. Ứng dụng **Admin** cũng kết nối vào cùng Backend để quản trị sản phẩm, voucher, sự kiện và xử lý đơn hàng của khách.

## 3.2. Kiến trúc bên trong ứng dụng Client

Trong quá trình phát triển, em tổ chức mã nguồn Java trong gói `com.coffeeshop.client` theo mô hình phân tầng rõ ràng nhằm tách biệt phần hiển thị giao diện khỏi lớp gọi mạng và dữ liệu cục bộ, như thể hiện ở Hình 3.2.

![Hình 3.2. Kiến trúc phân tầng và package bên trong ứng dụng Client](figures/hinh_3_2_kien_truc_client.png)

*Hình 3.2. Kiến trúc phân tầng và package bên trong ứng dụng Client*

Cấu trúc thư mục thực tế của `Client/src/main/java/com/coffeeshop/client` gồm các package chính được tổng hợp trong Bảng 3.1.

**Bảng 3.1. Cấu trúc các package chính của ứng dụng Client**

| STT | Package | Vai trò | Một số lớp tiêu biểu |
| :--- | :--- | :--- | :--- |
| 1 | `ui.splash` | Màn hình khởi động, tải trước danh mục và điều hướng ban đầu | `SplashActivity` |
| 2 | `ui.auth` | Toàn bộ màn hình xác thực, hiệu ứng mùa lễ hội và kiểm tra đầu vào | `OnboardingActivity`, `EmailLoginActivity`, `RegisterActivity`, `PasswordActivity`, `SetNewPasswordActivity`, `OtpViewModel`, `AuthValidation`, `SnowView`, `PetalsView`, `FireworksView` |
| 3 | `ui.home` & `ui.home.adapter` | 4 tab chính (`Home`, `Order`, `Deals`, `More`), luồng giỏ hàng, thanh toán, đơn hàng, đánh giá, thông báo và hồ sơ | `HomeActivity`, `HomeFragment`, `OrderFragment`, `DealsFragment`, `MoreFragment`, `CheckoutActivity`, `OrdersActivity`, `OrderDetailActivity`, `ReviewListActivity`, `NotificationActivity`, `EditProfileActivity` |
| 4 | `catalog.*` | Hiển thị danh sách sản phẩm, chi tiết sản phẩm, tuỳ chọn món và đánh giá sản phẩm | `ProductListActivity`, `ProductDetailActivity`, `ProductListViewModel`, `CatalogStore`, `ProductReviewRepository` |
| 5 | `ui.common` | Tiện ích dùng chung cho toàn bộ giao diện | `FontUtils`, `AvatarProvider`, `MmToast`, `MoneyFormat`, `NetworkUtils`, `StateView`, `AuthExpiredHelper`, `ImageLoader`, `LocaleHelper` |
| 6 | `data` & `data.session` | Các kho dữ liệu (Repository) xử lý nghiệp vụ và quản lý phiên đăng nhập | `AuthRepository`, `OrderRepository`, `CartRepository`, `AddressRepository`, `ProfileRepository`, `VoucherRepository`, `RemoteNotificationRepository`, `RemoteReviewRepository`, `UserRepository`, `SessionManager` |
| 7 | `data.remote` & `dto` | Lớp cấu hình Retrofit2, Interceptor, dịch lỗi tiếng Việt và các lớp DTO ánh xạ JSON | `ApiClient`, `ApiService`, `AuthInterceptor`, `ApiErrors`, `ErrorMessages`, `OrderActionDtos`, `UserProfileDto`, `VoucherDtos`, `NotificationDtos` |
| 8 | `loyalty` | Mô hình hạng thành viên, quyền lợi, đồng bộ Hạt Mộc và trực quan hoá voucher | `MemberTier`, `LoyaltyStore`, `RemoteLoyaltySync`, `TierContent`, `VoucherVisual`, `DealItem` |
| 9 | `model` | Các lớp đối tượng miền (Domain Model) và bộ ánh xạ / tính toán phụ trợ | `Order`, `OrderMapper`, `OrderTotals`, `CartItem`, `Address`, `Voucher`, `SelectedOptions`, `SugarLevel`, `IceLevel` |

## 3.3. Thiết kế giao tiếp với Backend

### 3.3.1. Cấu hình Retrofit, AuthInterceptor và xử lý lỗi tiếng Việt

Toàn bộ giao tiếp mạng của Client được tập trung tại `ApiClient.java` với thư viện Retrofit 2.11.0 và OkHttpClient (thời gian chờ kết nối 25 giây, đọc/ghi 35 giây). Địa chỉ gốc (`BuildConfig.BASE_URL`) đã bao gồm tiền tố `/api/`. Mọi yêu cầu đi qua `AuthInterceptor` sẽ tự động kiểm tra đường dẫn: ngoại trừ các endpoint xác thực công khai (`/auth/login`, `/auth/register`, `/auth/forgot-password`, `/auth/reset-password`), nếu người dùng đã đăng nhập (`SessionManager.getToken()`), interceptor tự động gắn header `Authorization: Bearer <token>`. Nếu máy chủ phản hồi mã HTTP `401 Unauthorized` trên các API cần đăng nhập, `AuthInterceptor` lập tức xoá phiên làm việc, xoá bộ nhớ đệm đơn hàng và đánh dấu hết hạn phiên để màn hình chuyển về đăng nhập.

Khi có lỗi mạng hoặc mã lỗi HTTP (4xx/5xx), `ApiErrors.fromResponse()` và `ApiErrors.fromFailure()` phối hợp cùng bảng ánh xạ `ErrorMessages.translate()` chuyển thông báo lỗi tiếng Anh hoặc không dấu từ Backend (như lỗi hồ sơ, giỏ hàng, đánh giá, voucher) sang tiếng Việt; thông báo chưa có trong từ điển sẽ dùng câu tiếng Việt mặc định. Các màn hình lấy dữ liệu từ API có bốn trạng thái: đang tải, có dữ liệu, rỗng và lỗi kèm nút "Thử lại".

### 3.3.2. Danh sách các API Client sử dụng

Qua kiểm tra giao diện `ApiService.java`, Bảng 3.2 liệt kê nhóm các API trọng tâm mà ứng dụng Client đang gọi tới Backend (danh sách đầy đủ, gồm cả các API đã khai báo nhưng chưa dùng, được trình bày tại Phụ lục A).

**Bảng 3.2. Danh sách các nhóm API chính mà Client gọi tới Backend**

| STT | Phương thức | Endpoint (`/api/...`) | Mục đích | Màn hình sử dụng |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `POST` | `auth/login`, `auth/register` | Đăng nhập, đăng ký tài khoản | `EmailLoginActivity`, `RegisterActivity` |
| 2 | `POST` | `auth/forgot-password`, `auth/reset-password` | Gửi OTP quên mật khẩu và đặt mật khẩu mới | `ForgotPasswordSheet`, `PasswordActivity`, `SetNewPasswordActivity` |
| 3 | `GET` | `home`, `categories`, `products` | Tải nội dung trang chủ, danh mục, sản phẩm (kèm size và topping) | `HomeFragment`, `OrderFragment`, `ProductDetailActivity` |
| 4 | `GET` | `products/{id}/reviews` | Lấy sao trung bình, tổng đánh giá và bình luận theo trang | `ProductDetailActivity` |
| 5 | `POST` | `orders/preview`, `orders` | Xem trước tạm tính, phí giao, giảm giá và tạo đơn (`Idempotency-Key`) | `CheckoutActivity` |
| 6 | `GET` / `POST` | `orders/my`, `orders/my/{id}/cancel`, `orders/my/{id}/review`, `orders/{id}/history` | Danh sách đơn, huỷ đơn, đánh giá đơn, lịch sử trạng thái | `OrdersActivity`, `OrderDetailActivity`, `ReviewListActivity`, `ReviewSheet` |
| 7 | `GET` / `PUT` | `users/me` | Lấy và cập nhật hồ sơ (`name`, `birthday`, `gender`) | `HomeActivity`, `EditProfileActivity` |
| 8 | `GET` / `POST` | `me/addresses` | Tải sổ địa chỉ; tạo địa chỉ trên Backend khi đặt hàng | `HomeFragment`, `OrderFragment`, `CheckoutActivity` |
| 9 | `GET` / `POST` | `me/membership`, `me/beans/history`, `me/vouchers`, `vouchers/redeemable`, `me/vouchers/claim`, `me/vouchers/redeem` | Số dư Hạt Mộc, hạng, ví voucher, nhận và đổi voucher | `DealsFragment`, `TierActivity`, `PointsHistoryBottomSheet`, `VoucherPickerBottomSheet` |
| 10 | `GET` / `PATCH` | `me/notifications`, `me/notifications/unread-count`, `me/notifications/{id}/read`, `me/notifications/read-all` | Đồng bộ danh sách thông báo, đếm chưa đọc và đánh dấu đã đọc | `HomeFragment`, `NotificationActivity` |

### 3.3.3. Cơ chế chống kết quả cũ ghi đè kết quả mới khi gọi preview

Ban đầu, khi người dùng thay đổi nhanh địa chỉ giao hàng hoặc chọn/bỏ voucher liên tiếp tại `CheckoutActivity`, các yêu cầu `POST /api/orders/preview` gửi đi bất đồng bộ có thể trả về không đúng thứ tự, dẫn đến phản hồi của yêu cầu cũ ghi đè số tiền của lựa chọn mới nhất. Để khắc phục, em áp dụng đồng thời hai cơ chế: thứ nhất, tại `OrderRepository.previewOrderRemote()`, trước khi gửi một lời gọi mới, hệ thống chủ động huỷ (`cancel()`) lời gọi `activePreviewCall` đang chạy trước đó; thứ hai, tại `CheckoutActivity`, mỗi lần gọi `calculateSummary()` đều tăng biến đếm `previewRequestSeq` và chỉ áp dụng kết quả nếu mã `seq` của callback trùng khớp với `previewRequestSeq` mới nhất.

## 3.4. Thiết kế luồng màn hình

Ứng dụng sử dụng `SplashActivity` làm điểm khởi chạy duy nhất (`MAIN/LAUNCHER`). Màn Splash hiển thị 1,5 giây, đồng thời tải trước danh mục và sản phẩm. Sau đó, nếu `SessionManager.isLoggedIn()` đúng thì chuyển thẳng vào `HomeActivity`, ngược lại mở `OnboardingActivity`. Sơ đồ luồng điều hướng giữa các Activity và Fragment chính được thể hiện tại Hình 3.3.

![Hình 3.3. Sơ đồ luồng điều hướng các màn hình chính của Client](figures/hinh_3_3_luong_man_hinh.png)

*Hình 3.3. Sơ đồ luồng điều hướng các màn hình chính của Client*

Bên trong `HomeActivity`, người dùng chuyển đổi linh hoạt giữa 4 màn hình chính thông qua thanh điều hướng dưới đáy gồm tab **Trang chủ** (`HomeFragment`), tab **Đặt hàng** (`OrderFragment`), tab **Ưu đãi** (`DealsFragment`) và tab **Khác** (`MoreFragment`), cùng nút tròn ở giữa hiển thị ảnh đại diện và màu viền theo hạng thành viên. Bấm nút này sẽ mở tab Khác nếu đã đăng nhập, hoặc mở màn Đăng nhập nếu chưa.

## 3.5. Biểu đồ tuần tự các luồng chính

Để làm rõ trình tự trao đổi thông điệp giữa người dùng, tầng giao diện, tầng Repository và Backend API, em xây dựng các biểu đồ tuần tự cho ba luồng: đăng nhập; đăng ký và OTP; thanh toán. Đường dẫn trong biểu đồ được viết gọn, bỏ tiền tố `/api`.

### 3.5.1. Biểu đồ tuần tự luồng Đăng nhập

Hình 3.4 mô tả quy trình từ khi người dùng nhập email/số điện thoại và mật khẩu tại `EmailLoginActivity`, kiểm tra định dạng qua `AuthValidation`, gửi `POST /api/auth/login` đến khi lưu token vào `SessionManager` và tự động gọi đồng bộ hồ sơ (`GET /api/users/me`) cùng sổ địa chỉ (`GET /api/me/addresses`).

![Hình 3.4. Biểu đồ tuần tự luồng Đăng nhập](figures/hinh_3_4_tuan_tu_dang_nhap.png)

*Hình 3.4. Biểu đồ tuần tự luồng Đăng nhập*

### 3.5.2. Biểu đồ tuần tự luồng Đăng ký và xác thực OTP

Hình 3.5 trình bày luồng đăng ký tại `RegisterActivity`: người dùng chọn xưng hô (`Anh`/`Chị`), chọn ngày sinh, điền thông tin cá nhân và gửi `POST /api/auth/register` kèm `birthday` (`yyyy-MM-dd`) và `gender` (`MALE`/`FEMALE`). Do API đăng ký trả về thông tin người dùng mới mà chưa cấp sẵn token, `AuthRepository` tự động gọi tiếp `login()` để lấy JWT token và đồng bộ hồ sơ về thiết bị.

![Hình 3.5. Biểu đồ tuần tự luồng Đăng ký tài khoản](figures/hinh_3_5_tuan_tu_dang_ky.png)

Đối với OTP, Hình 3.6 trình bày luồng quên mật khẩu, là luồng OTP đang hoạt động trong ứng dụng. Khách nhập email hoặc số điện thoại tại `ForgotPasswordSheet`, nhận mã 6 số, nhập mã tại `PasswordActivity` rồi đặt mật khẩu mới tại `SetNewPasswordActivity`. Mã OTP chỉ được Backend kiểm tra khi gửi `POST /api/auth/reset-password`, vì vậy nếu mã sai, ứng dụng quay lại màn nhập mã và hiển thị lỗi. Màn nhập mã cũng có sẵn chế độ dành cho đăng ký, nhưng chưa được mở vì Backend chưa có API gửi mã khi đăng ký.

![Hình 3.6. Biểu đồ tuần tự luồng quên mật khẩu bằng OTP](figures/hinh_3_6_tuan_tu_otp.png)

### 3.5.3. Biểu đồ tuần tự luồng Thanh toán có xem trước giá và voucher

Hình 3.7 thể hiện cơ chế đồng bộ giá hai bước tại `CheckoutActivity`: mỗi khi thay đổi dữ liệu hoặc mở màn hình, Client khoá nút Đặt hàng, hiển thị `"Đang tính phí…"` và gọi `POST /api/orders/preview`; khi bấm Đặt hàng, Client kiểm tra lại preview một lần nữa để phát hiện biến động giá trước khi gửi `POST /api/orders` kèm `Idempotency-Key`, sau đó cập nhật lại kho voucher và số dư Hạt Mộc.

![Hình 3.7. Biểu đồ tuần tự luồng Thanh toán có xem trước giá và voucher](figures/hinh_3_7_tuan_tu_thanh_toan.png)

*Hình 3.6. Biểu đồ tuần tự luồng Thanh toán có xem trước giá và voucher*

## 3.6. Thiết kế giao diện người dùng (UI/UX)

### 3.6.1. Định hướng thiết kế

Giao diện ứng dụng Mộc Miên được định hướng theo phong cách ấm áp, gần gũi với tông màu chủ đạo là **nâu cà phê** kết hợp nền **kem be** nhẹ nhàng. Các màn Trang chủ, Đặt hàng, Ưu đãi, Khác và Thông báo dùng chung nền hoa văn bông tuyết len đan, thẻ trắng bo góc và nút chuyển sắc nâu. Nhóm màn hình xác thực được thiết kế theo chủ đề riêng: Giáng sinh, Tết, miền Tây mùa nước nổi và mùa thu Hà Nội.

### 3.6.2. Bảng màu chủ đạo

Các mã màu chính được định nghĩa tập trung trong `Client/src/main/res/values/colors.xml` và tổng hợp ở Bảng 3.3 dưới đây.

**Bảng 3.3. Bảng màu chủ đạo của ứng dụng Client Mộc Miên**

| STT | Tên màu (`colors.xml`) | Mã màu | Nơi sử dụng |
| :--- | :--- | :--- | :--- |
| 1 | `mm_brown_accent` | `#7A5238` | Nhãn nổi bật, tab đang chọn, liên kết |
| 2 | `mm_brown_grad_start` / `mm_brown_grad_end` | `#B08463` / `#7A5238` | Dải màu chuyển (gradient) cho nút bấm và chip đang chọn |
| 3 | `mm_brown_text` | `#491F12` | Tiêu đề chính trên các thẻ món, voucher và thông báo |
| 4 | `mm_brown_sub` | `#8A6A4F` | Mô tả phụ, điều kiện áp dụng voucher |
| 5 | `mm_cream` / `coffee_cream` | `#F6EDE4` | Màu nền kem ấm áp cho các màn hình |
| 6 | `mm_brown_card` / `coffee_surface` | `#FFFFFF` | Nền trắng của thẻ sản phẩm, giỏ hàng và hộp thoại |
| 7 | `mm_brown_soft_1` / `mm_home_plus_bg` | `#F7EBDD` / `#F2E3D0` | Nền nút `+` thêm món và thẻ phụ mềm |
| 8 | `mm_brown_border` / `coffee_border` | `#ECE4D2` / `#E5D9CD` | Đường viền phân cách và viền khung nhập liệu |
| 9 | `mm_error` / `coffee_error` | `#9A3F2C` | Thông báo lỗi xác thực, badge cảnh báo |
| 10 | `coffee_success` | `#2E7D32` | Số tiền giảm giá và trạng thái đơn hàng hoàn thành |
| 11 | `mm_noel_red` / `mm_noel_green` | `#C8322A` / `#2E6B3E` | Tông màu chủ đề Giáng sinh trên Onboarding và Trang chủ |
| 12 | `mm_mt_btn_start` / `mm_mt_btn_end` | `#3BA294` / `#7E6BC6` | Nút chuyển màu xanh ngọc – tím ở màn Đăng nhập và hộp Quên mật khẩu |
| 13 | `mm_tet_bg_top` / `mm_tet_red` / `mm_tet_gold` | `#FFF1E6` / `#C8402F` / `#FFE6A8` | Tông màu chủ đề Tết trên màn hình Đăng ký và chọn ngày sinh |

### 3.6.3. Font chữ

Lớp `FontUtils.java` quản lý font dùng chung cho toàn ứng dụng. Nội dung sử dụng font không chân **Inter** (tệp font trong `res/font` được đặt tên `be_vietnam_pro_*`) với các độ đậm 400, 500, 600 và 700, hiển thị tốt dấu tiếng Việt. Dòng chữ trang trí "Merry Christmas" ở màn Giới thiệu sử dụng font chữ viết tay **Italianno** (`italianno_regular`) để tạo điểm nhấn.

### 3.6.4. Các thành phần giao diện dùng chung

Để giao diện đồng bộ và tái sử dụng mã nguồn, em xây dựng các thành phần giao diện dùng chung trong `ui.common` và `res/layout`:

– **`MmToast` (`layout_mm_toast.xml`)**: Thông báo nổi trong ứng dụng thay cho Toast mặc định, có biểu tượng, tiêu đề, phụ đề (ví dụ `"+2 Hạt Mộc"`, `"Đã thêm vào giỏ"`) và nút hành động nhanh.

– **Thẻ voucher (`item_deal_voucher.xml`)**: Chia làm hai khối rõ ràng: khối trái hiển thị giá trị giảm (ví dụ "15% GIẢM", "FREESHIP") với màu sắc phân loại theo `VoucherVisual`, khối phải hiển thị tiêu đề, điều kiện đơn tối thiểu, hạn sử dụng (`dd/MM/yyyy`) và nút thao tác.

– **Thẻ thành viên (`layout_member_card_m2.xml`)**: Hiển thị tên khách hàng, hạng thành viên, số dư Hạt Mộc, thanh tiến độ lên hạng tiếp theo và hai nút "Đổi quà", "Quyền lợi".

– **Thanh điều hướng dưới đáy kèm Avatar (`AvatarProvider`)**: Nút tròn trung tâm hiển thị ảnh đại diện của khách hàng; khi chưa có ảnh tải lên, hệ thống hiển thị ảnh mặc định phân biệt theo xưng hô (`Anh` / `Chị`) lấy từ trường `gender` của Backend, đồng thời tô màu viền tương ứng với 4 hạng thành viên (`#C9A584`, `#8CB66E`, `#3F8A5A`, `#D2463C`).

– **Trạng thái giao diện chuẩn (`StateView`)**: Hiển thị đồng bộ ba trạng thái Đang tải (ProgressBar), Rỗng (Empty state) và Lỗi kèm nút Thử lại trên các màn hình lấy dữ liệu từ API.

### 3.6.5. Giao diện theo chủ đề và hiệu ứng

Một điểm nhấn về trải nghiệm người dùng trong phần Client là việc lồng ghép các hiệu ứng lễ hội vẽ bằng `Canvas` hoặc `ObjectAnimator`, không cần dùng video:

– **Chủ đề Giáng sinh (Noel)**: Tại `OnboardingActivity`, lớp `SnowView` sử dụng `Choreographer.FrameCallback` vẽ 22 hạt tuyết trắng rơi đều từ trên xuống kết hợp vệt sáng lướt trên nút Đăng nhập (`ObjectAnimator`).

– **Chủ đề Tết**: Tại `RegisterActivity`, lớp `FireworksView` sử dụng `ValueAnimator` chu kỳ 4,5 giây vẽ 3 chùm pháo hoa tỏa tia trên ảnh nền, kết hợp cùng `PetalsView` vẽ 14 cánh hoa đào hồng và hoa mai vàng xoay nhẹ khi rơi.

– **Chủ đề miền Tây**: Tại `EmailLoginActivity`, các cụm lục bình trôi ngang và chuồn chuồn bay nhẹ được tạo bằng `ObjectAnimator` trên ảnh vector.

– **Chủ đề mùa thu Hà Nội**: Màn Nhập mã OTP và Đặt mật khẩu mới dùng ảnh nền cùng nút chuyển màu theo tông thu.

– **Tắt hiệu ứng theo cài đặt máy**: Cả ba lớp hiệu ứng `SnowView`, `PetalsView`, `FireworksView` và `OnboardingActivity` đều kiểm tra `Settings.Global.ANIMATOR_DURATION_SCALE`; nếu người dùng tắt hoạt ảnh hệ thống, các vòng lặp vẽ khung hình sẽ tự động dừng để tránh tiêu tốn tài nguyên.

## 3.7. Lưu trữ dữ liệu cục bộ

Trong ứng dụng Client, `SharedPreferences` chủ yếu được dùng để lưu phiên đăng nhập, giỏ hàng, cài đặt và làm bộ nhớ đệm (cache); dữ liệu nghiệp vụ chính lấy từ Backend:

– `SessionManager`: Lưu JWT token, email, họ tên, số điện thoại, vai trò và cờ hết hạn phiên (`AUTH_EXPIRED`).

– `UserRepository` & `AddressRepository`: Lưu cache hồ sơ (`name`, `phone`, `birthday`, `gender`, `avatarUrl`) và sổ địa chỉ tách riêng theo từng tài khoản; mỗi lần gọi `GET /api/users/me` hoặc `GET /api/me/addresses` thành công, cache được cập nhật lại; khi đăng xuất (`AuthRepository.logout()`), cache này bị xoá để tài khoản khác đăng nhập trên cùng thiết bị không thấy dữ liệu cũ.

– `CartRepository`: Lưu các món trong giỏ để không mất giỏ hàng khi tắt mở lại ứng dụng; giỏ được xoá khi đăng xuất.

– `RemoteNotificationRepository`: Lưu đệm danh sách thông báo và số thông báo chưa đọc theo tài khoản.

– `LocaleHelper`, `HomePopupDialog`: Lưu ngôn ngữ đã chọn và ngày hiển thị cửa sổ giới thiệu gần nhất.

## 3.8. Tiểu kết chương 3

Chương 3 đã trình bày thiết kế kiến trúc tổng thể, sơ đồ phân tầng package bên trong Client, cơ chế giao tiếp API kèm chống ghi đè phản hồi cũ, sơ đồ luồng màn hình, các biểu đồ tuần tự và thiết kế giao diện của Mộc Miên. Kết quả cài đặt các thiết kế này được trình bày trong Chương 4.



# CHƯƠNG 4. XÂY DỰNG CHƯƠNG TRÌNH VÀ KẾT QUẢ GIAO DIỆN

Chương này trình bày môi trường phát triển, kết quả giao diện của từng màn hình trong ứng dụng Client và phân tích bốn đoạn mã xử lý tiêu biểu. Các hình trong chương là ảnh chụp ứng dụng chạy trên máy ảo Android, dữ liệu hiển thị lấy từ Backend. Những màn hình chưa có ảnh chụp được đánh dấu để bổ sung sau.

## 4.1. Môi trường phát triển

Trong quá trình xây dựng ứng dụng, em sử dụng môi trường phát triển gồm các thành phần sau:

– **Hệ điều hành máy phát triển**: Windows, thao tác dòng lệnh bằng PowerShell.

– **IDE**: Android Studio [ĐIỀN: phiên bản], sử dụng JDK đi kèm Android Studio.

– **Công cụ biên dịch**: Gradle 9.6.0 với `compileSdk 37`, `minSdk 23`, `targetSdk 35`; phiên bản ứng dụng `1.0.1`.

– **Thiết bị chạy thử**: Máy ảo Pixel 6a (API 37); thiết bị thật: [ĐIỀN: tên máy, phiên bản Android nếu có].

– **Quản lý mã nguồn**: Git và GitHub, mỗi nhóm công việc nằm trên một nhánh `client/*` rồi hợp nhất vào nhánh `develop`.

## 4.2. Kết quả các màn hình

### 4.2.1. Màn hình Splash

Màn hình Splash được thể hiện ở Hình 4.1.

![Hình 4.1. Màn hình Splash](anh_giao_dien/01_splash.png)


– **Mục đích**: Hiển thị hình ảnh thương hiệu khi mở ứng dụng, đồng thời tải trước thực đơn và kiểm tra trạng thái đăng nhập.

– **Bố cục và thành phần chính**: Ảnh minh hoạ cậu bé cầm ly đồ uống Mộc Miên trên nền vàng, phủ kín màn hình; không có chữ và nút bấm.

– **Cách sử dụng**: Người dùng chờ khoảng 1,5 giây, ứng dụng tự chuyển sang Trang chủ nếu đã đăng nhập, hoặc sang màn Giới thiệu nếu chưa.

– **Xử lý phía sau**: Lớp `SplashActivity` gọi `CatalogStore.load()` để tải danh mục và sản phẩm, sau đó kiểm tra `SessionManager.isLoggedIn()` để chọn màn hình tiếp theo.

### 4.2.2. Màn hình Giới thiệu (chủ đề Noel)

Hình 4.2 là màn hình đầu tiên mà khách chưa đăng nhập nhìn thấy.

![Hình 4.2. Màn hình Giới thiệu chủ đề Noel](anh_giao_dien/02_gioi_thieu_noel.png)


– **Mục đích**: Giới thiệu các điểm chính của ứng dụng và dẫn khách tới đăng ký, đăng nhập hoặc xem trước menu.

– **Bố cục và thành phần chính**: Phía trên có chip ngôn ngữ "VI" và chip "Xem trước menu". Ảnh ba bạn nhỏ trong tuyết phủ kín màn hình và chuyển dần sang nâu hồng ở nửa dưới. Khối chữ gồm nhành ô rô, "Merry Christmas" viết tay, tiêu đề và mô tả của từng trang; dưới cùng là hai nút "Đăng ký" và "Đăng nhập".

– **Cách sử dụng**: Khách lướt ngang qua 4 trang: Đặt món nhanh chóng, Tuỳ chỉnh theo ý bạn, Theo dõi đơn hàng, Ưu đãi mỗi ngày. Bấm "Xem trước menu" sẽ mở ảnh thực đơn toàn màn hình, có thể phóng to. Chip "VI" hiện chỉ báo "Sắp có tiếng Anh".

– **Xử lý phía sau**: Lớp `OnboardingActivity` dùng `RecyclerView` kết hợp `PagerSnapHelper` để lật trang và `SnowView` để vẽ tuyết. Tuyết và vệt sáng dừng khi rời màn hình hoặc khi máy tắt hoạt ảnh.

### 4.2.3. Màn hình Đăng nhập (chủ đề miền Tây)

Màn hình Đăng nhập được thể hiện ở Hình 4.3.

![Hình 4.3. Màn hình Đăng nhập](anh_giao_dien/05_dang_nhap.png)


– **Mục đích**: Cho phép khách đăng nhập bằng email hoặc số điện thoại cùng mật khẩu.

– **Bố cục và thành phần chính**: Nửa trên là ảnh ba bạn nhỏ bên sông nước, kết thúc bằng đường sóng. Nửa dưới có nhãn "MÙA NƯỚC NỔI", tiêu đề "Trôi về Mộc Miên", ô tài khoản, ô mật khẩu có nút hiện/ẩn, liên kết "Quên mật khẩu?" và nút "ĐĂNG NHẬP". Ở đáy có lục bình và chuồn chuồn trang trí.

– **Cách sử dụng**: Khách nhập thông tin rồi bấm nút đăng nhập. Nếu tài khoản sai định dạng, ứng dụng báo lỗi ngay dưới ô nhập và không gọi API; nếu sai mật khẩu, ứng dụng báo "Email/SĐT hoặc mật khẩu chưa đúng"; nếu mất mạng, ứng dụng hiển thị thông báo nổi.

– **Xử lý phía sau**: Lớp `EmailLoginActivity` gọi `AuthRepository.login()` tới `POST /api/auth/login`, lưu token vào `SessionManager`, rồi tải hồ sơ và sổ địa chỉ. Khi được mở từ màn Thanh toán, đăng nhập xong ứng dụng quay lại đúng màn trước.

### 4.2.4. Quên mật khẩu, Nhập mã OTP và Đặt mật khẩu mới

Hình 4.4 là tấm Quên mật khẩu, bước đầu tiên của luồng khôi phục mật khẩu.

![Hình 4.4. Tấm Quên mật khẩu](anh_giao_dien/06_quen_mat_khau.png)

[ẢNH: Màn hình Nhập mã OTP và màn hình Đặt mật khẩu mới]


– **Mục đích**: Giúp khách đặt lại mật khẩu bằng mã OTP 6 số.

– **Bố cục và thành phần chính**: Tấm Quên mật khẩu có ô nhập email hoặc số điện thoại và nút "Gửi mã OTP". Màn Nhập mã OTP có sáu ô số, đếm ngược gửi lại mã và nút "XÁC NHẬN". Màn Đặt mật khẩu mới có hai ô mật khẩu, thanh độ mạnh và danh sách điều kiện.

– **Cách sử dụng**: Khách nhập tài khoản, nhận mã, nhập đủ 6 số rồi đặt mật khẩu mới. Mật khẩu cần ít nhất 8 ký tự, có chữ và số. Sau 60 giây, khách có thể bấm "Gửi lại mã". Nếu mã sai, ứng dụng quay lại màn nhập mã và hiển thị lỗi.

– **Xử lý phía sau**: `ForgotPasswordSheet`, `PasswordActivity` và `SetNewPasswordActivity` dùng chung `ApiOtpRepository`, gọi `POST /api/auth/forgot-password` và `POST /api/auth/reset-password`. `OtpViewModel` giữ mã đang nhập và mốc đếm ngược khi xoay màn hình.

### 4.2.5. Màn hình Đăng ký (chủ đề Tết)

Hình 4.5 là màn hình Đăng ký, Hình 4.6 là tấm chọn ngày sinh.

![Hình 4.5. Màn hình Đăng ký chủ đề Tết](anh_giao_dien/03_dang_ky_tet.png) ![Hình 4.6. Tấm chọn ngày sinh](anh_giao_dien/04_chon_ngay_sinh.png)


– **Mục đích**: Cho phép khách mới tạo tài khoản.

– **Bố cục và thành phần chính**: Phần đầu là ảnh ba bạn nhỏ mặc áo dài giữa phố Tết. Bên dưới là nhãn "XUÂN MỘC MIÊN", lời chào, hai nút xưng hô "Anh"/"Chị" và các ô Họ tên, Ngày sinh, Email, Số điện thoại (tuỳ chọn), Mật khẩu; cuối màn là ô đồng ý điều khoản và nút "TIẾP TỤC".

– **Cách sử dụng**: Khách chọn ngày sinh bằng bánh xe cuộn ngày – tháng – năm, bấm "XONG" và điền các ô bắt buộc. Nút "TIẾP TỤC" mờ khi thông tin chưa đủ. Nếu email đã tồn tại, ứng dụng báo lỗi và cho chuyển sang màn Đăng nhập.

– **Xử lý phía sau**: Lớp `RegisterActivity` gửi `POST /api/auth/register` kèm ngày sinh dạng `yyyy-MM-dd` và giới tính `MALE`/`FEMALE` suy ra từ xưng hô. Đăng ký xong, `AuthRepository` tự đăng nhập để lấy token. Pháo hoa và cánh hoa rơi được vẽ bởi `FireworksView` và `PetalsView`.

### 4.2.6. Cửa sổ giới thiệu

Khi vào Trang chủ, ứng dụng hiển thị cửa sổ giới thiệu như Hình 4.7.

![Hình 4.7. Cửa sổ giới thiệu](anh_giao_dien/07_cua_so_gioi_thieu.png)


– **Mục đích**: Giới thiệu hình ảnh món mới hoặc chương trình của quán.

– **Bố cục và thành phần chính**: Ảnh lớn bo góc đặt giữa màn hình, có nút đóng tròn ở góc; Trang chủ phía sau được làm tối.

– **Cách sử dụng**: Khách bấm nút đóng để tiếp tục. Cửa sổ chỉ hiện một lần mỗi ngày theo giờ Việt Nam và được hiện lại sau khi đăng nhập.

– **Xử lý phía sau**: Lớp `HomePopupDialog` lưu ngày hiển thị gần nhất trong `SharedPreferences` để quyết định có hiện hay không.

### 4.2.7. Màn hình Trang chủ

Trang chủ là màn hình cuộn dài; Hình 4.8 là phần đầu, Hình 4.9 là phần cuối.

![Hình 4.8. Trang chủ – phần đầu](anh_giao_dien/08_trang_chu.png) ![Hình 4.9. Trang chủ – phần cuối](anh_giao_dien/09_trang_chu_cuoi.png)


– **Mục đích**: Giới thiệu món nổi bật, sự kiện và là điểm bắt đầu cho các chức năng khác.

– **Bố cục và thành phần chính**: Đầu trang có lời chào theo buổi, tên khách, nút voucher và chuông thông báo; tiếp theo là dải "Giáng sinh an lành", banner món, dòng địa chỉ giao hàng và hàng danh mục đồ uống. Bên dưới là các khối Món bán chạy, Dành cho bạn, Món ngon phải thử, Sự kiện và Tuyển dụng. Đáy màn là thanh điều hướng 4 tab với ảnh đại diện ở giữa.

– **Cách sử dụng**: Bấm danh mục để sang tab Đặt hàng đúng nhóm, bấm "+" để chọn tuỳ chọn món, bấm thẻ Sự kiện hoặc Tuyển dụng để đọc chi tiết, bấm chuông để mở Thông báo. Khi không tải được thực đơn, màn hình báo lỗi và cho thử lại.

– **Xử lý phía sau**: Lớp `HomeFragment` lấy sản phẩm từ `CatalogStore`, lấy sự kiện từ `GET /api/home` và số thông báo chưa đọc từ `GET /api/me/notifications/unread-count`. Riêng khối Tuyển dụng dùng nội dung có sẵn trong ứng dụng khi Backend chưa có bài viết.

### 4.2.8. Màn hình Thông báo

Màn hình Thông báo được thể hiện ở Hình 4.10.

![Hình 4.10. Màn hình Thông báo](anh_giao_dien/10_thong_bao.png)


– **Mục đích**: Hiển thị các thông báo của tài khoản, ví dụ thông báo được tặng voucher.

– **Bố cục và thành phần chính**: Thanh tiêu đề có nút quay lại và nút "Đọc tất cả". Thông báo được chia theo nhóm Hôm nay, Hôm qua, Trước đó; mỗi dòng có biểu tượng, tiêu đề, nội dung, ngày và chấm nâu nếu chưa đọc.

– **Cách sử dụng**: Bấm một thông báo để đánh dấu đã đọc và mở màn hình liên quan (đơn hàng, ưu đãi hoặc hạng thành viên). Khi không có thông báo, màn hình hiện "Chưa có thông báo nào".

– **Xử lý phía sau**: `NotificationActivity` và `RemoteNotificationRepository` gọi `GET /api/me/notifications`, `PATCH .../{id}/read` và `PATCH .../read-all`. `NotificationDateHelper` phân nhóm ngày theo giờ Việt Nam.

### 4.2.9. Màn hình Đặt hàng theo danh mục và Topping

Hình 4.11 là màn Đặt hàng khi đang ở nhóm Topping.

![Hình 4.11. Màn hình Đặt hàng – nhóm Topping](anh_giao_dien/13_dat_hang_topping.png)


– **Mục đích**: Cho phép khách xem thực đơn theo danh mục và thêm món vào giỏ hàng.

– **Bố cục và thành phần chính**: Đầu màn có tiêu đề, nút giỏ hàng, nút tìm kiếm và dòng địa chỉ giao hàng. Hàng chip danh mục gồm TOPPING, Cà phê phin, Moka pot, French press…; chip đang chọn có màu nâu. Mỗi thẻ món có ảnh, tên, mô tả, giá và nút "+".

– **Cách sử dụng**: Khách bấm chip để tới nhóm món, bấm "+" ở đồ uống để mở tấm tuỳ chọn, hoặc bấm "+" ở topping để thêm topping vào giỏ. Khi thêm thành công, ứng dụng hiện thông báo cùng số món trong giỏ.

– **Xử lý phía sau**: Lớp `OrderFragment` đọc dữ liệu từ `CatalogStore`, vốn được tải từ `GET /api/categories` và `GET /api/products`; topping đi kèm trong dữ liệu sản phẩm. Mỗi món giới hạn 100 ly, giỏ hàng tối đa 50 món khác nhau.

### 4.2.10. Tuỳ chọn món và Chi tiết món

Khi bấm "+" ở một đồ uống, tấm tuỳ chọn mở ra như Hình 4.12.

![Hình 4.12. Tấm tuỳ chọn món](anh_giao_dien/14_tuy_chon_mon.png)

[ẢNH: Màn hình Chi tiết món]


– **Mục đích**: Cung cấp thông tin món, đánh giá của khách và cho phép điều chỉnh ly đồ uống.

– **Bố cục và thành phần chính**: Tấm tuỳ chọn có ảnh và tên món, kích cỡ M/L kèm phụ thu, năm mức đường, mức đá, ô ghi chú, bộ tăng/giảm số lượng và nút "Thêm vào giỏ" kèm giá. Màn Chi tiết món có ảnh, tên, giá, mô tả và khối đánh giá.

– **Cách sử dụng**: Khách chọn các tuỳ chọn, giá trên nút được cập nhật theo size và topping. Khi món chưa có đánh giá, khối đánh giá hiển thị trạng thái rỗng.

– **Xử lý phía sau**: `ProductDetailActivity` tải đánh giá theo trang từ `GET /api/products/{id}/reviews`. `ProductOptionsSheet` chỉ hiện các size, mức đá và topping mà Backend trả về cho món đó; phụ thu size cũng lấy từ dữ liệu sản phẩm.

### 4.2.11. Giỏ hàng

Giỏ hàng được mở từ nút giỏ ở màn Đặt hàng, như Hình 4.13.

![Hình 4.13. Tấm Giỏ hàng](anh_giao_dien/15_gio_hang.png)


– **Mục đích**: Cho phép khách kiểm tra và chỉnh sửa các món trước khi thanh toán.

– **Bố cục và thành phần chính**: Mỗi dòng có ô chọn, ảnh, tên, tuỳ chọn, giá, nút sửa và bộ tăng/giảm số lượng; cuối tấm là tạm tính, liên kết "+ Thêm món khác", tổng tiền và nút "ĐẶT HÀNG".

– **Cách sử dụng**: Khách có thể bỏ chọn một món để chưa đặt món đó. Khi xoá món, ứng dụng hỏi xác nhận kèm ảnh món.

– **Xử lý phía sau**: `CartSheet` thao tác trên `CartRepository`, dữ liệu giỏ được lưu trên thiết bị. Các dòng trùng món và trùng tuỳ chọn được gộp lại.

### 4.2.12. Chọn, thêm và quản lý địa chỉ

Hình 4.14 là hộp chọn địa chỉ khi chưa có địa chỉ, Hình 4.15 là tấm nhập thông tin giao hàng, Hình 4.16 là sổ địa chỉ.

![Hình 4.14. Hộp chọn địa chỉ](anh_giao_dien/11_chon_dia_chi.png) ![Hình 4.15. Thông tin giao hàng](anh_giao_dien/12_thong_tin_giao_hang.png) ![Hình 4.16. Địa chỉ đã lưu](anh_giao_dien/28_dia_chi_da_luu.png)


– **Mục đích**: Giúp khách chọn, thêm và quản lý địa chỉ nhận hàng.

– **Bố cục và thành phần chính**: Hộp "Giao đến" có liên kết "+ Thêm mới", danh sách địa chỉ hoặc dòng "Bạn chưa lưu địa chỉ nào" và hai nút. Tấm Thông tin giao hàng gồm nút "Dùng vị trí hiện tại", nhóm Người nhận, nhóm Địa chỉ, ba chip Nhà/Công ty/Khác, công tắc "Lưu vào sổ địa chỉ" và nút "XÁC NHẬN".

– **Cách sử dụng**: Khách điền các ô có dấu (*) rồi xác nhận. Nếu bấm "Dùng vị trí hiện tại", ứng dụng xin quyền vị trí và gợi ý địa chỉ. Địa chỉ có thể được sửa, xoá hoặc đặt làm mặc định ở màn Địa chỉ đã lưu.

– **Xử lý phía sau**: `AddressRepository` tải sổ địa chỉ từ `GET /api/me/addresses` và lưu đệm theo tài khoản. Khi đặt hàng với địa chỉ mới, `OrderRepository` tạo địa chỉ trên Backend bằng `POST /api/me/addresses`. Vị trí được đổi thành địa chỉ bằng `Geocoder` của Android.

### 4.2.13. Màn hình Thanh toán (Checkout)

Màn hình Thanh toán tổng hợp thông tin đơn hàng trước khi đặt.

[ẢNH: Màn hình Thanh toán đã có phí giao hàng và tổng tiền]


– **Mục đích**: Cho phép khách kiểm tra địa chỉ, cách thanh toán, voucher, số tiền và đặt hàng.

– **Bố cục và thành phần chính**: Màn hình gồm thẻ địa chỉ; ba lựa chọn thanh toán (tiền mặt khi nhận hàng, ví điện tử, thẻ ngân hàng); ô ghi chú tối đa 200 ký tự; dòng voucher; khối tóm tắt tạm tính, phí giao hàng, giảm giá, tổng tiền và nút "Đặt hàng".

– **Cách sử dụng**: Trong lúc chờ Backend, phí giao hàng, giảm giá và tổng tiền hiển thị "Đang tính phí…", nút "Đặt hàng" bị khoá. Nếu lỗi, màn hình cho phép thử lại. Khi giá thay đổi ngay trước lúc đặt, ứng dụng hiện hộp thoại để khách xác nhận tổng tiền mới.

– **Xử lý phía sau**: `CheckoutActivity` gọi `POST /api/orders/preview` để lấy giá và `POST /api/orders` kèm header `Idempotency-Key` để tạo đơn. Cờ `placeOrderInFlight` trong `OrderRepository` ngăn gửi hai đơn cùng lúc.

### 4.2.14. Chọn voucher khi thanh toán

Khách mở danh sách voucher từ dòng "Voucher ưu đãi" ở màn Thanh toán.

[ẢNH: Tấm chọn voucher ở màn Thanh toán]


– **Mục đích**: Cho phép khách chọn một voucher cho đơn hàng.

– **Bố cục và thành phần chính**: Danh sách thẻ voucher gồm mức giảm, tên, điều kiện và hạn sử dụng.

– **Cách sử dụng**: Khách bấm một voucher để áp dụng, bấm lại dòng voucher ở màn Thanh toán để bỏ chọn. Nếu voucher không áp dụng được, ứng dụng báo lý do và tự bỏ chọn.

– **Xử lý phía sau**: `VoucherPickerBottomSheet` lấy voucher từ dữ liệu đã đồng bộ qua `GET /api/me/vouchers`; mã `userVoucherId` được gửi kèm khi xem trước giá và tạo đơn.

### 4.2.15. Màn hình Đặt hàng thành công

Hình 4.17 xuất hiện ngay sau khi Backend tạo đơn thành công.

![Hình 4.17. Màn hình Đặt hàng thành công](anh_giao_dien/16_dat_hang_thanh_cong.png)


– **Mục đích**: Xác nhận đơn hàng đã được tiếp nhận.

– **Bố cục và thành phần chính**: Tiêu đề "Đặt hàng thành công!", bốn bước tiến trình, mã đơn kèm mã QR, tối đa ba món đầu tiên, phí giao hàng, giảm giá, tổng tiền và số Hạt Mộc sẽ nhận khi đơn hoàn thành.

– **Cách sử dụng**: Khách bấm "Theo dõi đơn hàng" để xem đơn hoặc "Về trang chủ".

– **Xử lý phía sau**: `OrderSuccessActivity` nhận mã đơn từ `Intent` và hiển thị dữ liệu đơn do Backend trả về; mã QR được tạo bằng thư viện ZXing.

### 4.2.16. Lịch sử đơn hàng và Chi tiết đơn hàng

Hình 4.18 là danh sách đơn, Hình 4.19 là chi tiết một đơn.

![Hình 4.18. Lịch sử đơn hàng](anh_giao_dien/26_lich_su_don_hang.png) ![Hình 4.19. Chi tiết đơn hàng](anh_giao_dien/17_chi_tiet_don.png)


– **Mục đích**: Giúp khách theo dõi, huỷ hoặc đặt lại đơn.

– **Bố cục và thành phần chính**: Danh sách đơn có bộ lọc Tất cả, Đang xử lý, Hoàn thành, Đã huỷ. Mỗi đơn có mã, thời gian, trạng thái (Chờ xác nhận, Đang chuẩn bị, Hoàn thành, Đã huỷ) và tổng tiền. Chi tiết đơn có món, địa chỉ, cách thanh toán, lịch sử trạng thái và khối tiền.

– **Cách sử dụng**: Đơn chờ xác nhận có nút "Huỷ đơn"; đơn hoàn thành có nút đánh giá và đặt lại. Khi đặt lại, các món còn bán được đưa vào giỏ, món đã ngừng bán bị bỏ qua và được thông báo.

– **Xử lý phía sau**: `OrdersActivity` gọi `GET /api/orders/my` và `POST /api/orders/my/{id}/cancel`; `OrderDetailActivity` gọi `GET /api/orders/{id}/history`.

### 4.2.17. Đánh giá đơn hàng

Hình 4.20 là màn Đánh giá đơn khi chưa có đơn cần đánh giá.

![Hình 4.20. Màn hình Đánh giá đơn](anh_giao_dien/27_danh_gia_don.png)


– **Mục đích**: Thu nhận ý kiến của khách về đơn đã hoàn thành.

– **Bố cục và thành phần chính**: Màn hình có hai tab "Chờ đánh giá" và "Đã đánh giá". Tấm gửi đánh giá có 5 sao, các nhãn gợi ý theo số sao và ô nhận xét tối đa 300 ký tự.

– **Cách sử dụng**: Khách chọn số sao, nhận xét nếu muốn rồi gửi. Gửi thành công, đơn chuyển sang tab "Đã đánh giá" và ứng dụng thông báo số Hạt Mộc được thưởng.

– **Xử lý phía sau**: `RemoteReviewRepository` gọi `POST /api/orders/my/{id}/review` và đọc `beansAwarded` từ phản hồi, sau đó đồng bộ lại số dư.

### 4.2.18. Màn hình Ưu đãi và Đổi Hạt Mộc

Hình 4.21 là danh sách voucher của khách, Hình 4.22 là phần đổi Hạt Mộc.

![Hình 4.21. Ưu đãi – danh sách voucher](anh_giao_dien/18_uu_dai.png) ![Hình 4.22. Ưu đãi – đổi Hạt Mộc](anh_giao_dien/19_doi_hat_moc.png)


– **Mục đích**: Quản lý voucher và đổi Hạt Mộc lấy voucher.

– **Bố cục và thành phần chính**: Hai tab "Khả dụng", "Đã dùng / hết hạn" và hai nút "Ưu đãi", "Đổi Hạt Mộc". Phần Ưu đãi có ô nhập mã và danh sách voucher; phần Đổi Hạt Mộc có số hạt khả dụng, nút "Lịch sử" và voucher kèm số hạt cần đổi.

– **Cách sử dụng**: Khách nhập mã rồi bấm "ÁP DỤNG", hoặc bấm "Dùng ngay" để sang thanh toán. Voucher chưa đủ điểm ghi "Chưa đủ Hạt Mộc". Trước khi đổi, ứng dụng hiện hộp xác nhận số hạt hiện có, sẽ dùng và còn lại.

– **Xử lý phía sau**: `DealsFragment` và `RemoteLoyaltySync` gọi `GET /api/me/vouchers`, `GET /api/vouchers/redeemable`, `POST /api/me/vouchers/claim` và `POST /api/me/vouchers/redeem`.

### 4.2.19. Tab Khác và Lịch sử Hạt Mộc

Tab Khác được thể hiện ở Hình 4.23; tấm Lịch sử Hạt Mộc được thể hiện ở Hình 4.24.

![Hình 4.23. Tab Khác](anh_giao_dien/21_tab_khac.png) ![Hình 4.24. Lịch sử Hạt Mộc](anh_giao_dien/20_lich_su_hat_moc.png)


– **Mục đích**: Tập trung thông tin thành viên, tiện ích và cài đặt.

– **Bố cục và thành phần chính**: Thẻ thành viên có tên khách, hạng, tiến độ và hai nút "Đổi quà", "Quyền lợi". Khối "Hành trình nở hoa" thể hiện bốn hạng. Lưới Tiện ích gồm Lịch sử đặt hàng, Lịch sử Hạt Mộc, Đánh giá đơn, Địa chỉ đã lưu. Phần cuối có nhóm Tài khoản, nhóm Khác và nút Đăng xuất. Tấm Lịch sử Hạt Mộc có ba bộ lọc Tất cả, Đã nhận, Đã dùng.

– **Cách sử dụng**: Khách bấm từng mục để mở màn tương ứng. Tài khoản mới chưa có giao dịch sẽ thấy "Chưa có giao dịch nào".

– **Xử lý phía sau**: `MoreFragment` hiển thị số dư và hạng từ `GET /api/me/membership`; `PointsHistoryBottomSheet` lấy giao dịch từ `GET /api/me/beans/history` và chuyển ghi chú sang tiếng Việt.

### 4.2.20. Các hạng thành viên

Bốn hạng thành viên được thể hiện từ Hình 4.25 đến Hình 4.28.

![Hình 4.25. Hạng Hạt Mầm](anh_giao_dien/22_hang_hat_mam.png) ![Hình 4.26. Hạng Chồi Non](anh_giao_dien/23_hang_choi_non.png) ![Hình 4.27. Hạng Lá Xanh](anh_giao_dien/24_hang_la_xanh.png) ![Hình 4.28. Hạng Hoa Gạo](anh_giao_dien/25_hang_hoa_gao.png)


– **Mục đích**: Giới thiệu mốc điểm và quyền lợi của từng hạng.

– **Bố cục và thành phần chính**: Bốn tab tương ứng Hạt Mầm (0–29), Chồi Non (30–199), Lá Xanh (200–599) và Hoa Gạo (từ 600 Hạt Mộc). Mỗi tab có thẻ hạng với màu và hình cây riêng, danh sách quyền lợi và bảng so sánh các hạng.

– **Cách sử dụng**: Khách chuyển tab để xem từng hạng; hạng hiện tại được đánh dấu bằng nhãn "Hạng hiện tại của bạn".

– **Xử lý phía sau**: `TierActivity` lấy số điểm từ dữ liệu thành viên đã đồng bộ; nội dung quyền lợi hiện được khai báo trong lớp `TierContent` của Client.

### 4.2.21. Chỉnh sửa hồ sơ và Đổi mật khẩu

Hình 4.29 là màn Chỉnh sửa hồ sơ, Hình 4.30 là màn Đổi mật khẩu.

![Hình 4.29. Màn hình Chỉnh sửa hồ sơ](anh_giao_dien/29_chinh_sua_ho_so.png) ![Hình 4.30. Màn hình Đổi mật khẩu](anh_giao_dien/30_doi_mat_khau.png)


– **Mục đích**: Cho phép khách xem, cập nhật thông tin cá nhân và mật khẩu.

– **Bố cục và thành phần chính**: Màn hồ sơ có ảnh đại diện, họ tên, số điện thoại (không thể sửa), email (không thể thay đổi), ngày sinh, giới tính và nút "Lưu thay đổi". Màn Đổi mật khẩu có ba ô mật khẩu và nút "Cập nhật mật khẩu".

– **Cách sử dụng**: Khi Backend chưa có ngày sinh hoặc giới tính, màn hình hiện "Chưa cập nhật". Trong lúc lưu, nút bị khoá; ứng dụng chỉ báo thành công khi Backend xác nhận.

– **Xử lý phía sau**: `EditProfileActivity` gọi `GET` và `PUT /api/users/me`. Màn Đổi mật khẩu mới kiểm tra trên thiết bị, chưa gửi mật khẩu mới lên Backend; hạn chế này được nêu ở mục 6.3. Ảnh đại diện chọn từ thư viện cũng chỉ lưu trên máy.

### 4.2.22. Liên hệ hỗ trợ

Màn hình Liên hệ hỗ trợ được thể hiện ở Hình 4.31.

![Hình 4.31. Màn hình Liên hệ hỗ trợ](anh_giao_dien/32_lien_he_ho_tro.png)


– **Mục đích**: Cung cấp kênh liên hệ và câu trả lời cho các câu hỏi thường gặp.

– **Bố cục và thành phần chính**: Thẻ trạng thái hỗ trợ; bốn kênh hotline, email, fanpage, trụ sở có nút sao chép; danh sách câu hỏi thường gặp.

– **Cách sử dụng**: Khách bấm một kênh để mở ứng dụng tương ứng, bấm biểu tượng để sao chép, bấm câu hỏi để mở rộng câu trả lời.

– **Xử lý phía sau**: `SupportActivity` dùng thông tin khai báo trong `SupportInfo` và `FaqItem`, không gọi API.

### 4.2.23. Về ứng dụng và Điều khoản sử dụng

Hình 4.32 là màn Về ứng dụng, Hình 4.33 là màn Điều khoản sử dụng.

![Hình 4.32. Màn hình Về ứng dụng](anh_giao_dien/31_ve_ung_dung.png) ![Hình 4.33. Màn hình Điều khoản sử dụng](anh_giao_dien/33_dieu_khoan.png)


– **Mục đích**: Cung cấp thông tin phiên bản và các quy định khi dùng ứng dụng.

– **Bố cục và thành phần chính**: Màn Về ứng dụng có logo, số phiên bản, liên kết Điều khoản sử dụng, Chính sách bảo mật và kênh liên hệ. Màn Điều khoản có ngày cập nhật, hàng chip mục lục và nội dung chia theo từng thẻ.

– **Cách sử dụng**: Khách bấm chip để tới nhanh mục cần đọc.

– **Xử lý phía sau**: `AboutActivity` lấy số phiên bản từ cấu hình build; `LegalActivity` đọc nội dung từ `LegalRepository` khai báo trong ứng dụng.

### 4.2.24. Chọn ngôn ngữ và Đăng xuất

Hình 4.34 là tấm chọn ngôn ngữ, Hình 4.35 là hộp xác nhận đăng xuất.

![Hình 4.34. Tấm Chọn ngôn ngữ](anh_giao_dien/34_chon_ngon_ngu.png) ![Hình 4.35. Hộp xác nhận đăng xuất](anh_giao_dien/35_xac_nhan_dang_xuat.png)


– **Mục đích**: Cho phép đổi ngôn ngữ hiển thị và kết thúc phiên đăng nhập.

– **Bố cục và thành phần chính**: Tấm ngôn ngữ có hai lựa chọn Tiếng Việt và English. Hộp đăng xuất có hình ly cà phê vẫy tay, nút "Đăng xuất" dạng viền và nút "Ở lại" tô đậm.

– **Cách sử dụng**: Nút "Ở lại" được làm nổi hơn để hạn chế đăng xuất nhầm. Sau khi đăng xuất, ứng dụng quay về màn Đăng nhập.

– **Xử lý phía sau**: `LocaleHelper` lưu ngôn ngữ và áp dụng tệp `values-en`. `AuthRepository.logout()` xoá token, giỏ hàng và bộ nhớ đệm của tài khoản.

## 4.3. Một số đoạn xử lý tiêu biểu

### 4.3.1. Gọi preview giá tại Thanh toán và bỏ qua phản hồi cũ

Đoạn mã 4.1 trích từ `CheckoutActivity.java` minh hoạ cách Client khoá nút Đặt hàng, gắn số thứ tự yêu cầu `previewRequestSeq` và bỏ qua các phản hồi đến trễ khi người dùng thao tác nhanh.

```java
final int seq = ++previewRequestSeq;
previewInFlight = true;
previewReady = false;
shippingText.setText(R.string.checkout_calculating_fee);
discountText.setText(R.string.checkout_calculating_fee);
totalText.setText(R.string.checkout_calculating_fee);
updatePlaceOrderButtonState();

OrderRepository.previewOrderRemote(this, method, deliveryInfo, note, voucherCode,
        new OrderRepository.PreviewCallback() {
            @Override
            public void onSuccess(int sub, int shipFee, int disc, int tot) {
                if (!UiGuard.isAlive(CheckoutActivity.this) || seq != previewRequestSeq) return;
                previewInFlight = false;
                previewReady = true;
                previewSubtotal = sub;
                previewShippingFee = shipFee;
                previewDiscount = disc;
                previewTotal = tot;
                // Cập nhật số tiền từ Backend và mở khoá nút Đặt hàng
                updatePlaceOrderButtonState();
            }
        });
```
*Đoạn mã 4.1. Kiểm soát thứ tự phản hồi `POST /api/orders/preview` trong `CheckoutActivity.java`*

Giải thích: Mỗi lần gọi `calculateSummary()`, biến `previewRequestSeq` tăng lên 1, đồng thời trạng thái `previewReady = false` làm nút Đặt hàng bị vô hiệu hoá qua `updatePlaceOrderButtonState()`. Khi callback trả về, điều kiện `seq != previewRequestSeq` đảm bảo mọi phản hồi của các yêu cầu cũ đều bị bỏ qua.

### 4.3.2. Đồng bộ ngày sinh và giới tính từ `GET /api/users/me` vào cache theo tài khoản

Đoạn mã 4.2 trích từ `UserRepository.java` cho thấy cách Client chuyển đổi ngày sinh và giới tính từ DTO của Backend, đồng thời gắn bộ nhớ đệm theo từng tài khoản.

```java
public static void cacheFromDto(Context context, UserProfileDto dto) {
    if (context == null || dto == null) return;
    UserProfile existing = getProfile(context);
    String name = dto.name != null ? dto.name.trim() : "";
    String phone = dto.phone != null ? dto.phone.trim() : "";
    String email = dto.email != null ? dto.email.trim() : SessionManager.getEmail(context);
    String birthday = formatBirthdayDisplay(dto.birthday);
    String gender = formatGenderDisplay(dto.gender);
    String avatarUri = (dto.avatarUrl != null && !dto.avatarUrl.trim().isEmpty())
            ? dto.avatarUrl.trim() : existing.avatarUri;
    saveProfile(context, new UserProfile(
            name, phone, email, birthday, gender, avatarUri, existing.points, existing.tier));
}
```
*Đoạn mã 4.2. Ghi đè bộ nhớ đệm hồ sơ từ `UserProfileDto` trong `UserRepository.java`*

Giải thích: Các hàm `formatBirthdayDisplay()` và `formatGenderDisplay()` chuyển định dạng `yyyy-MM-dd` sang `dd/MM/yyyy` và ánh xạ `MALE`/`FEMALE`/`OTHER` sang `Nam`/`Nữ`/`Khác`. Nếu Backend trả về `null`, hai hàm đều trả chuỗi rỗng `""` để giao diện hiển thị `"Chưa cập nhật"` thay vì tự điền dữ liệu giả, và `prefs(context)` tách riêng tệp `SharedPreferences` theo `userId`.

### 4.3.3. Chọn avatar mặc định theo xưng hô Anh/Chị và màu viền theo hạng thành viên

Đoạn mã 4.3 trích từ `AvatarProvider.java` minh hoạ cách hiển thị ảnh đại diện và viền hạng đồng bộ trên thanh điều hướng dưới đáy.

```java
@DrawableRes
public static int defaultDrawableFor(@Nullable String salutation) {
    return SALUTATION_CHI.equals(normalizeSalutation(salutation))
            ? R.drawable.avatar_default_female
            : R.drawable.avatar_default_male;
}

public static int tierRingColor(boolean loggedIn, int beansBalance) {
    if (!loggedIn) return RING_GUEST;
    MemberTier tier = MemberTier.tierOf(beansBalance);
    switch (tier) {
        case CHOI_NON: return RING_CHOI_NON;
        case LA_XANH:  return RING_LA_XANH;
        case HOA_GAO:  return RING_HOA_GAO;
        case HAT_MAM:
        default:       return RING_HAT_MAM;
    }
}
```
*Đoạn mã 4.3. Xác định ảnh mặc định theo xưng hô và màu viền hạng trong `AvatarProvider.java`*

Giải thích: Hàm `normalizeSalutation()` chuẩn hoá cả `"Chị"`, `"Nữ"` và `"FEMALE"` về `SALUTATION_CHI` để hiển thị ảnh nữ (`avatar_default_female`), đồng thời `tierRingColor()` dựa vào số Hạt Mộc xét hạng từ Backend để đổi màu viền vòng tròn tương ứng với 4 hạng thành viên.

### 4.3.4. Vẽ hiệu ứng tuyết rơi bằng `Canvas` và dừng khi tắt hoạt ảnh hệ thống

Đoạn mã 4.4 trích từ `SnowView.java` minh hoạ cách cập nhật vị trí hạt tuyết theo thời gian thực (`dtSec`) và kiểm tra cờ trợ năng hệ thống.

```java
private void advanceFlakes(float dtSec) {
    int h = getHeight();
    if (h <= 0) return;
    for (Flake f : flakes) {
        f.yPx += f.speedPxPerSec * dtSec;
        if (f.yPx > h + f.radiusPx) {
            f.yPx = -f.radiusPx;
            f.xNorm = random.nextFloat();
        }
    }
}

@Override
protected void onDraw(Canvas canvas) {
    super.onDraw(canvas);
    if (!running || isAnimationsDisabled()) return;
    int w = getWidth();
    if (w <= 0) return;
    for (Flake f : flakes) {
        paint.setAlpha(f.alpha);
        canvas.drawCircle(f.xNorm * w, f.yPx, f.radiusPx, paint);
    }
}
```
*Đoạn mã 4.4. Cập nhật và vẽ hiệu ứng tuyết rơi trên `Canvas` trong `SnowView.java`*

Giải thích: Nhờ nhân tốc độ rơi với khoảng thời gian giữa hai khung hình `dtSec`, tốc độ rơi không phụ thuộc vào tần số quét của màn hình; đồng thời `isAnimationsDisabled()` đảm bảo tôn trọng cài đặt tắt hoạt ảnh của người dùng.

## 4.4. Tiểu kết chương 4

Chương 4 đã trình bày kết quả xây dựng ứng dụng Client qua mô tả từng màn hình từ lúc khởi động, xác thực, duyệt thực đơn, thanh toán đến theo dõi đơn hàng, tích Hạt Mộc và quản lý hồ sơ, kèm theo bốn đoạn mã minh hoạ các xử lý kỹ thuật trọng tâm. Các chức năng và luồng xử lý này tiếp tục được kiểm chứng thông qua kiểm thử đơn vị và kiểm thử chức năng trong Chương 5.



# CHƯƠNG 5. KIỂM THỬ ỨNG DỤNG

Chương này trình bày mục tiêu, phương pháp và môi trường kiểm thử ứng dụng Client, kết quả chạy kiểm thử đơn vị (Unit Test) thực tế trên module `:client`, bộ ca kiểm thử chức năng thủ công trên thiết bị và tổng hợp một số lỗi thực tế đã phát hiện, khắc phục trong lịch sử phát triển.

## 5.1. Mục tiêu và phương pháp kiểm thử

Công tác kiểm thử nhằm đảm bảo các xử lý logic nghiệp vụ phía Client (định dạng tiền, kiểm tra hợp lệ biểu mẫu, tính tổng đơn, phân nhóm ngày thông báo, chuyển đổi DTO, dịch thông báo lỗi) cho kết quả đúng và các luồng giao diện kết nối Backend phản hồi hợp lý trong tình huống bình thường cũng như ngoại lệ. Em áp dụng hai phương pháp kiểm thử song song:

– **Kiểm thử đơn vị (Unit Test)**: Sử dụng JUnit 4 (`junit:junit:4.13.2`) chạy tự động trên JVM thông qua Gradle (`:client:testDebugUnitTest`) cho các lớp xử lý thuần Java trong `Client/src/test`.

– **Kiểm thử chức năng thủ công (Manual Functional Testing)**: Cài đặt bản APK debug (`:client:installDebug`) kết nối trực tiếp tới Backend Railway để kiểm tra từng luồng tương tác người dùng trên máy ảo.

## 5.2. Môi trường kiểm thử


– **Máy chủ Backend**: Spring Boot triển khai trên Railway.

– **Thiết bị / Máy ảo kiểm thử**: Máy ảo Pixel 6a (API 37) và [ĐIỀN: thông tin thiết bị thật / phiên bản Android nếu kiểm thử thêm].

– **Công cụ chạy Unit Test**: Gradle Wrapper `9.6.0`, JDK tích hợp Android Studio.

## 5.3. Kiểm thử đơn vị

Trong thư mục `Client/src/test/java/com/coffeeshop/client`, dự án có **20 lớp kiểm thử đơn vị**. Khi thực thi lệnh `.\gradlew.bat :client:testDebugUnitTest --rerun-tasks`, cả **78/78 ca kiểm thử đều đạt, không có ca lỗi hoặc bị bỏ qua**. Kết quả này được lấy từ báo cáo của Gradle ngày 28/12/2026 và thống kê tại Bảng 5.1. Các ca kiểm thử tập trung vào lớp xử lý thuần Java, chưa bao phủ giao diện.

**Bảng 5.1. Kết quả chạy kiểm thử đơn vị (Unit Test) trên module `:client`**

| STT | Lớp kiểm thử | Nội dung kiểm tra chính | Số test | Đạt | Lỗi | Bỏ qua |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: |
| 1 | `ProductListMatchingTest` | Lọc và tìm kiếm sản phẩm theo danh mục/từ khoá | 4 | 4 | 0 | 0 |
| 2 | `CartItemOrderTest` | Chuyển đổi món trong giỏ hàng sang `OrderLine` | 1 | 1 | 0 | 0 |
| 3 | `NotificationDateHelperTest` | Phân nhóm ngày thông báo và định dạng badge số | 3 | 3 | 0 | 0 |
| 4 | `ApiErrorsTest` | Dịch thông báo lỗi Backend sang tiếng Việt | 8 | 8 | 0 | 0 |
| 5 | `ReviewValidatorTest` | Kiểm tra số sao và làm sạch nội dung bình luận | 4 | 4 | 0 | 0 |
| 6 | `VoucherRepositoryTest` | Kiểm tra điều kiện hợp lệ và áp dụng voucher | 2 | 2 | 0 | 0 |
| 7 | `MemberTierTest` | Xác định hạng thành viên theo số Hạt Mộc | 4 | 4 | 0 | 0 |
| 8 | `AddressFormatterTest` | Định dạng hiển thị chuỗi địa chỉ giao hàng | 4 | 4 | 0 | 0 |
| 9 | `CartItemPricingTest` | Tính đơn giá món kèm phụ thu size và topping | 2 | 2 | 0 | 0 |
| 10 | `OrderLineMergerTest` | Gộp các dòng món trùng tuỳ chọn trong giỏ hàng | 3 | 3 | 0 | 0 |
| 11 | `OrderMapperTest` | Ánh xạ `OrderResponseDto` (kèm đường/đá/GMT+7) | 11 | 11 | 0 | 0 |
| 12 | `OrderTotalsTest` | Kiểm tra tính tổng thanh toán từ số liệu Backend | 8 | 8 | 0 | 0 |
| 13 | `SelectedOptionsTest` | Mô tả chuỗi tuỳ chọn đường, đá, size, topping | 5 | 5 | 0 | 0 |
| 14 | `AuthValidationTest` | Kiểm tra hợp lệ họ tên, email, SĐT, ghi chú | 5 | 5 | 0 | 0 |
| 15 | `BirthdayWheelTest` | Kiểm tra bộ chọn ngày sinh dạng cuộn | 2 | 2 | 0 | 0 |
| 16 | `OtpViewModelTest` | Đếm ngược gửi lại OTP và trạng thái xác thực | 5 | 5 | 0 | 0 |
| 17 | `AvatarProviderTest` | Chuẩn hoá xưng hô Anh/Chị và màu viền hạng | 3 | 3 | 0 | 0 |
| 18 | `GreetingProviderTest` | Lời chào theo khung giờ Việt Nam | 1 | 1 | 0 | 0 |
| 19 | `HomePriceFormatTest` | Định dạng giá tiền dấu chấm phân cách nghìn | 1 | 1 | 0 | 0 |
| 20 | `OrderMenuTest` | Tổ chức danh mục và thực đơn đặt hàng | 2 | 2 | 0 | 0 |
| **Tổng** | **20 lớp kiểm thử** |  | **78** | **78** | **0** | **0** |

## 5.4. Kiểm thử chức năng

Ngoài kiểm thử đơn vị, dự án có lớp `MainFlowE2ETest` dùng Espresso cho luồng chính. Lần chạy được ghi lại trong tài liệu của dự án (ngày 16/12/2026, phiên bản 1.0.1, máy ảo Pixel 6a) đạt 10/10 ca. Lần chạy này diễn ra trước khi giao diện được thiết kế lại, vì vậy em xây dựng thêm 24 kịch bản kiểm thử thủ công cho phiên bản hiện tại như Bảng 5.2.

**Bảng 5.2. Kịch bản kiểm thử chức năng thủ công trên thiết bị**

| Mã TC | Chức năng | Các bước thực hiện | Kết quả mong đợi | Kết quả thực tế | Đánh giá |
| :--- | :--- | :--- | :--- | :--- | :--- |
| TC01 | Splash & Onboarding | Mở app lần đầu khi chưa đăng nhập | Hiện Splash 1,5 giây rồi chuyển sang Onboarding 4 trang | [ĐIỀN] | [ĐIỀN] |
| TC02 | Đăng nhập hợp lệ | Nhập đúng email và mật khẩu → bấm Đăng nhập | Vào Trang chủ, tải tên, avatar và địa chỉ từ Backend | [ĐIỀN] | [ĐIỀN] |
| TC03 | Đăng nhập sai mật khẩu | Nhập sai mật khẩu → bấm Đăng nhập | Hiện thông báo lỗi tiếng Việt, không vào Trang chủ | [ĐIỀN] | [ĐIỀN] |
| TC04 | Đăng ký tài khoản mới | Chọn Anh/Chị, ngày sinh, nhập đủ thông tin → Đăng ký | Tạo tài khoản thành công và vào Trang chủ | [ĐIỀN] | [ĐIỀN] |
| TC05 | Đăng ký trùng email | Nhập email đã có → bấm Đăng ký | Báo email đã tồn tại và cho chuyển sang Đăng nhập | [ĐIỀN] | [ĐIỀN] |
| TC06 | Quên mật khẩu & OTP | Bấm Quên mật khẩu → nhập email → nhập sai OTP | Báo lỗi tiếng Việt khi OTP sai/hết hạn; đúng OTP cho đặt lại MK | [ĐIỀN] | [ĐIỀN] |
| TC07 | Xem Trang chủ & Sự kiện | Mở Trang chủ → kéo làm mới → bấm thẻ Sự kiện | Hiện món nổi bật, Sự kiện hiện `content`, bấm mở sheet chi tiết | [ĐIỀN] | [ĐIỀN] |
| TC08 | Duyệt menu & tìm kiếm | Vào tab Đặt hàng → chọn chip danh mục → gõ từ khoá | Danh sách lọc đúng món theo danh mục và từ khoá | [ĐIỀN] | [ĐIỀN] |
| TC09 | Tuỳ chọn đồ uống | Mở món → chọn size L, đường 50%, đá ít, topping, ghi chú | Đơn giá cập nhật theo phụ thu size/topping và thêm vào giỏ | [ĐIỀN] | [ĐIỀN] |
| TC10 | Sửa món trong giỏ hàng | Mở Giỏ hàng → sửa tuỳ chọn / số lượng → kiểm tra tổng | Tuỳ chọn và tạm tính cập nhật đúng trong giỏ | [ĐIỀN] | [ĐIỀN] |
| TC11 | Thanh toán khi chờ preview | Mở Checkout → quan sát dòng phí giao hàng và nút Đặt hàng | Hiện "Đang tính phí…", nút Đặt hàng khoá tới khi có response | [ĐIỀN] | [ĐIỀN] |
| TC12 | Thanh toán đổi địa chỉ / voucher | Đổi địa chỉ hoặc chọn/bỏ voucher tại Checkout | Gọi lại `POST /api/orders/preview`, số tiền cập nhật theo Backend | [ĐIỀN] | [ĐIỀN] |
| TC13 | Voucher không hợp lệ | Chọn/nhập voucher chưa đủ điều kiện đơn tối thiểu | Báo lỗi tiếng Việt từ Backend và bỏ chọn voucher | [ĐIỀN] | [ĐIỀN] |
| TC14 | Giá đổi lúc đặt hàng | Giá Backend thay đổi trước khi bấm Đặt hàng | Hiện dialog xác nhận tổng tiền mới trước khi tạo đơn | [ĐIỀN] | [ĐIỀN] |
| TC15 | Đặt hàng thành công | Bấm Đặt hàng khi preview hợp lệ | Mở màn Đặt hàng thành công, xoá món khỏi giỏ, cập nhật ví voucher | [ĐIỀN] | [ĐIỀN] |
| TC16 | Theo dõi & đặt lại đơn | Mở Lịch sử đơn → vào Chi tiết đơn → bấm Đặt lại | Hiện món và tuỳ chọn; đặt lại đưa các món còn bán vào giỏ | [ĐIỀN] | [ĐIỀN] |
| TC17 | Đánh giá đơn nhận Hạt Mộc | Vào Đánh giá đơn → chọn sao, nhập bình luận → Gửi | Cộng đúng `beansAwarded`, hiện ở tab Đã đánh giá, không cho gửi lại | [ĐIỀN] | [ĐIỀN] |
| TC18 | Đánh giá ở chi tiết món | Mở Chi tiết món vừa đánh giá | Hiện sao trung bình, tổng đánh giá, bình luận và giờ GMT+7 | [ĐIỀN] | [ĐIỀN] |
| TC19 | Nhận & đổi Hạt Mộc lấy voucher | Vào tab Ưu đãi → bấm Đổi ngay → Xác nhận | Trừ đúng Hạt Mộc, voucher xuất hiện trong Kho voucher của tôi | [ĐIỀN] | [ĐIỀN] |
| TC20 | Thông báo & badge chuông | Mở Thông báo → bấm đọc 1 thông báo chưa đọc → quay lại Home | Badge chuông giảm đúng 1, giữ nguyên trạng thái đã đọc | [ĐIỀN] | [ĐIỀN] |
| TC21 | Hồ sơ khi Backend trả null | Đăng nhập tài khoản chưa có ngày sinh/giới tính → mở Sửa hồ sơ | Ô ngày sinh và giới tính hiện "Chưa cập nhật", không có dữ liệu giả | [ĐIỀN] | [ĐIỀN] |
| TC22 | Cập nhật hồ sơ thành công | Đổi tên, ngày sinh, giới tính → bấm Lưu thay đổi | Chỉ báo thành công sau khi `PUT /api/users/me` trả 200 OK | [ĐIỀN] | [ĐIỀN] |
| TC23 | Đổi tài khoản trên cùng máy | Đăng xuất tài khoản A → đăng nhập/đăng ký tài khoản B | Không hiển thị địa chỉ, ngày sinh, giới tính hay giỏ hàng của A | [ĐIỀN] | [ĐIỀN] |
| TC24 | Mất kết nối mạng (Offline) | Tắt Wi-Fi/mạng → tải Trang chủ / Thanh toán / Lưu hồ sơ | Hiện thông báo mất mạng + nút Thử lại, không hiện dữ liệu giả | [ĐIỀN] | [ĐIỀN] |

## 5.5. Một số lỗi gặp phải và cách khắc phục

Trong quá trình phát triển, em ghi nhận và xử lý nhiều lỗi. Bảng 5.3 tổng hợp một số lỗi tiêu biểu, lấy từ lịch sử commit và các báo cáo lỗi trong thư mục `Client/docs/bugs`.

**Bảng 5.3. Một số lỗi tiêu biểu và cách khắc phục**

| STT | Commit | Hiện tượng | Nguyên nhân | Cách khắc phục |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `38ad2a1` | Ứng dụng dừng đột ngột khi mở màn thực đơn | Mã Java đã chuyển sang `RecyclerView` nhưng layout vẫn khai báo `LinearLayout`, gây `ClassCastException` | Đổi thành phần trong tệp XML sang `RecyclerView`, giữ nguyên id |
| 2 | `97e95be`, `7db5624`, `330d5e7` | Có thể gửi hai đơn khi màn Thanh toán bị tạo lại trong lúc đang đặt | Cờ "đang đặt" chỉ nằm trong Activity cũ | Chuyển cờ vào `OrderRepository`, màn mới nhận lại trạng thái và kết quả |
| 3 | `526176e` | Nhiều phản hồi 401 cùng lúc có thể mở chồng nhiều màn Đăng nhập | Không có cờ chống mở lặp | Thêm cờ `loginLaunchPending` trong `AuthExpiredHelper` |
| 4 | `0276bcb` | Số trên chuông thông báo nhảy qua lại và mất trạng thái đã đọc sau khi đồng bộ | Hiển thị số đếm lưu trên máy trước khi có số từ Backend, và khi đồng bộ không giữ danh sách đã đọc | Lưu đệm số chưa đọc của Backend, giữ danh sách mã đã đọc khi đồng bộ |
| 5 | `2e53e29`, `433d2f7` | Hồ sơ hiện ngày sinh mặc định, lưu hồ sơ báo lỗi về số điện thoại | Ứng dụng gán sẵn giá trị mặc định và gửi kèm số điện thoại khi cập nhật | Bỏ giá trị mặc định, hiện "Chưa cập nhật" khi thiếu dữ liệu, không gửi số điện thoại |
| 6 | `ac80271` | Tài khoản mới vẫn thấy địa chỉ của tài khoản trước trên cùng máy | Các tài khoản dùng chung một vùng lưu đệm địa chỉ | Tách vùng lưu đệm theo tài khoản, xoá khi đăng xuất, tải lại từ Backend |
| 7 | `00c1b0f`, `441a0cd` | Màn Thanh toán hiện phí giao hàng khi Backend chưa trả kết quả | Giao diện gán sẵn số tiền, chưa phân biệt trạng thái đang chờ | Hiện "Đang tính phí…", khoá nút đặt hàng, bỏ qua phản hồi cũ |

## 5.6. Tiểu kết chương 5

Chương 5 đã trình bày phương pháp, môi trường và kết quả kiểm thử của Client. Kiểm thử đơn vị gồm 20 lớp với 78 ca đều đạt; 24 kịch bản kiểm thử chức năng được chuẩn bị để xác nhận trên phiên bản hiện tại. Các lỗi tiêu biểu trong quá trình phát triển cũng được tổng hợp kèm nguyên nhân và cách xử lý, làm cơ sở cho phần đánh giá ở Chương 6.


# CHƯƠNG 6. KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN

Chương này tổng kết kết quả đạt được của ứng dụng Client Mộc Miên, kiến thức em học được, các hạn chế còn tồn tại và hướng phát triển tiếp theo.

## 6.1. Kết quả đạt được

Sau quá trình phân tích, thiết kế, cài đặt và phối hợp với phần Backend, ứng dụng Client cơ bản đáp ứng các mục tiêu đề ra:

– Xây dựng được các luồng chính: xem thực đơn, đăng ký, đăng nhập, khôi phục mật khẩu, giỏ hàng, thanh toán, theo dõi và đánh giá đơn, thành viên, voucher, thông báo và hồ sơ.

– Giao diện tiếng Việt theo tông nâu be của Mộc Miên, các màn xác thực có chủ đề riêng và hiệu ứng nhẹ, tắt được theo cài đặt của máy.

– Kết nối Backend qua Retrofit với 28 trong số 38 API đã khai báo, có xử lý token, phiên hết hạn và lỗi mạng.

– Giá thanh toán, voucher, số dư Hạt Mộc và thông báo lấy từ Backend; ứng dụng không còn hiển thị ngày sinh, phí giao hàng hoặc voucher mẫu.

– 78/78 ca kiểm thử đơn vị đạt.

## 6.2. Kiến thức và kỹ năng học được

Thông qua việc phụ trách phần Client, em đã học được nhiều kiến thức và kỹ năng thực tế:

– Lập trình Android bằng Java: vòng đời Activity và Fragment, `RecyclerView`, bottom sheet, vẽ hiệu ứng bằng `Canvas`.

– Làm việc với REST API: gọi bất đồng bộ bằng Retrofit, xử lý phản hồi đến trễ, chống gửi trùng đơn hàng, chuyển lỗi thành thông báo dễ hiểu.

– Quản lý mã nguồn bằng Git theo nhánh, viết commit rõ nội dung và hợp nhất với phần việc của các thành viên khác.

– Thiết kế giao diện thống nhất từ bảng màu, font chữ đến các thành phần dùng chung.

– Trao đổi trong nhóm về định dạng dữ liệu và phạm vi trách nhiệm giữa Client và Backend.

## 6.3. Hạn chế

Qua rà soát mã nguồn, em nhận thấy ứng dụng còn các hạn chế sau:

– **Đổi mật khẩu**: Màn Đổi mật khẩu mới kiểm tra và lưu trên thiết bị, chưa gọi API đổi mật khẩu của Backend.

– **Sổ địa chỉ**: Ứng dụng tải địa chỉ và tạo địa chỉ trên Backend khi đặt hàng, nhưng thao tác sửa, xoá và đặt mặc định mới lưu trên máy.

– **OTP khi đăng ký**: Màn nhập mã đã có sẵn chế độ đăng ký nhưng Backend chưa có API gửi mã, nên email chưa được xác thực lúc tạo tài khoản.

– **Ảnh đại diện**: Ảnh chọn từ thư viện chỉ lưu trên máy vì chưa có API tải ảnh lên.

– **Thanh toán điện tử**: Hai lựa chọn ví điện tử và thẻ ngân hàng đều được gửi lên Backend dưới dạng VietQR, ứng dụng chưa có màn hiển thị mã để khách thanh toán.

– **Nội dung khai báo trong ứng dụng**: Mốc điểm và quyền lợi các hạng, nội dung tuyển dụng dự phòng, thông tin hỗ trợ được viết trong mã nguồn; liên kết mạng xã hội chưa có địa chỉ chính thức.

– **Kiểm thử**: Kiểm thử giao diện tự động chưa được chạy lại sau khi thiết kế lại giao diện, và ứng dụng chưa được thử trên nhiều thiết bị thật.

## 6.4. Hướng phát triển

Từ các hạn chế trên, em dự kiến tiếp tục hoàn thiện ứng dụng theo các hướng sau:

– Kết nối màn Đổi mật khẩu và các thao tác sửa, xoá địa chỉ với API tương ứng của Backend.

– Phối hợp với Backend bổ sung OTP khi đăng ký và tải ảnh đại diện.

– Bổ sung màn thanh toán VietQR và cập nhật trạng thái thanh toán.

– Lấy mốc điểm và quyền lợi hạng từ API `GET /api/tiers` thay cho nội dung khai báo sẵn.

– Cập nhật và chạy lại kiểm thử giao diện tự động, thử trên các thiết bị thật có kích thước màn hình khác nhau.


# TÀI LIỆU THAM KHẢO

[1] Google Android Developers, "App fundamentals and Activity/Fragment lifecycle", Android Developers Documentation, https://developer.android.com/guide/components/fundamentals, Ngày truy cập: [ĐIỀN ngày].

[2] Material Design, "Material Components for Android (v1.12.0)", GitHub / Material Components, https://github.com/material-components/material-components-android, Ngày truy cập: [ĐIỀN ngày].

[3] Square Inc., "Retrofit 2 – A type-safe HTTP client for Android and Java (v2.11.0)", Square Open Source, https://square.github.io/retrofit/, Ngày truy cập: [ĐIỀN ngày].

[4] Google Inc., "Gson – A Java serialization/deserialization library (v2.11.0)", GitHub, https://github.com/google/gson, Ngày truy cập: [ĐIỀN ngày].

[5] Bumptech, "Glide – An image loading and caching library for Android (v4.16.0)", GitHub, https://github.com/bumptech/glide, Ngày truy cập: [ĐIỀN ngày].

[6] ZXing Team, "ZXing Core – Multi-format 1D/2D barcode image processing library (v3.5.3)", GitHub, https://github.com/zxing/zxing, Ngày truy cập: [ĐIỀN ngày].

[7] JUnit Team, "JUnit 4 – Programmer-oriented testing framework for Java (v4.13.2)", JUnit.org, https://junit.org/junit4/, Ngày truy cập: [ĐIỀN ngày].



# PHỤ LỤC

## Phụ lục A. Bảng đầy đủ các API Client sử dụng (`ApiService.java`)

Bảng A.1 liệt kê 38 API được khai báo trong `ApiService.java`. Cột "Đang dùng" cho biết API đã được gọi ở phiên bản hiện tại hay mới khai báo sẵn.

**Bảng A.1. Danh sách API trong ApiService.java**

| STT | Phương thức | Đường dẫn (`/api/...`) | Mục đích | Đang dùng |
| :---: | :--- | :--- | :--- | :---: |
| 1 | `POST` | `auth/login` | Đăng nhập lấy JWT token | Có |
| 2 | `POST` | `auth/register` | Đăng ký tài khoản mới | Có |
| 3 | `POST` | `auth/forgot-password` | Gửi mã OTP khôi phục mật khẩu | Có |
| 4 | `POST` | `auth/reset-password` | Xác thực OTP và đặt mật khẩu mới | Có |
| 5 | `GET` | `categories` | Lấy danh sách danh mục đồ uống | Có |
| 6 | `GET` | `products` | Lấy danh sách sản phẩm và giá/size/topping | Có |
| 7 | `GET` | `products/{id}` | Lấy chi tiết một sản phẩm | Chưa |
| 8 | `GET` | `products/{id}/reviews` | Lấy đánh giá sản phẩm phân trang (`page`, `size`) | Có |
| 9 | `GET` | `products/toppings` | Lấy danh sách topping | Chưa |
| 10 | `POST` | `orders/preview` | Tính tạm tính, phí giao hàng, giảm giá và tổng tiền | Có |
| 11 | `POST` | `orders` | Tạo đơn hàng mới (hỗ trợ header `Idempotency-Key`) | Có |
| 12 | `GET` | `orders/my` | Lấy danh sách đơn hàng của tài khoản hiện tại | Có |
| 13 | `POST` | `orders/my/{id}/cancel` | Gửi yêu cầu huỷ đơn hàng | Có |
| 14 | `POST` | `orders/my/{id}/reorder` | Đặt lại đơn hàng cũ (kèm `Idempotency-Key`) | Chưa |
| 15 | `POST` | `orders/my/{id}/review` | Gửi đánh giá đơn hàng và nhận `beansAwarded` | Có |
| 16 | `GET` | `orders/{id}/history` | Lấy lịch sử thay đổi trạng thái đơn hàng | Có |
| 17 | `GET` | `users/me` | Lấy hồ sơ cá nhân (họ tên, ngày sinh, giới tính…) | Có |
| 18 | `PUT` | `users/me` | Cập nhật hồ sơ cá nhân (`name`, `birthday`, `gender`) | Có |
| 19 | `GET` | `me/addresses` | Lấy sổ địa chỉ giao hàng của tài khoản | Có |
| 20 | `POST` | `me/addresses` | Tạo địa chỉ giao hàng mới | Có |
| 21 | `PUT` | `me/addresses/{id}` | Cập nhật địa chỉ giao hàng | Chưa |
| 22 | `DELETE` | `me/addresses/{id}` | Xoá địa chỉ giao hàng | Chưa |
| 23 | `PATCH` | `me/addresses/{id}/default` | Đặt địa chỉ giao hàng mặc định | Chưa |
| 24 | `GET` | `stores` | Lấy danh sách chi nhánh cửa hàng | Chưa |
| 25 | `GET` | `stores/{storeId}/tables` | Lấy danh sách bàn tại cửa hàng | Chưa |
| 26 | `GET` | `tables/resolve` | Tra cứu thông tin bàn theo mã QR (`code`) | Chưa |
| 27 | `GET` | `me/membership` | Lấy số dư Hạt Mộc, hạng thành viên và tiến độ lên hạng | Có |
| 28 | `GET` | `me/beans/history` | Lấy lịch sử giao dịch Hạt Mộc phân trang | Có |
| 29 | `GET` | `tiers` | Lấy danh sách 4 hạng thành viên và quyền lợi | Chưa |
| 30 | `GET` | `me/vouchers` | Lấy Kho voucher của tôi (`status`, `page`, `size`) | Có |
| 31 | `POST` | `me/vouchers/claim` | Nhận voucher vào ví cá nhân | Có |
| 32 | `GET` | `vouchers/redeemable` | Lấy danh sách voucher có thể đổi bằng Hạt Mộc | Có |
| 33 | `POST` | `me/vouchers/redeem` | Đổi Hạt Mộc lấy voucher (kèm `Idempotency-Key`) | Có |
| 34 | `GET` | `me/notifications` | Lấy danh sách thông báo phân trang | Có |
| 35 | `GET` | `me/notifications/unread-count` | Lấy tổng số thông báo chưa đọc | Có |
| 36 | `PATCH` | `me/notifications/{id}/read` | Đánh dấu 1 thông báo đã đọc | Có |
| 37 | `PATCH` | `me/notifications/read-all` | Đánh dấu tất cả thông báo đã đọc | Có |
| 38 | `GET` | `home` | Lấy dữ liệu Trang chủ (sản phẩm nổi bật, sự kiện, tin tức) | Có |

## Phụ lục B. Cấu trúc thư mục Client

Cấu trúc thư mục được trình bày đến cấp package và thư mục tài nguyên chính.

```text
Client/
├── build.gradle
├── docs/
│   ├── bugs/, e2e/, release/, screenshots/
│   └── report/
└── src/
    ├── main/
    │   ├── AndroidManifest.xml
    │   ├── assets/fonts/
    │   ├── java/com/coffeeshop/client/
    │   │   ├── adapter/
    │   │   ├── catalog/{data, model, ui, viewmodel}/
    │   │   ├── data/{legal, model, payment, remote/dto, session, support}/
    │   │   ├── loyalty/
    │   │   ├── model/
    │   │   └── ui/{auth, common, home/adapter, splash}/
    │   └── res/
    │       ├── drawable/ & drawable-nodpi/
    │       ├── font/
    │       ├── layout/
    │       ├── values/ & values-en/ & values-v29/
    └── test/java/com/coffeeshop/client/
```

## Phụ lục C. Hướng dẫn build và cài đặt APK

1. Mở PowerShell tại thư mục gốc `CoffeeShopApp`, đặt biến `JAVA_HOME` trỏ tới JDK đi kèm Android Studio.
2. Chạy kiểm thử đơn vị:

```powershell
.\gradlew.bat :client:testDebugUnitTest
```

3. Mở máy ảo hoặc kết nối điện thoại, sau đó build và cài bản debug kết nối Backend:

```powershell
.\gradlew.bat :client:installDebug "-PclientBaseUrl=<địa chỉ Backend>/api/"
```

4. Với bản phát hành, khai báo thông tin ký ứng dụng bằng biến môi trường trên máy build rồi chạy script có sẵn. Không ghi mật khẩu keystore vào tệp trong dự án:

```powershell
.\Client\scripts\build-release.ps1
```

5. Cài tệp APK đã build bằng lệnh `adb install -r <đường dẫn APK>`.
