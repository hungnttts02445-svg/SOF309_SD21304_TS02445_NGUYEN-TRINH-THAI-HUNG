# AI Log 05 — GitHub Actions CI/CD & Chrome Headless (Tuần 5, Y5)

Tài liệu ghi lại cách AI hỗ trợ thiết kế pipeline GitHub Actions cho dự án DevClimb, các lỗi cấu hình thật đã gặp, cách sửa và bằng chứng chạy xanh trên GitHub. Nội dung viết bằng tiếng Việt, mã hoá UTF-8.

## 1. Ngữ cảnh & mục tiêu

- **Y5:** tự động hoá kiểm thử bằng GitHub Actions, chạy Chrome headless trên Ubuntu và upload báo cáo/ảnh lỗi lên **Artifacts**.
- Repo: `hungnttts02445-svg/SOF309_SD21304_TS02445_NGUYEN-TRINH-THAI-HUNG`
- Nhánh chính: `main`
- Workflow: `.github/workflows/test.yml`
- Bộ test gồm 2 tầng:
  - **JUnit 5** cho controller (93 test).
  - **TestNG + Selenium** cho UI (26 test; nhóm `smoke` có 8 test).

## 2. Prompt đã gửi cho AI

> "Tôi cần hoàn thành Y5: tạo GitHub Actions workflow chạy Selenium trên Ubuntu, dùng Chrome headless, upload báo cáo và ảnh chụp lỗi lên Artifacts.
> Repo của tôi có `pom.xml` ở thư mục gốc nhưng module test thật nằm trong `backend/pom.xml`; UI test chạy bằng Failsafe + TestNG, đọc `../testng.xml`.
> Hãy kiểm tra workflow hiện tại, chỉ ra vì sao nó có thể 'xanh' mà không chạy test, rồi viết workflow đúng. Yêu cầu: chạy được nhóm `smoke`, không dùng `Thread.sleep()`, không sửa `frontend/`."

## 3. Kiểm tra workflow cũ (phát hiện lỗi thật)

Workflow cũ:

```yaml
- name: Run Tests
  run: mvn clean test

- name: Upload Test Report
  if: always()
  uses: actions/upload-artifact@v4
  with:
    name: test-reports
    path: target/surefire-reports/
```

**Vấn đề:**

1. `mvn clean test` chạy ở thư mục gốc. POM gốc là `packaging=jar`, **không khai báo module `backend`**, nên Maven không chạy test nào.
2. Đường dẫn `target/surefire-reports/` không tồn tại ở thư mục gốc.
3. `actions/upload-artifact@v4` không tìm thấy file nhưng job vẫn `success`; artifact rỗng.

**Bằng chứng từ GitHub API:**

- Run `47863520317` (commit `ada3cf1`): `conclusion=success`.
- `artifacts.total_count = 0`.
- Các bước chỉ chạy Maven ở root, không có báo cáo TestNG/JUnit thật.

→ Đây là **false green**: pipeline xanh vì không có test để fail, không phải vì test đã pass.

## 4. AI đề xuất & cấu hình mới

### 4.1. Nguyên tắc

- Chạy đúng module: `mvn -f backend/pom.xml ...`.
- Tách rõ 2 tầng:
  1. `surefire:test` chạy toàn bộ JUnit (không bị `-Dgroups=smoke` lọc mất).
  2. `failsafe:integration-test` + `failsafe:verify` chạy TestNG nhóm `smoke`.
- Bật headless bằng cả biến môi trường `CI` (GitHub Actions tự set) và `-Dheadless=true`.
- Upload báo cáo Surefire, Failsafe và thư mục `screenshots/`.
- Dùng `if: always()` để vẫn có artifact khi test fail.

### 4.2. Workflow hoàn chỉnh

```yaml
name: CI Automation Test Suite

on:
  push:
    branches: [ main, master ]
  pull_request:
    branches: [ main, master ]
  workflow_dispatch:

permissions:
  contents: read

concurrency:
  group: ci-${{ github.ref }}
  cancel-in-progress: true

jobs:
  smoke:
    name: Smoke tests (headless Chrome)
    runs-on: ubuntu-latest
    timeout-minutes: 30

    steps:
      - name: Checkout code
        uses: actions/checkout@v4

      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: maven

      - name: Show tool versions
        run: |
          (google-chrome --version || chromium-browser --version || chromium --version) || true
          java -version
          mvn -version

      - name: Compile main and test sources
        run: mvn -B -f backend/pom.xml clean test-compile

      - name: Run JUnit controller tests
        run: mvn -B -f backend/pom.xml surefire:test

      - name: Run smoke UI tests (TestNG, headless Chrome)
        run: mvn -B -f backend/pom.xml failsafe:integration-test failsafe:verify -Dgroups=smoke -Dheadless=true

      - name: Write test summary
        if: always()
        run: |
          SUMMARY="backend/target/failsafe-reports/failsafe-summary.xml"
          echo "### Smoke test result" >> "$GITHUB_STEP_SUMMARY"
          if [ -f "$SUMMARY" ]; then
            COMPLETED=$(grep -oP '(?<=<completed>)[0-9]+' "$SUMMARY" || echo "0")
            FAILURES=$(grep -oP '(?<=<failures>)[0-9]+' "$SUMMARY" || echo "0")
            ERRORS=$(grep -oP '(?<=<errors>)[0-9]+' "$SUMMARY" || echo "0")
            SKIPPED=$(grep -oP '(?<=<skipped>)[0-9]+' "$SUMMARY" || echo "0")
            echo "- TestNG UI: **$COMPLETED run / $FAILURES failures / $ERRORS errors / $SKIPPED skipped**" >> "$GITHUB_STEP_SUMMARY"
          else
            echo "- TestNG UI summary not found (see uploaded reports)." >> "$GITHUB_STEP_SUMMARY"
          fi
          echo "- JUnit controller tests: see \`backend/target/surefire-reports/\`" >> "$GITHUB_STEP_SUMMARY"
          echo "- Browser: headless Chrome on \`ubuntu-latest\`" >> "$GITHUB_STEP_SUMMARY"
          echo "- Artifact: \`test-execution-results\` (Surefire + Failsafe reports, screenshots)" >> "$GITHUB_STEP_SUMMARY"

      - name: Upload test reports and screenshots
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: test-execution-results
          path: |
            backend/target/surefire-reports/
            backend/target/failsafe-reports/
            screenshots/
          if-no-files-found: warn
          retention-days: 14
```

### 4.3. Headless Chrome

`ui.base.DriverFactory` đã hỗ trợ sẵn:

```java
ChromeOptions options = new ChromeOptions();
if (Boolean.parseBoolean(System.getProperty("headless", "false"))
        || "true".equalsIgnoreCase(System.getenv("CI"))) {
    options.addArguments("--headless=new");
}

options.addArguments(
        "--window-size=1440,900",
        "--disable-gpu",
        "--no-sandbox",
        "--disable-dev-shm-usage",
        "--remote-allow-origins=*",
        "--lang=en-US"
);
```

- GitHub Actions tự đặt `CI=true`; workflow còn truyền thêm `-Dheadless=true` để chắc chắn.
- `--no-sandbox` và `--disable-dev-shm-usage` cần cho container Ubuntu.
- Selenium Manager tự tải ChromeDriver khớp Chrome trên runner, không cần cài thủ công.
- `FrontendServer` tự phục vụ `frontend/` tại `http://localhost:5500`, nên CI không cần bật Live Server.

## 5. Kiểm chứng local trước khi push

Chạy đúng chuỗi lệnh CI từ thư mục gốc repo, ngày 07/12/2026:

```bash
mvn -B -f backend/pom.xml clean test-compile
mvn -B -f backend/pom.xml surefire:test
mvn -B -f backend/pom.xml failsafe:integration-test failsafe:verify -Dgroups=smoke -Dheadless=true
```

Kết quả thật:

```text
[INFO] Tests run: 93, Failures: 0, Errors: 0, Skipped: 0   (Surefire - JUnit)
[INFO] Tests run: 8,  Failures: 0, Errors: 0, Skipped: 0   (Failsafe - TestNG smoke)
[INFO] BUILD SUCCESS
```

Thời gian: compile 10,47 giây; JUnit 4,07 giây; TestNG smoke 16,33 giây.

## 6. Kết quả trên GitHub Actions (bằng chứng thật)

| Hạng mục | Giá trị |
| :--- | :--- |
| Workflow | `CI Automation Test Suite` |
| Run ID | `47864831041` |
| Commit | `8371f1f` (`tuan5: chay CI that voi JUnit va TestNG smoke headless`) |
| Sự kiện | `push` lên `main` |
| Kết quả | **success** |
| Thời gian job | 16:18:42Z → 16:19:51Z (khoảng 69 giây) |
| Artifact | `test-execution-results` |
| Dung lượng artifact | **114.762 bytes** (khoảng 112 KB) |
| Lưu trữ | 14 ngày |
| Link run | https://github.com/hungnttts02445-svg/SOF309_SD21304_TS02445_NGUYEN-TRINH-THAI-HUNG/actions/runs/47864831041 |

Các bước trong job đều `success`:

1. Checkout code
2. Set up JDK 21
3. Show tool versions
4. Compile main and test sources
5. Run JUnit controller tests
6. Run smoke UI tests (TestNG, headless Chrome)
7. Write test summary
8. Upload test reports and screenshots

Artifact chứa:

```text
backend/target/surefire-reports/    # JUnit controller tests
backend/target/failsafe-reports/    # TestNG UI suite + failsafe-summary.xml
screenshots/                        # ảnh lỗi do ITestListener tạo (nếu có)
```

## 7. Xử lý sự cố & lưu ý

### 7.1. Warning CDP

Log CI có thể xuất hiện:

```text
WARNING: Unable to find CDP implementation matching 158
WARNING: Unable to find version of CDP to use for 158.0.8127.108 ...
```

- Đây là warning do Chrome mới hơn phiên bản CDP mà Selenium 4.20.0 hỗ trợ.
- Không làm fail test; các lệnh CDP dùng chung vẫn hoạt động.
- Có thể bỏ qua, hoặc nâng Selenium / pin Chrome cùng phiên bản nếu muốn log sạch tuyệt đối.

### 7.2. Không dùng `-Dgroups=smoke` cho bước JUnit

Nếu chạy `mvn test -Dgroups=smoke`, Surefire JUnit Platform hiểu `groups` như tag và có thể chạy **0 test JUnit**. Vì vậy workflow tách:

- `surefire:test` → chạy toàn bộ JUnit.
- Failsafe + `-Dgroups=smoke` → chỉ chạy UI smoke.

### 7.3. Không commit file bí mật

CI không cần Firebase service account/DB thật vì UI test stub `window.login`, `window.register`, `getMe`, `checkAuth` trong trình duyệt. Các file như `firebase-service-account.json`, `db.properties`, `persistence.xml` vẫn nằm trong `.gitignore`.

## 8. Đối chiếu tiêu chí nghiệm thu Tuần 5

| Tiêu chí | Trạng thái | Bằng chứng |
| :--- | :---: | :--- |
| Push code → tab Actions xanh | ✅ | Run `47864831041`, `conclusion=success` |
| Tải được artifact `test-execution-results` | ✅ | Artifact 114.762 bytes, chứa báo cáo + screenshots |
| Có `docs/ai-logs/04_debug_logs_ai.md` | ✅ | Log debug thật + stack trace |
| Có `docs/ai-logs/05_github_actions_ai.md` | ✅ | Tài liệu này |
| Chạy Chrome headless trên Ubuntu | ✅ | `ubuntu-latest`, `CI=true` + `-Dheadless=true` |
| Không sửa `frontend/` | ✅ | `git diff -- frontend` trống |

## 9. Lệnh tái lập

```bash
# Toàn bộ local (JUnit + TestNG)
cd backend
mvn test

# Đúng chuỗi CI (từ thư mục gốc repo)
mvn -B -f backend/pom.xml clean test-compile
mvn -B -f backend/pom.xml surefire:test
mvn -B -f backend/pom.xml failsafe:integration-test failsafe:verify -Dgroups=smoke -Dheadless=true
```

Mỗi lần push lên `main`/`master` hoặc mở pull request, workflow tự chạy lại và cập nhật artifact mới.
