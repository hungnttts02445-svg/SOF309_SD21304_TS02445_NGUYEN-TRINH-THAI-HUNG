# Nhật ký AI — Tuần 6: AI Code Review

## 1. Ngữ cảnh & mục tiêu

### 1.1. Bối cảnh

Tuần 6 yêu cầu dùng AI rà soát lại toàn bộ mã kiểm thử đã viết ở các tuần trước, chỉ ra vấn đề về chất lượng, và **sửa thật** những vấn đề đáng sửa. Đây không phải bài tập “nhờ AI viết thêm test”, mà là bài kiểm tra khả năng đọc code, đánh giá mức độ nghiêm trọng và tự quyết định thay đổi nào nên áp dụng.

Phạm vi review:

- Toàn bộ `backend/src/test/java/` — 93 lượt JUnit và 26 lượt TestNG.
- Cấu hình chạy test: `backend/pom.xml`, `testng.xml`.
- Hai tầng test: unit test controller (JUnit 5 + Mockito) và UI test (Selenium 4 + Page Object Model + TestNG).
- Không review mã sản phẩm trong `backend/src/main/java/` và `frontend/` vì bài tập quy định **không sửa source website**.

### 1.2. Mục tiêu

1. Tìm code test chết, code không bao giờ được Maven biên dịch hoặc không bao giờ chạy.
2. Tìm assertion yếu — loại assertion vẫn pass nhưng che mất lỗi thật hoặc báo lỗi khó đọc.
3. Phát hiện trùng lặp phạm vi giữa các test class.
4. Đánh giá độ bền của UI test: locator, wait, xử lý fail, phụ thuộc môi trường.
5. Chỉ sửa những gì có bằng chứng và giữ bộ test xanh sau khi sửa.

### 1.3. Nguyên tắc

- AI chỉ **đề xuất**; mọi thay đổi phải được kiểm chứng bằng `mvn test`.
- Không tăng số test bằng cách thêm test hình thức.
- Không sửa `frontend/` hay `backend/src/main/` để làm test dễ pass.
- Không chấp nhận đề xuất làm mất khả năng tái hiện lỗi (ví dụ thay assert bằng `Thread.sleep` hoặc `assertTrue(true)`).

## 2. Prompt đã gửi cho AI

### 2.1. Prompt gốc của sinh viên

```text
Bạn là senior QA engineer đang review một bộ automation test Java.

Ngữ cảnh:
- Dự án DevClimb: backend Java Servlet + frontend HTML/JS thuần.
- Unit test: JUnit 5 + Mockito, mock HttpServletRequest/Response/DAO.
- UI test: Selenium 4.20 + Page Object Model + TestNG 7.10.2, Chrome headless.
- Maven chỉ biên dịch backend/src/test/java. Thư mục backend/src/main/test có một số file cũ.
- Hiện tại: 93 lượt JUnit + 26 lượt TestNG đều pass.

Yêu cầu:
1. Rà soát cấu trúc thư mục test, chỉ ra file nào không được chạy và vì sao.
2. Tìm assertion yếu hoặc sai semantic (ví dụ assertTrue(a.equals(b))).
3. Tìm test trùng lặp phạm vi, test phụ thuộc thứ tự, test dễ flaky.
4. Đánh giá POM/locator/wait trong ui.pages và ui.tests.
5. Trả kết quả dạng bảng: mức độ (Critical/High/Medium/Low), file, bằng chứng, đề xuất sửa.
6. Không đề xuất sửa source sản phẩm. Không bịa số liệu.
```

### 2.2. Ngữ cảnh đính kèm

AI được cung cấp nội dung thật của:

- `backend/pom.xml` (plugin surefire/failsafe, dependency JUnit/TestNG/Selenium/Mockito).
- `testng.xml` (2 nhóm `smoke`/`regression`, listener `ui.listeners.TestListener`).
- Toàn bộ `ui/base/BaseUiTest.java`, `ui/pages/*.java`, `ui/tests/*.java`,
  `ui/listeners/TestListener.java`.
- Danh sách file trong `backend/src/main/test/`.
- Ba file tiêu biểu của tầng unit: `AuthControllerTest.java`,
  `AuthFlowControllerTest.java`, `UserSearchControllerTest.java`.

### 2.3. Prompt làm việc hiệu lực

```text
Đừng chỉ liệt kê lỗi. Với mỗi phát hiện, hãy nói rõ:
- Nó có làm test pass sai (false pass) hay chỉ làm code khó đọc?
- Nếu sửa thì sửa ở đâu, có ảnh hưởng số lượng test công bố không?
- Có cách nào kiểm chứng sau khi sửa bằng log Maven không?

Ưu tiên phát hiện có bằng chứng trong file. Bỏ qua góp ý mang tính phong cách
nếu không ảnh hưởng độ tin cậy của test.
```

## 3. Kết quả AI rà soát (raw output, đã lược phần lan man)

| # | Mức độ | Vị trí | Phát hiện | Đề xuất của AI |
| :-: | :-- | :-- | :-- | :-- |
| 1 | Critical | `backend/src/main/test/` | 3 file test/template nằm ngoài `src/test/java`, Maven không biên dịch nên **không bao giờ chạy**. | Xoá toàn bộ thư mục. |
| 2 | High | `ui/tests/LoginPageTest.java`, `RegisterPageTest.java`, `PuzzlePageTest.java`, `HomePageTest.java` | `assertTrue(x.equalsIgnoreCase(y))` chỉ trả về boolean, khi fail không in ra giá trị thực tế. | Đổi sang assertion so sánh có thông điệp. |
| 3 | Medium | `controller/UserSearchControllerTest.java` | `assertEquals(true, item.get(...).asBoolean())` khó đọc, thông điệp lỗi không rõ. | Đổi sang `assertTrue(value, message)`. |
| 4 | Medium | `controller/AuthFlowControllerTest.java` | 280 dòng, phạm vi chồng lấn `AuthControllerTest.java` (583 dòng). | Cân nhắc gộp hoặc xoá bớt. |
| 5 | Medium | `ui/listeners/TestListener.java` | Listener chỉ chụp ảnh nếu instance `extends BaseUiTest`; test không kế thừa sẽ không có ảnh. | Tách interface `DriverProvider` hoặc ghi rõ giới hạn. |
| 6 | Medium | `ui/tests/LoginPageTest.java` | Test thay `window.login`/`getMe` bằng stub JS. Test pass không chứng minh Firebase/backend thật hoạt động. | Ghi rõ giới hạn; đề xuất integration test riêng. |
| 7 | Low | `ui/base/BaseUiTest.java` | Chỉ chạy Chrome, tuần tự, không cross-browser/parallel. | Mở rộng Firefox/Edge ở vòng sau. |
| 8 | Low | `ui/tests/PuzzlePageTest.java` | Một số test phụ thuộc dữ liệu seed cố định (`Two Sum`, `Valid Parentheses`). | Tách dữ liệu seed hoặc dùng DataProvider. |
| 9 | Info | Toàn bộ `controller/*Test.java` | Đã có `@Timeout`, `@ParameterizedTest`, `mockStatic`, verify JSON — điểm mạnh, không cần sửa. | Giữ nguyên. |
| 10 | Info | `ui/pages/*.java` | Không dùng `PageFactory`; locator khai báo tường minh trong từng page. | Chấp nhận được, không cần đổi. |

## 4. Phân tích chi tiết & quyết định

### 4.1. Phát hiện 1 — Test chết trong `backend/src/main/test/`

**Bằng chứng:** Maven mặc định chỉ biên dịch `src/main/java` và `src/test/java`. Ba file nằm ở `src/main/test/`:

```text
backend/src/main/test/controllers/SampleControllerTest.java
backend/src/main/test/ui/pages/LoginPage.java
backend/src/main/test/ui/tests/LoginTest.java
```

Đây là template còn sót lại từ giai đoạn đầu, không nằm trong bất kỳ test source root nào. Chúng không xuất hiện trong báo cáo Surefire/Failsafe, nhưng vẫn gây hiểu nhầm khi đọc cấu trúc dự án.

**Quyết định:** Xoá toàn bộ `backend/src/main/test/`. Đây là thay đổi an toàn nhất: không file nào đang được compile hoặc chạy, nên không thể làm giảm số test. Sau khi xoá, `mvn test` vẫn phải xanh — đã kiểm chứng ở mục 7.

### 4.2. Phát hiện 2 — Assertion `assertTrue(a.equalsIgnoreCase(b))`

**Bằng chứng (trước khi sửa):**

```java
assertTrue(loginPage.getHeading().equalsIgnoreCase("System Login"),
        "Heading phai la System Login nhung la: " + loginPage.getHeading());
```

Vấn đề không phải là thiếu thông điệp, mà là **assertion không so sánh**. Khi fail, TestNG chỉ báo `expected [true] but found [false]`; thông điệp có in giá trị thực nhưng không có giá trị mong đợi, và stack trace trỏ vào `assertTrue` chứ không phải phép so sánh. Người đọc log phải tự suy luận.

**Quyết định:** Chuyển sang `assertEquals` sau khi chuẩn hoá chữ thường:

```java
assertEquals(loginPage.getHeading().toLowerCase(Locale.ROOT),
        "System Login".toLowerCase(Locale.ROOT),
        "Heading phai la System Login nhung la: " + loginPage.getHeading());
```

Áp dụng cho 10 vị trí trong 4 class UI:

- `LoginPageTest`: heading login, heading register.
- `RegisterPageTest`: heading register, heading login.
- `HomePageTest`: heading login, heading puzzle.
- `PuzzlePageTest`: heading puzzle, filter 1, filter 2, filter Difficulty.

### 4.3. Phát hiện 3 — `assertEquals(true, ...)`

**Bằng chứng (trước khi sửa):**

```java
assertEquals(true, item.get("isAdmin").asBoolean());
```

Cách viết này tạo ra thông điệp lỗi kiểu `expected [true] but found [false]`, không nói field nào sai. Đã đổi thành:

```java
assertTrue(item.get("isAdmin").asBoolean(), "isAdmin phai duoc map thanh true");
```

### 4.4. Phát hiện 4 — Trùng lặp `AuthFlowControllerTest` và `AuthControllerTest`

AI đề xuất gộp hai class. Tôi **không gộp**, vì:

- `AuthControllerTest` (22 `@Test`, 583 dòng) kiểm tra chi tiết từng nhánh: thiếu token, token sai, user bị khoá, email trùng, mật khẩu yếu, JSON lỗi.
- `AuthFlowControllerTest` (6 `@Test`, 280 dòng) kiểm tra luồng end-to-end ở mức controller: register → login → session → logout, dùng để demo nhanh và đọc dễ hơn.
- Gộp sẽ làm giảm số test công bố hoặc tăng thời gian đọc, trong khi **không có test nào fail sai**. Đây là trùng lặp có chủ đích, không phải nợ kỹ thuật.

Quyết định được ghi lại thay vì sửa, đúng tinh thần review: phân biệt “trùng lặp xấu” và “trùng lặp để dễ đọc”.

### 4.5. Phát hiện 5 — Listener phụ thuộc `BaseUiTest`

`TestListener.onTestFailure` kiểm tra `instanceof BaseUiTest` trước khi chụp ảnh. Mọi UI test hiện tại đều kế thừa `BaseUiTest`, nên không có lỗi thực tế. Tuy nhiên nếu sau này có test Selenium không kế thừa base, ảnh sẽ không được chụp mà chỉ ghi log.

**Quyết định:** Giữ nguyên trong Tuần 6 (thay đổi interface có rủi ro, không mang lại giá trị ngay). Ghi nhận là hạn chế đã biết và đề xuất tách `DriverProvider` khi mở rộng framework.

### 4.6. Phát hiện 6 — UI test dùng stub JS thay backend/Firebase

Đây là giới hạn có chủ đích, được ghi trong Javadoc của `LoginPageTest`:

- Form, validate, điều hướng, hiển thị lỗi là **mã thật** của trang.
- Chỉ `window.login`, `getMe`, `checkAuth` được thay bằng stub để test không phụ thuộc Firebase/backend.

Vì vậy test chứng minh được hành vi client-side, **không** chứng minh được tích hợp thật. AI đề xuất thêm integration test với Firebase Emulator; tôi ghi vào hướng phát triển thay vì thêm trong Tuần 6, vì thêm backend thật sẽ làm bộ test chậm và dễ flaky.

### 4.7. Phát hiện 7 — Chrome-only, chạy tuần tự

Hiện tại `DriverFactory` chỉ tạo Chrome; TestNG chạy tuần tự để tránh tranh chấp static server và screenshot. Với quy mô 26 lượt UI, thời gian toàn bộ khoảng 74 giây — chấp nhận được.

**Quyết định:** Không đổi trong Tuần 6. Đề xuất cross-browser và parallel ở vòng sau, khi đã có Selenium Grid hoặc TestNG parallel config ổn định.

### 4.8. Điểm mạnh được giữ nguyên

- 17 vị trí `@Timeout` trong test controller, chặn test treo.
- `@ParameterizedTest` + `@CsvSource` cho biên mật khẩu.
- `mockStatic(FirebaseService.class)` được đóng đúng cách.
- Không có `Thread.sleep()` thật trong test; `BaseUiTest` chỉ nhắc trong Javadoc.
- Không có `printStackTrace()` hoặc `System.out.print` rải rác.
- `@AfterMethod(alwaysRun = true)` luôn `driver.quit()`.

## 5. AI đã sai một lần — và tôi sửa

Đây là phần quan trọng nhất của log này.

AI đề xuất đổi:

```java
assertTrue(x.equalsIgnoreCase(y), message)
```

thành:

```java
assertEqualsIgnoringCase(x, y, message)
```

Tôi áp dụng nguyên đề xuất và chạy:

```bash
mvn -B -f backend/pom.xml test -Dheadless=true
```

Kết quả compile thật:

```text
[ERROR] .../LoginPageTest.java:[45,9] cannot find symbol
[ERROR]   symbol:   method assertEqualsIgnoringCase(java.lang.String,java.lang.String,java.lang.String)
[ERROR]   location: class ui.tests.LoginPageTest
[ERROR] .../RegisterPageTest.java:[39,9] cannot find symbol
...
[INFO] BUILD FAILURE
```

Nguyên nhân: **TestNG 7.10.2 không có `assertEqualsIgnoringCase`**. Đó là API của JUnit/AssertJ, không phải TestNG. AI đã suy luận theo thói quen thư viện khác mà không kiểm tra `javap` trên jar thật.

Cách sửa đúng: giữ `assertEquals` của TestNG và chuẩn hoá hai vế bằng `toLowerCase(Locale.ROOT)`. Cách này:

- Vẫn in ra đầy đủ giá trị thực và mong đợi khi fail.
- Không phụ thuộc API không tồn tại.
- Giữ nguyên ngữ nghĩa so sánh không phân biệt hoa/thường.

Sau khi sửa, còn một lỗi phụ: `HomePageTest` thiếu `import static org.testng.Assert.assertEquals;` vì trước đó chỉ dùng `assertTrue`. Đã bổ sung import và chạy lại.

Bài học: **không tin API do AI gợi ý nếu chưa compile**. Một đề xuất “đẹp” nhưng không tồn tại còn tệ hơn assertion cũ.

## 6. Thay đổi thực tế trong Tuần 6

| File / thư mục | Thay đổi | Loại |
| :-- | :-- | :-- |
| `backend/src/main/test/` | Xoá 3 file template không được compile | Xoá code chết |
| `ui/tests/LoginPageTest.java` | 2 assertion → `assertEquals` có message; thêm `Locale` | Sửa |
| `ui/tests/RegisterPageTest.java` | 2 assertion → `assertEquals` có message; thêm `Locale` | Sửa |
| `ui/tests/HomePageTest.java` | 2 assertion → `assertEquals` có message; thêm `Locale`, import `assertEquals` | Sửa |
| `ui/tests/PuzzlePageTest.java` | 4 assertion → `assertEquals` có message; thêm `Locale` | Sửa |
| `controller/UserSearchControllerTest.java` | `assertEquals(true, ...)` → `assertTrue(..., message)` | Sửa |
| `docs/ai-logs/06_code_review_ai.md` | Tài liệu này | Mới |
| `docs/slides/*.pptx` | Slide bảo vệ | Mới |

Không thay đổi:

- Không sửa `frontend/`, `backend/src/main/java/`.
- Không xoá test, không giảm số lượng test công bố.
- Không đổi dependency hay version.

## 7. Kiểm chứng sau khi sửa

### 7.1. Trước khi sửa (baseline)

```text
JUnit  : Tests run: 93, Failures: 0, Errors: 0, Skipped: 0
TestNG : Tests run: 26, Failures: 0, Errors: 0, Skipped: 0
Tổng   : 119 lượt pass, BUILD SUCCESS
```

### 7.2. Lệnh chạy

```bash
cd "SOF309_SD21304_TS02445_NGUYEN TRINH THAI HUNG"
mvn -B -f backend/pom.xml test -Dheadless=true
```

Lệnh này chạy:

1. `maven-compiler-plugin` biên dịch `backend/src/test/java`.
2. `surefire:test` chạy toàn bộ JUnit.
3. `failsafe:integration-test` chạy TestNG qua `testng.xml`, nhóm `smoke`.
4. `failsafe:verify` xác nhận kết quả.

### 7.3. Sau khi sửa

```text
JUnit  : Tests run: 93, Failures: 0, Errors: 0, Skipped: 0
TestNG : Tests run: 26, Failures: 0, Errors: 0, Skipped: 0
Tổng   : 119 lượt pass, BUILD SUCCESS
```

Số test không đổi là kết quả **đúng**: Tuần 6 là refactor chất lượng, không phải tăng coverage. Điều cần chứng minh là bộ test vẫn xanh sau khi xoá code chết và siết assertion.

### 7.4. Kiểm chứng phụ

- Không còn tham chiếu `assertEqualsIgnoringCase` trong mã nguồn.
- Không còn thư mục `backend/src/main/test/`.
- Báo cáo Surefire có đủ 9 class controller; Failsafe có `TestSuite` 26 lượt.
- Screenshot fail vẫn hoạt động qua `TestListener` (đã thử bằng probe có kiểm soát ở Tuần 5).

## 8. Bài học rút ra

1. **Test không được biên dịch thì không phải test.** Kiểm tra source root trước khi tin vào số lượng file.
2. **Assertion phải so sánh, không chỉ trả boolean.** `assertTrue(a.equals(b))` là anti-pattern vì mất diff.
3. **AI có thể bịa API.** `assertEqualsIgnoringCase` nghe hợp lý nhưng không có trong TestNG. Luôn compile trước khi tin.
4. **Trùng lặp không luôn là lỗi.** Phân biệt trùng lặp gây bảo trì kém với trùng lặp để dễ đọc/demo.
5. **Review phải trả về quyết định, không chỉ danh sách.** Mỗi phát hiện cần một kết luận: sửa, giữ, hay ghi nhận giới hạn.
6. **Không sửa source sản phẩm để làm test xanh.** Mọi thay đổi Tuần 6 nằm trong test và tài liệu.

## 9. Phụ lục — prompt kiểm chứng cuối

```text
Sau khi sửa, hãy giúp tôi kiểm tra lại:
1. Có còn file nào trong backend/src/main/test không?
2. Có còn assertEqualsIgnoringCase hoặc assertTrue(...equalsIgnoreCase...) không?
3. Chạy mvn test và đọc đúng số Tests run từ Surefire/Failsafe, không lấy từ output AI.
4. Nếu số test giảm, liệt kê test nào bị mất và vì sao.
```

Kết quả: không còn file chết, không còn assertion dạng boolean-cho-so-sánh, tổng lượt test giữ nguyên 119 và toàn bộ pass.
