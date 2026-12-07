# AI Log 03 — Selenium Page Object Model & TestNG (Tuần 3–4)

Tài liệu này ghi lại prompt, phân tích, thay đổi và kết quả chạy thật của phần Selenium UI test trong dự án DevClimb. Nội dung được viết bằng tiếng Việt, mã hoá UTF-8.

## 1. Prompt yêu cầu (Tuần 3)

> "Hãy bắt đầu thực hiện TUẦN 3 của dự án kiểm thử phần mềm. Hãy phân tích source code website và xây dựng cấu trúc Selenium Page Object Model (POM).
>
> Yêu cầu: Tạo thư mục pages/ để quản lý Locator. Tạo thư mục tests/ để chứa kịch bản kiểm thử UI. Xây dựng LoginPage.java, RegisterPage.java, ProductPage.java nếu website có các chức năng tương ứng. Phân tích Locator thực tế trên giao diện. Giữ nguyên chức năng website hiện tại.
>
> Chưa viết Selenium Test. Sau khi hoàn thành, báo cáo các file đã tạo."

## 2. Phân tích source code

AI đã đọc các file giao diện và JavaScript thực tế:

- `frontend/pages/guest/auth/login.html`
- `frontend/pages/guest/auth/register.html`
- `frontend/pages/guest/auth/auth.js`
- `frontend/services/authUiService.js`
- `frontend/pages/guest/puzzle/index.html`
- `frontend/pages/user/puzzle/index.html`
- `frontend/pages/guest/puzzle/puzzle.js`
- `frontend/pages/user/puzzle/puzzle.js`
- `frontend/components/puzzle-table.js`
- `frontend/utils/dropdown-polyfill.js`
- `frontend/utils/local-config.js`
- `backend/pom.xml`

Kết luận:

1. Website có chức năng **Login** và **Register** → tạo `LoginPage`, `RegisterPage`.
2. Website **không có chức năng Product** → không tạo `ProductPage`; chức năng tương ứng là danh sách bài tập nên tạo `PuzzlePage`.
3. Bảng puzzle được render động bởi `puzzle-table.js`; các id/class thực tế:
   - `#puzzle-table`, `#pt-input-puzzle-table`, `#pt-list-puzzle-table`
   - `.pt-row`, `.pt-row-title`, `.pt-empty`, `.pt-page`
   - `.pt-filter-row .dropdown-toggle` (dropdown tự viết, không phải `<select>`)
4. Frontend chạy mặc định tại `http://localhost:5500`; backend API tại cổng `8080`.

## 3. File đã tạo (Tuần 3)

```text
backend/src/test/java/ui/
├── base/
│   ├── DriverFactory.java      # khởi tạo ChromeDriver
│   └── BaseUiTest.java         # mở/thoát Chrome theo vòng đời test
├── pages/
│   ├── BasePage.java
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

Thay đổi cấu hình:

- `backend/pom.xml`: thêm `selenium-java` 4.20.0 (scope `test`).

## 4. Thiết kế chính

### BasePage

- Đọc base URL từ `-Dbase.url`, mặc định `http://localhost:5500`.
- `WebDriverWait` 10 giây.
- Các hàm dùng chung: `open`, `visible`, `click`, `type`, `textOf`, `isVisibleNow`, `waitForUrlContains`, `waitForStaleness`.

### LoginPage

- Locator: `#loginForm`, `#email`, `#password`, `#loginError`, `#googleBtn`, `#githubBtn`.
- Nghiệp vụ: `login(email, password)`, `waitForErrorMessage()`, `clickRegisterLink()` trả về `RegisterPage`, `clickForgotPassword()`.

### RegisterPage

- Locator: `#registerForm`, `#regUsername`, `#regEmail`, `#regPassword`, `#regConfirm`, `#registerError`.
- Nghiệp vụ: `register(username, email, password, confirmPassword)`, `waitForErrorMessage()`, `clickLoginLink()` trả về `LoginPage`.

### PuzzlePage

- Locator: `#puzzle-table`, `#pt-input-puzzle-table`, `#pt-list-puzzle-table`, `.pt-row`, `.pt-row-title`, `.pt-empty`, `.pt-page`, `.pt-filter-row .dropdown-toggle`.
- Nghiệp vụ: `searchFor`, `selectDifficulty`, `selectLanguage`, `waitForTableData`, `getRowTitles`, `clickPuzzleByTitle`, `clickNextPage`...
- Xử lý bất đồng bộ bằng cách chờ element cũ bị **stale** trước khi đọc dữ liệu mới.

## 5. Quy tắc đã tuân thủ

- Không sửa source code website (`frontend/`, `backend/src/main/`).
- Không nhúng locator trực tiếp trong test class; locator nằm trong Page Object.
- Không dùng `Thread.sleep()`; mọi chờ đợi dùng `WebDriverWait`.
- Locator ưu tiên `id`, sau đó class/selector thực tế có trong DOM.

## 6. Kết quả Tuần 3 (đã chạy thật)

- `DriverSmokeTest`: PASS (1/1).
- Bộ UI Tuần 3: **20 pass / 0 fail / 0 error**.
- Không có file `frontend/` nào bị sửa.
- Ghi chú: khi bảo vệ cần mở Chrome thật và quay video/chụp màn hình trên máy người dùng.

---

# AI Log 03 (tiếp) — Nâng cấp TestNG (Tuần 4)

## 7. Prompt nâng cấp Tuần 4

> "Tiếp tục dự án Selenium POM của Tuần 3. Nâng cấp testing framework sang TestNG:
> kiểm tra pom.xml và cấu hình dependency TestNG tương thích Selenium WebDriver hiện tại,
> chuyển các test class sang TestNG, tạo testng.xml để quản lý và chạy test.
> Giữ nguyên cấu trúc Page Object Model, không ảnh hưởng source code website.
> Áp dụng `groups = "smoke"`, `dependsOnMethods`, `@DataProvider` (dữ liệu hợp lệ/không hợp lệ),
> `ITestListener` chụp ảnh khi fail. Ghi log AI và báo cáo kết quả chạy thật."

## 8. Cấu hình TestNG

- **TestNG 7.10.2** (tương thích JDK 21) + Selenium 4.20.0.
- `backend/pom.xml`:
  - Giữ `maven-surefire-plugin` (JUnit Platform) để **không mất bộ unit test JUnit 5** của controller.
  - Thêm `maven-failsafe-plugin` + dependency `surefire-testng`, trỏ tới `../testng.xml`.
  - Bind Failsafe vào phase `test` (`integration-test` + `verify`) để `mvn test` chạy cả JUnit và TestNG.
  - Truyền `screenshot.dir` = `${project.basedir}/../screenshots`.
- `testng.xml` (thư mục gốc):
  - Đăng ký listener `ui.listeners.TestListener`.
  - Một suite, `parallel="none"`.
  - Một `<test name="DevClimb UI Tests">` gồm nhóm `smoke` + `regression` để mỗi method chỉ chạy một lần trong full suite.
  - Có thể chạy riêng bằng `-Dgroups=smoke` hoặc `-Dgroups=regression`.

## 9. Các thay đổi chính (Tuần 4)

| File | Thay đổi |
|---|---|
| `backend/pom.xml` | Thêm TestNG + Failsafe (provider TestNG, đọc `testng.xml`) |
| `testng.xml` | Tạo suite TestNG, listener, groups smoke/regression, 5 class UI |
| `backend/src/test/java/ui/base/BaseUiTest.java` | Chuyển sang TestNG lifecycle (`@BeforeSuite`, `@BeforeMethod`, `@AfterMethod`), thêm `getDriver()` cho listener |
| `backend/src/test/java/ui/base/FrontendServer.java` | Tạo static server phục vụ `frontend/` (thay JUnit extension) |
| `backend/src/test/java/ui/base/FrontendServerExtension.java` | Xoá (JUnit 5 extension, không dùng nữa) |
| `backend/src/test/java/ui/listeners/TestListener.java` | Triển khai `ITestListener`, chụp ảnh khi FAIL |
| `backend/src/test/java/ui/tests/*.java` | Chuyển annotation/assertion sang TestNG, thêm groups/dependsOnMethods/DataProvider |
| `backend/src/test/java/ui/tests/README.md` | Cập nhật cấu trúc, kỹ thuật, lệnh chạy, kết quả |
| `docs/ai-logs/03_selenium_pom_ai.md` | Ghi lại cấu hình/kỹ thuật/kết quả thực tế |

Không sửa Page Object (`ui.pages`) và không sửa `frontend/`.

## 10. Cách sử dụng TestNG trong dự án

### 10.1 `groups = "smoke"`

- Dùng cho test nền/kiểm tra nhanh: mở Chrome, trang chủ load, form login/register hiển thị, cấu trúc bảng puzzle.
- Ví dụ: `@Test(groups = "smoke", ...)`
- Chạy riêng:

```bash
cd backend
mvn test-compile failsafe:integration-test failsafe:verify -Dgroups=smoke
```

### 10.2 `dependsOnMethods`

- Dùng để test phụ thuộc chỉ chạy khi test nền PASS.
- Ví dụ:
  - `loginWithAccountsFollowsExpectedOutcome` phụ thuộc `loginPageDisplaysForm`
  - `registerWithAccountsFollowsExpectedOutcome` phụ thuộc `registerPageDisplaysForm`
  - Các test lọc/tìm kiếm/phân trang puzzle phụ thuộc test render bảng nền
- Lợi ích: tránh fail dây chuyền do trang/form chưa load.

### 10.3 `@DataProvider` (có dữ liệu hợp lệ và không hợp lệ)

- `LoginPageTest.loginAccounts` (4 bộ dữ liệu):
  - `ghost@devclimb.test` / sai mật khẩu → **không hợp lệ** (tài khoản không tồn tại)
  - `locked@devclimb.test` / sai mật khẩu → **không hợp lệ** (tài khoản bị khoá)
  - `admin@devclimb.test` / sai mật khẩu → **không hợp lệ** (sai mật khẩu)
  - `member@devclimb.test` / `Secret123!` → **hợp lệ** (stub trả success, chuyển tới `/frontend/pages/user/home/index.html`)
- `RegisterPageTest.registrationAccounts` (3 bộ dữ liệu):
  - Mật khẩu xác nhận không khớp → **không hợp lệ** (validate phía client)
  - Email đã tồn tại → **không hợp lệ**
  - `fresh@example.com` + mật khẩu hợp lệ → **hợp lệ** (stub trả success, chuyển tới trang chủ người dùng)
- Cách test hợp lệ/không hợp lệ mà không cần Firebase/backend thật:
  - Stub `window.login` / `window.register` (hàm thật của frontend service) bằng `JavascriptExecutor`.
  - Với case hợp lệ, stub thêm `getMe`/`checkAuth` qua CDP `Page.addScriptToEvaluateOnNewDocument` để trang `user/home` không bị redirect ngược về login.
  - Form, validate và logic điều hướng vẫn là code thật của website.

### 10.4 `ITestListener` (tự động chụp ảnh khi test FAIL)

- File: `backend/src/test/java/ui/listeners/TestListener.java`
- Đăng ký trong `testng.xml`:

```xml
<listeners>
    <listener class-name="ui.listeners.TestListener"/>
</listeners>
```

- Cách triển khai:
  - Implement `ITestListener`, override `onTestFailure(ITestResult result)`.
  - Lấy `WebDriver` từ `BaseUiTest.getDriver()`.
  - Chụp ảnh bằng `TakesScreenshot`.
  - Tạo thư mục `screenshots/` nếu chưa có.
  - Tên file: `TenClass_TenMethod_yyyyMMdd_HHmmss_SSS.png` (dễ nhận biết theo test case, tránh ghi đè).
- Kiểm chứng thực tế (có chủ đích tạo FAIL):
  - Tạo tạm test probe `ListenerScreenshotProbeTest#screenshotListenerProbe` với `Assert.fail(...)`.
  - Chạy TestNG suite probe có listener.
  - Kết quả: ảnh được tạo tại `screenshots/ListenerScreenshotProbeTest_screenshotListenerProbe_20261207_222157_229.png` (11.842 bytes, 22:21:57 07/12/2026).
  - Sau đó đã xoá test probe và khôi phục `testng.xml` gốc.

## 11. Kết quả chạy kiểm thử thực tế

### 11.1 Chạy TestNG UI suite (07/12/2026)

Lệnh:

```bash
cd backend
mvn test-compile failsafe:integration-test failsafe:verify
```

Kết quả thực tế:

```text
[INFO] --- failsafe:3.2.5:integration-test (default-cli) @ devclimb-backend ---
[INFO] Running TestSuite
[INFO] Tests run: 26, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 35.13 s -- in TestSuite
[INFO] Tests run: 26, Failures: 0, Errors: 0, Skipped: 0
[INFO] --- failsafe:3.2.5:verify (default-cli) @ devclimb-backend ---
[INFO] BUILD SUCCESS
```

Báo cáo Failsafe (`backend/target/failsafe-reports/failsafe-summary.xml`): `completed=26, failures=0, errors=0, skipped=0`.

Lần chạy lại sau khi rà soát tài liệu (22:50 ngày 07/12/2026): **26 pass / 0 fail / 0 error / 0 skipped**, thời gian 35,14 giây, `BUILD SUCCESS`.

### 11.2 Chạy nhóm smoke / regression (đã chạy thực tế)

```bash
mvn test-compile failsafe:integration-test failsafe:verify -Dgroups=smoke
# Tests run: 8, Failures: 0, Errors: 0, Skipped: 0, BUILD SUCCESS

mvn test-compile failsafe:integration-test failsafe:verify -Dgroups=regression
# Tests run: 23, Failures: 0, Errors: 0, Skipped: 0, BUILD SUCCESS
# (18 regression + 5 smoke là điều kiện dependsOnMethods)
```

Chạy lại ngày 07/12/2026 (22:49): smoke **8/0/0/0**, regression **23/0/0/0**, đều `BUILD SUCCESS`.

### 11.3 Chạy toàn bộ `mvn test` (JUnit + TestNG) (đã chạy thực tế 07/12/2026)

```text
[INFO] Tests run: 93, Failures: 0, Errors: 0, Skipped: 0   (Surefire - JUnit 5 controller)
[INFO] Tests run: 26, Failures: 0, Errors: 0, Skipped: 0   (Failsafe - TestNG UI suite)
[INFO] BUILD SUCCESS
```

Tổng: **119 pass / 0 fail / 0 error / 0 skipped**.

Lần chạy lại ngày 07/12/2026 (22:51): Surefire **93/0/0/0**, Failsafe **26/0/0/0**, tổng **119 pass**, `BUILD SUCCESS`.

> Lưu ý: 4 file `Admin*ControllerTest.java` đang untracked (không thuộc phạm vi Tuần 4). Nếu không tính 4 file này, bộ JUnit là 73 test và tổng là **99 pass** (73 + 26).

### 11.4 Bảng tóm tắt

| Hạng mục | Kết quả |
|---|---|
| UI suite TestNG (`testng.xml`) | **26 pass / 0 fail / 0 error / 0 skipped** |
| Smoke | **8 pass / 0 fail / 0 skipped** |
| Regression | **23 pass / 0 fail / 0 skipped** (18 regression + 5 smoke điều kiện) |
| JUnit controller (khi có 4 file Admin untracked) | **93 pass / 0 fail / 0 error / 0 skipped** |
| Tổng `mvn test` (trạng thái working tree hiện tại) | **119 pass / 0 fail / 0 error / 0 skipped** |
| Listener screenshot khi fail | **Đã kiểm chứng** (có ảnh probe trong `screenshots/`) |
| `Thread.sleep()` | Không sử dụng |

## 12. Ghi chú

- Không sửa source code website (`frontend/`).
- Không sửa Page Object logic nghiệp vụ; chỉ nâng cấp test framework/lifecycle.
- Nếu cần commit đúng phạm vi Tuần 4, không stage 4 file `Admin*ControllerTest.java` đang untracked.
- File này được lưu bằng UTF-8, không có BOM, để hiển thị đúng tiếng Việt trên GitHub và các editor.
