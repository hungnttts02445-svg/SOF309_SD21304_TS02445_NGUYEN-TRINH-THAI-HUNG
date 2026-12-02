package controller;

import com.google.firebase.auth.FirebaseToken;
import dao.UserDao;
import dao.WarningDao;
import entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import service.FirebaseService;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * File test rút gọn cho 3 luồng xác thực: ĐĂNG KÝ → ĐĂNG NHẬP → ĐĂNG XUẤT.
 *
 * Khác với AuthControllerTest (bộ chi tiết 31 test), file này tập trung vào
 * luồng chính và một vài nhánh lỗi quan trọng, phù hợp để demo/nộp riêng.
 *
 * Chạy:
 *   mvn test -Dtest=AuthFlowControllerTest
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AuthFlowControllerTest - Đăng ký, đăng nhập, đăng xuất")
class AuthFlowControllerTest {

    private static final String REGISTER = "/api/v1/auth/register";
    private static final String LOGIN = "/api/v1/auth/login";
    private static final String LOGOUT = "/api/v1/auth/logout";

    @Mock
    private UserDao userDao;

    @Mock
    private WarningDao warningDao;

    private AuthController controller;

    @BeforeEach
    void setUp() {
        controller = new AuthController();
        ServletTestSupport.inject(controller, "userDao", userDao);
        ServletTestSupport.inject(controller, "warningDao", warningDao);
    }

    // ===================== 1. ĐĂNG KÝ =====================

    @Test
    @DisplayName("Đăng ký thành công: tạo user, trả 200 và gắn session")
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    void register_success_returns200AndCreatesSession() throws Exception {
        FirebaseToken token = token("uid-new", "newuser@devclimb.test");
        ServletTestSupport.Request req = ServletTestSupport.request(REGISTER,  "{\"idToken\":\"valid-token\",\"username\":\"newuser\"}");
        ServletTestSupport.Response resp = ServletTestSupport.response();
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);

        try (MockedStatic<FirebaseService> firebase = mockStatic(FirebaseService.class)) {
            firebase.when(() -> FirebaseService.verifyToken("valid-token")).thenReturn(token);
            when(userDao.findByFirebaseUid("uid-new")).thenReturn(null);
            when(userDao.findByUsername("newuser")).thenReturn(null);
            doAnswer(invocation -> {
                User user = invocation.getArgument(0);
                user.setUserId(99);
                return null;
            }).when(userDao).create(any(User.class));

            controller.service(req.mock, resp.mock);
        }

        verify(userDao).create(captor.capture());
        User created = captor.getValue();

        assertEquals(200, resp.status());
        assertEquals(99, resp.json().get("userId").asInt());
        assertEquals("newuser", created.getUserName());
        assertEquals("newuser@devclimb.test", created.getUserEmail());
        assertEquals("uid-new", created.getUserFirebaseuid());
        assertFalse(created.getUserIsadmin());
        assertTrue(created.getUserIsactive());
        assertSame(created, req.session.get("user"));
        verify(req.mock).changeSessionId();
    }

    @Test
    @DisplayName("Đăng ký trùng username: trả 409, không tạo user mới")
    void register_duplicateUsername_returns409() throws Exception {
        FirebaseToken token = token("uid-new", "new@devclimb.test");
        ServletTestSupport.Request req = ServletTestSupport.request(REGISTER,
                "{\"idToken\":\"valid-token\",\"username\":\"taken\"}");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        try (MockedStatic<FirebaseService> firebase = mockStatic(FirebaseService.class)) {
            firebase.when(() -> FirebaseService.verifyToken("valid-token")).thenReturn(token);
            when(userDao.findByFirebaseUid("uid-new")).thenReturn(null);
            when(userDao.findByUsername("taken")).thenReturn(activeUser(1, "taken"));

            controller.service(req.mock, resp.mock);
        }

        assertEquals(409, resp.status());
        assertEquals("Username already taken", resp.json().get("error").asText());
        verify(userDao, never()).create(any(User.class));
    }

    // ===================== 2. ĐĂNG NHẬP =====================

    @Test
    @DisplayName("Đăng nhập thành công: trả profile, tạo session mới")
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    void login_success_returns200AndCreatesSession() throws Exception {
        FirebaseToken token = token("uid-01");
        User user = activeUser(1, "user01");
        ServletTestSupport.Request req = ServletTestSupport.request(LOGIN,
                "{\"idToken\":\"valid-token\"}");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        try (MockedStatic<FirebaseService> firebase = mockStatic(FirebaseService.class)) {
            firebase.when(() -> FirebaseService.verifyToken("valid-token")).thenReturn(token);
            when(userDao.findByFirebaseUid("uid-01")).thenReturn(user);

            controller.service(req.mock, resp.mock);
        }

        assertEquals(200, resp.status());
        assertEquals(1, resp.json().get("userId").asInt());
        assertEquals("user01", resp.json().get("userName").asText());
        assertSame(user, req.session.get("user"));
        verify(req.mock).changeSessionId();
    }

    @ParameterizedTest(name = "body = {0}")
    @DisplayName("Đăng nhập thiếu/để trống idToken: trả 400")
    @CsvSource(value = {
            "'{}'",
            "'{\"idToken\":\"\"}'",
            "'{\"idToken\":null}'"
    })
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    void login_missingToken_returns400(String body) throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request(LOGIN, body);
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.service(req.mock, resp.mock);

        assertEquals(400, resp.status());
        assertEquals("idToken is required", resp.json().get("error").asText());
        verifyNoInteractions(userDao, warningDao);
    }

    // ===================== 3. ĐĂNG XUẤT =====================

    @Test
    @DisplayName("Đăng xuất thành công: trả 200 và hủy session")
    void logout_success_invalidatesSession() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request(LOGOUT, "{}");
        req.session.put("user", activeUser(1, "user01"));
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.service(req.mock, resp.mock);

        assertEquals(200, resp.status());
        assertEquals("Logged out", resp.json().get("message").asText());
        assertTrue(req.session.isInvalidated());
    }

    @Test
    @DisplayName("Đăng xuất khi chưa đăng nhập: vẫn trả 200, không lỗi")
    void logout_withoutSession_stillReturns200() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request(LOGOUT, "{}");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.service(req.mock, resp.mock);

        assertEquals(200, resp.status());
        assertEquals("Logged out", resp.json().get("message").asText());
    }

    // ===================== 4. LUỒNG ĐẦY ĐỦ =====================

    @Test
    @DisplayName("Luồng đầy đủ: đăng ký → đăng nhập → đăng xuất trên cùng session")
    @Timeout(value = 3, unit = TimeUnit.SECONDS)
    void fullAuthFlow_register_login_logout() throws Exception {
        FirebaseToken token = token("uid-99", "flow@devclimb.test");
        ServletTestSupport.Session session = ServletTestSupport.session();
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);

        try (MockedStatic<FirebaseService> firebase = mockStatic(FirebaseService.class)) {
            firebase.when(() -> FirebaseService.verifyToken("valid-token")).thenReturn(token);

            // --- Bước 1: đăng ký ---
            when(userDao.findByFirebaseUid("uid-99")).thenReturn(null);
            when(userDao.findByUsername("flowuser")).thenReturn(null);
            doAnswer(invocation -> {
                User user = invocation.getArgument(0);
                user.setUserId(99);
                return null;
            }).when(userDao).create(any(User.class));

            ServletTestSupport.Request registerReq = ServletTestSupport.request(REGISTER,
                    "{\"idToken\":\"valid-token\",\"username\":\"flowuser\"}", session);
            ServletTestSupport.Response registerResp = ServletTestSupport.response();
            controller.service(registerReq.mock, registerResp.mock);

            assertEquals(200, registerResp.status());
            verify(userDao).create(captor.capture());
            User created = captor.getValue();
            assertEquals(99, registerResp.json().get("userId").asInt());
            assertSame(created, session.get("user"));

            // --- Bước 2: đăng nhập lại bằng chính tài khoản vừa tạo ---
            when(userDao.findByFirebaseUid("uid-99")).thenReturn(created);

            ServletTestSupport.Request loginReq = ServletTestSupport.request(LOGIN,
                    "{\"idToken\":\"valid-token\"}", session);
            ServletTestSupport.Response loginResp = ServletTestSupport.response();
            controller.service(loginReq.mock, loginResp.mock);

            assertEquals(200, loginResp.status());
            assertEquals(99, loginResp.json().get("userId").asInt());
            assertSame(created, session.get("user"));

            // --- Bước 3: đăng xuất ---
            ServletTestSupport.Request logoutReq = ServletTestSupport.request(LOGOUT, "{}", session);
            ServletTestSupport.Response logoutResp = ServletTestSupport.response();
            controller.service(logoutReq.mock, logoutResp.mock);

            assertEquals(200, logoutResp.status());
            assertEquals("Logged out", logoutResp.json().get("message").asText());
            assertTrue(session.isInvalidated());
        }
    }

    // ===================== HELPERS =====================

    /** Token chỉ cần uid (dùng cho đăng nhập). */
    private FirebaseToken token(String uid) {
        FirebaseToken token = mock(FirebaseToken.class);
        when(token.getUid()).thenReturn(uid);
        return token;
    }

    /** Token có thêm email (dùng cho đăng ký). */
    private FirebaseToken token(String uid, String email) {
        FirebaseToken token = token(uid);
        when(token.getEmail()).thenReturn(email);
        return token;
    }

    private User activeUser(int id, String name) {
        User user = new User();
        user.setUserId(id);
        user.setUserName(name);
        user.setUserEmail(name + "@devclimb.test");
        user.setUserIsactive(true);
        user.setUserIsadmin(false);
        return user;
    }
}
