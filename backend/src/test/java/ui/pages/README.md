# Selenium Page Object Model — DevClimb

Thư mục này quản lý toàn bộ locator và thao tác UI của website DevClimb.
Mỗi trang là một class kế thừa `BasePage`; test chỉ gọi method nghiệp vụ,
không dùng locator trực tiếp.

## Cấu trúc

| File | Trang | URL |
| :--- | :--- | :--- |
| `BasePage.java` | Hạ tầng dùng chung | — |
| `HomePage.java` | Trang chủ / navbar khách | `/frontend/index.html` |
| `LoginPage.java` | Đăng nhập khách | `/frontend/pages/guest/auth/login.html` |
| `RegisterPage.java` | Đăng ký khách | `/frontend/pages/guest/auth/register.html` |
| `PuzzlePage.java` | Danh sách bài tập | `/frontend/pages/guest/puzzle/index.html`, `/frontend/pages/user/puzzle/index.html` |

> Website không có chức năng sản phẩm (`Product`) nên không tạo `ProductPage`;
> chức năng tương ứng gần nhất là danh sách bài tập — `PuzzlePage`.

## Locator thực tế

### HomePage

| Thành phần | Locator |
| :--- | :--- |
| Navbar | `.navbar-devclimb` |
| Link điều hướng | `.navbar-devclimb .nav-links a` |
| Logo | `.navbar-devclimb .nav-logo-link` |
| Hero | `.hero-devclimb` |

Nghiệp vụ: `open()`, `getNavLabels()`, `clickLogin()` → `LoginPage`,
`clickPuzzles()` → `PuzzlePage`.

### LoginPage

| Thành phần | Locator |
| :--- | :--- |
| Form | `#loginForm` |
| Email | `#email` |
| Password | `#password` |
| Nút đăng nhập | `#loginForm button[type='submit']` |
| Vùng lỗi | `#loginError` |
| Quên mật khẩu | `#loginForm .auth-forgot-link a` |
| Link đăng ký | `#loginForm .auth-link a` |
| Google / GitHub | `#googleBtn`, `#githubBtn` |

### RegisterPage

| Thành phần | Locator |
| :--- | :--- |
| Form | `#registerForm` |
| Username | `#regUsername` |
| Email | `#regEmail` |
| Password | `#regPassword` |
| Xác nhận mật khẩu | `#regConfirm` |
| Nút đăng ký | `#registerForm button[type='submit']` |
| Vùng lỗi | `#registerError` |
| Link đăng nhập | `#registerForm .auth-link a` |

### PuzzlePage

Các element được component `frontend/components/puzzle-table.js` sinh động
bên trong container `#puzzle-table`.

| Thành phần | Locator |
| :--- | :--- |
| Tiêu đề trang | `.page-title` |
| Container | `#puzzle-table` |
| Ô tìm kiếm | `#pt-input-puzzle-table` |
| Nút tìm kiếm | `#puzzle-table .pt-search-box button` |
| Dropdown lọc | `#puzzle-table .pt-filter-row .dropdown-toggle` (1 = Difficulty, 2 = Language) |
| Header cột | `#puzzle-table .pt-table-header span` |
| Danh sách | `#pt-list-puzzle-table` |
| Dòng dữ liệu | `#pt-list-puzzle-table .pt-row` |
| Tiêu đề bài | `#pt-list-puzzle-table .pt-row-title` |
| Trạng thái rỗng | `#pt-list-puzzle-table .pt-empty` |
| Phân trang | `#pt-pagination-puzzle-table .pt-page` |
| Trang hiện tại | `#pt-pagination-puzzle-table .pt-page.pt-active` |
| Ngôn ngữ từng dòng | `#pt-list-puzzle-table .pt-row > span:nth-child(3)` |
| Độ khó từng dòng | `#pt-list-puzzle-table .pt-row > span:nth-child(4)` |
| Link từng dòng | `#pt-list-puzzle-table > a` |
| Menu lọc | `(//div[contains(@class,'pt-filter-row')]/div[contains(@class,'dropdown')])[n]//*[contains(@class,'dropdown-menu')]` |
| Option lọc | `(//div[contains(@class,'pt-filter-row')]/div[contains(@class,'dropdown')])[n]//a[contains(@class,'dropdown-item')]` |

Nghiệp vụ bổ sung cho Tuần 4: `openFilterMenu`, `isFilterMenuOpen`,
`getFilterOptions`, `getRowLanguages`, `getRowDifficulties`, `getRowLinks`.

## Ghi chú

- Dropdown lọc không dùng `<select>`; đây là dropdown tự viết trong
  `frontend/utils/dropdown-polyfill.js` nên phải click toggle rồi click item.
- Bảng render bất đồng bộ; `PuzzlePage` chờ element cũ bị stale trước khi đọc dữ liệu mới.
- Các dòng bảng có animation fade-in; khi `getText()` trả về rỗng do opacity,
  `PuzzlePage` đọc thêm `textContent` để tránh flaky.
- `BasePage.click()` cuộn element vào giữa viewport trước khi bấm và dùng JS click
  dự phòng khi element bị che/mép màn hình.
- Base URL mặc định `http://localhost:5500`, override bằng `-Dbase.url=...`.
