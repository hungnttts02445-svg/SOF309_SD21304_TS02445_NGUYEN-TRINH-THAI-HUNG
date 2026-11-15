# BỘ KỊCH BẢN KIỂM THỬ (TEST CASES)

- **Dự án:** DevClimb - Hệ thống viết code và chấm code trực tuyến bằng Judge0
- **Sinh viên:** Nguyễn Trinh Thái Hưng - TS02445 - SD21304
- **Phiên bản:** 1.0 - ngày 14/11/2026
- **Căn cứ:** `docs/SPECIFICATIONS.md` mục 4 (quy tắc nghiệp vụ), mục 7 (DEF-01 - DEF-14) và mã nguồn Controller.
- **Trạng thái:** Toàn bộ ca dưới đây đang ở trạng thái **Chưa chạy** (thiết kế ở Tuần 1). Khi thực thi ở Tuần 2 - 4, cập nhật Pass/Fail/Blocked và ghi mã BUG nếu có.

## QUY ƯỚC

| Ký hiệu | Ý nghĩa |
| :--- | :--- |
| **Tầng Unit** | JUnit 5 + Mockito, mock `HttpServletRequest`, `HttpServletResponse`, DAO và dịch vụ ngoài |
| **Tầng API** | Gọi HTTP thật trên Tomcat 11 + MySQL 8 + Firebase/Judge0 |
| **Tầng UI** | Selenium WebDriver 4 theo Page Object Model trên Chrome |
| **Positive / Negative / Boundary** | Ca hợp lệ / ca lỗi / ca kiểm tra giá trị biên |
| **DEF-xx** | Điểm lệch đã ghi nhận trong `SPECIFICATIONS.md` mục 7, dự kiến Fail khi chạy |
| **—** | Không có ghi chú |

---

## 1. XÁC THỰC - ĐĂNG NHẬP, ĐĂNG KÝ, ĐĂNG XUẤT (FR01, FR02)

| ID | Chức năng | Mô tả | Tầng | Loại | Tiền điều kiện | Các bước thực hiện | Dữ liệu kiểm thử | Kết quả mong đợi | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :---: | :---: | :--- | :--- | :--- | :--- | :---: | :--- |
| **TC_AUTH_01** | Đăng nhập | Đăng nhập thành công bằng email và mật khẩu hợp lệ | UI/API | Positive | U01 active, đã có trên Firebase và DB | 1. Mở `login.html`<br>2. Nhập email, mật khẩu<br>3. Bấm Authenticate | `user01@devclimb.test` / `Pass@1234` | Chuyển tới `/frontend/pages/user/home/index.html`; API 200 trả `userId`, `userName`, `userIsadmin=false`; session được tạo | Chưa chạy | — |
| **TC_AUTH_02** | Đăng nhập | Sai mật khẩu | UI | Negative | U01 tồn tại | 1. Mở `login.html`<br>2. Nhập đúng email, sai mật khẩu<br>3. Bấm Authenticate | `user01@devclimb.test` / `Wrong@999` | Ở lại trang login; `#loginError` hiện "Wrong email or password"; không tạo session | Chưa chạy | DEF-06: SRS mô tả thông báo riêng, mã nguồn dùng chung |
| **TC_AUTH_03** | Đăng nhập | Email chưa tồn tại | UI | Negative | Email không có trên Firebase | 1. Mở `login.html`<br>2. Nhập email lạ, mật khẩu bất kỳ<br>3. Bấm Authenticate | `nobody@devclimb.test` / `Pass@1234` | `#loginError` hiện "Wrong email or password"; không tiết lộ tài khoản có tồn tại hay không | Chưa chạy | DEF-06 |
| **TC_AUTH_04** | Đăng nhập | Thiếu `idToken` trong body | Unit/API | Negative | Không cần đăng nhập | 1. Gửi `POST /auth/login`<br>2. Body `{}` | Body rỗng | HTTP 400; `{"error":"idToken is required"}` | Chưa chạy | — |
| **TC_AUTH_05** | Đăng nhập | `idToken` không hợp lệ hoặc hết hạn | Unit/API | Negative | Không cần đăng nhập | 1. Gửi `POST /auth/login`<br>2. Body chứa token sai | `idToken = "invalid.token.value"` | HTTP 401; `{"error":"Invalid Firebase token"}` | Chưa chạy | — |
| **TC_AUTH_06** | Đăng nhập | Token hợp lệ nhưng chưa có user trong DB | API | Negative | Firebase có tài khoản N01, DB chưa có | 1. Đăng nhập bằng tài khoản N01<br>2. Gọi API login | N01 | HTTP 404; `{"error":"User not found. Please register first."}` | Chưa chạy | — |
| **TC_AUTH_07** | Đăng nhập | Tài khoản đang bị cấm | API | Negative | B01 có `user_isactive=false` | 1. Gọi `POST /auth/login` với token của B01 | B01 | HTTP 403; `{"error":"Account is banned"}`; không tạo session | Chưa chạy | — |
| **TC_AUTH_08** | Đăng nhập | Warning đã hết hạn | API | Negative | W01 có warning `warn_enddate` trong quá khứ | 1. Gọi `POST /auth/login` với token của W01<br>2. Kiểm tra DB | W01 | HTTP 403; `{"error":"Account banned due to expired warning"}`; `user_isactive` chuyển false; warning bị deactivate | Chưa chạy | — |
| **TC_AUTH_09** | Đăng xuất | Đăng xuất khi đang đăng nhập | API | Positive | Đã đăng nhập bằng U01 | 1. Gọi `POST /auth/logout`<br>2. Gọi `GET /auth/me` | Session U01 | Logout trả 200 `{"message":"Logged out"}`; `/auth/me` sau đó trả 401 | Chưa chạy | — |
| **TC_AUTH_10** | Đăng nhập | Đăng nhập Admin phải chuyển đến trang Admin theo vai trò | UI | Negative | A01 là Admin | 1. Mở `login.html`<br>2. Đăng nhập A01<br>3. Quan sát URL sau khi đăng nhập | `admin01@devclimb.test` / `Admin@1234` | Theo SRS/UC01: chuyển tới `/frontend/pages/admin/dashboard/index.html`. Hiện trạng: luôn chuyển `/user/home/index.html` → dự kiến Fail | Chưa chạy | DEF-07 |
| **TC_AUTH_11** | Đăng ký | Đăng ký thành công tài khoản mới | UI/API | Positive | Email và username chưa tồn tại | 1. Mở `register.html`<br>2. Nhập username, email, mật khẩu, xác nhận<br>3. Bấm Register | `newuser01` / `newuser01@devclimb.test` / `Pass@1234` | HTTP 200 trả `userId`, `userName`, `userIsadmin=false`; chuyển `/user/home/index.html`; DB có bản ghi active | Chưa chạy | — |
| **TC_AUTH_12** | Đăng ký | Mật khẩu xác nhận không khớp | UI | Negative | Đang ở form đăng ký | 1. Nhập mật khẩu `Pass@1234`<br>2. Nhập xác nhận `Pass@9999`<br>3. Bấm Register | Mật khẩu khác xác nhận | `#registerError` hiện "Passwords do not match"; không gọi Firebase; không tạo user | Chưa chạy | — |
| **TC_AUTH_13** | Đăng ký | Email đã được đăng ký | UI/API | Negative | Email của U01 đã tồn tại trên Firebase | 1. Nhập email U01, mật khẩu hợp lệ<br>2. Bấm Register | `user01@devclimb.test` / `Pass@1234` | `#registerError` hiện "Email already registered" | Chưa chạy | — |
| **TC_AUTH_14** | Đăng ký | Mật khẩu yếu 5 ký tự (biên dưới) | UI | Boundary | Email mới | 1. Nhập mật khẩu 5 ký tự<br>2. Bấm Register | `Ab@12` | `#registerError` hiện "Password is too weak"; không tạo user | Chưa chạy | — |
| **TC_AUTH_15** | Đăng ký | Mật khẩu đúng 6 ký tự (biên dưới hợp lệ) | UI/API | Boundary | Email mới | 1. Nhập mật khẩu 6 ký tự<br>2. Bấm Register | `Ab@123` | Đăng ký thành công, chuyển trang home | Chưa chạy | — |
| **TC_AUTH_16** | Đăng ký | Thiếu `idToken` | Unit/API | Negative | Không cần đăng nhập | 1. Gửi `POST /auth/register`<br>2. Body chỉ có `username` | `{"username":"newuser"}` | HTTP 400; `{"error":"idToken is required"}` | Chưa chạy | — |
| **TC_AUTH_17** | Đăng ký | `idToken` không hợp lệ | Unit/API | Negative | Không cần đăng nhập | 1. Gửi `POST /auth/register` với token sai | `idToken = "invalid"` | HTTP 401; `{"error":"Invalid Firebase token"}` | Chưa chạy | — |
| **TC_AUTH_18** | Đăng ký | User đã tồn tại theo Firebase UID | API | Negative | U01 đã có bản ghi DB | 1. Gọi `POST /auth/register` bằng token của U01 | Token U01 | HTTP 409; `{"error":"User already exists"}` | Chưa chạy | — |
| **TC_AUTH_19** | Đăng ký | Username đã được người khác dùng | API | Negative | Username `user01` đã tồn tại | 1. Đăng ký email mới với username `user01` | `username = "user01"` | HTTP 409; `{"error":"Username already taken"}` | Chưa chạy | — |
| **TC_AUTH_20** | Đăng ký | Username rỗng hoặc chỉ khoảng trắng thì tự sinh | Unit/API | Boundary | Email mới `new02@devclimb.test` | 1. Gửi đăng ký với `username` rỗng<br>2. Lặp lại với `username = "   "` | `""` và `"   "` | Cả hai tạo user thành công; `userName` được sinh từ phần trước `@` của email (`new02`) | Chưa chạy | — |
| **TC_AUTH_21** | Đăng ký | Username dài 1 ký tự | API | Boundary | Email mới | 1. Đăng ký với username 1 ký tự | `username = "a"` | Tạo user thành công (backend không đặt độ dài tối thiểu) | Chưa chạy | — |
| **TC_AUTH_22** | Đăng xuất | Đăng xuất khi chưa đăng nhập | API | Edge | Không có session | 1. Gọi `POST /auth/logout` | Không session | HTTP 200 `{"message":"Logged out"}`; không ném lỗi | Chưa chạy | — |
| **TC_AUTH_23** | Phiên | `/auth/me` khi chưa đăng nhập | API | Negative | Không có session | 1. Gọi `GET /auth/me` | Không session | HTTP 401; `{"error":"Not authenticated"}` | Chưa chạy | — |
| **TC_AUTH_24** | Phiên | `/auth/me` khi đã đăng nhập | API | Positive | Đã đăng nhập U01 | 1. Gọi `GET /auth/me` | Session U01 | HTTP 200 trả `userId`, `userName`, `userEmail`, `userIsadmin`, `userAvatar`, `teamId` hiện tại | Chưa chạy | — |
| **TC_AUTH_25** | Phiên | Chống session fixation khi đăng nhập | API | Security | Có session trước khi login | 1. Ghi JSESSIONID trước login<br>2. Đăng nhập<br>3. So sánh JSESSIONID | U01 | JSESSIONID phải thay đổi sau khi đăng nhập thành công | Chưa chạy | — |
| **TC_AUTH_26** | Phiên | `/auth/me` phản ánh `teamId` mới sau khi join/leave | API | Positive | U02 đã đăng nhập, chưa có nhóm | 1. Gọi `/auth/me` ghi `teamId=null`<br>2. Join T01<br>3. Gọi `/auth/me` lại | U02, T01 | Lần 2 trả `teamId` của T01; sau khi leave trả `null` | Chưa chạy | — |
| **TC_AUTH_27** | Thông báo | Acknowledge thông báo team ban | API | Positive | U01 đã đăng nhập, có `lastTeamInfo` | 1. Gọi `POST /auth/acknowledge`<br>2. Kiểm tra DB | Session U01 | HTTP 200 `{"message":"Notification acknowledged"}`; `lastTeamInfo` bị xóa | Chưa chạy | — |
| **TC_AUTH_28** | Thông báo | Acknowledge khi chưa đăng nhập | API | Negative | Không có session | 1. Gọi `POST /auth/acknowledge` | Không session | HTTP 401; `{"error":"Not authenticated"}` | Chưa chạy | — |

---

## 2. QUÊN MẬT KHẨU (FR02)

| ID | Chức năng | Mô tả | Tầng | Loại | Tiền điều kiện | Các bước thực hiện | Dữ liệu kiểm thử | Kết quả mong đợi | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :---: | :---: | :--- | :--- | :--- | :--- | :---: | :--- |
| **TC_FPW_01** | Quên mật khẩu | Gửi email đặt lại cho tài khoản tồn tại | UI | Positive | Email U01 tồn tại trên Firebase | 1. Mở `forgot-password.html`<br>2. Nhập email<br>3. Bấm gửi | `user01@devclimb.test` | Ẩn form; hiện "We sent a password reset link to user01@devclimb.test"; Firebase gửi email | Chưa chạy | — |
| **TC_FPW_02** | Quên mật khẩu | Email không tồn tại vẫn hiện thông báo giống hệt | UI | Security | Email lạ | 1. Nhập email không tồn tại<br>2. Bấm gửi | `nobody@devclimb.test` | Hiện cùng thông báo "We sent a password reset link to nobody@devclimb.test"; không lộ email có tồn tại hay không | Chưa chạy | — |
| **TC_FPW_03** | Quên mật khẩu | Để trống email | UI | Boundary | Đang ở form quên mật khẩu | 1. Không nhập email<br>2. Bấm gửi | `""` | `#forgotError` hiện "Please enter your email"; không gọi Firebase | Chưa chạy | — |
| **TC_FPW_04** | Quên mật khẩu | Nút gửi phải bật lại sau khi báo lỗi email rỗng | UI | Negative | Đang ở form quên mật khẩu | 1. Bấm gửi khi email rỗng<br>2. Nhập email hợp lệ<br>3. Quan sát nút gửi | `""` sau đó `user01@devclimb.test` | Nút gửi phải bật lại để người dùng thử lại. Hiện trạng: nút bị disable và không bật lại → dự kiến Fail | Chưa chạy | DEF-11 |
| **TC_FPW_05** | Quên mật khẩu | Email chỉ gồm khoảng trắng | UI | Boundary | Đang ở form quên mật khẩu | 1. Nhập `"   "`<br>2. Bấm gửi | `"   "` | `#forgotError` hiện "Please enter your email"; không gọi Firebase | Chưa chạy | — |
| **TC_FPW_06** | Quên mật khẩu | Email sai định dạng | UI | Negative | Đang ở form quên mật khẩu | 1. Nhập `abc`<br>2. Bấm gửi | `abc` | Theo thiết kế chống dò: vẫn hiện thông báo đã gửi, không lộ lỗi Firebase | Chưa chạy | — |
| **TC_FPW_07** | Quên mật khẩu | Quay lại đăng nhập sau khi gửi thành công | UI | Positive | Đã gửi reset cho U01 | 1. Mở lại `login.html`<br>2. Đăng nhập U01 | U01 | Form login hoạt động bình thường, không bị kẹt trạng thái | Chưa chạy | — |

---

## 3. BÀI TẬP - DANH SÁCH, TÌM KIẾM, LỌC, CHI TIẾT (FR03 - FR06)

| ID | Chức năng | Mô tả | Tầng | Loại | Tiền điều kiện | Các bước thực hiện | Dữ liệu kiểm thử | Kết quả mong đợi | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :---: | :---: | :--- | :--- | :--- | :--- | :---: | :--- |
| **TC_PUZ_01** | Danh sách | Lấy danh sách mặc định | Unit/API | Positive | Có ít nhất 12 puzzle trong DB | 1. Gọi `GET /puzzles` không tham số | Không tham số | HTTP 200; `data` có 10 phần tử; `pagination.page=1`, `limit=10`, `total` đúng, `totalPages` đúng | Chưa chạy | — |
| **TC_PUZ_02** | Phân trang | `page` nhỏ hơn 1 hoặc không phải số | Unit/API | Boundary | Có dữ liệu puzzle | 1. Gọi lần lượt với `page=0`, `page=-3`, `page=abc` | `0`, `-3`, `abc` | Cả ba trả `pagination.page=1` | Chưa chạy | — |
| **TC_PUZ_03** | Phân trang | `limit` nhỏ hơn 1 | Unit/API | Boundary | Có dữ liệu puzzle | 1. Gọi với `limit=0`<br>2. Gọi với `limit=-2`<br>3. Gọi với `limit=1` | `0`, `-2`, `1` | `limit=0` và `-2` bị đưa về 1; `limit=1` trả đúng 1 phần tử | Chưa chạy | — |
| **TC_PUZ_04** | Phân trang | `limit` lớn hơn 100 | Unit/API | Boundary | Có hơn 100 puzzle | 1. Gọi với `limit=101`<br>2. Gọi với `limit=1000` | `101`, `1000` | Cả hai bị giới hạn về `pagination.limit=100` | Chưa chạy | — |
| **TC_PUZ_05** | Phân trang | `limit` đúng biên trên 100 | Unit/API | Boundary | Có hơn 100 puzzle | 1. Gọi với `limit=100` | `100` | Trả tối đa 100 phần tử; `pagination.limit=100` | Chưa chạy | — |
| **TC_PUZ_06** | Phân trang | `limit` không phải số | Unit/API | Negative | Có dữ liệu puzzle | 1. Gọi với `limit=abc` | `abc` | `pagination.limit=10` (giá trị mặc định) | Chưa chạy | — |
| **TC_PUZ_07** | Tìm kiếm | Tìm theo một phần tiêu đề, không phân biệt hoa thường | Unit/API | Positive | PZ01 "Sum Two Numbers" | 1. Gọi `GET /puzzles?search=two`<br>2. Gọi `search=TWO` | `two`, `TWO` | Cả hai trả PZ01; không trả puzzle không khớp | Chưa chạy | — |
| **TC_PUZ_08** | Tìm kiếm | Từ khóa không khớp bài nào | Unit/API | Negative | Có dữ liệu puzzle | 1. Gọi `search=zzzz-not-found` | `zzzz-not-found` | `data=[]`, `pagination.total=0`, `totalPages=0` | Chưa chạy | — |
| **TC_PUZ_09** | Lọc | Lọc theo từng độ khó Easy, Medium, Hard | Unit/API | Positive | Có puzzle ở cả 3 độ khó | 1. Gọi `difficulty=Easy`<br>2. Gọi `Medium`<br>3. Gọi `Hard` | `Easy`, `Medium`, `Hard` | Mỗi lần chỉ trả puzzle đúng độ khó; tổng số khớp dữ liệu seed | Chưa chạy | — |
| **TC_PUZ_10** | Lọc | Độ khó không hợp lệ | Unit/API | Negative | Có dữ liệu puzzle | 1. Gọi `difficulty=Impossible` | `Impossible` | `data=[]`, `total=0` (backend chỉ lọc, không báo lỗi) | Chưa chạy | — |
| **TC_PUZ_11** | Lọc | Lọc theo ngôn ngữ | Unit/API | Positive | PZ01 Python, PZ02 JavaScript, PZ03 PHP | 1. Gọi `language=Python`<br>2. Gọi `language=JavaScript` | `Python`, `JavaScript` | Chỉ trả puzzle đúng ngôn ngữ | Chưa chạy | — |
| **TC_PUZ_12** | Lọc | Kết hợp search + difficulty + language | Unit/API | Positive | PZ01 Easy Python | 1. Gọi `search=sum&difficulty=Easy&language=Python` | Bộ ba tham số | Chỉ trả PZ01; các puzzle không thỏa cả ba điều kiện bị loại | Chưa chạy | — |
| **TC_PUZ_13** | Chi tiết | Lấy chi tiết bài tập theo id hợp lệ | Unit/API | Positive | PZ01 tồn tại | 1. Gọi `GET /puzzles?id=1` | `id=1` | HTTP 200; trả `id`, `title`, `content`, `functionName`, `language`, `difficulty`, `score` đúng PZ01 | Chưa chạy | — |
| **TC_PUZ_14** | Chi tiết | Id không tồn tại | Unit/API | Negative | Không có puzzle id 999999 | 1. Gọi `GET /puzzles?id=999999` | `id=999999` | HTTP 404; `{"error":"Puzzle not found"}` | Chưa chạy | — |
| **TC_PUZ_15** | Chi tiết | Id không phải số | Unit/API | Negative | Không cần dữ liệu | 1. Gọi `GET /puzzles?id=abc` | `id=abc` | HTTP 400; `{"error":"Invalid id format"}` | Chưa chạy | — |
| **TC_PUZ_16** | Giao diện | Hiển thị danh sách bài tập | UI | Positive | Đã đăng nhập U01, có dữ liệu | 1. Mở `user/puzzle/index.html`<br>2. Quan sát danh sách và phân trang | U01 | Mỗi puzzle hiển thị tiêu đề, độ khó, ngôn ngữ, điểm; bấm vào mở trang solve tương ứng | Chưa chạy | — |
| **TC_PUZ_17** | Giao diện | Tìm kiếm và lọc trên giao diện | UI | Positive | Đang ở trang danh sách | 1. Nhập từ khóa vào ô search<br>2. Chọn độ khó<br>3. Quan sát danh sách | `two`, `Easy` | Danh sách cập nhật đúng, không tải lại toàn trang; số lượng khớp API | Chưa chạy | — |
| **TC_PUZ_18** | Giao diện | Không có kết quả tìm kiếm | UI | Negative | Đang ở trang danh sách | 1. Nhập từ khóa không tồn tại<br>2. Quan sát vùng danh sách | `zzzz-not-found` | Hiển thị trạng thái rỗng (empty state) dễ hiểu; không có card lỗi hoặc khoảng trắng vô hạn | Chưa chạy | — |
| **TC_PUZ_19** | Giao diện | Danh sách hiển thị tốt ở độ rộng 375px | UI | NFR | Chrome DevTools | 1. Mở trang puzzle ở 375px<br>2. Kiểm tra tràn ngang và thao tác | Viewport 375px | Không tràn ngang; card và bộ lọc xếp dọc hợp lý; thao tác được bằng cảm ứng | Chưa chạy | NFR02 |

---

## 4. NỘP BÀI VÀ CHẤM CODE (FR07, FR09)

| ID | Chức năng | Mô tả | Tầng | Loại | Tiền điều kiện | Các bước thực hiện | Dữ liệu kiểm thử | Kết quả mong đợi | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :---: | :---: | :--- | :--- | :--- | :--- | :---: | :--- |
| **TC_SUB_01** | Nộp bài | Nộp code đúng toàn bộ testcase | API/UI | Positive | U01 đăng nhập, PZ01 có 2 testcase | 1. Mở trang solve PZ01<br>2. Nhập code đúng<br>3. Bấm Submit | Python: `a,b=map(int,input().split());print(a+b)` | `puzzlepass=true`; `testpassed=2`; `testcount=2`; `testfailed=[]`; progress được lưu | Chưa chạy | — |
| **TC_SUB_02** | Nộp bài | Nộp code sai một testcase | API | Negative | U01 đăng nhập, PZ01 có 2 testcase | 1. Nộp code chỉ đúng testcase 1<br>2. Quan sát kết quả | Code trả `5` cố định | `puzzlepass=false`; `testfailed` có 1 phần tử chứa `input`, `expected`, `got`; không lưu progress | Chưa chạy | — |
| **TC_SUB_03** | Nộp bài | Compile Error | API | Negative | U01 đăng nhập, PZ02 JavaScript | 1. Nộp code sai cú pháp<br>2. Quan sát kết quả | `function solve( {` | `error=true`; `compile_output` có nội dung lỗi; dừng chấm ngay; `puzzlepass=false`; không lưu progress | Chưa chạy | — |
| **TC_SUB_04** | Nộp bài | Runtime Error | API | Negative | U01 đăng nhập, PZ01 | 1. Nộp code chia cho 0<br>2. Quan sát kết quả | `print(1/0)` | `error=true`; `errorMsg` là mô tả Runtime Error; `stderr` có stack trace; `puzzlepass=false` | Chưa chạy | — |
| **TC_SUB_05** | Nộp bài | Time Limit Exceeded | API | Negative | U01 đăng nhập, PZ01 | 1. Nộp vòng lặp vô tận | `while True: pass` | `error=true`; trạng thái testcase là "Time Limit Exceeded"; `puzzlepass=false` | Chưa chạy | — |
| **TC_SUB_06** | Nộp bài | Chưa đăng nhập | API | Negative | Không có session | 1. Gửi `POST /submit` với body hợp lệ | Body PZ01 | HTTP 401; `{"error":"Not authenticated"}` | Chưa chạy | — |
| **TC_SUB_07** | Nộp bài | Nộp lần hai trong vòng dưới 2000ms | Unit/API | Boundary | U01 vừa nộp thành công | 1. Nộp lần 1<br>2. Nộp lần 2 sau khoảng 500ms | Hai request liên tiếp | Request 2 trả HTTP 429; `{"error":"Please wait before submitting again"}` | Chưa chạy | — |
| **TC_SUB_08** | Nộp bài | Nộp lần hai sau đúng 2000ms | Unit/API | Boundary | U01 vừa nộp thành công | 1. Nộp lần 1<br>2. Chờ 2000ms<br>3. Nộp lần 2 | Hai request cách 2000ms | Request 2 được xử lý bình thường, không trả 429 | Chưa chạy | — |
| **TC_SUB_09** | Nộp bài | Source code dài 100.001 ký tự | Unit/API | Boundary | U01 đăng nhập | 1. Gửi `user_code` gồm 100.001 ký tự `a` | Chuỗi 100.001 ký tự | HTTP 400; `{"error":"Source code too large (max 100KB)"}` | Chưa chạy | — |
| **TC_SUB_10** | Nộp bài | Source code rỗng phải bị chặn | Unit/API | Negative | U01 đăng nhập, PZ01 có testcase | 1. Gửi `user_code=""`<br>2. Quan sát phản hồi | `user_code = ""` | Theo SRS/TC006: HTTP 400, không chấm. Hiện trạng: chỉ chặn `null`, chuỗi rỗng vẫn được gửi Judge0 → dự kiến Fail | Chưa chạy | DEF-02 |
| **TC_SUB_11** | Nộp bài | Thiếu `puz_id` hoặc `lang_id` | Unit/API | Negative | U01 đăng nhập | 1. Gửi body thiếu `puz_id`<br>2. Gửi body thiếu `lang_id` | Body khuyết trường | Theo SRS: HTTP 400 với thông báo rõ ràng. Hiện trạng: `NullPointerException`/HTTP 500 → dự kiến Fail | Chưa chạy | DEF-03 |
| **TC_SUB_12** | Nộp bài | Bài tập không có testcase | Unit/API | Negative | U01 đăng nhập, PZ04 không có testcase | 1. Nộp code cho PZ04 | `puz_id` của PZ04 | HTTP 404; `{"error":"No test cases found for this puzzle"}` | Chưa chạy | — |
| **TC_SUB_13** | Nộp bài | `user_code` bằng null | Unit/API | Boundary | U01 đăng nhập | 1. Gửi body với `user_code=null` | `null` | HTTP 400; `{"error":"Source code too large (max 100KB)"}` | Chưa chạy | — |
| **TC_SUB_14** | Ngôn ngữ | `lang_id=1` ánh xạ Python | Unit | Positive | Mock `Judge0Util` | 1. Nộp bài với `lang_id=1`<br>2. Bắt request gửi Judge0 | `lang_id=1` | Payload gửi Judge0 có `language_id=71`; template Python được ghép đúng | Chưa chạy | — |
| **TC_SUB_15** | Ngôn ngữ | `lang_id=2` ánh xạ JavaScript | Unit | Positive | Mock `Judge0Util` | 1. Nộp bài với `lang_id=2`<br>2. Bắt request gửi Judge0 | `lang_id=2` | Payload có `language_id=63`; template JavaScript được ghép đúng | Chưa chạy | — |
| **TC_SUB_16** | Ngôn ngữ | `lang_id` không hợp lệ không được âm thầm đổi thành Python | Unit/API | Negative | U01 đăng nhập | 1. Nộp bài với `lang_id=99`<br>2. Quan sát ngôn ngữ Judge0 | `lang_id=99` | Theo SRS: từ chối với 400. Hiện trạng: âm thầm dùng Python (71) → dự kiến Fail | Chưa chạy | DEF-01 |
| **TC_SUB_17** | Ngôn ngữ | `lang_id=3` ánh xạ PHP | Unit | Positive | Mock `Judge0Util` | 1. Nộp bài với `lang_id=3`<br>2. Bắt request gửi Judge0 | `lang_id=3` | Payload có `language_id=68`; template PHP được ghép đúng | Chưa chạy | — |
| **TC_SUB_18** | Nộp bài | Judge0 lỗi khi gửi bài | Unit | Negative | Mock `Judge0Util.callJudge0` ném exception | 1. Nộp bài hợp lệ<br>2. Quan sát phản hồi | Mock ném `IOException` | HTTP 500; `{"error":"Judge0 submission failed: ..."}`; rate-limit của user được xóa | Chưa chạy | — |
| **TC_SUB_19** | Nộp bài | Judge0 quá thời gian chờ | Unit | Negative | Mock kết quả luôn "Processing" | 1. Nộp bài<br>2. Chờ hết 60 lần poll | Mock processing | HTTP 504; `{"error":"Judge0 timed out after 30s"}`; rate-limit được xóa | Chưa chạy | — |
| **TC_SUB_20** | Trophy | Giải toàn bộ puzzle của contest có trophy | API | Positive | Contest có 2 puzzle; U01 đã giải puzzle còn lại, PZ05 là puzzle cuối chưa giải | 1. Nộp đúng PZ05<br>2. Quan sát response | PZ05 | `puzzlepass=true`; `trophyAwarded=true`; trả `trophyName`, `trophyAvatar`; DB ghi nhận trophy | Chưa chạy | — |
| **TC_SUB_21** | Trophy | Chưa giải hết contest | API | Positive | Contest có 2 puzzle, U01 mới giải 1 | 1. Nộp đúng puzzle đầu tiên<br>2. Quan sát response | PZ05 và puzzle còn lại | Không cấp trophy; trả `contestProgress` gồm `solved`, `total`, `contestId` | Chưa chạy | — |
| **TC_SUB_22** | Trophy | Contest đã kết thúc | API | Negative | Contest có `con_end` trong quá khứ | 1. Nộp đúng puzzle cuối<br>2. Quan sát response | Contest hết hạn | Không cấp trophy dù đủ điều kiện; `trophyAwarded` không xuất hiện | Chưa chạy | — |
| **TC_SUB_23** | Giao diện | Nút Submit chuyển trạng thái Running khi chấm | UI | Positive | U01 đăng nhập, PZ01 | 1. Mở trang solve<br>2. Nhập code<br>3. Bấm Submit<br>4. Quan sát nút | PZ01 | Nút hiển thị "Running" và bị disable cho đến khi có kết quả; không cho bấm lặp | Chưa chạy | — |
| **TC_SUB_24** | Giao diện | Hiển thị kết quả từng testcase | UI | Negative | U01 đăng nhập, PZ01 | 1. Nộp code sai một testcase<br>2. Quan sát vùng `#testCases` | Code sai | Mỗi testcase hiển thị status, time, memory; testcase sai hiển thị input, expected, got | Chưa chạy | — |
| **TC_SUB_25** | Giao diện | Hiển thị Compiler Output khi Compile Error | UI | Negative | U01 đăng nhập, PZ02 | 1. Nộp code sai cú pháp<br>2. Quan sát console | Code lỗi | Hiển thị Compiler Output; trạng thái dừng chấm; người dùng biết lỗi nằm ở code | Chưa chạy | — |
| **TC_SUB_26** | Nộp bài | Nộp lại bài đã pass không tạo bản ghi trùng | API | Positive | U01 đã pass PZ01 | 1. Nộp lại PZ01<br>2. Kiểm tra bảng progress | PZ01 | Progress được cập nhật (upsert), chỉ có một bản ghi cho cặp user + puzzle | Chưa chạy | — |

---

## 5. CHẠY THỬ CODE (FR08)

| ID | Chức năng | Mô tả | Tầng | Loại | Tiền điều kiện | Các bước thực hiện | Dữ liệu kiểm thử | Kết quả mong đợi | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :---: | :---: | :--- | :--- | :--- | :--- | :---: | :--- |
| **TC_RUN_01** | Chạy thử | Trang solve phải có chức năng chạy thử riêng | UI | Negative | U01 đăng nhập, mở PZ01 | 1. Mở trang solve<br>2. Tìm nút Run/Chạy thử<br>3. Quan sát thanh công cụ | PZ01 | Theo FR08: có nút chạy thử không tính điểm. Hiện trạng: chỉ có Submit, không có Run → dự kiến Fail | Chưa chạy | DEF-08 |
| **TC_RUN_02** | Chạy thử | API chạy thử phải tồn tại | API | Negative | U01 đăng nhập | 1. Gửi `POST /api/v1/run` với code hợp lệ<br>2. Quan sát phản hồi | Body code PZ01 | Theo FR08: trả kết quả chạy thử, không lưu progress. Hiện trạng: 404 Not Found → dự kiến Fail | Chưa chạy | DEF-08 |

---

## 6. BẢNG XẾP HẠNG VÀ TÌM NGƯỜI DÙNG (FR10)

| ID | Chức năng | Mô tả | Tầng | Loại | Tiền điều kiện | Các bước thực hiện | Dữ liệu kiểm thử | Kết quả mong đợi | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :---: | :---: | :--- | :--- | :--- | :--- | :---: | :--- |
| **TC_RANK_01** | Danh sách | Lấy danh sách người dùng active | API | Positive | U01, U02 active; B01 bị ban | 1. Gọi `GET /users`<br>2. Kiểm tra từng dòng | Không tham số | HTTP 200; chỉ trả user active; mỗi dòng có `displayName`, `avatar`, `isAdmin`, `groupName`, `totalScore`, `totalPuzzles` | Chưa chạy | — |
| **TC_RANK_02** | Xếp hạng | Danh sách phải sắp theo điểm giảm dần | API | Negative | U01 có 30 điểm, U02 có 10 điểm, U03 có 20 điểm | 1. Gọi `GET /users`<br>2. Kiểm tra thứ tự `totalScore` | Bộ điểm 30, 10, 20 | Theo FR10: thứ tự 30 → 20 → 10. Hiện trạng: sắp theo tên A-Z → dự kiến Fail | Chưa chạy | DEF-09 |
| **TC_RANK_03** | Tìm kiếm | Tìm theo một phần tên, không phân biệt hoa thường | API | Positive | U01 tên "Nguyen Van An" | 1. Gọi `search=an`<br>2. Gọi `search=AN` | `an`, `AN` | Cả hai trả U01 và các user có tên chứa "an" | Chưa chạy | — |
| **TC_RANK_04** | Tìm kiếm | Từ khóa không khớp | API | Negative | Có dữ liệu user | 1. Gọi `search=zzzz` | `zzzz` | `data=[]`, `total=0`, `totalPages=0` | Chưa chạy | — |
| **TC_RANK_05** | Phân trang | `page` biên và không hợp lệ | API | Boundary | Có dữ liệu user | 1. Gọi `page=0`, `page=-1`, `page=abc` | `0`, `-1`, `abc` | Cả ba trả `pagination.page=1` | Chưa chạy | — |
| **TC_RANK_06** | Phân trang | `limit` biên và không hợp lệ | API | Boundary | Có dữ liệu user | 1. Gọi `limit=0`<br>2. Gọi `limit=101`<br>3. Gọi `limit=abc` | `0`, `101`, `abc` | `0→1`, `101→100`, `abc→10` | Chưa chạy | — |
| **TC_RANK_07** | Danh sách | Không trả tài khoản bị ban | API | Security | B01 bị ban | 1. Gọi `GET /users?status` mặc định<br>2. Tìm B01 trong kết quả | B01 | B01 không xuất hiện trong danh sách | Chưa chạy | — |
| **TC_RANK_08** | Giao diện | Bảng xếp hạng và tìm kiếm trên UI | UI | Positive | Đã đăng nhập U01 | 1. Mở `user-search/index.html`<br>2. Quan sát bảng<br>3. Nhập tên vào ô tìm kiếm | U01 | Bảng hiển thị hạng, tên, điểm, số bài; tìm kiếm lọc đúng và không reload trang | Chưa chạy | — |

---

## 7. NHÓM - XEM, TẠO, THAM GIA, RỜI, QUẢN LÝ (FR11)

| ID | Chức năng | Mô tả | Tầng | Loại | Tiền điều kiện | Các bước thực hiện | Dữ liệu kiểm thử | Kết quả mong đợi | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :---: | :---: | :--- | :--- | :--- | :--- | :---: | :--- |
| **TC_TEAM_01** | Tạo nhóm | Tạo nhóm thành công | API/UI | Positive | U02 đăng nhập, chưa có nhóm | 1. Mở form tạo nhóm<br>2. Nhập tên, mô tả<br>3. Bấm tạo | `name = "Alpha"`, `isPublic = true` | HTTP 200 trả `teamId`; `message="Team created"`; U02 là chủ nhóm; nhóm xuất hiện trong danh sách | Chưa chạy | — |
| **TC_TEAM_02** | Tạo nhóm | Tên nhóm rỗng, toàn khoảng trắng hoặc quá 100 ký tự | Unit/API | Boundary | U02 chưa có nhóm | 1. Gửi tên `""`<br>2. Gửi `"   "`<br>3. Gửi chuỗi 101 ký tự | Ba giá trị trên | Cả ba trả HTTP 400; `{"error":"Team name must be 1-100 characters"}` | Chưa chạy | — |
| **TC_TEAM_03** | Tạo nhóm | Tên nhóm đúng 100 ký tự | Unit/API | Boundary | U02 chưa có nhóm | 1. Gửi tên gồm đúng 100 ký tự | Chuỗi 100 ký tự | Tạo nhóm thành công; tên được lưu đủ 100 ký tự | Chưa chạy | — |
| **TC_TEAM_04** | Tạo nhóm | Người dùng đang là chủ nhóm khác | API | Negative | U01 là chủ T01 | 1. Gửi tạo nhóm mới | `name = "New Team"` | HTTP 400; `{"error":"You already own a team. Disband it first."}` | Chưa chạy | — |
| **TC_TEAM_05** | Tạo nhóm | Tên nhóm trùng nhóm đã tồn tại | API | Negative | T01 tên "Alpha" tồn tại; U02 chưa có nhóm | 1. Tạo nhóm tên "Alpha" | `name = "Alpha"` | HTTP 409; `{"error":"A team with this name already exists"}`; U02 vẫn chưa có nhóm | Chưa chạy | — |
| **TC_TEAM_06** | Tạo nhóm | Thành viên nhóm khác tạo nhóm mới với tên không trùng | API | Positive | U03 là thành viên T01, không phải chủ | 1. Tạo nhóm tên "Delta" | `name = "Delta"` | U03 rời T01 và trở thành chủ "Delta"; T01 vẫn còn | Chưa chạy | Hành vi được mô tả trong mục 4.9 |
| **TC_TEAM_07** | Tạo nhóm | Tạo nhóm trùng tên không được làm mất nhóm cũ | API | Negative | U03 là thành viên T01; "Alpha" đã tồn tại | 1. U03 tạo nhóm tên "Alpha"<br>2. Kiểm tra tư cách thành viên T01 | `name = "Alpha"` | Phải trả 409 và U03 vẫn thuộc T01. Hiện trạng: U03 bị rời T01 trước khi kiểm tra trùng tên → dự kiến Fail | Chưa chạy | DEF-10 |
| **TC_TEAM_08** | Tham gia | Tham gia nhóm công khai thành công | API/UI | Positive | U02 chưa có nhóm, T01 public | 1. Mở danh sách nhóm<br>2. Bấm Join T01 | `teamId` của T01 | HTTP 200; `message="Joined team"`; U02 có `teamId=T01`; thành viên T01 tăng 1 | Chưa chạy | — |
| **TC_TEAM_09** | Tham gia | Thiếu `teamId` | Unit/API | Negative | U02 chưa có nhóm | 1. Gửi body `{}` tới `/teams/join` | Body rỗng | HTTP 400; `{"error":"teamId is required"}` | Chưa chạy | — |
| **TC_TEAM_10** | Tham gia | `teamId` không phải số | Unit/API | Negative | U02 chưa có nhóm | 1. Gửi `teamId = "abc"` | `"abc"` | HTTP 400; `{"error":"Invalid teamId"}` | Chưa chạy | — |
| **TC_TEAM_11** | Tham gia | Nhóm không tồn tại | API | Negative | U02 chưa có nhóm | 1. Gửi `teamId = 999999` | `999999` | HTTP 404; `{"error":"Team not found"}` | Chưa chạy | — |
| **TC_TEAM_12** | Tham gia | Nhóm riêng tư | API | Negative | U02 chưa có nhóm, T02 private | 1. Gửi join T02 | `teamId` của T02 | HTTP 400; `{"error":"This team is private. Cannot join."}` | Chưa chạy | — |
| **TC_TEAM_13** | Tham gia | Đang là thành viên nhóm khác | API | Negative | U03 đang thuộc T01 | 1. Gửi join T03 | `teamId` của T03 | HTTP 400; `{"error":"Already in a team. Leave it first."}` | Chưa chạy | — |
| **TC_TEAM_14** | Tham gia | Đang là chủ nhóm | API | Negative | U01 là chủ T01 | 1. Gửi join T03 | `teamId` của T03 | HTTP 400; `{"error":"You own a team. Transfer ownership or disband first."}` | Chưa chạy | — |
| **TC_TEAM_15** | Rời nhóm | Thành viên rời nhóm thành công | API | Positive | U03 là thành viên T01 | 1. Gửi `POST /teams/leave`<br>2. Gọi `/auth/me` | Session U03 | HTTP 200 `{"message":"Left team"}`; `teamId=null`; thành viên T01 giảm 1 | Chưa chạy | — |
| **TC_TEAM_16** | Rời nhóm | Người dùng chưa thuộc nhóm nào | API | Negative | U02 chưa có nhóm | 1. Gửi `POST /teams/leave` | Session U02 | HTTP 400; `{"error":"Not in a team"}` | Chưa chạy | — |
| **TC_TEAM_17** | Rời nhóm | Chủ nhóm rời nhóm | API | Negative | U01 là chủ T01 | 1. Gửi `POST /teams/leave` | Session U01 | HTTP 400; `{"error":"You are the owner. Transfer ownership or disband the team first."}` | Chưa chạy | — |
| **TC_TEAM_18** | Sửa nhóm | Chủ nhóm cập nhật tên, avatar, trạng thái công khai | API | Positive | U01 là chủ T01 | 1. Gửi `PUT /teams/update`<br>2. Kiểm tra chi tiết nhóm | `name="Alpha 2"`, `isPublic=false` | HTTP 200 `{"message":"Team updated"}`; chi tiết nhóm phản ánh dữ liệu mới | Chưa chạy | — |
| **TC_TEAM_19** | Sửa nhóm | Thành viên thường cố sửa nhóm | API | Negative | U03 là thành viên T01 | 1. Gửi `PUT /teams/update` | `name="Hacked"` | HTTP 403; `{"error":"Only the team owner can edit"}` | Chưa chạy | — |
| **TC_TEAM_20** | Sửa nhóm | Đổi tên trùng nhóm khác | API | Negative | T01 và T03 cùng tồn tại | 1. U01 đổi tên T01 thành "Gamma" | `name="Gamma"` | HTTP 409; `{"error":"A team with this name already exists"}` | Chưa chạy | — |
| **TC_TEAM_21** | Sửa nhóm | Đổi tên rỗng hoặc quá 100 ký tự | Unit/API | Boundary | U01 là chủ T01 | 1. Gửi `name=""`<br>2. Gửi `name` 101 ký tự | Hai giá trị trên | Cả hai trả HTTP 400; `{"error":"Team name must be 1-100 characters"}` | Chưa chạy | — |
| **TC_TEAM_22** | Shoutout | Cập nhật shoutout đúng 500 ký tự | Unit/API | Boundary | U01 là chủ T01 | 1. Gửi `PUT /teams/shoutout` với 500 ký tự | Chuỗi 500 ký tự | HTTP 200 `{"message":"Shoutout updated"}`; dữ liệu lưu đủ 500 ký tự | Chưa chạy | — |
| **TC_TEAM_23** | Shoutout | Shoutout 501 ký tự | Unit/API | Boundary | U01 là chủ T01 | 1. Gửi shoutout 501 ký tự | Chuỗi 501 ký tự | HTTP 400; `{"error":"Shoutout must be at most 500 characters"}` | Chưa chạy | — |
| **TC_TEAM_24** | Shoutout | Thiếu trường shoutout | Unit/API | Negative | U01 là chủ T01 | 1. Gửi body `{}` | Body rỗng | HTTP 400; `{"error":"shoutout is required"}` | Chưa chạy | — |
| **TC_TEAM_25** | Chuyển chủ | Chuyển quyền sở hữu cho thành viên | API | Positive | U01 là chủ T01, U03 là thành viên | 1. Gửi `PUT /teams/transfer`<br>2. Kiểm tra owner | `newOwnerId` của U03 | HTTP 200 `{"message":"Ownership transferred"}`; `ownerId` của T01 là U03 | Chưa chạy | — |
| **TC_TEAM_26** | Chuyển chủ | Chuyển cho người không phải thành viên | API | Negative | U01 là chủ T01, U02 ngoài nhóm | 1. Gửi transfer cho U02 | `newOwnerId` của U02 | HTTP 400; `{"error":"New owner must be a team member"}` | Chưa chạy | — |
| **TC_TEAM_27** | Chuyển chủ | Thiếu `newOwnerId` | Unit/API | Negative | U01 là chủ T01 | 1. Gửi body `{}` | Body rỗng | HTTP 400; `{"error":"newOwnerId is required"}` | Chưa chạy | — |
| **TC_TEAM_28** | Kick | Chủ nhóm kick thành viên | API | Positive | U01 là chủ T01, U03 là thành viên | 1. Gửi `POST /teams/kick`<br>2. Kiểm tra U03 | `userId` của U03 | HTTP 200 `{"message":"Member kicked"}`; U03 có `teamId=null` | Chưa chạy | — |
| **TC_TEAM_29** | Kick | Chủ nhóm tự kick chính mình | API | Negative | U01 là chủ T01 | 1. Gửi kick với `userId` của U01 | `userId` của U01 | HTTP 400; `{"error":"Cannot kick yourself"}` | Chưa chạy | — |
| **TC_TEAM_30** | Kick | Kick người không thuộc nhóm | API | Negative | U01 là chủ T01, U02 ngoài nhóm | 1. Gửi kick U02 | `userId` của U02 | HTTP 400; `{"error":"User is not a member of your team"}` | Chưa chạy | — |
| **TC_TEAM_31** | Giải tán | Chủ nhóm giải tán nhóm | API | Positive | U01 là chủ T01 | 1. Gửi `DELETE /teams/disband`<br>2. Kiểm tra T01 và thành viên | Session U01 | HTTP 200 `{"message":"Team disbanded"}`; T01 không còn hoạt động; thành viên có `teamId=null` | Chưa chạy | — |
| **TC_TEAM_32** | Giải tán | Thành viên thường giải tán nhóm | API | Negative | U03 là thành viên T01 | 1. Gửi `DELETE /teams/disband` | Session U03 | HTTP 403; `{"error":"Only the team owner can disband"}` | Chưa chạy | — |
| **TC_TEAM_33** | Phân quyền | Gọi API nhóm khi chưa đăng nhập | API | Security | Không có session | 1. Gọi lần lượt create, join, leave, kick, update, shoutout, transfer, disband | Không session | Tất cả trả HTTP 401; `{"error":"Not authenticated"}` | Chưa chạy | — |
| **TC_TEAM_34** | Dữ liệu | Body không phải JSON hợp lệ | API | Negative | U01 đăng nhập | 1. Gửi body `not-a-json` tới `/teams/create` | `not-a-json` | HTTP 400; `{"error":"Invalid JSON"}` | Chưa chạy | — |
| **TC_TEAM_35** | Danh sách | Danh sách nhóm mặc định và tìm theo tên | API | Positive | Có T01, T02, T03 | 1. Gọi `GET /teams`<br>2. Gọi `GET /teams?search=alpha` | Không tham số, `alpha` | Mặc định sắp theo `team_id`; tìm kiếm chỉ trả nhóm có tên khớp; mỗi dòng có `memberCount`, `totalSolved` | Chưa chạy | — |
| **TC_TEAM_36** | Danh sách | Sắp xếp theo số thành viên và số bài giải | API | Positive | T01, T02, T03 có số liệu khác nhau | 1. Gọi `sortBy=members&order=asc`<br>2. Gọi `sortBy=solved`<br>3. Gọi `sortBy=solved&order=asc` | Ba bộ tham số | Thứ tự tăng/giảm đúng theo `memberCount` hoặc `totalSolved`; mặc định `solved` là giảm dần | Chưa chạy | — |
| **TC_TEAM_37** | Chi tiết | Xem chi tiết nhóm | API | Positive | T01 có 2 thành viên | 1. Gọi `GET /teams?id=T01` | `id` của T01 | HTTP 200; trả `memberCount=2`, `totalSolved`, `throughput`, `members`, `topMembers` tối đa 6 và có `rank` | Chưa chạy | — |
| **TC_TEAM_38** | Chi tiết | Id nhóm sai định dạng | API | Negative | Không cần dữ liệu | 1. Gọi `GET /teams?id=abc` | `abc` | HTTP 400; `{"error":"Invalid teamId format"}` | Chưa chạy | — |
| **TC_TEAM_39** | Chi tiết | Nhóm không tồn tại hoặc đã bị giải tán | API | Negative | Không có nhóm id 999999 | 1. Gọi `GET /teams?id=999999` | `999999` | HTTP 404; `{"error":"Team not found"}` | Chưa chạy | — |
| **TC_TEAM_40** | Thống kê | Thiếu hoặc sai id thống kê | API | Negative | Không cần dữ liệu | 1. Gọi `/teams/stats`<br>2. Gọi `/teams/stats?id=abc` | Không id, `abc` | Lần 1: 400 `{"error":"Missing team id"}`; lần 2: 400 `{"error":"Invalid team id"}` | Chưa chạy | — |
| **TC_TEAM_41** | Thống kê | Biểu đồ hôm nay chia 4 khung giờ | API | Positive | T01 có dữ liệu giải bài hôm nay | 1. Gọi `/teams/stats?id=T01&type=today` | `type=today` | HTTP 200; trả 4 khung 00-06, 06-12, 12-18, 18-00 với số bài giải tương ứng | Chưa chạy | — |
| **TC_TEAM_42** | Giao diện | Tạo nhóm trên giao diện | UI | Positive | U02 đăng nhập, chưa có nhóm | 1. Mở `user/team-create/index.html`<br>2. Nhập tên<br>3. Bấm tạo | `name="Team UI"` | Tạo thành công, chuyển tới trang nhóm; nhóm hiển thị tên và chủ nhóm | Chưa chạy | — |
| **TC_TEAM_43** | Giao diện | Tham gia và rời nhóm trên giao diện | UI | Positive | U02 chưa có nhóm, T01 public | 1. Mở `team-search`<br>2. Join T01<br>3. Mở trang nhóm, bấm Leave | U02, T01 | Join thành công, thành viên tăng; Leave thành công, giao diện cập nhật không cần reload | Chưa chạy | — |
| **TC_TEAM_44** | Giao diện | Chủ nhóm sửa thông tin, shoutout, kick, giải tán | UI | Positive | U01 là chủ T01, U03 là thành viên | 1. Sửa tên nhóm<br>2. Cập nhật shoutout<br>3. Kick U03<br>4. Giải tán nhóm | T01, U03 | Mỗi thao tác thành công, giao diện phản ánh ngay; giải tán có hộp thoại xác nhận trước khi xóa | Chưa chạy | — |

---

## 8. QUẢN TRỊ BÀI TẬP - CRUD (FR12 - FR14)

| ID | Chức năng | Mô tả | Tầng | Loại | Tiền điều kiện | Các bước thực hiện | Dữ liệu kiểm thử | Kết quả mong đợi | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :---: | :---: | :--- | :--- | :--- | :--- | :---: | :--- |
| **TC_CRUD_01** | Danh sách | Admin lấy danh sách bài tập có phân trang và lọc | API | Positive | A01 đăng nhập | 1. Gọi `GET /admin/puzzles`<br>2. Gọi với `search=sum&difficulty=Easy` | A01 | HTTP 200; `data` có `languageId`, `contestId`; phân trang và lọc đúng | Chưa chạy | — |
| **TC_CRUD_02** | Chi tiết | Admin xem chi tiết bài tập | API | Positive | PZ01 tồn tại | 1. Gọi `GET /admin/puzzle?id=1` | `id=1` | HTTP 200; trả đủ `id`, `title`, `content`, `functionName`, `language`, `languageId`, `difficulty`, `score`, `contestId` | Chưa chạy | — |
| **TC_CRUD_03** | Chi tiết | Thiếu `id` khi xem chi tiết | API | Negative | A01 đăng nhập | 1. Gọi `GET /admin/puzzle` | Không id | HTTP 400; `{"error":"id is required"}` | Chưa chạy | — |
| **TC_CRUD_04** | Tạo | Độ khó phải thuộc Easy, Medium, Hard | Unit/API | Negative | A01 đăng nhập | 1. Tạo puzzle với `difficulty="Impossible"`<br>2. Kiểm tra DB | `Impossible` | Theo quy tắc 4.10: HTTP 400. Hiện trạng: chấp nhận và lưu → dự kiến Fail | Chưa chạy | DEF-04 |
| **TC_CRUD_05** | Tạo | Điểm số không được âm | Unit/API | Negative | A01 đăng nhập | 1. Tạo puzzle với `score=-10`<br>2. Kiểm tra DB | `score=-10` | Theo quy tắc 4.10: HTTP 400. Hiện trạng: chấp nhận và lưu → dự kiến Fail | Chưa chạy | DEF-05 |
| **TC_CRUD_06** | Tạo | Tạo bài tập hợp lệ, kiểm tra giá trị mặc định | API | Positive | A01 đăng nhập | 1. Tạo puzzle chỉ có `title`, `content`, `functionName`, `difficulty`<br>2. Không gửi `score`, `languageId`, `contestId` | `title="New Puzzle"`, `difficulty="Easy"` | HTTP 200; `message="Puzzle created"`; `score=0`; `languageId`/`contestId` null | Chưa chạy | — |
| **TC_CRUD_07** | Tạo | Thiếu tiêu đề | Unit/API | Negative | A01 đăng nhập | 1. Gửi body không có `title` | Body không title | HTTP 400; `{"error":"title is required"}` | Chưa chạy | — |
| **TC_CRUD_08** | Tạo | Tiêu đề toàn khoảng trắng | Unit/API | Boundary | A01 đăng nhập | 1. Gửi `title="   "` | `"   "` | HTTP 400; `{"error":"title is required"}` | Chưa chạy | — |
| **TC_CRUD_09** | Tạo | Tiêu đề dài 1 ký tự | API | Boundary | A01 đăng nhập | 1. Tạo puzzle với `title="A"` | `"A"` | Tạo thành công; tiêu đề lưu là "A" | Chưa chạy | — |
| **TC_CRUD_10** | Chi tiết | `id` không phải số | API | Negative | A01 đăng nhập | 1. Gọi `GET /admin/puzzle?id=abc` | `abc` | HTTP 400; `{"error":"Invalid id"}` | Chưa chạy | — |
| **TC_CRUD_11** | Chi tiết | Bài tập không tồn tại | API | Negative | A01 đăng nhập | 1. Gọi `GET /admin/puzzle?id=999999` | `999999` | HTTP 404; `{"error":"Puzzle not found"}` | Chưa chạy | — |
| **TC_CRUD_12** | Sửa | Cập nhật bài tập thành công | API | Positive | PZ01 tồn tại | 1. Gửi `PUT /admin/puzzle?id=1`<br>2. Chỉ gửi `title` và `score` | `title="Sum Updated"`, `score=25` | HTTP 200 `{"message":"Puzzle updated"}`; chỉ hai trường thay đổi, các trường khác giữ nguyên | Chưa chạy | — |
| **TC_CRUD_13** | Sửa | Bài tập không tồn tại | API | Negative | A01 đăng nhập | 1. Gửi `PUT /admin/puzzle?id=999999` | `999999` | HTTP 404; `{"error":"Puzzle not found"}` | Chưa chạy | — |
| **TC_CRUD_14** | Sửa | Thiếu `id` khi sửa | API | Negative | A01 đăng nhập | 1. Gửi `PUT /admin/puzzle` | Không id | HTTP 400; `{"error":"id is required"}` | Chưa chạy | — |
| **TC_CRUD_15** | Sửa | `id` không phải số khi sửa | API | Negative | A01 đăng nhập | 1. Gửi `PUT /admin/puzzle?id=abc` | `abc` | HTTP 400; `{"error":"Invalid id"}` | Chưa chạy | — |
| **TC_CRUD_16** | Xóa | Xóa bài tập thành công | API | Positive | PZ01 tồn tại | 1. Gửi `DELETE /admin/puzzle?id=1`<br>2. Gọi lại GET | `id=1` | HTTP 200 `{"message":"Puzzle deleted"}`; GET sau đó trả 404 | Chưa chạy | — |
| **TC_CRUD_17** | Xóa | Thiếu `id` khi xóa | API | Negative | A01 đăng nhập | 1. Gửi `DELETE /admin/puzzle` | Không id | HTTP 400; `{"error":"id is required"}` | Chưa chạy | — |
| **TC_CRUD_18** | Xóa | `id` không phải số khi xóa | API | Negative | A01 đăng nhập | 1. Gửi `DELETE /admin/puzzle?id=abc` | `abc` | HTTP 400; `{"error":"Invalid id"}` | Chưa chạy | — |
| **TC_CRUD_19** | Phân quyền | Chặn Guest và User khỏi API Admin | API | Security | Có tài khoản guest, U01, A01 | 1. Gọi `/admin/puzzles` khi không đăng nhập<br>2. Gọi khi đăng nhập U01<br>3. Gọi khi đăng nhập A01 | Ba vai trò | Guest: 401 `Not authenticated`; User: 403 `Forbidden. Admin access required.`; Admin: 200 | Chưa chạy | — |
| **TC_CRUD_20** | Ngôn ngữ | Admin lấy danh sách ngôn ngữ | API | Positive | A01 đăng nhập | 1. Gọi `GET /admin/languages` | Không tham số | HTTP 200; `data` gồm các ngôn ngữ với `id`, `name` | Chưa chạy | — |
| **TC_CRUD_21** | Giao diện | Tạo bài tập trên dashboard Admin | UI | Positive | A01 đăng nhập | 1. Mở dashboard<br>2. Mở form puzzle<br>3. Nhập dữ liệu hợp lệ<br>4. Lưu | `title="UI Puzzle"`, `difficulty="Easy"` | Puzzle mới xuất hiện trong bảng ngay, không cần reload; thông báo thành công | Chưa chạy | — |
| **TC_CRUD_22** | Giao diện | Validation tiêu đề rỗng trên form | UI | Negative | A01 đăng nhập | 1. Mở form puzzle<br>2. Để trống title<br>3. Bấm lưu | `title=""` | Form báo lỗi, không gửi request, không tạo puzzle | Chưa chạy | — |
| **TC_CRUD_23** | Giao diện | Sửa bài tập trên dashboard | UI | Positive | PZ01 tồn tại | 1. Mở chi tiết PZ01<br>2. Sửa title, score<br>3. Lưu | `title="Edited"`, `score=15` | Bảng cập nhật giá trị mới; API trả `Puzzle updated` | Chưa chạy | — |
| **TC_CRUD_24** | Giao diện | Xác nhận trước khi xóa bài tập | UI | Positive | PZ01 tồn tại | 1. Bấm xóa PZ01<br>2. Bấm Hủy trong hộp thoại<br>3. Lặp lại và bấm Đồng ý | PZ01 | Hủy: puzzle vẫn còn; Đồng ý: puzzle bị xóa và biến mất khỏi bảng | Chưa chạy | — |

---

## 9. QUẢN TRỊ TESTCASE (FR15)

| ID | Chức năng | Mô tả | Tầng | Loại | Tiền điều kiện | Các bước thực hiện | Dữ liệu kiểm thử | Kết quả mong đợi | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :---: | :---: | :--- | :--- | :--- | :--- | :---: | :--- |
| **TC_TCM_01** | Danh sách | Lấy testcase theo puzzle | API | Positive | PZ01 có 2 testcase | 1. Gọi `GET /admin/testcases?puzzle=1` | `puzzle=1` | HTTP 200; `data` có 2 phần tử với `tcId`, `input`, `output`, `puzId` | Chưa chạy | — |
| **TC_TCM_02** | Danh sách | Thiếu tham số `puzzle` | API | Negative | A01 đăng nhập | 1. Gọi `GET /admin/testcases` | Không tham số | HTTP 400; `{"error":"puzzle is required"}` | Chưa chạy | — |
| **TC_TCM_03** | Danh sách | `puzzle` không phải số | API | Negative | A01 đăng nhập | 1. Gọi `?puzzle=abc` | `abc` | HTTP 400; `{"error":"Invalid puzzle id"}` | Chưa chạy | — |
| **TC_TCM_04** | Chi tiết | Xem một testcase | API | Positive | Testcase id 1 tồn tại | 1. Gọi `GET /admin/testcase?id=1` | `id=1` | HTTP 200; trả `tcId`, `input`, `output`, `puzId` | Chưa chạy | — |
| **TC_TCM_05** | Chi tiết | Thiếu `id` | API | Negative | A01 đăng nhập | 1. Gọi `GET /admin/testcase` | Không id | HTTP 400; `{"error":"id is required"}` | Chưa chạy | — |
| **TC_TCM_06** | Tạo | `puzId` phải tồn tại | Unit/API | Negative | A01 đăng nhập | 1. Tạo testcase với `puzId=999999`<br>2. Kiểm tra DB | `puzId=999999` | Theo quy tắc 4.11: trả 404/400 và không tạo. Hiện trạng: không kiểm tra, tạo bản ghi hoặc lỗi FK 500 → dự kiến Fail | Chưa chạy | DEF-12 |
| **TC_TCM_07** | Tạo | `input` và `output` phải bắt buộc | Unit/API | Negative | A01 đăng nhập, PZ01 tồn tại | 1. Tạo testcase chỉ có `puzId`, không có input/output<br>2. Kiểm tra DB | Body thiếu hai trường | Theo quy tắc 4.11: HTTP 400. Hiện trạng: tạo thành công với giá trị null → dự kiến Fail | Chưa chạy | DEF-13 |
| **TC_TCM_08** | Tạo | Tạo testcase đầy đủ | API | Positive | PZ01 tồn tại | 1. Gửi `POST /admin/testcase` với `puzId`, `input`, `output` | `2 3`, `5` | HTTP 200; `message="Testcase created"`; trả `tcId`; testcase xuất hiện trong danh sách PZ01 | Chưa chạy | — |
| **TC_TCM_09** | Tạo | Thiếu `puzId` | Unit/API | Negative | A01 đăng nhập | 1. Gửi body chỉ có input/output | Body thiếu puzId | HTTP 400; `{"error":"puzId is required"}` | Chưa chạy | — |
| **TC_TCM_10** | Sửa | Cập nhật testcase thành công | API | Positive | Testcase id 1 tồn tại | 1. Gửi `PUT /admin/testcase?id=1`<br>2. Chỉ gửi `output` | `output="10"` | HTTP 200 `{"message":"Testcase updated"}`; chỉ output thay đổi | Chưa chạy | — |
| **TC_TCM_11** | Sửa | Testcase không tồn tại | API | Negative | A01 đăng nhập | 1. Gửi `PUT /admin/testcase?id=999999` | `999999` | HTTP 404; `{"error":"Testcase not found"}` | Chưa chạy | — |
| **TC_TCM_12** | Sửa | Thiếu `id` khi sửa | API | Negative | A01 đăng nhập | 1. Gửi `PUT /admin/testcase` | Không id | HTTP 400; `{"error":"id is required"}` | Chưa chạy | — |
| **TC_TCM_13** | Xóa | Xóa testcase thành công | API | Positive | Testcase id 1 tồn tại | 1. Gửi `DELETE /admin/testcase?id=1`<br>2. Gọi lại danh sách | `id=1` | HTTP 200 `{"message":"Testcase deleted"}`; testcase biến mất khỏi danh sách | Chưa chạy | — |
| **TC_TCM_14** | Xóa | Thiếu `id` khi xóa | API | Negative | A01 đăng nhập | 1. Gửi `DELETE /admin/testcase` | Không id | HTTP 400; `{"error":"id is required"}` | Chưa chạy | — |
| **TC_TCM_15** | Xóa | `id` không phải số khi xóa | API | Negative | A01 đăng nhập | 1. Gửi `DELETE /admin/testcase?id=abc` | `abc` | HTTP 400; `{"error":"Invalid id"}` | Chưa chạy | — |
| **TC_TCM_16** | Phân quyền | Chặn Guest và User khỏi API testcase | API | Security | Có guest, U01, A01 | 1. Gọi `/admin/testcases?puzzle=1` với ba vai trò | Ba vai trò | Guest: 401; User: 403; Admin: 200 | Chưa chạy | — |
| **TC_TCM_17** | Giao diện | Thêm và xóa testcase trên dashboard | UI | Positive | A01 đăng nhập, PZ01 tồn tại | 1. Mở phần testcase của PZ01<br>2. Thêm dòng input/output<br>3. Lưu<br>4. Xóa một dòng | PZ01 | Testcase mới hiển thị trong danh sách; xóa thành công và không còn trong danh sách | Chưa chạy | — |

---

## 10. QUẢN TRỊ NGƯỜI DÙNG (FR16)

| ID | Chức năng | Mô tả | Tầng | Loại | Tiền điều kiện | Các bước thực hiện | Dữ liệu kiểm thử | Kết quả mong đợi | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :---: | :---: | :--- | :--- | :--- | :--- | :---: | :--- |
| **TC_USR_01** | Danh sách | Mặc định chỉ trả user active | API | Positive | U01, U02 active; B01 banned | 1. Gọi `GET /admin/users` | Không tham số | HTTP 200; chỉ có user active; mỗi dòng có `userName`, `userEmail`, `userIsadmin`, `userIsactive`, `groupName` | Chưa chạy | — |
| **TC_USR_02** | Danh sách | Lọc user bị ban | API | Positive | B01 banned | 1. Gọi `?status=banned` | `status=banned` | Chỉ trả user có `userIsactive=false`, gồm B01 | Chưa chạy | — |
| **TC_USR_03** | Danh sách | Lấy tất cả trạng thái | API | Positive | Có active và banned | 1. Gọi `?status=all` | `status=all` | Trả cả active và banned; `pagination.total` bằng tổng | Chưa chạy | — |
| **TC_USR_04** | Tìm kiếm | Tìm user theo tên hoặc email | API | Positive | U01 tên "Nguyen Van An" | 1. Gọi `?search=an`<br>2. Gọi `?search=user01@` | `an`, `user01@` | Kết quả lọc đúng, không phân biệt hoa thường | Chưa chạy | — |
| **TC_USR_05** | Chi tiết | Xem user theo id | API | Positive | U01 tồn tại | 1. Gọi `GET /admin/user?id=1` | `id=1` | HTTP 200; trả đủ thông tin U01, không có mật khẩu | Chưa chạy | — |
| **TC_USR_06** | Chi tiết | Xem user theo username | API | Positive | U01 tồn tại | 1. Gọi `GET /admin/user?username=user01` | `username=user01` | HTTP 200; trả đúng U01 | Chưa chạy | — |
| **TC_USR_07** | Chi tiết | Xem user theo email | API | Positive | U01 tồn tại | 1. Gọi `GET /admin/user?email=user01@devclimb.test` | Email U01 | HTTP 200; trả đúng U01 | Chưa chạy | — |
| **TC_USR_08** | Cấm | Cấm user với id không tồn tại | API | Negative | A01 đăng nhập | 1. Gửi `PUT /admin/user/ban?id=999999`<br>2. Kiểm tra phản hồi | `id=999999` | Theo quy tắc 4.12: HTTP 404 `User not found`. Hiện trạng: trả 200 `User banned` → dự kiến Fail | Chưa chạy | DEF-14 |
| **TC_USR_09** | Cấm | Thiếu `id` khi cấm | API | Negative | A01 đăng nhập | 1. Gửi `PUT /admin/user/ban` | Không id | HTTP 400; `{"error":"id is required"}` | Chưa chạy | — |
| **TC_USR_10** | Cấm | `id` không phải số khi cấm | API | Negative | A01 đăng nhập | 1. Gửi `?id=abc` | `abc` | HTTP 400; `{"error":"Invalid id"}` | Chưa chạy | — |
| **TC_USR_11** | Cấm | User bị cấm không thể đăng nhập | API | Security | U02 active | 1. Ban U02<br>2. Đăng nhập lại U02 | U02 | Ban trả 200 `User banned`; login sau đó trả 403 `Account is banned`; DB `user_isactive=false` | Chưa chạy | — |
| **TC_USR_12** | Mở lại | Mở lại tài khoản bị cấm | API | Positive | U02 đang bị ban | 1. Gửi `PUT /admin/user/reactivate?id=U02`<br>2. Đăng nhập lại | U02 | HTTP 200 `User reactivated`; `user_isactive=true`; login thành công | Chưa chạy | — |
| **TC_USR_13** | Vô hiệu hóa | Xóa mềm người dùng | API | Positive | U03 active | 1. Gửi `DELETE /admin/user?id=U03`<br>2. Kiểm tra DB và đăng nhập | U03 | HTTP 200 `User deactivated`; bản ghi vẫn còn trong DB; `user_isactive=false`; login trả 403 | Chưa chạy | — |
| **TC_USR_14** | Chi tiết | Thiếu cả id, username, email | API | Negative | A01 đăng nhập | 1. Gọi `GET /admin/user` | Không tham số | HTTP 400; `{"error":"Provide id, username, or email"}` | Chưa chạy | — |
| **TC_USR_15** | Chi tiết | Không tìm thấy user | API | Negative | Không có user khớp | 1. Gọi `?username=khongtontai` | `khongtontai` | HTTP 404; `{"error":"User not found"}` | Chưa chạy | — |
| **TC_USR_16** | Phân quyền | Chặn Guest và User khỏi API quản trị user | API | Security | Có guest, U01, A01 | 1. Gọi `/admin/users` với ba vai trò | Ba vai trò | Guest: 401; User: 403; Admin: 200 | Chưa chạy | — |
| **TC_USR_17** | Giao diện | Danh sách, lọc và tìm user trên dashboard | UI | Positive | A01 đăng nhập | 1. Mở tab Users<br>2. Lọc Active/Banned/All<br>3. Tìm theo tên | A01 | Bảng cập nhật đúng; badge trạng thái hiển thị rõ; không reload trang | Chưa chạy | — |
| **TC_USR_18** | Giao diện | Ban và reactivate trên giao diện | UI | Positive | A01 đăng nhập, U02 active | 1. Bấm Ban U02<br>2. Xác nhận<br>3. Bấm Reactivate U02 | U02 | Badge chuyển Banned rồi Active; thông báo thành công; dữ liệu khớp API | Chưa chạy | — |

---

## 11. YÊU CẦU PHI CHỨC NĂNG (NFR01 - NFR05)

| ID | Chức năng | Mô tả | Tầng | Loại | Tiền điều kiện | Các bước thực hiện | Dữ liệu kiểm thử | Kết quả mong đợi | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :---: | :---: | :--- | :--- | :--- | :--- | :---: | :--- |
| **TC_NFR_01** | Hiệu năng | API danh sách bài tập phản hồi dưới 3 giây | API | NFR | Backend và DB chạy ổn định | 1. Gọi `GET /puzzles` 10 lần<br>2. Ghi thời gian từng lần | 10 request tuần tự | Cả 10 lần có thời gian phản hồi nhỏ hơn 3000ms; không có lần nào quá 3s | Chưa chạy | NFR01 |
| **TC_NFR_02** | Hiệu năng | Trang login và puzzle tải dưới 3 giây | UI | NFR | Frontend chạy cổng 5500 | 1. Mở login, đo bằng Performance API<br>2. Mở puzzle, đo tương tự | Chrome, mạng local | `loadEventEnd` nhỏ hơn 3000ms ở cả hai trang | Chưa chạy | NFR01 |
| **TC_NFR_03** | Tương thích | Giao diện dùng được ở 375px | UI | NFR | Chrome DevTools | 1. Đặt viewport 375x812<br>2. Kiểm tra login, puzzle, solve | 375px | Không tràn ngang; nút và ô nhập thao tác được; nội dung không chồng lấn | Chưa chạy | NFR02 |
| **TC_NFR_04** | Tương thích | Giao diện dùng được ở 1366px | UI | NFR | Chrome DevTools | 1. Đặt viewport 1366x768<br>2. Kiểm tra login, puzzle, dashboard | 1366px | Bố cục đúng, không có khoảng trắng bất thường, bảng không tràn | Chưa chạy | NFR02 |
| **TC_NFR_05** | Bảo mật | API không trả mật khẩu hoặc token | API | Security | Đã đăng nhập U01 | 1. Gọi `/auth/me`, `/users`, `/admin/users`<br>2. Tìm `password`, `hash`, `idToken` trong JSON | Ba endpoint | Không có trường mật khẩu, hash hoặc token trong bất kỳ phản hồi nào | Chưa chạy | NFR03 |
| **TC_NFR_06** | Bảo mật | API Admin trả đúng 401 và 403 | API | Security | Có guest, U01, A01 | 1. Gọi `/admin/puzzles` với ba vai trò<br>2. Kiểm tra body lỗi | Ba vai trò | Guest 401 `Not authenticated`; User 403 `Forbidden. Admin access required.`; Admin 200 | Chưa chạy | NFR03 |
| **TC_NFR_07** | Ổn định | 20 request đồng thời tới danh sách bài tập | API | NFR | Backend chạy ổn định | 1. Gửi 20 request `GET /puzzles` đồng thời<br>2. Kiểm tra mã trạng thái | 20 request | Không có 5xx; tất cả trả 200; dữ liệu phân trang nhất quán | Chưa chạy | NFR04 |
| **TC_NFR_08** | Giao diện | Không có lỗi JavaScript trên luồng chính | UI | NFR | Chrome, mở DevTools Console | 1. Đăng nhập<br>2. Mở puzzle<br>3. Nộp bài<br>4. Quan sát Console | U01, PZ01 | Không có lỗi `Uncaught` hoặc tài nguyên 404 trên luồng chính | Chưa chạy | NFR05 |

---

## 12. TỔNG HỢP SỐ LƯỢNG

| Nhóm | Số ca | Khoảng ID |
| :--- | :---: | :--- |
| Xác thực | 28 | TC_AUTH_01 - TC_AUTH_28 |
| Quên mật khẩu | 7 | TC_FPW_01 - TC_FPW_07 |
| Bài tập | 19 | TC_PUZ_01 - TC_PUZ_19 |
| Nộp bài | 26 | TC_SUB_01 - TC_SUB_26 |
| Chạy thử code | 2 | TC_RUN_01 - TC_RUN_02 |
| Xếp hạng, tìm người dùng | 8 | TC_RANK_01 - TC_RANK_08 |
| Nhóm | 44 | TC_TEAM_01 - TC_TEAM_44 |
| Quản trị bài tập | 24 | TC_CRUD_01 - TC_CRUD_24 |
| Quản trị testcase | 17 | TC_TCM_01 - TC_TCM_17 |
| Quản trị người dùng | 18 | TC_USR_01 - TC_USR_18 |
| Phi chức năng | 8 | TC_NFR_01 - TC_NFR_08 |
| **Tổng** | **201** | — |

### 12.1. Phân bổ theo tầng

| Tầng chính | Số ca | Ghi chú |
| :--- | :---: | :--- |
| Unit (gồm Unit và Unit/API) | 49 | Chạy bằng JUnit 5 + Mockito ở Tuần 2 |
| API (gồm API và API/UI) | 113 | Chạy trên Tomcat + MySQL + Firebase/Judge0 |
| UI (gồm UI và UI/API) | 39 | Chạy bằng Selenium POM ở Tuần 3 - 4 |
| **Tổng** | **201** | Một ca có thể được kiểm chứng ở nhiều tầng; số trên là tầng chính |

### 12.2. Phân bổ theo loại

| Loại | Số ca |
| :--- | :---: |
| Positive | 68 |
| Negative | 92 |
| Boundary | 23 |
| Security | 10 |
| NFR | 7 |
| Edge | 1 |
| **Tổng** | **201** |

> Ghi chú: các con số phân bổ ở mục 12.1 và 12.2 được đếm trực tiếp từ 201 dòng ca kiểm thử trong tài liệu này. Khi bổ sung ca mới hoặc chuyển ca sang tầng khác, cập nhật lại bảng tổng hợp.
