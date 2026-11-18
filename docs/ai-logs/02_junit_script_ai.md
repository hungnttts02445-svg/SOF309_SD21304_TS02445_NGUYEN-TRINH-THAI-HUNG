# Nhật ký AI: Viết Unit Test Controller với JUnit 5 (Y3 - Tuần 2)

- **Dự án:** DevClimb - Hệ thống viết code và chấm code trực tuyến bằng Judge0
- **Sinh viên:** Nguyễn Trinh Thái Hưng - TS02445 - SD21304
- **Ngày thực hiện:** 18/11/2026
- **Công cụ AI:** OpenCode (model DeepSeek V4.1 Flash Free)
- **Phạm vi:** Tuần 2 - Viết Unit Test cho Controller bằng JUnit 5, Parameterized Test, Exception Testing và Timeout Testing

---

## 1. Ngữ cảnh & Mục tiêu

### 1.1. Bối cảnh

Sau Tuần 1, dự án đã có:

- `docs/TEST_PLAN.md` - kế hoạch kiểm thử 15 phần, có truy vết FR01 - FR16 và DEF-01 - DEF-14.
- `docs/TEST_CASES.md` - 201 ca kiểm thử, trong đó 49 ca ở tầng Unit và 113 ca ở tầng API.
- `docs/ai-logs/01_test_design_ai.md` - nhật ký AI của Tuần 1.

Tuy nhiên toàn bộ 201 ca vẫn ở trạng thái **"Chưa chạy"**. Mã nguồn backend chưa có thư mục `src/test/java` chuẩn; các tệp test mẫu của giảng viên nằm sai vị trí `backend/src/main/test` và không được Maven biên dịch.

### 1.2. Mục tiêu Tuần 2

Theo `docs/HUONG_DAN_CHI_TIET_6_TUAN.md`, Tuần 2 yêu cầu:

1. Viết unit test cho Controller trong `src/test/java/.../controllers/`.
2. Áp dụng `@ParameterizedTest` + `@CsvSource` để kiểm tra giá trị biên của form.
3. Áp dụng `assertThrows()` để bắt lỗi nghiệp vụ.
4. Áp dụng `@Timeout` để chống treo vòng lặp vô tận.
5. Chạy `mvn test -Dtest=*ControllerTest` đạt **BUILD SUCCESS, 100% Pass**.
6. Ghi prompt và quá trình làm việc vào `docs/ai-logs/02_junit_script_ai.md`.

---

## 2. Prompt đã gửi cho AI

### 2.1. Prompt gốc của sinh viên

Nội dung nguyên văn của yêu cầu trong phiên làm việc:

```text
bạn hãy làm tiếp tuần 2
```

### 2.2. Các tệp AI đã đọc để lấy ngữ cảnh

| Tệp | Nội dung sử dụng |
| :--- | :--- |
| `docs/HUONG_DAN_CHI_TIET_6_TUAN.md` | Mục "TUẦN 2", các bước 2.1 - 2.5 và tiêu chí nghiệm thu |
| `docs/SPECIFICATIONS.md` | Quy tắc nghiệp vụ FR01, FR02, FR10; mã lỗi và thông báo |
| `docs/TEST_CASES.md` | 201 ca kiểm thử Tuần 1, đặc biệt nhóm TC_AUTH và TC_RANK |
| `backend/pom.xml` | Phiên bản Java 21, dependency hiện có, cấu hình build |
| `backend/src/main/java/controller/AuthController.java` | Luồng login/register/logout/me/acknowledge |
| `backend/src/main/java/controller/UserSearchController.java` | Phân trang, chuẩn hóa `page`/`limit`, tìm kiếm |
| `backend/src/main/java/controller/HomeController.java` | Dữ liệu trang chủ, nhánh có/không có team |
| `backend/src/main/java/controller/PublicMaintenanceController.java` | Cờ bảo trì |
| `backend/src/main/java/util/ResponseUtil.java` | Định dạng JSON và mã HTTP |
| `backend/src/main/java/service/FirebaseService.java` | Hàm static `verifyToken()` cần mock |
| `backend/src/main/java/dao/UserDao.java`, `WarningDao.java`, `TeamDao.java`, `MaintenanceDao.java` | Chữ ký hàm DAO cần mock |
| `backend/src/main/java/entity/User.java`, `Warning.java`, `Team.java`, `Maintenance.java` | Getter/setter dựng dữ liệu test |

### 2.3. Prompt làm việc hiệu lực

Từ yêu cầu ngắn gọn và nội dung hướng dẫn Tuần 2, AI xác lập prompt làm việc như sau:

```text
Bạn là kỹ sư kiểm thử của dự án DevClimb (Java 21, Jakarta Servlet 6,
Hibernate, MySQL). Hãy viết bộ unit test JUnit 5 cho các controller
trong backend/src/test/java.

Yêu cầu:
1. Dùng Mockito để mock DAO, HttpServletRequest, HttpServletResponse,
   HttpSession và mock static FirebaseService.verifyToken().
2. Dùng @ParameterizedTest + @CsvSource cho các giá trị biên:
   idToken rỗng/null, username rỗng, page/limit âm/không hợp lệ/vượt biên.
3. Dùng assertThrows() cho lỗi nghiệp vụ và lỗi hạ tầng (JSON sai,
   DAO ném ngoại lệ, client ngắt kết nối).
4. Dùng @Timeout(2 giây) cho các test xử lý dữ liệu.
5. Không sửa mã nguồn production. Không kết nối Firebase/MySQL thật.
6. Chạy mvn test -Dtest=*ControllerTest và chỉ báo Pass khi thực sự Pass.
7. Ghi toàn bộ prompt, quyết định và kết quả vào
   docs/ai-logs/02_junit_script_ai.md.
```

---

## 3. Quyết định kỹ thuật

### 3.1. Vị trí và package của test

Hướng dẫn ghi `src/test/java/com/poly/sof309/controllers/`, nhưng đây là **ví dụ minh họa** từ môn cũ. Repo DevClimb dùng package mặc định `controller` (khai báo `package controller;`), không có package `com.poly.sof309`.

Quyết định:

- Đặt test tại `backend/src/test/java/controller/`.
- Khai báo `package controller;` để truy cập được các method `protected` như `service()` và `doGet()` mà không phải dùng reflection.
- Không tạo package giả `com.poly.sof309.controllers` vì sẽ làm sai cấu trúc thật của dự án.

### 3.2. Thư viện bổ sung

Thêm vào `backend/pom.xml`:

| Dependency / Plugin | Phiên bản | Mục đích |
| :--- | :--- | :--- |
| `org.junit.jupiter:junit-jupiter` | 5.10.2 | JUnit 5, Parameterized Test, Timeout |
| `org.mockito:mockito-core` | 5.12.0 | Mock object, mock static (inline mặc định từ Mockito 5) |
| `org.mockito:mockito-junit-jupiter` | 5.12.0 | `@ExtendWith(MockitoExtension.class)` |
| `maven-surefire-plugin` | 3.2.5 | Chạy JUnit 5, cấu hình `useModulePath=false` |

### 3.3. Chiến lược mock

| Thành phần | Cách xử lý |
| :--- | :--- |
| `UserDao`, `WarningDao`, `TeamDao`, `MaintenanceDao` | Mock bằng Mockito, inject vào field private của controller bằng reflection |
| `FirebaseService.verifyToken()` | Mock static bằng `MockedStatic<FirebaseService>` trong try-with-resources |
| `FirebaseToken` | Mock interface, trả `uid` và `email` theo kịch bản |
| `HttpServletRequest` | Mock, stub `getRequestURI()`, `getReader()` (body JSON), `getParameter()`, `getSession()` |
| `HttpServletResponse` | Mock, `getWriter()` ghi vào `StringWriter`; `setStatus()` ghi nhận mã HTTP |
| `HttpSession` | Mock có map attribute, theo dõi `invalidate()` |

Helper `ServletTestSupport` đóng gói toàn bộ phần mock này để các test class chỉ tập trung vào kịch bản nghiệp vụ.

### 3.4. Nguyên tắc trung thực

- **Không sửa mã nguồn production** để làm test dễ pass.
- **Không gọi Firebase, MySQL, Tomcat hay Judge0 thật.** Đây là unit test thuần.
- **Không tuyên bố Pass cho ca kiểm thử chưa chạy.** Kết quả trong log lấy trực tiếp từ Surefire.
- Các ca UI trong `TEST_CASES.md` vẫn giữ "Chưa chạy" vì Tuần 2 chưa làm Selenium.

---

## 4. Nội dung đã sinh

### 4.1. Danh sách tệp

| Tệp | Vai trò |
| :--- | :--- |
| `backend/src/test/java/controller/ServletTestSupport.java` | Hạ tầng mock dùng chung (không phải test class) |
| `backend/src/test/java/controller/AuthControllerTest.java` | 31 test cho FR01, FR02 |
| `backend/src/test/java/controller/UserSearchControllerTest.java` | 24 test cho FR10 (danh sách, tìm kiếm, phân trang) |
| `backend/src/test/java/controller/HomeControllerTest.java` | 5 test cho dữ liệu trang chủ |
| `backend/src/test/java/controller/PublicMaintenanceControllerTest.java` | 4 test cho cờ bảo trì |

Tổng: **64 lượt test** (bao gồm các lượt sinh ra từ `@ParameterizedTest`).

### 4.2. AuthControllerTest - 31 lượt

| Nhóm | Nội dung kiểm tra |
| :--- | :--- |
| Đăng nhập thiếu token | `{}`, `{"idToken":""}`, `{"idToken":null}` → 400 `idToken is required` |
| Token sai | Firebase trả `null` → 401 `Invalid Firebase token` |
| Không có user | Firebase hợp lệ nhưng DB không có → 404 |
| Username có khoảng trắng | `"  user01  "` được trim trước khi gọi `findByUsername` |
| Tài khoản bị cấm | `user_isactive=false` → 403, không tạo session |
| Warning hết hạn | 403, gọi `setInactive()` và `deactivate()` đúng một lần |
| Warning còn hiệu lực | 200, response có object `warning` |
| Đăng nhập thành công | 200, đủ `userId/userName/userEmail/userIsadmin/userAvatar`, tạo session, `changeSessionId()` |
| Thông báo team ban | `teamBanNotification` xuất hiện đúng |
| Đăng ký thiếu token | 3 bộ dữ liệu → 400 |
| Đăng ký token sai | 401 |
| Trùng Firebase UID | 409 `User already exists` |
| Trùng username | 409 `Username already taken` |
| Đăng ký thành công | `ArgumentCaptor` kiểm tra user được tạo, session được gắn |
| Username rỗng | `" "`, `""`, `null` → lấy phần trước `@` của email |
| Đăng xuất | 200, session bị `invalidate()` |
| Đăng xuất khi chưa đăng nhập | vẫn 200, không ném lỗi |
| `/auth/me` | 401 khi không session, 401 khi user đã bị xóa, 200 khi hợp lệ |
| `/auth/me` và team | Trả `teamId` mới nhất từ DB |
| `/auth/acknowledge` | 401 khi không session; 200 và `clearLastTeamInfo()` khi hợp lệ |

### 4.3. UserSearchControllerTest - 24 lượt

| Nhóm | Nội dung kiểm tra |
| :--- | :--- |
| Biên `page` | `0`, `-5`, `abc` → 1 |
| Biên `limit` | `0`, `-1` → 1; `101`, `1000` → 100; `abc` → 10 |
| Giá trị hợp lệ | `page=2/3`, `limit=50` giữ nguyên |
| Không truyền tham số | Mặc định `page=1`, `limit=10` |
| `totalPages` | Làm tròn lên: 0, 1, 10, 11, 25, 5, 1 |
| Trim từ khóa | `"  java  "`, `" java"`, `"java  "` → `"java"` |
| Từ khóa toàn khoảng trắng | Thành chuỗi rỗng |
| Mapping dữ liệu | 7 cột `Object[]` → đúng 7 field JSON |
| Lỗi DAO | Ngoại lệ được lan truyền |

### 4.4. HomeControllerTest - 5 lượt

- Chưa đăng nhập → 401.
- User trong session đã bị xóa → 404.
- User chưa có team → `team=null`, `weeklyPuzzles=[]`, `teamActivity=[]`.
- User có team → trả `teamId`, tên team, top member (rank, trophy), hoạt động tuần.
- DAO lỗi → ngoại lệ lan truyền.

### 4.5. PublicMaintenanceControllerTest - 4 lượt

- `maintEnabled=true` → `enabled=true`.
- `maintEnabled=false` → `enabled=false`.
- Chưa có cấu hình → `enabled=false`.
- DAO lỗi → ngoại lệ lan truyền.

### 4.6. Ba kỹ thuật bắt buộc của Tuần 2

**Parameterized Test + CsvSource:**

```java
@ParameterizedTest(name = "page={0}, limit={1} -> page={2}, limit={3}")
@CsvSource(value = {
        "0,10,1,10",
        "-5,10,1,10",
        "abc,10,1,10",
        "2,0,2,1",
        "2,101,2,100",
        "NULL,NULL,1,10"
}, nullValues = "NULL")
@Timeout(value = 2, unit = TimeUnit.SECONDS)
void paginationBoundaries_areNormalized(String pageParam, String limitParam,
                                        int expectedPage, int expectedLimit) {
    // ...
}
```

**Exception Testing:**

```java
RuntimeException ex = assertThrows(RuntimeException.class,
        () -> controller.service(req.mock, resp.mock));
assertEquals("DB down", ex.getMessage());
```

**Timeout Testing:**

```java
@Test
@Timeout(value = 2, unit = TimeUnit.SECONDS)
void login_malformedJson_throwsIOException() {
    assertThrows(IOException.class, () -> controller.service(req.mock, resp.mock));
}
```

---

## 5. Kết quả thực thi

### 5.1. Lệnh chạy

```bat
cd backend
mvn test -Dtest=*ControllerTest
```

### 5.2. Kết quả

| Test class | Số lượt | Failures | Errors | Skipped |
| :--- | ---: | ---: | ---: | ---: |
| `controller.AuthControllerTest` | 31 | 0 | 0 | 0 |
| `controller.UserSearchControllerTest` | 24 | 0 | 0 | 0 |
| `controller.HomeControllerTest` | 5 | 0 | 0 | 0 |
| `controller.PublicMaintenanceControllerTest` | 4 | 0 | 0 | 0 |
| **Tổng** | **64** | **0** | **0** | **0** |

Kết luận của Maven:

```text
[INFO] Tests run: 64, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

- Thời gian chạy: khoảng 3,7 giây.
- Báo cáo chi tiết: `backend/target/surefire-reports/`.
- Log đầy đủ của lần chạy sạch: `backend/target/week2-test.log`.
- Mã thoát của tiến trình Maven: `0`.

> Ghi chú: Mockito 5 dùng Java agent để mock static nên JVM in cảnh báo
> "A Java agent has been loaded dynamically" ra stderr. Đây là cảnh báo
> của JDK 21, không phải lỗi test và không ảnh hưởng kết quả.

---

## 6. Truy vết Test Case ↔ Unit Test

| Test Case | Test method | Mức độ phủ |
| :--- | :--- | :--- |
| `TC_AUTH_04` | `login_missingToken_returns400` | Đầy đủ ở tầng Unit |
| `TC_AUTH_05` | `login_invalidToken_returns401` | Đầy đủ ở tầng Unit |
| `TC_AUTH_06` | `login_userNotFound_returns404` | Đầy đủ ở tầng Unit |
| `TC_AUTH_07` | `login_bannedUser_returns403` | Đầy đủ ở tầng Unit |
| `TC_AUTH_08` | `login_expiredWarning_bansUserAndReturns403` | Đầy đủ ở tầng Unit |
| `TC_AUTH_09` | `logout_invalidatesSession` | Một phần (chưa gọi lại `/auth/me`) |
| `TC_AUTH_11` | `register_success_persistsUserAndCreatesSession` | Một phần (bỏ qua bước UI) |
| `TC_AUTH_13` | `register_duplicateFirebaseUid_returns409` | Một phần (nhánh Firebase UID) |
| `TC_AUTH_16` | `register_missingToken_returns400` | Đầy đủ ở tầng Unit |
| `TC_AUTH_17` | `register_invalidToken_returns401` | Đầy đủ ở tầng Unit |
| `TC_AUTH_18` | `register_duplicateFirebaseUid_returns409` | Đầy đủ ở tầng Unit |
| `TC_AUTH_19` | `register_duplicateUsername_returns409` | Đầy đủ ở tầng Unit |
| `TC_AUTH_20` | `register_blankUsername_fallsBackToEmailPrefix` | Đầy đủ ở tầng Unit |
| `TC_AUTH_22` | `logout_withoutSession_stillReturns200` | Đầy đủ ở tầng Unit |
| `TC_AUTH_23` | `me_withoutSession_returns401` | Đầy đủ ở tầng Unit |
| `TC_AUTH_24` | `me_success_returnsCurrentTeam` | Một phần (chưa kiểm tra mọi field) |
| `TC_AUTH_25` | `login_success_createsSessionAndReturnsProfile` | Một phần (xác minh `changeSessionId`) |
| `TC_AUTH_26` | `me_success_returnsCurrentTeam` | Một phần (chỉ kiểm tra `teamId` hiện tại) |
| `TC_AUTH_27` | `acknowledge_success_clearsNotification` | Đầy đủ ở tầng Unit |
| `TC_AUTH_28` | `acknowledge_withoutSession_returns401` | Đầy đủ ở tầng Unit |
| `TC_RANK_05` | `paginationBoundaries_areNormalized` | Đầy đủ ở tầng Unit (biên `page`) |
| `TC_RANK_06` | `paginationBoundaries_areNormalized` | Đầy đủ ở tầng Unit (biên `limit`) |

Các ca `TC_AUTH_01/02/03/10/12/14/15` và `TC_RANK_01/02/03/07/08` chưa được chạy trong Tuần 2 vì thuộc tầng UI hoặc cần dữ liệu MySQL/Firebase thật.

---

## 7. Hạn chế & Ghi chú trung thực

1. **Chỉ kiểm thử tầng Unit.** Không có Tomcat, MySQL, Firebase hay Judge0 thật. Kết quả 64/64 Pass chứng minh logic controller với dữ liệu giả lập, không chứng minh tích hợp đầu-cuối.
2. **Không chạy UI.** Các ca Selenium/UI trong `TEST_CASES.md` vẫn "Chưa chạy".
3. **Trạng thái trong `TEST_CASES.md` không bị sửa.** Một ca có thể gồm cả UI và API; unit test mới phủ một phần nên AI không tự đánh "Pass" cho toàn ca. Kết quả thật nằm trong báo cáo Surefire.
4. **Mockito strictness = LENIENT.** Do các test dùng chung `@BeforeEach` và nhiều mock, AI chọn LENIENT để tránh false-fail vì stub thừa. Đánh đổi: không phát hiện được stub không dùng.
5. **Mock static `FirebaseService`.** Cách này chỉ chạy được với Mockito 5 (inline mock maker mặc định). Nếu hạ Mockito xuống 4.x phải thêm `mockito-inline`.
6. **Không sửa production code.** Nếu một test fail vì code sai, AI ghi nhận và báo lại, không chỉnh code để test xanh.
7. **DEF-01 - DEF-14 chưa được xác minh.** Unit test hiện tại chỉ phủ logic controller; các DEF như DEF-07 (redirect sai trang Admin) cần kiểm thử UI/API thật.

---

## 8. Cách chạy lại & Kiểm chứng

```bat
cd backend
mvn test -Dtest=*ControllerTest
```

Kỳ vọng:

```text
Tests run: 64, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Kiểm tra nhanh báo cáo:

```bat
dir backend\target\surefire-reports
```

Mở `backend/target/surefire-reports/*.txt` để xem từng test class.

---

## 9. Tệp thay đổi trong Tuần 2

| Tệp | Loại thay đổi |
| :--- | :--- |
| `backend/pom.xml` | Thêm JUnit 5, Mockito 5, Surefire 3.2.5 |
| `backend/src/test/java/controller/ServletTestSupport.java` | Mới |
| `backend/src/test/java/controller/AuthControllerTest.java` | Mới |
| `backend/src/test/java/controller/UserSearchControllerTest.java` | Mới |
| `backend/src/test/java/controller/HomeControllerTest.java` | Mới |
| `backend/src/test/java/controller/PublicMaintenanceControllerTest.java` | Mới |
| `docs/ai-logs/02_junit_script_ai.md` | Mới (nhật ký này) |

Không có tệp production nào bị sửa. Không có commit nào được tạo trong phiên này.

---

## 10. Kết luận

Tuần 2 đã hoàn thành phần Y3 ở phạm vi 4 controller:

- Có thư mục test chuẩn `backend/src/test/java/controller/`.
- Có `@ParameterizedTest` + `@CsvSource` cho biên form và phân trang.
- Có `assertThrows()` cho lỗi nghiệp vụ/hạ tầng.
- Có `@Timeout(2 giây)` cho các luồng xử lý dữ liệu.
- `mvn test -Dtest=*ControllerTest` đạt **64/64 Pass, BUILD SUCCESS**.

Các phần còn lại của Y3 (Submission, Team, Admin, Puzzle) và toàn bộ Y4 (Selenium POM) sẽ tiếp tục ở các tuần sau.
