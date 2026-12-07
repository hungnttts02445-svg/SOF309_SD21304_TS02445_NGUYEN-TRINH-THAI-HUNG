# AI Log 04 — Debug lỗi Selenium cùng AI (Tuần 5, Y6)

Tài liệu ghi lại các lỗi **thật** gặp trong quá trình hoàn thiện bộ test DevClimb, stack trace gửi cho AI, phân tích nguyên nhân và cách sửa. Nội dung viết bằng tiếng Việt, mã hoá UTF-8.

> Ghi chú trung thực: mục 3.1 dùng một **probe có kiểm soát** để tạo `TimeoutException` thật, phục vụ việc thu stack trace và kiểm chứng quy trình debug. Probe đã được xoá sau khi ghi log, không nằm trong bộ test bàn giao.

## 1. Ngữ cảnh & mục tiêu

- Tuần 5 yêu cầu (Y6): khi test văng `Exception`, sao chép log gửi AI để phân tích và sửa.
- Bộ UI test dùng Selenium 4.20.0 + Chrome 158 + TestNG 7.10.2, chạy local và trên GitHub Actions.
- Mục tiêu: hiểu đúng nguyên nhân lỗi, không đoán mò, không dùng `Thread.sleep()` và không sửa source `frontend/`.

## 2. Prompt đã gửi cho AI

> "Tôi đang chạy Selenium 4.20.0 với Chrome 158 trên Windows 11, test TestNG dùng `WebDriverWait`.
> Test báo `org.openqa.selenium.TimeoutException: Expected condition failed: waiting for visibility of element located by By.id: phan-tu-khong-ton-tai (tried for 3 second(s) with 500 milliseconds interval)`.
> Đính kèm stack trace và capabilities của ChromeDriver.
> Hãy cho biết: (1) lỗi nằm ở locator, ở trang hay ở thời gian chờ; (2) cách sửa đúng với Page Object Model; (3) cách tránh lỗi tương tự khi chạy CI headless."

## 3. Các ca debug thật

### 3.1. Ca 1 — `TimeoutException` khi chờ element không tồn tại

**Thời điểm:** 23:17:42 ngày 07/12/2026 (probe có kiểm soát, đã xoá sau khi chạy).

**Raw log (trích nguyên văn):**

```text
org.openqa.selenium.TimeoutException: Expected condition failed: waiting for visibility of element located by By.id: phan-tu-khong-ton-tai (tried for 3 second(s) with 500 milliseconds interval)
Build info: version: '4.20.0', revision: '866c76ca80'
System info: os.name: 'Windows 11', os.arch: 'amd64', os.version: '10.0', java.version: '21.0.12.1'
Driver info: org.openqa.selenium.chrome.ChromeDriver
Capabilities {browserName: chrome, browserVersion: 158.0.8127.108,
  chrome: {chromedriverVersion: 158.0.8127.107 ...},
  pageLoadStrategy: normal, platformName: windows,
  timeouts: {implicit: 0, pageLoad: 300000, script: 30000}}
Session ID: 2a2881a9a37e314d573d8712a6427f9b
	at org.openqa.selenium.support.ui.WebDriverWait.timeoutException(WebDriverWait.java:84)
	at org.openqa.selenium.support.ui.FluentWait.until(FluentWait.java:228)
	at ui.tests.DebugTimeoutProbeTest.waitsForElementThatDoesNotExist(DebugTimeoutProbeTest.java:20)
	at java.base/jdk.internal.reflect.DirectMethodHandleAccessor.invoke(DirectMethodHandleAccessor.java:103)
	at org.testng.internal.invokers.TestInvoker.invokeMethod(TestInvoker.java:686)
	...
```

**AI phân tích:**

1. `TimeoutException` là kết quả **đúng** của `WebDriverWait`: trong 3 giây, điều kiện `visibilityOfElementLocated(By.id("phan-tu-khong-ton-tai"))` không bao giờ đúng.
2. Nguyên nhân gốc là **locator không tồn tại trong DOM**, không phải Chrome chậm. Bằng chứng: `implicit: 0`, `pageLoadStrategy: normal`, trang đã tải xong; wait chỉ poll mỗi 500 ms.
3. Không nên "chữa cháy" bằng cách tăng timeout hoặc thêm `Thread.sleep()`. Nếu id sai, tăng lên 60 giây vẫn fail và làm suite chậm.
4. Cách sửa đúng theo POM:
   - Lấy locator thật từ Page Object / DOM của trang, không tự đặt id.
   - Giữ `WebDriverWait` với timeout hợp lý (10 giây trong `BasePage`).
   - Nếu cần chờ dữ liệu bất đồng bộ, chờ **điều kiện nghiệp vụ** (text, số dòng, URL) thay vì chờ element bất kỳ.
5. Khi chạy CI headless, lỗi locator vẫn tái hiện y hệt; headless không che lỗi. Vì vậy log này dùng được để kiểm chứng cấu hình CI.

**Sinh viên sửa & kiểm chứng:**

- Probe chỉ dùng để thu log, không đưa vào `testng.xml`; đã xoá file `DebugTimeoutProbeTest.java` sau khi chạy.
- Các test thật dùng locator lấy từ DOM qua Page Object (`LoginPage`, `RegisterPage`, `PuzzlePage`, `HomePage`).
- Không thêm `Thread.sleep()`; toàn bộ chờ đợi đi qua `WebDriverWait` trong `BasePage`/`BaseUiTest`.
- Chạy lại smoke: **8 pass / 0 fail**, full UI suite: **26 pass / 0 fail**.

### 3.2. Ca 2 — `AssertionError` cố ý để kiểm tra `ITestListener`

**Thời điểm:** 22:21:57 ngày 07/12/2026.

**Raw log (trích):**

```text
java.lang.AssertionError: Intentional failure to verify ITestListener screenshot capture
	at org.testng.Assert.fail(Assert.java:111)
	at ui.tests.ListenerScreenshotProbeTest.screenshotListenerProbe(ListenerScreenshotProbeTest.java:16)
	...
Da luu anh loi: C:\Users\User\Desktop\...\screenshots\ListenerScreenshotProbeTest_screenshotListenerProbe_20261207_222157_229.png
```

**AI phân tích:**

- `AssertionError` không phải lỗi hạ tầng; đây là test fail có chủ đích để kiểm tra listener.
- `ITestListener.onTestFailure()` nhận được `ITestResult`, lấy driver từ test instance (`BaseUiTest.getDriver()`), chụp ảnh và ghi vào `screenshots/`.
- Cần kiểm tra: driver còn sống tại thời điểm `onTestFailure` (chưa bị `@AfterMethod` quit), thư mục tồn tại, tên file có timestamp để không ghi đè.
- Ảnh phải là bằng chứng thật, không tạo file rỗng hoặc ảnh giả.

**Sinh viên sửa & kiểm chứng:**

- `ui.listeners.TestListener` đã được đăng ký trong `testng.xml`; ảnh thực tế được tạo:
  - `screenshots/ListenerScreenshotProbeTest_screenshotListenerProbe_20261207_222157_229.png` (11.842 bytes).
- Sau khi xác nhận, probe được loại khỏi suite; full suite vẫn **26/0/0/0**.

### 3.3. Ca 3 — Cảnh báo CDP khi Chrome mới hơn Selenium

**Raw log (trích):**

```text
WARNING: Unable to find CDP implementation matching 158
WARNING: Unable to find version of CDP to use for 158.0.8127.108. You may need to include
a dependency on a specific version of the CDP using something similar to
`org.seleniumhq.selenium:selenium-devtools-v86:4.20.0` ...
```

**AI phân tích:**

- Selenium 4.20.0 đóng gói sẵn các interface CDP đến một phiên bản Chrome nhất định; Chrome 158 mới hơn nên Selenium không tìm thấy class CDP khớp.
- Đây là **warning**, không phải exception. Các lệnh CDP dùng chung (`Network.enable`, `Network.setBlockedURLs`, `Page.addScriptToEvaluateOnNewDocument`) vẫn chạy qua session CDP hiện tại.
- Bằng chứng: toàn bộ 26 test vẫn pass; log chỉ xuất hiện khi tạo ChromeDriver.
- Cách xử lý:
  - Giữ nguyên nếu test vẫn xanh (phương án đang dùng).
  - Hoặc nâng Selenium lên bản hỗ trợ Chrome mới hơn.
  - Hoặc pin Chrome/ChromeDriver cùng phiên bản trong CI.
- Không nên bỏ qua một warning thật sự làm fail test; cần phân biệt warning CDP với lỗi nghiệp vụ.

### 3.4. Ca 4 — Pipeline "xanh" nhưng không chạy test

**Thời điểm:** rà soát ngày 07/12/2026.

**Hiện tượng:**

- Workflow cũ chạy `mvn clean test` tại thư mục gốc repo.
- Repo gốc là POM `packaging=jar`, không khai báo module `backend`, nên lệnh này không chạy test nào.
- Bước upload trỏ `target/surefire-reports/` (không tồn tại); GitHub Actions vẫn báo `success` nhưng **không có artifact**.

**AI phân tích:**

- Đây là "false green": job xanh vì Maven không có test để fail, không phải vì test đã pass.
- Phải chạy đúng module `backend` và kiểm tra báo cáo thật:
  - `backend/target/surefire-reports/` (JUnit)
  - `backend/target/failsafe-reports/` (TestNG)
  - `screenshots/`
- Nên tách bước JUnit và TestNG smoke để không bị `-Dgroups=smoke` lọc mất unit test JUnit.

**Sinh viên sửa & kiểm chứng:**

- Workflow mới chạy `clean test-compile` → `surefire:test` → Failsafe smoke headless.
- Kết quả local: **93 JUnit pass**, **8 smoke pass**.
- Kết quả GitHub Actions: run `47864831041` xanh, artifact `test-execution-results` (114.762 bytes).
- Chi tiết cấu hình nằm trong `docs/ai-logs/05_github_actions_ai.md`.

## 4. Tổng hợp kết quả sau debug

| Hạng mục | Kết quả thật |
| :--- | :--- |
| Full TestNG UI suite (local) | **26 pass / 0 fail / 0 error / 0 skipped** |
| Smoke group (local + CI) | **8 pass / 0 fail / 0 skipped** |
| Regression group (local) | **23 pass / 0 fail / 0 skipped** (18 + 5 smoke điều kiện) |
| JUnit controller (local + CI) | **93 pass / 0 fail / 0 error / 0 skipped** |
| Ảnh lỗi do listener tạo | `screenshots/ListenerScreenshotProbeTest_screenshotListenerProbe_20261207_222157_229.png` |
| GitHub Actions | Run `47864831041` — **success**, artifact 114.762 bytes |

## 5. Bài học

1. `TimeoutException` phải đọc **locator + điều kiện chờ**, không chỉ nhìn timeout.
2. `WebDriverWait` là cách chờ đúng; `Thread.sleep()` chỉ che triệu chứng và làm CI chậm.
3. Listener chụp ảnh phải chạy **trước** `driver.quit()` và phải kiểm chứng bằng một test fail thật.
4. Warning CDP không đồng nghĩa test fail; cần đọc đúng mức độ ảnh hưởng.
5. CI xanh chỉ có ý nghĩa khi log chứng minh **có test được chạy** và artifact có nội dung thật.
