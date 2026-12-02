# UI Test Scenarios (Week 3–4)

Thư mục này chứa hạ tầng Selenium và toàn bộ kịch bản test UI của DevClimb.

## Cấu trúc

```text
backend/src/test/java/ui/
├── base/
│   ├── DriverFactory.java           # ChromeDriver + chặn CDN ngoài
│   ├── BaseUiTest.java              # @BeforeEach mở Chrome, @AfterEach quit()
│   └── FrontendServerExtension.java # tự phục vụ frontend/ tại :5500 nếu chưa có server
├── pages/
│   ├── BasePage.java
│   ├── HomePage.java
│   ├── LoginPage.java
│   ├── RegisterPage.java
│   ├── PuzzlePage.java
│   └── README.md
└── tests/
    ├── DriverSmokeTest.java
    ├── HomePageTest.java
    ├── LoginPageTest.java
    ├── RegisterPageTest.java
    ├── PuzzlePageTest.java
    └── README.md
```

## Kịch bản test (20 test UI)

| Lớp test | Số test | Page Object | Nội dung kiểm thử |
| :--- | :---: | :--- | :--- |
| `DriverSmokeTest` | 1 | — | Chrome mở được, `WebDriverWait` hoạt động |
| `HomePageTest` | 3 | `HomePage` | Trang chủ tải được (title, logo, navbar); bấm `LOGIN` mở trang đăng nhập; bấm `PUZZLES` mở danh sách bài tập |
| `LoginPageTest` | 4 | `LoginPage` | Form + nút OAuth hiển thị; submit rỗng hiện lỗi và không chuyển trang; link "Initialize one" sang Register; link "Recover access" sang Forgot Password |
| `RegisterPageTest` | 3 | `RegisterPage` | Form 4 trường hiển thị; mật khẩu xác nhận không khớp hiện đúng `Passwords do not match`; link "Authenticate here" quay lại Login |
| `PuzzlePageTest` | 9 | `PuzzlePage` | Cấu trúc bảng + 2 dropdown lọc; option Difficulty/Language; render dòng và link `solve?id=...`; phân trang; bấm Next; tìm kiếm theo tiêu đề; lọc `Difficulty=Easy`; trạng thái rỗng |

Tổng: **20 test UI**, tất cả dùng JUnit 5 + `WebDriverWait`, **không có `Thread.sleep()`**.

## Quy ước

- Test UI kế thừa `ui.base.BaseUiTest`; không tự `new ChromeDriver()` trong từng test.
- Không dùng `Thread.sleep()` — mọi chờ đợi dùng `WebDriverWait`.
- Driver được tạo trong `@BeforeEach` và thoát trong `@AfterEach`.
- `FrontendServerExtension` tự phục vụ thư mục `frontend/` tại `http://localhost:5500`
  nếu cổng chưa có server; nếu đang bật Live Server thì dùng luôn server đó.
- `DriverFactory` chặn CDN ngoài (`gstatic`, `googleapis`, `unpkg`) để test chạy offline,
  không phụ thuộc mạng. Tắt bằng `-Dblock.thirdparty=false`.
- `BasePage.click()` cuộn element vào giữa viewport trước khi bấm, có JS click dự phòng.
- Dữ liệu bảng puzzle được nạp bằng API công khai của component
  (`window.puzzleTable.setData(...)`) và stub `window.fetch`, nên test không cần
  backend/MySQL. Test vẫn kiểm tra DOM thật do component render.
- Đăng nhập/đăng ký thành công cần Firebase + backend nên không đưa vào test UI tự động;
  các test chỉ kiểm tra phần client-side ổn định.

## Lệnh chạy

```bash
cd backend

# Toàn bộ test (backend + UI)
mvn test

# Chỉ test UI
mvn test -Dtest="DriverSmokeTest,HomePageTest,LoginPageTest,RegisterPageTest,PuzzlePageTest"

# Một lớp test
mvn test -Dtest=PuzzlePageTest

# Chạy ẩn (CI)
mvn test -Dtest=HomePageTest -Dheadless=true

# Frontend ở cổng khác
mvn test -Dtest=LoginPageTest -Dbase.url=http://127.0.0.1:5501
```

## Kết quả chạy thực tế (02/12/2026)

| Hạng mục | Kết quả |
| :--- | :--- |
| Chrome | `158.0.8127.37` (có giao diện) |
| ChromeDriver | Selenium Manager tự tải `158.0.8127.91` |
| Toàn bộ test | **93 tests, 0 failures, 0 errors, 0 skipped** |
| Test UI | **20 tests, 0 failures, 0 errors** |
| Độ ổn định | 3 lần chạy liên tiếp toàn bộ suite đều PASS |
| `Thread.sleep()` | Không sử dụng |
