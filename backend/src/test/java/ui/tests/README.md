# UI Test Scenarios (Week 3–4)

Thư mục này chứa hạ tầng Selenium và toàn bộ kịch bản test UI của DevClimb.
Từ Tuần 4, bộ test UI chạy bằng **TestNG 7.10.2**; unit test controller ở Tuần 2
vẫn giữ **JUnit 5** và chạy song song trong cùng lệnh `mvn test`.

## Cấu trúc

```text
backend/src/test/java/ui/
├── base/
│   ├── DriverFactory.java        # ChromeDriver + chặn CDN ngoài
│   ├── BaseUiTest.java           # @BeforeMethod mở Chrome, @AfterMethod quit()
│   └── FrontendServer.java       # tự phục vụ frontend/ tại :5500 nếu chưa có server
├── listeners/
│   └── TestListener.java         # ITestListener: chụp ảnh khi test fail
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

`testng.xml` đặt ở thư mục gốc dự án, khai báo listener và 5 lớp test UI.
File dùng một `<test>` gồm cả hai nhóm; khi cần chạy riêng thì truyền
`-Dgroups=smoke` hoặc `-Dgroups=regression`.

## Kịch bản test (26 lượt chạy TestNG)

| Lớp test | Số test | Nhóm | Page Object | Nội dung kiểm thử |
| :--- | :---: | :--- | :--- | :--- |
| `DriverSmokeTest` | 1 | smoke | — | Chrome mở được, `WebDriverWait` hoạt động |
| `HomePageTest` | 3 | smoke, regression | `HomePage` | Trang chủ tải được (title, logo, navbar); bấm `LOGIN` mở trang đăng nhập; bấm `PUZZLES` mở danh sách bài tập |
| `LoginPageTest` | 8 | smoke, regression | `LoginPage` | Form + nút OAuth hiển thị; submit rỗng hiện lỗi; `@DataProvider` 4 tài khoản (3 sai + 1 hợp lệ); link "Initialize one" sang Register; link "Recover access" sang Forgot Password |
| `RegisterPageTest` | 5 | smoke, regression | `RegisterPage` | Form 4 trường hiển thị; `@DataProvider` 3 bộ (2 sai + 1 hợp lệ); link "Authenticate here" quay lại Login |
| `PuzzlePageTest` | 9 | smoke, regression | `PuzzlePage` | Cấu trúc bảng + 2 dropdown lọc; option Difficulty/Language; render dòng và link `solve?id=...`; phân trang; bấm Next; tìm kiếm theo tiêu đề; lọc `Difficulty=Easy`; trạng thái rỗng |

Tổng: **26 lượt test** (8 smoke + 18 regression). Trong đó `LoginPageTest`
có 8 lượt và `RegisterPageTest` có 5 lượt nhờ `@DataProvider` chạy cùng một
kịch bản với nhiều bộ dữ liệu. Khi chạy `-Dgroups=regression`, TestNG tự chạy
thêm 5 test smoke đang là điều kiện của `dependsOnMethods`, nên báo **23 lượt**
(18 regression + 5 điều kiện). Tất cả dùng `WebDriverWait`, **không có
`Thread.sleep()`**.

## Kỹ thuật TestNG đã áp dụng

| Kỹ thuật | Vị trí | Mục đích |
| :--- | :--- | :--- |
| `@Test(groups = ...)` | Cả 5 lớp test | Tách nhóm `smoke` (kiểm tra nhanh) và `regression` (kiểm tra sâu) |
| `dependsOnMethods` | `LoginPageTest`, `RegisterPageTest`, `PuzzlePageTest` | Chỉ chạy test phụ thuộc khi test nền đã PASS |
| `@DataProvider` | `LoginPageTest.loginAccounts`, `RegisterPageTest.registrationAccounts` | Đăng nhập: 3 bộ sai + 1 bộ hợp lệ; đăng ký: 2 bộ sai + 1 bộ hợp lệ |
| `ITestListener` | `ui.listeners.TestListener` | Tự chụp ảnh màn hình vào `screenshots/` khi test fail |
| `@BeforeSuite` | `BaseUiTest.startFrontendServer` | Khởi động static server `frontend/` một lần cho cả suite |
| `@BeforeMethod` / `@AfterMethod` | `BaseUiTest` | Mở Chrome mới trước mỗi test, luôn `quit()` sau test |

Thứ tự chạy trong `testng.xml`: `parallel="none"` để các test dùng chung cổng
5500 và Chrome chạy tuần tự, tránh tranh chấp tài nguyên.

## Quy ước

- Test UI kế thừa `ui.base.BaseUiTest`; không tự `new ChromeDriver()` trong từng test.
- Không dùng `Thread.sleep()` — mọi chờ đợi dùng `WebDriverWait`.
- Driver được tạo trong `@BeforeMethod` và thoát trong `@AfterMethod`.
- `FrontendServer` tự phục vụ thư mục `frontend/` tại `http://localhost:5500`
  nếu cổng chưa có server; nếu đang bật Live Server thì dùng luôn server đó.
- `DriverFactory` chặn CDN ngoài (`gstatic`, `googleapis`, `unpkg`) để test chạy offline,
  không phụ thuộc mạng. Tắt bằng `-Dblock.thirdparty=false`.
- `BasePage.click()` cuộn element vào giữa viewport trước khi bấm, có JS click dự phòng.
- Dữ liệu bảng puzzle được nạp bằng API công khai của component
  (`window.puzzleTable.setData(...)`) và stub `window.fetch`, nên test không cần
  backend/MySQL. Test vẫn kiểm tra DOM thật do component render.
- Đăng nhập/đăng ký cần Firebase + backend thật. Test thay `window.login` /
  `window.register` bằng stub ngay trong trình duyệt để kiểm tra cả nhánh thành
  công lẫn thất bại; form, validate và điều hướng vẫn là mã thật của trang.
  Với nhánh thành công, `getMe`/`checkAuth` cũng được stub qua CDP để trang
  `user/home` không redirect ngược về login.

## Lệnh chạy

```bash
cd backend

# Toàn bộ test: unit test JUnit 5 + 26 lượt TestNG
mvn test

# Chỉ bộ UI TestNG
mvn test-compile failsafe:integration-test failsafe:verify

# Chỉ nhóm smoke (8 lượt)
mvn test-compile failsafe:integration-test failsafe:verify -Dgroups=smoke

# Chỉ nhóm regression (18 lượt; kèm 5 test smoke điều kiện nên báo 23)
mvn test-compile failsafe:integration-test failsafe:verify -Dgroups=regression

# Chạy ẩn (CI)
mvn test -Dheadless=true

# Frontend ở cổng khác
mvn test -Dbase.url=http://127.0.0.1:5501

# Bỏ chặn CDN để kiểm tra với mạng thật
mvn test -Dblock.thirdparty=false
```

### Chạy đúng chuỗi CI (từ thư mục gốc repo)

```bash
mvn -B -f backend/pom.xml clean test-compile
mvn -B -f backend/pom.xml surefire:test
mvn -B -f backend/pom.xml failsafe:integration-test failsafe:verify -Dgroups=smoke -Dheadless=true
```

Workflow `.github/workflows/test.yml` chạy đúng chuỗi này trên `ubuntu-latest`
với JDK 21 và Chrome headless, sau đó upload `backend/target/surefire-reports/`,
`backend/target/failsafe-reports/` và `screenshots/` thành artifact
`test-execution-results`.

Có thể mở trực tiếp `testng.xml` bằng IntelliJ/VS Code để chạy suite TestNG.
Ảnh lỗi được lưu mặc định vào `screenshots/` ở thư mục gốc dự án; đổi bằng
`-Dscreenshot.dir=...`.

## Kết quả chạy thực tế (02/12/2026)

| Hạng mục | Kết quả |
| :--- | :--- |
| Chrome | `158.0.8127.37` (có giao diện) |
| ChromeDriver | Selenium Manager tự tải `158.0.8127.91` |
| Unit test controller (JUnit 5) | **93 tests, 0 failures, 0 errors, 0 skipped** (73 test gốc Tuần 2 + 20 test Admin đang có trong working tree) |
| UI suite (TestNG, `testng.xml`) | **26 tests, 0 failures, 0 errors, 0 skipped** |
| Tổng `mvn test` | **119 tests, 0 failures, 0 errors, 0 skipped**, BUILD SUCCESS |
| Nhóm smoke | **8 tests, 0 failures** |
| Nhóm regression | **23 tests, 0 failures** (18 regression + 5 test smoke làm điều kiện) |
| `Thread.sleep()` | Không sử dụng |

> Nếu chỉ commit phần Tuần 4 và giữ nguyên 73 unit test JUnit 5 đã có từ Tuần 2
> (không gồm 4 file `Admin*ControllerTest` đang untracked), tổng `mvn test` là
> **99 tests** (73 JUnit + 26 TestNG).
