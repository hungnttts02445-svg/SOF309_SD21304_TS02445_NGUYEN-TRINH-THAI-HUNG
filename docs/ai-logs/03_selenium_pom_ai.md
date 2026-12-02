# AI Log 03 — Selenium Page Object Model (Tuần 3)

## 1. Prompt yêu cầu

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

## 3. File đã tạo

```text
backend/src/test/java/ui/
├── base/
│   ├── DriverFactory.java   # khởi tạo ChromeDriver
│   └── BaseUiTest.java      # @BeforeEach mở Chrome, @AfterEach quit()
├── pages/
│   ├── BasePage.java
│   ├── LoginPage.java
│   ├── RegisterPage.java
│   ├── PuzzlePage.java
│   └── README.md
└── tests/
    ├── DriverSmokeTest.java # kiểm tra Chrome + WebDriverWait
    └── README.md
```

Thay đổi cấu hình:

- `backend/pom.xml`: thêm `selenium-java` 4.20.0 (scope `test`).

## 4. Thiết kế chính

### BasePage

- Đọc base URL từ `-Dbase.url`, mặc định `http://localhost:5500`.
- `WebDriverWait` 10 giây.
- Các hàm dùng chung: `open`, `visible`, `click`, `type`, `textOf`, `isVisibleNow`,
  `waitForUrlContains`, `waitForStaleness`.

### LoginPage

- Locator: `#loginForm`, `#email`, `#password`, `#loginError`, `#googleBtn`, `#githubBtn`.
- Nghiệp vụ: `login(email, password)`, `waitForErrorMessage()`,
  `clickRegisterLink()` trả về `RegisterPage`, `clickForgotPassword()`.

### RegisterPage

- Locator: `#registerForm`, `#regUsername`, `#regEmail`, `#regPassword`,
  `#regConfirm`, `#registerError`.
- Nghiệp vụ: `register(username, email, password, confirmPassword)`,
  `waitForErrorMessage()`, `clickLoginLink()` trả về `LoginPage`.

### PuzzlePage

- Locator: `#puzzle-table`, `#pt-input-puzzle-table`, `#pt-list-puzzle-table`,
  `.pt-row`, `.pt-row-title`, `.pt-empty`, `.pt-page`, `.pt-filter-row .dropdown-toggle`.
- Nghiệp vụ: `searchFor`, `selectDifficulty`, `selectLanguage`, `waitForTableData`,
  `getRowTitles`, `clickPuzzleByTitle`, `clickNextPage`...
- Xử lý bất đồng bộ bằng cách chờ element cũ bị **stale** trước khi đọc dữ liệu mới.

## 5. Kiểm chứng

```bash
cd backend
mvn -q -DskipTests test-compile   # PASS
mvn test                          # 74 tests, 0 failures, 0 errors
```

Kiểm tra Chrome trên máy local (02/12/2026):

| Hạng mục | Kết quả |
| :--- | :--- |
| Chrome | `158.0.8127.37` tại `C:\Program Files\Google\Chrome\Application\chrome.exe` |
| ChromeDriver | Selenium Manager tự tải `158.0.8127.91` |
| Chạy có giao diện | PASS — `DriverSmokeTest` 1/1 |
| Chạy headless | PASS — `-Dheadless=true` 1/1 |
| `Thread.sleep()` | Không sử dụng; chỉ dùng `WebDriverWait` |

## 6. Phần AI sinh và phần tự điều chỉnh

- AI sinh toàn bộ khung Page Object và locator dựa trên HTML/JS thực tế.
- Sinh viên rà soát lại locator, bổ sung tiếng Việt trong comment và xác nhận
  website không có chức năng Product để đổi `ProductPage` thành `PuzzlePage`.
- Đã thêm `DriverSmokeTest` để xác nhận hạ tầng Chrome/WebDriverWait hoạt động.
  Các kịch bản nghiệp vụ (Login/Register/Puzzle) sẽ được bổ sung ở Tuần 4.

---

# AI Log 03 (tiếp) — Selenium UI Tests (Tuần 4)

## 7. Prompt yêu cầu

> "Hoàn thiện TUẦN 4: viết Selenium UI test trong `tests/` dùng các Page Class đã có.
> Kiểm thử mở website, điều hướng và chức năng thực tế. Dùng JUnit 5 và `WebDriverWait`,
> tuyệt đối không dùng `Thread.sleep()`. Chạy trên Chrome local, sửa mọi lỗi phát sinh.
> Báo cáo cấu trúc POM, danh sách test case, số lượng pass/fail và kết quả chạy thật;
> Chrome phải tự mở và test phải chạy thành công."

## 8. Phân tích bổ sung

- `HomePage` chưa có → thêm Page Object cho trang chủ và navbar khách.
- `PuzzlePage` cần thêm helper đọc dữ liệu từng dòng (language/difficulty/link),
  mở menu lọc và đọc option.
- Trang puzzle khởi tạo component sau sự kiện `deps-ready`; sự kiện này chỉ bắn sau khi
  `core.js` nạp xong Firebase từ `gstatic.com`. Nếu mạng chậm, bảng chưa render kịp.
- Các dòng bảng có animation `ptFadeIn` (opacity 0 → 1) nên `getText()` có thể trả rỗng
  ngay sau khi render.
- Link cuối form đăng ký nằm sát mép dưới viewport, Chrome báo
  `ElementClickInterceptedException`.
- Website không có backend/MySQL chạy sẵn trong lúc test, nên các test dữ liệu puzzle
  dùng API công khai `window.puzzleTable.setData(...)` và stub `window.fetch`.

## 9. File thêm/sửa trong Tuần 4

```text
backend/src/test/java/ui/
├── base/
│   ├── DriverFactory.java              # + chặn CDN ngoài, giữ Chrome headed/headless
│   ├── BaseUiTest.java                 # + @ExtendWith(FrontendServerExtension)
│   └── FrontendServerExtension.java    # MỚI: static server cho frontend/ tại :5500
├── pages/
│   ├── BasePage.java                   # + cuộn element vào viewport, JS click dự phòng
│   ├── HomePage.java                   # MỚI: navbar, hero, điều hướng Login/Puzzles
│   ├── PuzzlePage.java                 # + helper dòng dữ liệu và menu lọc
│   └── README.md                       # cập nhật locator/nghiệp vụ
└── tests/
    ├── HomePageTest.java               # MỚI: 3 test
    ├── LoginPageTest.java              # MỚI: 4 test
    ├── RegisterPageTest.java           # MỚI: 3 test
    ├── PuzzlePageTest.java             # MỚI: 9 test
    └── README.md                       # kế hoạch, lệnh chạy, kết quả
```

## 10. Danh sách test case

| # | Lớp test | Test | Kỳ vọng |
| :---: | :--- | :--- | :--- |
| 1 | `DriverSmokeTest` | `chromeOpensAndWaitWorks` | Chrome mở, `WebDriverWait` chạy |
| 2 | `HomePageTest` | `homePageLoads` | Đúng URL, title chứa DEVCLIMB, logo + 5 mục navbar |
| 3 | `HomePageTest` | `navigateToLoginFromNavbar` | Bấm LOGIN → `login.html` |
| 4 | `HomePageTest` | `navigateToPuzzlesFromNavbar` | Bấm PUZZLES → `puzzle/index.html` |
| 5 | `LoginPageTest` | `loginPageDisplaysForm` | Đủ form, placeholder, nút Authenticate/Google/GitHub |
| 6 | `LoginPageTest` | `submittingEmptyFormShowsError` | Hiện lỗi, vẫn ở trang login |
| 7 | `LoginPageTest` | `registerLinkNavigatesToRegisterPage` | Sang `register.html` |
| 8 | `LoginPageTest` | `forgotPasswordLinkNavigatesToForgotPasswordPage` | Sang `forgot-password.html` |
| 9 | `RegisterPageTest` | `registerPageDisplaysForm` | Đủ 4 trường + nút Register |
| 10 | `RegisterPageTest` | `mismatchedPasswordsShowValidationError` | Lỗi đúng `Passwords do not match` |
| 11 | `RegisterPageTest` | `loginLinkNavigatesToLoginPage` | Quay lại `login.html` |
| 12 | `PuzzlePageTest` | `puzzlePageDisplaysTableStructure` | Heading, search, 4 cột, 2 bộ lọc |
| 13 | `PuzzlePageTest` | `difficultyFilterShowsExpectedOptions` | `None/Easy/Medium/Hard` |
| 14 | `PuzzlePageTest` | `languageFilterShowsExpectedOptions` | `None/Python/Javascript/PHP` |
| 15 | `PuzzlePageTest` | `tableRendersRowsAndLinks` | 2 dòng đúng title/language/difficulty + link `solve?id=1` |
| 16 | `PuzzlePageTest` | `paginationReflectsCurrentPage` | Đủ First/Prev/1-3/Next/Last, active = 2 |
| 17 | `PuzzlePageTest` | `nextPageUpdatesActivePage` | Bấm Next → active = 2, có dữ liệu |
| 18 | `PuzzlePageTest` | `searchFiltersRowsByTitle` | Tìm "Binary" → còn "Binary Search" |
| 19 | `PuzzlePageTest` | `difficultyFilterRendersMatchingRows` | Lọc Easy → chỉ còn 2 bài Easy |
| 20 | `PuzzlePageTest` | `emptySearchShowsEmptyState` | Hiện `.pt-empty` + `No puzzles found.` |

## 11. Lỗi gặp và cách sửa

| Lỗi | Nguyên nhân | Cách sửa |
| :--- | :--- | :--- |
| Heading trả `INITIALIZE ACCOUNT` thay vì `Initialize Account` | CSS `text-transform: uppercase` | So sánh `equalsIgnoreCase` |
| `ElementClickInterceptedException` ở link "Authenticate here" | Link sát mép dưới viewport | `BasePage.click()` cuộn vào giữa + JS click dự phòng |
| `getText()` của dòng đầu rỗng | Animation `ptFadeIn` đang ở opacity thấp | Đọc thêm `textContent` khi `getText()` rỗng |
| `visibilityOfElementLocated(#puzzle-table)` timeout khi chạy full suite | `deps-ready` chờ Firebase/GSAP từ CDN, mạng chậm | `DriverFactory` chặn CDN ngoài bằng CDP `Network.setBlockedURLs` |
| Bấm Next nhưng test đọc nhầm trang | fetch bất đồng bộ | Chờ element cũ stale + `waitForTableData()` |

## 12. Kết quả chạy thật (02/12/2026)

```text
[INFO] Running ui.tests.DriverSmokeTest
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running ui.tests.HomePageTest
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running ui.tests.LoginPageTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running ui.tests.PuzzlePageTest
[INFO] Tests run: 9, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running ui.tests.RegisterPageTest
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0
[INFO] Tests run: 93, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

| Hạng mục | Kết quả |
| :--- | :--- |
| Toàn bộ test (backend + UI) | **93 pass / 0 fail / 0 error** |
| Test UI | **20 pass / 0 fail** |
| Chạy lặp | 3 lần liên tiếp đều PASS |
| Chrome | `158.0.8127.37`, mở tự động có giao diện |
| `Thread.sleep()` | Không sử dụng; chỉ `WebDriverWait` |

## 13. Phần AI sinh và phần tự điều chỉnh

- AI sinh toàn bộ test class, helper Page Object và extension tự chạy frontend.
- AI chẩn đoán lỗi bằng `elementFromPoint`/`getComputedStyle` trong trình duyệt
  (không đoán mò), rồi sửa đúng nguyên nhân.
- Sinh viên cần rà soát lại: chạy `mvn test` trên máy mình, xác nhận Chrome mở,
  và đối chiếu test case với yêu cầu môn học trước khi nộp.

