package controller;

import com.google.firebase.auth.FirebaseToken;
import dao.UserDao;
import dao.WarningDao;
import entity.User;
import entity.Warning;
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
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import service.FirebaseService;

import java.io.IOException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("AuthController - FR01 (đăng nhập/đăng xuất) & FR02 (đăng ký)")
class AuthControllerTest {

    private static final String LOGIN = "/api/v1/auth/login";
    private static final String REGISTER = "/api/v1/auth/register";
    private static final String LOGOUT = "/api/v1/auth/logout";
    private static final String ME = "/api/v1/auth/me";
    private static final String ACKNOWLEDGE = "/api/v1/auth/acknowledge";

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

    // ===================== FR01: ĐĂNG NHẬP =====================

    @ParameterizedTest(name = "body = {0}")
    @DisplayName("TC_AUTH_04 - Thiếu/để trống idToken trả 400")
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
        verifyNoInteractions(userDao);
    }

    @Test
    @DisplayName("TC_AUTH_05 - Token Firebase không hợp lệ trả 401")
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    void login_invalidToken_returns401() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request(LOGIN,
                "{\"idToken\":\"invalid.token.value\"}");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        try (MockedStatic<FirebaseService> firebase = mockStatic(FirebaseService.class)) {
            firebase.when(() -> FirebaseService.verifyToken("invalid.token.value")).thenReturn(null);

            controller.service(req.mock, resp.mock);
        }

        assertEquals(401, resp.status());
        assertEquals("Invalid Firebase token", resp.json().get("error").asText());
        verifyNoInteractions(userDao);
    }

    @Test
    @DisplayName("TC_AUTH_06 - Token hợp lệ nhưng chưa có user trong DB trả 404")
    void login_userNotFound_returns404() throws Exception {
        FirebaseToken token = token("uid-ghost", "ghost@devclimb.test");
        ServletTestSupport.Request req = ServletTestSupport.request(LOGIN, "{\"idToken\":\"valid-token\"}");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        try (MockedStatic<FirebaseService> firebase = mockStatic(FirebaseService.class)) {
            firebase.when(() -> FirebaseService.verifyToken("valid-token")).thenReturn(token);
            when(userDao.findByFirebaseUid("uid-ghost")).thenReturn(null);

            controller.service(req.mock, resp.mock);
        }

        assertEquals(404, resp.status());
        assertEquals("User not found. Please register first.", resp.json().get("error").asText());
        verify(req.mock, never()).changeSessionId();
    }

    @Test
    @DisplayName("Đăng nhập bằng username: khoảng trắng được trim trước khi truy vấn")
    void login_usernameIsTrimmed_beforeLookup() throws Exception {
        FirebaseToken token = token("uid-01", "user01@devclimb.test");
        User user = user(1, "user01", true);
        ServletTestSupport.Request req = ServletTestSupport.request(LOGIN,
                "{\"idToken\":\"valid-token\",\"username\":\"  user01  \"}");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        try (MockedStatic<FirebaseService> firebase = mockStatic(FirebaseService.class)) {
            firebase.when(() -> FirebaseService.verifyToken("valid-token")).thenReturn(token);
            when(userDao.findByUsername("user01")).thenReturn(user);

            controller.service(req.mock, resp.mock);
        }

        assertEquals(200, resp.status());
        assertEquals("user01", resp.json().get("userName").asText());
        verify(userDao).findByUsername("user01");
        verify(userDao, never()).findByFirebaseUid(anyString());
    }

    @Test
    @DisplayName("TC_AUTH_07 - Tài khoản bị cấm trả 403 và không tạo session")
    void login_bannedUser_returns403() throws Exception {
        FirebaseToken token = token("uid-07", "banned@devclimb.test");
        User banned = user(7, "banned", false);
        ServletTestSupport.Request req = ServletTestSupport.request(LOGIN, "{\"idToken\":\"valid-token\"}");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        try (MockedStatic<FirebaseService> firebase = mockStatic(FirebaseService.class)) {
            firebase.when(() -> FirebaseService.verifyToken("valid-token")).thenReturn(token);
            when(userDao.findByFirebaseUid("uid-07")).thenReturn(banned);

            controller.service(req.mock, resp.mock);
        }

        assertEquals(403, resp.status());
        assertEquals("Account is banned", resp.json().get("error").asText());
        assertNull(req.session.get("user"));
        verify(req.mock, never()).changeSessionId();
    }

    @Test
    @DisplayName("TC_AUTH_08 - Warning hết hạn: khóa tài khoản, deactivate warning, trả 403")
    void login_expiredWarning_bansUserAndReturns403() throws Exception {
        FirebaseToken token = token("uid-07", "warned@devclimb.test");
        User warned = user(7, "warned", true);
        Warning warning = new Warning();
        warning.setWarnId(99);
        warning.setWarnEnddate(Timestamp.from(Instant.now().minusSeconds(3600)));
        ServletTestSupport.Request req = ServletTestSupport.request(LOGIN, "{\"idToken\":\"valid-token\"}");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        try (MockedStatic<FirebaseService> firebase = mockStatic(FirebaseService.class)) {
            firebase.when(() -> FirebaseService.verifyToken("valid-token")).thenReturn(token);
            when(userDao.findByFirebaseUid("uid-07")).thenReturn(warned);
            when(warningDao.findActiveByUserId(7)).thenReturn(warning);

            controller.service(req.mock, resp.mock);
        }

        assertEquals(403, resp.status());
        assertEquals("Account banned due to expired warning", resp.json().get("error").asText());
        verify(userDao).setInactive(7);
        verify(warningDao).deactivate(99);
        verify(req.mock, never()).changeSessionId();
    }

    @Test
    @DisplayName("Warning còn hiệu lực được trả kèm trong response đăng nhập")
    void login_activeWarning_includedInResponse() throws Exception {
        FirebaseToken token = token("uid-07", "warned@devclimb.test");
        User warned = user(7, "warned", true);
        Warning warning = new Warning();
        warning.setWarnId(99);
        warning.setWarnReason("spam");
        warning.setWarnAuthorid(1);
        warning.setWarnStartdate(Timestamp.from(Instant.now().minusSeconds(3600)));
        warning.setWarnEnddate(Timestamp.from(Instant.now().plusSeconds(86400)));
        ServletTestSupport.Request req = ServletTestSupport.request(LOGIN, "{\"idToken\":\"valid-token\"}");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        try (MockedStatic<FirebaseService> firebase = mockStatic(FirebaseService.class)) {
            firebase.when(() -> FirebaseService.verifyToken("valid-token")).thenReturn(token);
            when(userDao.findByFirebaseUid("uid-07")).thenReturn(warned);
            when(warningDao.findActiveByUserId(7)).thenReturn(warning);

            controller.service(req.mock, resp.mock);
        }

        assertEquals(200, resp.status());
        assertEquals("spam", resp.json().get("warning").get("reason").asText());
        assertEquals(99, resp.json().get("warning").get("warnId").asInt());
        verify(userDao, never()).setInactive(anyInt());
    }

    @Test
    @DisplayName("TC_AUTH_01 - Đăng nhập thành công trả profile và tạo session mới")
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    void login_success_createsSessionAndReturnsProfile() throws Exception {
        FirebaseToken token = token("uid-01", "user01@devclimb.test");
        User user = user(1, "user01", true);
        user.setUserAvatar("avatar01.png");
        ServletTestSupport.Request req = ServletTestSupport.request(LOGIN, "{\"idToken\":\"valid-token\"}");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        try (MockedStatic<FirebaseService> firebase = mockStatic(FirebaseService.class)) {
            firebase.when(() -> FirebaseService.verifyToken("valid-token")).thenReturn(token);
            when(userDao.findByFirebaseUid("uid-01")).thenReturn(user);

            controller.service(req.mock, resp.mock);
        }

        assertEquals(200, resp.status());
        assertEquals(1, resp.json().get("userId").asInt());
        assertEquals("user01", resp.json().get("userName").asText());
        assertEquals("user01@devclimb.test", resp.json().get("userEmail").asText());
        assertFalse(resp.json().get("userIsadmin").asBoolean());
        assertEquals("avatar01.png", resp.json().get("userAvatar").asText());
        assertTrue(resp.json().get("teamId").isNull());
        assertSame(user, req.session.get("user"));
        verify(req.mock).changeSessionId();
    }

    @Test
    @DisplayName("Thông báo bị ban khỏi team được trả kèm khi đăng nhập")
    void login_teamBannedNotification_included() throws Exception {
        FirebaseToken token = token("uid-01", "user01@devclimb.test");
        User user = user(1, "user01", true);
        user.setUserLastleaveReason("TEAM_BANNED");
        user.setUserLastteamname("Team Alpha");
        ServletTestSupport.Request req = ServletTestSupport.request(LOGIN, "{\"idToken\":\"valid-token\"}");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        try (MockedStatic<FirebaseService> firebase = mockStatic(FirebaseService.class)) {
            firebase.when(() -> FirebaseService.verifyToken("valid-token")).thenReturn(token);
            when(userDao.findByFirebaseUid("uid-01")).thenReturn(user);

            controller.service(req.mock, resp.mock);
        }

        assertEquals(200, resp.status());
        assertEquals("Team Alpha", resp.json().get("teamBanNotification").get("lastTeamName").asText());
        assertEquals("TEAM_BANNED", resp.json().get("teamBanNotification").get("reason").asText());
    }

    // ===================== FR02: ĐĂNG KÝ =====================

    @ParameterizedTest(name = "body = {0}")
    @DisplayName("Đăng ký thiếu/để trống idToken trả 400")
    @CsvSource(value = {
            "'{}'",
            "'{\"idToken\":\"\"}'",
            "'{\"idToken\":null}'"
    })
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    void register_missingToken_returns400(String body) throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request(REGISTER, body);
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.service(req.mock, resp.mock);

        assertEquals(400, resp.status());
        assertEquals("idToken is required", resp.json().get("error").asText());
        verifyNoInteractions(userDao);
    }

    @Test
    @DisplayName("TC_AUTH_17 - Đăng ký với token Firebase không hợp lệ trả 401")
    void register_invalidToken_returns401() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request(REGISTER, "{\"idToken\":\"invalid\"}");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        try (MockedStatic<FirebaseService> firebase = mockStatic(FirebaseService.class)) {
            firebase.when(() -> FirebaseService.verifyToken("invalid")).thenReturn(null);

            controller.service(req.mock, resp.mock);
        }

        assertEquals(401, resp.status());
        assertEquals("Invalid Firebase token", resp.json().get("error").asText());
        verify(userDao, never()).create(any(User.class));
    }

    @Test
    @DisplayName("TC_AUTH_13 - Đăng ký trùng Firebase UID trả 409")
    void register_duplicateFirebaseUid_returns409() throws Exception {
        FirebaseToken token = token("uid-01", "user01@devclimb.test");
        ServletTestSupport.Request req = ServletTestSupport.request(REGISTER,
                "{\"idToken\":\"valid-token\",\"username\":\"user01\"}");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        try (MockedStatic<FirebaseService> firebase = mockStatic(FirebaseService.class)) {
            firebase.when(() -> FirebaseService.verifyToken("valid-token")).thenReturn(token);
            when(userDao.findByFirebaseUid("uid-01")).thenReturn(user(1, "user01", true));

            controller.service(req.mock, resp.mock);
        }

        assertEquals(409, resp.status());
        assertEquals("User already exists", resp.json().get("error").asText());
        verify(userDao, never()).create(any(User.class));
    }

    @Test
    @DisplayName("TC_AUTH_13 - Đăng ký trùng username trả 409")
    void register_duplicateUsername_returns409() throws Exception {
        FirebaseToken token = token("uid-new", "new@devclimb.test");
        ServletTestSupport.Request req = ServletTestSupport.request(REGISTER,
                "{\"idToken\":\"valid-token\",\"username\":\"user01\"}");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        try (MockedStatic<FirebaseService> firebase = mockStatic(FirebaseService.class)) {
            firebase.when(() -> FirebaseService.verifyToken("valid-token")).thenReturn(token);
            when(userDao.findByFirebaseUid("uid-new")).thenReturn(null);
            when(userDao.findByUsername("user01")).thenReturn(user(1, "user01", true));

            controller.service(req.mock, resp.mock);
        }

        assertEquals(409, resp.status());
        assertEquals("Username already taken", resp.json().get("error").asText());
        verify(userDao, never()).create(any(User.class));
    }

    @Test
    @DisplayName("TC_AUTH_11 - Đăng ký thành công tạo user active và session")
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    void register_success_persistsUserAndCreatesSession() throws Exception {
        FirebaseToken token = token("uid-new", "newuser01@devclimb.test");
        ServletTestSupport.Request req = ServletTestSupport.request(REGISTER,
                "{\"idToken\":\"valid-token\",\"username\":\"newuser01\"}");
        ServletTestSupport.Response resp = ServletTestSupport.response();
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);

        try (MockedStatic<FirebaseService> firebase = mockStatic(FirebaseService.class)) {
            firebase.when(() -> FirebaseService.verifyToken("valid-token")).thenReturn(token);
            when(userDao.findByFirebaseUid("uid-new")).thenReturn(null);
            when(userDao.findByUsername("newuser01")).thenReturn(null);

            controller.service(req.mock, resp.mock);
        }

        verify(userDao).create(captor.capture());
        User created = captor.getValue();
        assertEquals("newuser01", created.getUserName());
        assertEquals("newuser01@devclimb.test", created.getUserEmail());
        assertEquals("uid-new", created.getUserFirebaseuid());
        assertFalse(created.getUserIsadmin());

        assertEquals(200, resp.status());
        assertEquals("newuser01", resp.json().get("userName").asText());
        assertSame(created, req.session.get("user"));
        verify(req.mock).changeSessionId();
    }

    @ParameterizedTest(name = "username = [{0}]")
    @DisplayName("Đăng ký với username trống: lấy phần trước @ của email làm tên")
    @CsvSource(value = {
            "' '",
            "''",
            "NULL"
    }, nullValues = "NULL")
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    void register_blankUsername_fallsBackToEmailPrefix(String username) throws Exception {
        FirebaseToken token = token("uid-fallback", "fallback@devclimb.test");
        String usernameJson = username == null ? "null" : "\"" + username + "\"";
        ServletTestSupport.Request req = ServletTestSupport.request(REGISTER,
                "{\"idToken\":\"valid-token\",\"username\":" + usernameJson + "}");
        ServletTestSupport.Response resp = ServletTestSupport.response();
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);

        try (MockedStatic<FirebaseService> firebase = mockStatic(FirebaseService.class)) {
            firebase.when(() -> FirebaseService.verifyToken("valid-token")).thenReturn(token);
            when(userDao.findByFirebaseUid("uid-fallback")).thenReturn(null);
            when(userDao.findByUsername("fallback")).thenReturn(null);

            controller.service(req.mock, resp.mock);
        }

        verify(userDao).create(captor.capture());
        assertEquals("fallback", captor.getValue().getUserName());
        assertEquals(200, resp.status());
    }

    @Test
    @DisplayName("Nếu DAO ném lỗi khi tạo user, controller phải lan truyền ngoại lệ")
    void register_databaseFailure_propagates() throws Exception {
        FirebaseToken token = token("uid-new", "new@devclimb.test");
        ServletTestSupport.Request req = ServletTestSupport.request(REGISTER, "{\"idToken\":\"valid-token\"}");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        try (MockedStatic<FirebaseService> firebase = mockStatic(FirebaseService.class)) {
            firebase.when(() -> FirebaseService.verifyToken("valid-token")).thenReturn(token);
            when(userDao.findByFirebaseUid("uid-new")).thenReturn(null);
            when(userDao.findByUsername("new")).thenReturn(null);
            doThrow(new RuntimeException("DB down")).when(userDao).create(any(User.class));

            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> controller.service(req.mock, resp.mock));
            assertEquals("DB down", ex.getMessage());
        }

        assertNull(req.session.get("user"));
    }

    // ===================== FR01: ĐĂNG XUẤT / ME / ACKNOWLEDGE =====================

    @Test
    @DisplayName("TC_AUTH_09 - Đăng xuất trả 200 và hủy session")
    void logout_invalidatesSession() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request(LOGOUT, "{}");
        req.session.put("user", user(1, "user01", true));
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.service(req.mock, resp.mock);

        assertEquals(200, resp.status());
        assertEquals("Logged out", resp.json().get("message").asText());
        assertTrue(req.session.isInvalidated());
    }

    @Test
    @DisplayName("TC_AUTH_22 - Đăng xuất khi chưa đăng nhập vẫn trả 200, không ném lỗi")
    void logout_withoutSession_stillReturns200() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request(LOGOUT, "{}");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.service(req.mock, resp.mock);

        assertEquals(200, resp.status());
        assertEquals("Logged out", resp.json().get("message").asText());
    }

    @Test
    @DisplayName("/auth/me không có session trả 401")
    void me_withoutSession_returns401() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request(ME, null);
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.service(req.mock, resp.mock);

        assertEquals(401, resp.status());
        assertEquals("Not authenticated", resp.json().get("error").asText());
        verifyNoInteractions(userDao);
    }

    @Test
    @DisplayName("/auth/me khi user trong session đã bị xóa trả 401")
    void me_sessionUserDeleted_returns401() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request(ME, null);
        req.session.put("user", user(5, "deleted", true));
        when(userDao.findById(5)).thenReturn(null);
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.service(req.mock, resp.mock);

        assertEquals(401, resp.status());
    }

    @Test
    @DisplayName("/auth/me trả dữ liệu mới nhất từ DB, gồm teamId hiện tại")
    void me_success_returnsCurrentTeam() throws Exception {
        User sessionUser = user(5, "old-name", true);
        User fresh = user(5, "new-name", true);
        entity.Team team = new entity.Team();
        team.setTeamId(42);
        fresh.setTeam(team);
        ServletTestSupport.Request req = ServletTestSupport.request(ME, null);
        req.session.put("user", sessionUser);
        when(userDao.findById(5)).thenReturn(fresh);
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.service(req.mock, resp.mock);

        assertEquals(200, resp.status());
        assertEquals("new-name", resp.json().get("userName").asText());
        assertEquals(42, resp.json().get("teamId").asInt());
    }

    @Test
    @DisplayName("/auth/acknowledge không có session trả 401")
    void acknowledge_withoutSession_returns401() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request(ACKNOWLEDGE, "{}");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.service(req.mock, resp.mock);

        assertEquals(401, resp.status());
        verifyNoInteractions(userDao);
    }

    @Test
    @DisplayName("/auth/acknowledge xóa thông báo team ban của user đang đăng nhập")
    void acknowledge_success_clearsNotification() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request(ACKNOWLEDGE, "{}");
        req.session.put("user", user(5, "user05", true));
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.service(req.mock, resp.mock);

        assertEquals(200, resp.status());
        assertEquals("Notification acknowledged", resp.json().get("message").asText());
        verify(userDao).clearLastTeamInfo(5);
    }

    // ===================== EXCEPTION / TIMEOUT =====================

    @Test
    @DisplayName("JSON body sai định dạng phải ném IOException thay vì treo request")
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    void login_malformedJson_throwsIOException() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request(LOGIN, "{not-json");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        assertThrows(IOException.class, () -> controller.service(req.mock, resp.mock));
    }

    @Test
    @DisplayName("Client ngắt kết nối khi ghi response phải ném IOException")
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    void login_brokenClient_throwsIOException() throws Exception {
        FirebaseToken token = token("uid-01", "user01@devclimb.test");
        ServletTestSupport.Request req = ServletTestSupport.request(LOGIN, "{\"idToken\":\"valid-token\"}");
        when(userDao.findByFirebaseUid("uid-01")).thenReturn(user(1, "user01", true));

        try (MockedStatic<FirebaseService> firebase = mockStatic(FirebaseService.class)) {
            firebase.when(() -> FirebaseService.verifyToken("valid-token")).thenReturn(token);

            assertThrows(IOException.class,
                    () -> controller.service(req.mock, ServletTestSupport.responseWithBrokenWriter()));
        }
    }

    // ===================== HELPERS =====================

    private FirebaseToken token(String uid, String email) {
        FirebaseToken token = mock(FirebaseToken.class);
        when(token.getUid()).thenReturn(uid);
        when(token.getEmail()).thenReturn(email);
        return token;
    }

    private User user(int id, String name, boolean active) {
        User user = new User();
        user.setUserId(id);
        user.setUserName(name);
        user.setUserEmail(name + "@devclimb.test");
        user.setUserIsactive(active);
        user.setUserIsadmin(false);
        return user;
    }
}
