# KẾ HOẠCH KIỂM THỬ (TEST PLAN)

## 1. THÔNG TIN CHUNG

| Trường | Giá trị |
| :--- | :--- |
| **Dự án** | DevClimb - Hệ thống viết code và chấm code trực tuyến bằng Judge0 |
| **Mã lớp** | SD21304 |
| **MSSV** | TS02445 |
| **Họ và tên** | Nguyễn Trinh Thái Hưng |
| **Repository** | `SOF309_SD21304_TS02445_NGUYEN TRINH THAI HUNG` |
| **Phiên bản tài liệu** | 1.0 |
| **Ngày lập** | 14/11/2026 |
| **Người lập** | Nguyễn Trinh Thái Hưng |
| **Căn cứ xây dựng** | `docs/SPECIFICATIONS.md`, mã nguồn `backend/src/main/java/controller`, `frontend/pages` |
| **Tài liệu liên quan** | `docs/TEST_CASES.md`, `docs/ai-logs/01_test_design_ai.md` |
| **Bộ Test Case** | 201 ca trong `docs/TEST_CASES.md`, chia thành 11 nhóm chức năng |

---

## 2. MỤC TIÊU KIỂM THỬ

1. Xác nhận 16 yêu cầu chức năng (FR01 - FR16) trong `SPECIFICATIONS.md` hoạt động đúng trên Controller và giao diện.
2. Kiểm tra toàn bộ quy tắc nghiệp vụ, thông báo lỗi và mã HTTP tại mục 4 của đặc tả.
3. Kiểm tra giá trị biên của các trường nhập: độ dài tên nhóm, shoutout, source code, phân trang, độ khó, điểm số.
4. Kiểm tra xử lý ngoại lệ: JSON sai, thiếu tham số, `id` không phải số, tài nguyên không tồn tại, lỗi Firebase và lỗi Judge0.
5. Kiểm tra phân quyền: Guest - User - Admin; session, đăng xuất, chống session fixation, chống dò tài khoản.
6. Kiểm tra các luồng giao diện chính: đăng nhập, đăng ký, danh sách bài tập, giải bài, nhóm, quản trị.
7. Lập bản đồ truy vết Requirement → Test Case, đồng thời xác nhận 14 điểm lệch đã ghi nhận (DEF-01 - DEF-14).
8. Tạo nền tảng hồi quy (regression) để tái sử dụng cho JUnit, Selenium và GitHub Actions.

---

## 3. PHẠM VI KIỂM THỬ

### 3.1. Trong phạm vi (In-Scope)

| Nhóm chức năng | Yêu cầu | Endpoint / Màn hình chính |
| :--- | :--- | :--- |
| Xác thực | FR01, FR02 | `/auth/login`, `/auth/register`, `/auth/logout`, `/auth/me`, `/auth/acknowledge`; `login.html`, `register.html` |
| Quên mật khẩu | FR02 | `forgot-password.html` (Firebase) |
| Bài tập | FR03 - FR06 | `GET /puzzles`; `puzzle/index.html` |
| Viết và nộp bài | FR07 - FR09 | `POST /submit`; `solve/index.html` |
| Bảng xếp hạng, tìm người dùng | FR10 | `GET /users`; `user-search/index.html` |
| Nhóm | FR11 | `/teams`, `/teams/stats`, `/teams/create`, `/join`, `/leave`, `/kick`, `/update`, `/shoutout`, `/transfer`, `/disband` |
| Quản trị bài tập | FR12 - FR14 | `/admin/puzzles`, `/admin/puzzle`, `/admin/languages`; `admin/dashboard/index.html` |
| Quản trị testcase | FR15 | `/admin/testcases`, `/admin/testcase` |
| Quản trị người dùng | FR16 | `/admin/users`, `/admin/user`, `/admin/user/ban`, `/admin/user/reactivate` |
| Phi chức năng | NFR01 - NFR05 | API chính, trang chính, độ rộng 375px và 1366px, bảo mật thông tin, tải đồng thời |

### 3.2. Ngoài phạm vi (Out-of-Scope)

- Quản lý cuộc thi, thông báo, khiếu nại, cảnh cáo và trophy (trừ logic cấp trophy khi nộp bài đúng).
- Đăng nhập OAuth Google/GitHub bằng tài khoản thật (chỉ kiểm tra smoke sự hiện diện của nút).
- Chỉnh sửa hồ sơ, upload avatar lên Cloudflare R2.
- Kiểm thử hiệu năng chuyên sâu, kiểm thử xâm nhập (penetration test), kiểm thử tải hàng nghìn người dùng.
- Nội dung email đặt lại mật khẩu do Firebase gửi.
- Hoạt động nội bộ của Judge0 CE (chỉ kiểm tra tích hợp qua API).

---

## 4. TÀI LIỆU THAM CHIẾU

| Tài liệu | Mục đích sử dụng |
| :--- | :--- |
| `docs/SPECIFICATIONS.md` | Nguồn yêu cầu chức năng, quy tắc nghiệp vụ, thông báo lỗi và danh sách DEF-01 - DEF-14 |
| `docs/HUONG_DAN_CHI_TIET_6_TUAN.md` | Tiêu chí nghiệm thu từng tuần và kỹ thuật bắt buộc |
| `README.md` | Cấu trúc repo, rubric đánh giá Y1 - Y6 |
| `backend/src/main/java/controller/*.java` | Hành vi thực tế của Controller (nguồn đối chiếu khi thiết kế ca kiểm thử) |
| `backend/src/main/java/filter/AuthFilter.java` | Quy tắc phân quyền Admin |
| `backend/src/main/java/util/ResponseUtil.java` | Định dạng phản hồi JSON thành công/lỗi |
| `frontend/pages/guest/auth/*.html`, `frontend/services/authUiService.js` | ID phần tử, thông báo lỗi và luồng điều hướng giao diện |
| `frontend/pages/user/solve/index.html` | Nút Submit, editor, vùng hiển thị kết quả |

---

## 5. CHIẾN LƯỢC VÀ KỸ THUẬT KIỂM THỬ

### 5.1. Các tầng kiểm thử

| Tầng | Công cụ | Đối tượng | Mục tiêu |
| :--- | :--- | :--- | :--- |
| **Unit** | JUnit 5, Mockito 5, `mockito-junit-jupiter` | Controller, hàm đọc JSON, validate, phân nhánh | Kiểm tra logic, giá trị biên, ngoại lệ với `HttpServletRequest`/`HttpServletResponse` và DAO được mock |
| **API** | Postman hoặc JUnit + HTTP client | Servlet chạy trên Tomcat 11, MySQL 8 | Kiểm tra tích hợp thật với DB, session, Firebase token và Judge0 |
| **UI** | Selenium WebDriver 4, Page Object Model | Chrome, các trang HTML | Kiểm tra luồng người dùng, hiển thị lỗi, điều hướng, trạng thái tải |
| **Phi chức năng** | DevTools, stopwatch, Apache Bench/JMeter mức smoke | API và giao diện | Thời gian phản hồi, responsive, bảo mật thông tin, ổn định cơ bản |

### 5.2. Kỹ thuật thiết kế ca kiểm thử

- **Phân vùng tương đương (Equivalence Partitioning):** chia dữ liệu thành vùng hợp lệ và không hợp lệ cho email, mật khẩu, tên nhóm, shoutout, `page`, `limit`, `score`, `user_code`.
- **Phân tích giá trị biên (Boundary Value Analysis):** kiểm tra tại biên và lân cận biên: tên nhóm 1/100/101 ký tự, shoutout 500/501 ký tự, source code 100.000/100.001 ký tự, `page` 0/1, `limit` 0/1/100/101, mật khẩu 5/6 ký tự.
- **Bảng quyết định (Decision Table):** tổ hợp vai trò (Guest/User/Admin) × hành động (xem, tạo, sửa, xóa) × trạng thái tài khoản (active/banned).
- **Chuyển trạng thái (State Transition):** vòng đời nhóm (chưa có nhóm → là thành viên → là chủ → chuyển chủ/giải tán); vòng đời tài khoản (active → banned → reactivated).
- **Kỹ thuật đoán lỗi (Error Guessing):** JSON rỗng, JSON sai định dạng, thiếu trường, `id` chữ, `null`, chuỗi chỉ có khoảng trắng, gọi API khi chưa đăng nhập, gọi lặp trong thời gian ngắn.
- **Truy vết (Traceability):** mỗi FR và mỗi DEF phải ánh xạ tới ít nhất một Test Case ID.

### 5.3. Ưu tiên thực thi

1. **P1 - Smoke:** đăng nhập, đăng ký, danh sách bài tập, nộp bài, tạo nhóm, CRUD Admin.
2. **P2 - Regression:** validation biên, phân quyền, thông báo lỗi, các DEF đã biết.
3. **P3 - NFR:** thời gian phản hồi, responsive, tải đồng thời.

---

## 6. MÔI TRƯỜNG KIỂM THỬ

| Thành phần | Cấu hình |
| :--- | :--- |
| Hệ điều hành | Windows 11 (local), Ubuntu latest (GitHub Actions) |
| Java | JDK 21 |
| Build | Maven 3.9+ |
| Web server | Apache Tomcat 11.0.27 |
| Cơ sở dữ liệu | MySQL 8.0 |
| Backend URL | `http://localhost:8080/devclimb-backend/api/v1` |
| Frontend URL | `http://localhost:5500/frontend/index.html` (Live Server tại thư mục gốc repo) |
| Trình duyệt | Google Chrome bản mới nhất; Selenium Manager tự tải ChromeDriver |
| Dịch vụ xác thực | Firebase Authentication (project thật, tài khoản test tạo sẵn) |
| Dịch vụ chấm code | Judge0 CE (endpoint công khai hoặc self-host) |
| Công cụ test | JUnit 5.10.2 (controller), TestNG 7.10.2 (Selenium UI), Selenium 4.20.0, Mockito 5, Postman |
| Quản lý mã nguồn | Git + GitHub, workflow `.github/workflows/test.yml` |

**Lưu ý bảo mật:** các tệp `persistence.xml`, `db.properties`, `firebase-service-account.json`, `r2.properties`, `ca-truststore.jks`, `frontend/utils/constants.js` không được đưa lên Git. Khi chạy CI, dùng GitHub Secrets.

### 6.1. CI/CD với GitHub Actions (Y5)

- Workflow: `.github/workflows/test.yml` — chạy khi push/pull request lên `main`/`master` và cho phép `workflow_dispatch`.
- Runner: `ubuntu-latest`, JDK 21 (Temurin), Maven cache.
- Các bước: compile → `surefire:test` (JUnit) → Failsafe `-Dgroups=smoke -Dheadless=true` (TestNG UI) → upload artifact.
- Chrome chạy headless; `CI=true` và `-Dheadless=true` kích hoạt `--headless=new`, `--no-sandbox`, `--disable-dev-shm-usage`.
- Artifact `test-execution-results` gồm `backend/target/surefire-reports/`, `backend/target/failsafe-reports/` và `screenshots/`.
- Kết quả thật ngày 07/12/2026: run [`47864831041`](https://github.com/hungnttts02445-svg/SOF309_SD21304_TS02445_NGUYEN-TRINH-THAI-HUNG/actions/runs/47864831041) — **success**, artifact 114.762 bytes.

---

## 7. DỮ LIỆU KIỂM THỬ

### 7.1. Tài khoản

| Mã | Email | Mật khẩu | Vai trò / Trạng thái | Mục đích |
| :--- | :--- | :--- | :--- | :--- |
| U01 | `user01@devclimb.test` | `Pass@1234` | User, active | Luồng hợp lệ |
| U02 | `user02@devclimb.test` | `Pass@1234` | User, active, chưa có nhóm | Join/leave nhóm |
| U03 | `user03@devclimb.test` | `Pass@1234` | User, active, là thành viên nhóm Alpha | Kick, transfer |
| A01 | `admin01@devclimb.test` | `Admin@1234` | Admin, active | CRUD Admin |
| B01 | `banned01@devclimb.test` | `Pass@1234` | User, `user_isactive = false` | Kiểm tra 403 |
| W01 | `warn01@devclimb.test` | `Pass@1234` | User có warning đã hết hạn | Kiểm tra lazy ban |
| N01 | `new01@devclimb.test` | `Pass@1234` | Chưa có bản ghi trong DB | Đăng ký lần đầu |

### 7.2. Nhóm

| Mã | Tên nhóm | Chủ nhóm | Công khai | Thành viên |
| :--- | :--- | :--- | :---: | :--- |
| T01 | `Alpha` | U01 | Có | U01, U03 |
| T02 | `Beta Private` | U02 | Không | U02 |
| T03 | `Gamma` | U03 | Có | U03 |

### 7.3. Bài tập và testcase

| Mã | Tiêu đề | Ngôn ngữ | Độ khó | Điểm | Testcase |
| :--- | :--- | :--- | :--- | :---: | :--- |
| PZ01 | `Sum Two Numbers` | Python | Easy | 10 | `2 3 -> 5`, `-1 1 -> 0` |
| PZ02 | `Reverse String` | JavaScript | Medium | 20 | `abc -> cba` |
| PZ03 | `Palindrome` | PHP | Hard | 30 | `radar -> true` |
| PZ04 | `No Testcase Puzzle` | Python | Easy | 5 | Không có |
| PZ05 | `Contest Sum` | Python | Medium | 15 | `1 2 -> 3`; thuộc contest 2 bài, có trophy |

### 7.4. Quy ước dữ liệu

- Email test dùng domain `@devclimb.test`; khi tạo mới, thêm hậu tố thời gian để tránh trùng.
- Mật khẩu hợp lệ tối thiểu 6 ký tự theo Firebase; dùng `Pass@1234` cho tài khoản chuẩn.
- Trước mỗi phiên chạy UI, reset DB về bộ seed và xóa dữ liệu phát sinh.
- Không dùng dữ liệu thật của người khác; không ghi token Firebase hoặc mật khẩu vào log.

---

## 8. ĐIỀU KIỆN BẮT ĐẦU VÀ KẾT THÚC

### 8.1. Điều kiện bắt đầu (Entry Criteria)

- `mvn clean package` thành công, WAR deploy được lên Tomcat 11.
- MySQL chạy, đã nạp schema và bộ dữ liệu seed ở mục 7.
- Firebase project hoạt động; tài khoản test đã được tạo.
- Judge0 CE phản hồi bình thường.
- Frontend chạy tại cổng 5500 và gọi đúng backend.
- `docs/SPECIFICATIONS.md` và `docs/TEST_CASES.md` đã được phê duyệt nội bộ.

### 8.2. Điều kiện kết thúc (Exit Criteria)

- 100% ca kiểm thử P1 và P2 đã được thực thi (Pass/Fail/Blocked có lý do).
- Tỷ lệ Pass tối thiểu 95% trên các ca **không gắn DEF**; 14 ca kiểm tra DEF-01 - DEF-14 được đánh giá riêng (Accepted hoặc Open).
- Không còn BUG mức Critical hoặc High mới; các DEF đã biết phải được sửa hoặc chấp nhận bằng văn bản.
- Mọi FR01 - FR16 và DEF-01 - DEF-14 đều có kết quả truy vết.
- Báo cáo kết quả và ảnh chụp lỗi (nếu có) được lưu trong repo.
- Pipeline GitHub Actions báo xanh.

### 8.3. Tạm dừng và tiếp tục

- **Tạm dừng:** Firebase/Judge0 không truy cập được, DB hỏng, Tomcat không khởi động, hoặc phát hiện blocker ảnh hưởng toàn bộ module.
- **Tiếp tục:** khi dịch vụ phục hồi, chạy lại các ca bị Blocked và ghi nhận thời điểm chạy lại.

---

## 9. LỊCH THỰC HIỆN VÀ PHÂN CÔNG

| Tuần | Thời gian | Công việc | Sản phẩm |
| :---: | :--- | :--- | :--- |
| 1 | 02/11 - 08/11/2026 | Đặc tả nghiệp vụ, thiết kế Test Plan và Test Case bằng AI + RAG | `SPECIFICATIONS.md`, `TEST_PLAN.md`, `TEST_CASES.md`, `01_test_design_ai.md` |
| 2 | 09/11 - 15/11/2026 | Viết Unit Test Controller: `@ParameterizedTest`, `@CsvSource`, `assertThrows`, `@Timeout` | Mã nguồn test trong `src/test/java/.../controllers`, `02_junit_script_ai.md` |
| 3 | 16/11 - 22/11/2026 | Xây dựng Selenium POM: `LoginPage`, `RegisterPage`, `PuzzlePage`, `CrudPage` | `ui/pages`, `ui/tests`, `03_selenium_pom_ai.md` |
| 4 | 23/11 - 29/11/2026 | Nâng cấp TestNG: groups, `dependsOnMethods`, `@DataProvider`, `ITestListener` chụp ảnh | `testng.xml`, `screenshots/`, báo cáo |
| 5 | 30/11 - 06/12/2026 | CI/CD GitHub Actions, Chrome headless, upload artifacts | `.github/workflows/test.yml`, `04_debug_logs_ai.md`, `05_github_actions_ai.md` |
| 6 | 07/12/2026 | AI code review, rà soát minh chứng, chuẩn bị slide | `06_code_review_ai.md`, slide bảo vệ |

**Phân công:** Sinh viên Nguyễn Trinh Thái Hưng thực hiện toàn bộ (bài cá nhân): thiết kế, viết test, chạy test, ghi log AI và báo cáo.

---

## 10. RỦI RO VÀ BIỆN PHÁP GIẢM THIỂU

| Rủi ro | Khả năng | Ảnh hưởng | Biện pháp |
| :--- | :---: | :---: | :--- |
| Firebase yêu cầu mạng và cấu hình project | Cao | Cao | Chuẩn bị service account, chạy smoke trước; mock `FirebaseService` trong Unit Test |
| Judge0 phản hồi chậm hoặc hết quota | Trung bình | Cao | Dùng testcase nhỏ, mock `Judge0Util` trong Unit Test, ghi nhận thời gian chờ |
| Dữ liệu DB thay đổi giữa các lần chạy | Cao | Trung bình | Seed lại DB trước mỗi suite; dùng email/tên nhóm có hậu tố thời gian |
| Selenium flaky do chờ phần tử | Trung bình | Trung bình | Dùng `WebDriverWait`, tránh `Thread.sleep`, chụp ảnh khi fail |
| Lộ thông tin cấu hình khi push | Thấp | Cao | `.gitignore` các tệp bí mật; dùng GitHub Secrets |
| Thời gian 6 tuần ngắn | Trung bình | Cao | Ưu tiên P1 trước, P2 sau; tự động hóa các luồng lặp lại |
| Môi trường CI khác local | Trung bình | Trung bình | Chạy Chrome headless, cố định JDK 21 và Ubuntu latest |

---

## 11. SẢN PHẨM BÀN GIAO

- `docs/TEST_PLAN.md` - tài liệu này.
- `docs/TEST_CASES.md` - bộ ca kiểm thử chi tiết, có truy vết.
- Mã nguồn Unit Test JUnit 5 cho Controller.
- Mã nguồn Selenium theo Page Object Model, chạy bằng TestNG.
- `testng.xml`, `screenshots/` (ảnh khi fail).
- `.github/workflows/test.yml` và báo cáo trên tab Actions.
- `docs/ai-logs/01_test_design_ai.md` đến `06_code_review_ai.md`.
- Báo cáo tổng kết kết quả kiểm thử (Markdown hoặc PDF).

---

## 12. MA TRẬN TRUY VẾT (TRACEABILITY MATRIX)

### 12.1. Yêu cầu chức năng

| Yêu cầu | Nội dung | Test Case |
| :--- | :--- | :--- |
| FR01 | Tạo tài khoản mới | TC_AUTH_11 - TC_AUTH_21 |
| FR02 | Đăng nhập, đăng xuất, quên mật khẩu | TC_AUTH_01 - TC_AUTH_10, TC_AUTH_22 - TC_AUTH_28, TC_FPW_01 - TC_FPW_07 |
| FR03 | Hiển thị danh sách bài tập | TC_PUZ_01 - TC_PUZ_06, TC_PUZ_16 |
| FR04 | Tìm kiếm bài tập | TC_PUZ_07 - TC_PUZ_08, TC_PUZ_17 |
| FR05 | Lọc theo độ khó và ngôn ngữ | TC_PUZ_09 - TC_PUZ_12, TC_PUZ_17 |
| FR06 | Xem chi tiết bài tập | TC_PUZ_13 - TC_PUZ_15, TC_PUZ_16, TC_PUZ_19 |
| FR07 | Viết code trên website | TC_SUB_23 - TC_SUB_25 |
| FR08 | Chạy thử code | TC_RUN_01 - TC_RUN_02 |
| FR09 | Nộp bài và nhận kết quả | TC_SUB_01 - TC_SUB_26 |
| FR10 | Bảng xếp hạng, tìm người dùng | TC_RANK_01 - TC_RANK_08 |
| FR11 | Tạo và quản lý nhóm | TC_TEAM_01 - TC_TEAM_44 |
| FR12 - FR14 | Thêm, sửa, xóa bài tập | TC_CRUD_01 - TC_CRUD_24 |
| FR15 | Quản lý testcase | TC_TCM_01 - TC_TCM_17 |
| FR16 | Quản lý tài khoản người dùng | TC_USR_01 - TC_USR_18 |
| NFR01 - NFR05 | Phi chức năng | TC_NFR_01 - TC_NFR_08 |

### 12.2. Điểm lệch đã ghi nhận

| Mã | Nội dung | Test Case |
| :--- | :--- | :--- |
| DEF-01 | `lang_id` lạ bị âm thầm đổi thành Python | TC_SUB_16 |
| DEF-02 | Không chặn nộp bài với `user_code` rỗng | TC_SUB_10 |
| DEF-03 | Thiếu `puz_id`/`lang_id` gây `NullPointerException` | TC_SUB_11 |
| DEF-04 | Không kiểm tra `difficulty` thuộc Easy/Medium/Hard | TC_CRUD_04 |
| DEF-05 | Không chặn `score` âm | TC_CRUD_05 |
| DEF-06 | Thông báo đăng nhập sai khác SRS (dùng chung một thông báo) | TC_AUTH_02, TC_AUTH_03 |
| DEF-07 | Đăng nhập Admin không chuyển đến trang Admin | TC_AUTH_10 |
| DEF-08 | Không có chức năng chạy thử code riêng | TC_RUN_01, TC_RUN_02 |
| DEF-09 | Danh sách người dùng sắp theo tên, không theo điểm | TC_RANK_02 |
| DEF-10 | Tạo nhóm trùng tên làm mất nhóm cũ trước khi báo lỗi | TC_TEAM_07 |
| DEF-11 | Nút gửi quên mật khẩu bị khóa sau khi submit email rỗng | TC_FPW_04 |
| DEF-12 | Tạo testcase không kiểm tra `puzId` tồn tại | TC_TCM_06 |
| DEF-13 | Tạo testcase không bắt buộc `input` và `output` | TC_TCM_07 |
| DEF-14 | Cấm người dùng với `id` không tồn tại vẫn trả thành công | TC_USR_08 |

---

## 13. QUY ƯỚC TRẠNG THÁI VÀ MỨC ĐỘ LỖI

### 13.1. Trạng thái ca kiểm thử

| Trạng thái | Ý nghĩa |
| :--- | :--- |
| **Chưa chạy** | Ca đã thiết kế nhưng chưa thực thi (trạng thái của tài liệu ở Tuần 1) |
| **Pass** | Kết quả thực tế khớp kết quả mong đợi |
| **Fail** | Kết quả thực tế khác kết quả mong đợi; đã ghi nhận BUG hoặc DEF |
| **Blocked** | Không thể chạy do môi trường/dịch vụ |
| **Skipped** | Bỏ qua có lý do và được ghi chú |

### 13.2. Mức độ lỗi

| Mức | Định nghĩa | Ví dụ |
| :--- | :--- | :--- |
| **Critical** | Mất dữ liệu, lộ quyền Admin, không thể đăng nhập/nộp bài | Gọi API Admin khi chưa đăng nhập vẫn thành công |
| **High** | Sai nghiệp vụ chính, sai mã HTTP, mất dữ liệu nhóm | Tạo nhóm trùng tên làm mất nhóm cũ |
| **Medium** | Sai thông báo, thiếu validation phụ, lỗi hiển thị | `score` âm vẫn được lưu |
| **Low** | Lỗi giao diện nhỏ, chính tả, khoảng trắng | Nút bị lệch vài pixel |

---

## 14. QUẢN LÝ DEFECT

- **DEF-01 - DEF-14:** các điểm lệch đã được ghi nhận trong `SPECIFICATIONS.md` mục 7. Khi chạy, ca tương ứng được đánh **Fail** và giữ nguyên mã DEF.
- **BUG-xx:** lỗi mới phát hiện trong quá trình thực thi, chưa có trong danh sách DEF.
- Mỗi defect phải có: mã, tiêu đề, môi trường, bước tái hiện, kết quả thực tế, kết quả mong đợi, mức độ, ảnh chụp/log, trạng thái.
- Defect Critical/High phải được báo ngay khi phát hiện; không chờ đến cuối tuần.

---

## 15. TIÊU CHÍ CHẤT LƯỢNG CỦA MỘT CA KIỂM THỬ

1. Có ID duy nhất và ánh xạ tới FR hoặc DEF.
2. Có tiền điều kiện rõ ràng, dữ liệu cụ thể, các bước không phụ thuộc thứ tự ngẫu nhiên.
3. Kết quả mong đợi quan sát được (mã HTTP, thông báo, trạng thái UI, dữ liệu DB).
4. Không gộp nhiều kết quả độc lập vào một ca nếu có thể tách.
5. Có thể tự động hóa hoặc thực thi thủ công mà không cần giải thích thêm.
6. Không phụ thuộc vào dữ liệu còn sót từ lần chạy trước.
