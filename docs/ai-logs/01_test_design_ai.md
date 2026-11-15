# Nhật ký AI: Thiết kế Test Plan & Test Case (Y2 - Tuần 1)

- **Dự án:** DevClimb - Hệ thống viết code và chấm code trực tuyến bằng Judge0
- **Sinh viên:** Nguyễn Trinh Thái Hưng - TS02445 - SD21304
- **Ngày thực hiện:** 14/11/2026
- **Công cụ AI:** OpenCode (model DeepSeek V4.1 Flash Free)
- **Phạm vi:** Tuần 1 - Thiết kế Test Plan và bộ Test Case cho Controller và UI

---

## 1. Ngữ cảnh & Mục tiêu

### 1.1. Bối cảnh

Dự án DevClimb đã có mã nguồn backend (Jakarta Servlet 6.0, Hibernate/JPA, MySQL 8) và frontend (HTML/CSS/JavaScript thuần). Tài liệu `docs/SPECIFICATIONS.md` đã được hoàn thiện với 16 yêu cầu chức năng (FR01 - FR16), 14 điểm lệch giữa SRS và mã nguồn (DEF-01 - DEF-14) và 5 yêu cầu phi chức năng (NFR01 - NFR05).

Tuy nhiên, tại thời điểm bắt đầu phiên làm việc:

- `docs/TEST_PLAN.md` và `docs/TEST_CASES.md` vẫn là mẫu trống của giảng viên.
- `docs/ai-logs/01_test_design_ai.md` là tệp rỗng.
- Chưa có bộ ca kiểm thử nào bám sát nghiệp vụ thật của DevClimb.

### 1.2. Mục tiêu

1. Chuyển `SPECIFICATIONS.md` thành một Test Plan có thể thực thi.
2. Thiết kế bộ Test Case chi tiết cho Controller (Unit/API) và giao diện (UI).
3. Áp dụng phân vùng tương đương và phân tích giá trị biên theo yêu cầu Tuần 1.
4. Bảo đảm mỗi FR01 - FR16 và mỗi DEF-01 - DEF-14 đều có ca kiểm thử truy vết.
5. Ghi lại toàn bộ quá trình tương tác AI để làm minh chứng Y6.

### 1.3. Đầu vào AI đã đọc

| Tệp                                                                      | Nội dung sử dụng                                                     |
| :----------------------------------------------------------------------- | :------------------------------------------------------------------- |
| `docs/SPECIFICATIONS.md`                                                 | Yêu cầu chức năng, quy tắc nghiệp vụ, thông báo lỗi, DEF-01 - DEF-14 |
| `docs/HUONG_DAN_CHI_TIET_6_TUAN.md`                                      | Tiêu chí nghiệm thu Tuần 1 - 2, kỹ thuật bắt buộc                    |
| `README.md`                                                              | Cấu trúc repo, rubric Y1 - Y6                                        |
| `backend/src/main/java/controller/AuthController.java`                   | Luồng login/register/logout/me/acknowledge                           |
| `backend/src/main/java/controller/PuzzleController.java`                 | Phân trang, tìm kiếm, lọc, chi tiết                                  |
| `backend/src/main/java/controller/SubmissionController.java`             | Rate limit, validate source code, ánh xạ ngôn ngữ, xử lý Judge0      |
| `backend/src/main/java/controller/UserSearchController.java`             | Danh sách người dùng và phân trang                                   |
| `backend/src/main/java/controller/TeamBrowseController.java`             | Danh sách, chi tiết, thống kê nhóm                                   |
| `backend/src/main/java/controller/TeamManageController.java`             | Tạo, join, leave, kick, update, shoutout, transfer, disband          |
| `backend/src/main/java/controller/AdminPuzzleController.java`            | CRUD bài tập, ngôn ngữ                                               |
| `backend/src/main/java/controller/AdminTestcaseController.java`          | CRUD testcase                                                        |
| `backend/src/main/java/controller/AdminUserController.java`              | Danh sách, chi tiết, ban, reactivate, xóa mềm                        |
| `backend/src/main/java/filter/AuthFilter.java`                           | Phân quyền Admin (401/403)                                           |
| `backend/src/main/java/util/ResponseUtil.java`                           | Định dạng JSON thành công/lỗi                                        |
| `frontend/pages/guest/auth/*.html`, `frontend/services/authUiService.js` | ID phần tử và thông báo lỗi giao diện                                |
| `frontend/pages/guest/auth/forgot-password.js`                           | Luồng quên mật khẩu và lỗi nút bị khóa                               |
| `frontend/pages/user/solve/index.html`                                   | Nút Submit, editor, vùng kết quả                                     |

---

## 2. Câu lệnh đã gửi cho AI (Prompt)

### 2.1. Prompt gốc của sinh viên

Đây là nội dung nguyên văn của yêu cầu đầu tiên trong phiên làm việc:

```text
"C:\Users\User\Desktop\SOF309_SD21304_TS02445_NGUYEN TRINH THAI HUNG" please remember and after finish work, you will recorded my promt into   ai-logs/01_test_design_ai.md.
```

### 2.2. Câu hỏi làm rõ và câu trả lời của sinh viên

Sau khi AI đọc cấu trúc repo và nhận thấy `TEST_PLAN.md`/`TEST_CASES.md` còn là mẫu, AI đã hỏi lại phạm vi. Sinh viên chọn:

- **Phạm vi công việc:** `Week 1 test design` - điền `docs/TEST_PLAN.md`, `docs/TEST_CASES.md` và ghi log vào `docs/ai-logs/01_test_design_ai.md`.
- **Độ chi tiết Test Case:** `Full coverage` - phủ toàn bộ 16 yêu cầu chức năng, 14 điểm lệch DEF và các yêu cầu phi chức năng, thay vì chỉ 30 - 40 ca cho luồng chính.

### 2.3. Prompt làm việc hiệu lực

Từ yêu cầu gốc và câu trả lời làm rõ, prompt làm việc được xác lập như sau:

```text
Bạn là QA Lead của dự án DevClimb. Dưới đây là đặc tả nghiệp vụ trong
docs/SPECIFICATIONS.md và mã nguồn Controller của backend.

Hãy áp dụng kỹ thuật Phân vùng tương đương (Equivalence Partitioning) và
Phân tích giá trị biên (Boundary Value Analysis) để thiết kế:

1. Test Plan chi tiết cho Controller và UI, gồm mục tiêu, phạm vi, môi trường,
   dữ liệu kiểm thử, entry/exit criteria, rủi ro và ma trận truy vết.
2. Bộ Test Case đầy đủ cho FR01 - FR16 và NFR01 - NFR05, mỗi ca có ID, tầng
   kiểm thử, loại, tiền điều kiện, bước thực hiện, dữ liệu, kết quả mong đợi.
3. Mỗi điểm lệch DEF-01 - DEF-14 phải được ánh xạ tới đúng Test Case ID đã
   ghi trong SPECIFICATIONS.md, không được đổi mã.
4. Trạng thái ca kiểm thử ghi "Chưa chạy" vì đây là giai đoạn thiết kế.

Sau khi hoàn thành, ghi lại prompt gốc và kết quả vào
docs/ai-logs/01_test_design_ai.md.
```

### 2.4. Yêu cầu bổ sung trong phiên

- Không sửa `docs/SPECIFICATIONS.md` (tệp đang có thay đổi chưa commit của sinh viên).
- Không chạy `mvn test` vì đây mới là bước thiết kế, chưa viết mã kiểm thử.
- Không đánh dấu Pass cho bất kỳ ca nào khi chưa thực thi.

---

## 3. Kết quả do AI sinh ra (Raw Output)

### 3.1. Tệp đã tạo/cập nhật

| Tệp                                 | Kết quả                                                |
| :---------------------------------- | :----------------------------------------------------- |
| `docs/TEST_PLAN.md`                 | Viết mới hoàn toàn, 15 mục, thay thế mẫu 22 dòng       |
| `docs/TEST_CASES.md`                | Viết mới hoàn toàn, 11 nhóm chức năng, 201 ca kiểm thử |
| `docs/ai-logs/01_test_design_ai.md` | Tệp này - ghi log prompt, kết quả và chỉnh sửa         |

### 3.2. Cấu trúc `TEST_PLAN.md`

AI đã sinh 15 mục:

1. Thông tin chung (dự án, lớp, MSSV, phiên bản, căn cứ).
2. Mục tiêu kiểm thử (8 mục tiêu).
3. Phạm vi in-scope/out-of-scope.
4. Tài liệu tham chiếu.
5. Chiến lược và kỹ thuật kiểm thử (4 tầng, 6 kỹ thuật, 3 mức ưu tiên).
6. Môi trường kiểm thử (Windows, JDK 21, Tomcat 11, MySQL 8, Chrome, Firebase, Judge0).
7. Dữ liệu kiểm thử (7 tài khoản, 3 nhóm, 5 bài tập, quy ước dữ liệu).
8. Entry/Exit criteria và điều kiện tạm dừng/tiếp tục.
9. Lịch 6 tuần và phân công.
10. Rủi ro và biện pháp giảm thiểu (7 rủi ro).
11. Sản phẩm bàn giao.
12. Ma trận truy vết FR01 - FR16 và DEF-01 - DEF-14.
13. Quy ước trạng thái và mức độ lỗi.
14. Quản lý defect (DEF cũ và BUG mới).
15. Tiêu chí chất lượng của một ca kiểm thử.

### 3.3. Cấu trúc `TEST_CASES.md`

AI đã sinh 201 ca, chia thành 11 nhóm:

| Nhóm                     |  Số ca  | Khoảng ID               |
| :----------------------- | :-----: | :---------------------- |
| Xác thực                 |   28    | TC_AUTH_01 - TC_AUTH_28 |
| Quên mật khẩu            |    7    | TC_FPW_01 - TC_FPW_07   |
| Bài tập                  |   19    | TC_PUZ_01 - TC_PUZ_19   |
| Nộp bài                  |   26    | TC_SUB_01 - TC_SUB_26   |
| Chạy thử code            |    2    | TC_RUN_01 - TC_RUN_02   |
| Xếp hạng, tìm người dùng |    8    | TC_RANK_01 - TC_RANK_08 |
| Nhóm                     |   44    | TC_TEAM_01 - TC_TEAM_44 |
| Quản trị bài tập         |   24    | TC_CRUD_01 - TC_CRUD_24 |
| Quản trị testcase        |   17    | TC_TCM_01 - TC_TCM_17   |
| Quản trị người dùng      |   18    | TC_USR_01 - TC_USR_18   |
| Phi chức năng            |    8    | TC_NFR_01 - TC_NFR_08   |
| **Tổng**                 | **201** | —                       |

Phân bổ theo tầng chính: Unit 49, API 113, UI 39.
Phân bổ theo loại: Positive 68, Negative 92, Boundary 23, Security 10, NFR 7, Edge 1.

### 3.4. Ánh xạ DEF bắt buộc

AI giữ nguyên các Test Case ID mà `SPECIFICATIONS.md` đã tham chiếu:

| Mã     | Test Case              | Nội dung kiểm tra                                     |
| :----- | :--------------------- | :---------------------------------------------------- |
| DEF-01 | TC_SUB_16              | `lang_id=99` không được âm thầm đổi thành Python      |
| DEF-02 | TC_SUB_10              | `user_code=""` phải bị chặn                           |
| DEF-03 | TC_SUB_11              | Thiếu `puz_id`/`lang_id` phải trả 400, không phải NPE |
| DEF-04 | TC_CRUD_04             | `difficulty` phải thuộc Easy/Medium/Hard              |
| DEF-05 | TC_CRUD_05             | `score` không được âm                                 |
| DEF-06 | TC_AUTH_02, TC_AUTH_03 | Thông báo đăng nhập sai khác SRS                      |
| DEF-07 | TC_AUTH_10             | Admin phải được chuyển tới trang Admin                |
| DEF-08 | TC_RUN_01, TC_RUN_02   | Phải có chức năng chạy thử riêng                      |
| DEF-09 | TC_RANK_02             | Danh sách phải sắp theo điểm giảm dần                 |
| DEF-10 | TC_TEAM_07             | Tạo nhóm trùng tên không được làm mất nhóm cũ         |
| DEF-11 | TC_FPW_04              | Nút gửi phải bật lại sau lỗi email rỗng               |
| DEF-12 | TC_TCM_06              | `puzId` phải tồn tại                                  |
| DEF-13 | TC_TCM_07              | `input`/`output` phải bắt buộc                        |
| DEF-14 | TC_USR_08              | Ban `id` không tồn tại phải trả 404                   |

### 3.5. Trích đoạn kết quả gốc

Ví dụ một ca kiểm thử biên do AI sinh:

```markdown
| **TC_TEAM_03** | Tạo nhóm | Tên nhóm đúng 100 ký tự | Unit/API | Boundary | U02 chưa có nhóm | 1. Gửi tên gồm đúng 100 ký tự | Chuỗi 100 ký tự | Tạo nhóm thành công; tên được lưu đủ 100 ký tự | Chưa chạy | — |
```

Ví dụ một ca kiểm thử điểm lệch:

```markdown
| **TC_TEAM_07** | Tạo nhóm | Tạo nhóm trùng tên không được làm mất nhóm cũ | API | Negative | U03 là thành viên T01; "Alpha" đã tồn tại | 1. U03 tạo nhóm tên "Alpha"<br>2. Kiểm tra tư cách thành viên T01 | `name = "Alpha"` | Phải trả 409 và U03 vẫn thuộc T01. Hiện trạng: U03 bị rời T01 trước khi kiểm tra trùng tên → dự kiến Fail | Chưa chạy | DEF-10 |
```

Toàn bộ 201 dòng không dán lại ở đây vì đã nằm trong `docs/TEST_CASES.md`; tệp đó là kết quả gốc của AI trong phiên này.

### 3.6. Kiểm chứng tự động sau khi sinh

AI đã dùng PowerShell để đếm lại số dòng và số cột của bảng:

```text
Rows: 201
BadCols: 0
TC_AUTH = 28, TC_FPW = 7, TC_PUZ = 19, TC_SUB = 26, TC_RUN = 2,
TC_RANK = 8, TC_TEAM = 44, TC_CRUD = 24, TC_TCM = 17, TC_USR = 18, TC_NFR = 8
```

Kết quả: 201 dòng, không có dòng nào sai số cột; tổng khớp bảng tổng hợp.

---

## 4. Chỉnh sửa của sinh viên & Lý do sửa

### 4.1. Các quyết định và điều chỉnh trong phiên

> Cột **Người quyết định** phân biệt rõ: `Sinh viên` là lựa chọn trực tiếp của bạn trong phiên; `AI` là điều chỉnh kỹ thuật do AI thực hiện để bảo đảm tính nhất quán và truy vết. Sinh viên cần rà soát lại toàn bộ trước khi nộp.

| Nội dung               | Hướng ban đầu                                         | Kết quả chốt                                            | Lý do                                                                     | Người quyết định |
| :--------------------- | :---------------------------------------------------- | :------------------------------------------------------ | :------------------------------------------------------------------------ | :--------------: |
| Phạm vi Test Case      | AI đưa 2 lựa chọn: core 30 - 40 ca hoặc full coverage | **Full coverage - 201 ca**                              | Phủ đủ FR01 - FR16, NFR và toàn bộ DEF để bảo vệ trước giảng viên         |    Sinh viên     |
| Trạng thái ca kiểm thử | Có thể ghi "Pass" theo mẫu                            | **"Chưa chạy"**                                         | Chưa thực thi, không được tuyên bố Pass khi chưa có bằng chứng            |        AI        |
| Mã Test Case cho DEF   | Có thể đánh số lại theo thứ tự mới                    | **Giữ đúng ID trong SPECIFICATIONS.md**                 | Nếu đổi ID, bảng DEF ở mục 7 sẽ mất truy vết                              |        AI        |
| Ca kiểm thử biên       | Tách mỗi giá trị thành một dòng                       | **Gộp thành ca dữ liệu (data-driven) khi cùng kết quả** | Thuận tiện chuyển thành `@ParameterizedTest` + `@CsvSource` ở Tuần 2      |        AI        |
| Số lượng ca Nhóm       | Bản nháp AI dự kiến 35 ca                             | **44 ca**                                               | Bổ sung nhánh chuyển chủ, kick, shoutout biên, thống kê và 3 ca giao diện |        AI        |
| Số lượng ca Testcase   | Bản nháp AI dự kiến 14 ca                             | **17 ca**                                               | Bổ sung phân quyền, validation `puzId`, giao diện dashboard               |        AI        |
| Phân bổ tầng           | Bản nháp ước lượng 58/74/69                           | **Đếm thực tế 49/113/39**                               | AI đếm lại từ bảng, sửa số liệu cho khớp                                  |        AI        |
| Traceability           | Ghi khoảng ID theo kế hoạch ban đầu                   | **Cập nhật lại sau khi chốt số ca**                     | Tránh khoảng ID trỏ tới ca không tồn tại (TEAM 42 → 44, TCM 16 → 17)      |        AI        |

### 4.2. Những điểm AI chưa làm được hoặc cần sinh viên bổ sung

- **Chưa chạy thực tế:** Toàn bộ 201 ca mới ở mức thiết kế. Sinh viên phải chạy ở Tuần 2 (Unit) và Tuần 3 - 4 (UI), sau đó cập nhật cột Trạng thái.
- **Chưa có mã kiểm thử:** `src/test/java` của backend chưa tồn tại đúng chuẩn; hiện chỉ có mẫu `backend/src/main/test`. Tuần 2 cần tạo đúng cây thư mục và bổ sung Mockito.
- **Chưa xác nhận với dữ liệu thật:** Các thông báo lỗi lấy từ mã nguồn, nhưng cần chạy API để xác nhận mã HTTP và nội dung JSON thực tế.
- **Chưa kiểm tra OAuth:** Google/GitHub login nằm ngoài phạm vi, chỉ nên smoke test sự hiện diện của nút.
- **Chưa cấu hình CI:** Workflow hiện tại vẫn là mẫu; Tuần 5 mới hoàn thiện.

### 4.3. Checklist sinh viên tự rà soát trước khi nộp

- [ ] Đọc lại 201 ca, sửa câu chữ nếu cần cho đúng cách diễn đạt của bản thân.
- [ ] Xác nhận mã lớp, MSSV, họ tên ở đầu Test Plan.
- [ ] Chạy thử ít nhất 10 ca P1 bằng tay để kiểm tra dữ liệu seed có khả thi.
- [ ] Chụp ảnh hoặc lưu log khi chạy các ca DEF để làm minh chứng.
- [ ] Cập nhật trạng thái Pass/Fail/Blocked sau khi thực thi.
- [ ] Commit các tệp `docs/TEST_PLAN.md`, `docs/TEST_CASES.md`, `docs/ai-logs/01_test_design_ai.md`.

---

## 5. Minh chứng và cách tái tạo

### 5.1. Tệp minh chứng

- `docs/TEST_PLAN.md` - kế hoạch kiểm thử hoàn chỉnh.
- `docs/TEST_CASES.md` - 201 ca kiểm thử.
- `docs/ai-logs/01_test_design_ai.md` - nhật ký này.

### 5.2. Lệnh kiểm tra nhanh

```powershell
# Đếm số ca theo từng nhóm
Select-String -Path docs\TEST_CASES.md -Pattern '^\| \*\*TC_' | Measure-Object

# Kiểm tra các ID mà SPECIFICATIONS.md tham chiếu có tồn tại
Select-String -Path docs\TEST_CASES.md -Pattern 'TC_AUTH_10|TC_SUB_10|TC_SUB_11|TC_SUB_16|TC_CRUD_04|TC_CRUD_05|TC_RUN_01|TC_RANK_02|TC_TEAM_07|TC_FPW_04|TC_TCM_06|TC_TCM_07|TC_USR_08'
```

### 5.3. Ghi chú trung thực về phạm vi log

- Đây là nhật ký của phiên làm việc ngày 14/11/2026, do AI tổng hợp từ yêu cầu gốc của sinh viên và các tệp đã tạo.
- Prompt gốc được ghi nguyên văn, bao gồm cả lỗi chính tả "promt" và khoảng trắng thừa, để bảo đảm tính xác thực.
- Các số liệu 201 ca, 49/113/39 và 68/92/23/10/7/1 được đếm trực tiếp từ tệp, không phải ước lượng.
- Khi sinh viên sửa tài liệu ở các tuần sau, nên ghi thêm một mục "Cập nhật" ở cuối tệp này thay vì sửa lại lịch sử prompt.
