package controller;

import dao.UserDao;
import entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminUserControllerTest {

    @Mock
    private UserDao userDao;

    private AdminUserController controller;

    @BeforeEach
    void setUp() {
        controller = new AdminUserController();
        ServletTestSupport.inject(controller, "userDao", userDao);
    }

    @Test
    void getOneById_returnsUserDetails() throws Exception {
        User user = new User();
        user.setUserId(7);
        user.setUserName("alice");
        user.setUserEmail("alice@example.test");
        user.setUserIsactive(true);
        when(userDao.findById(7)).thenReturn(user);
        ServletTestSupport.Request req = ServletTestSupport.request("/api/v1/admin/user", null)
                .withParameter("id", "7");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doGet(req.mock, resp.mock);

        assertEquals(200, resp.status());
        assertEquals(7, resp.json().get("userId").asInt());
        assertEquals("alice", resp.json().get("userName").asText());
        assertEquals("alice@example.test", resp.json().get("userEmail").asText());
    }

    @Test
    void getOneWithoutLookupKey_returns400() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request("/api/v1/admin/user", null);
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doGet(req.mock, resp.mock);

        assertEquals(400, resp.status());
        assertEquals("Provide id, username, or email", resp.json().get("error").asText());
        verify(userDao, never()).findById(anyInt());
    }

    @Test
    void deleteWithValidIdDeactivatesUser() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request("/api/v1/admin/user", null)
                .withParameter("id", "7");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doDelete(req.mock, resp.mock);

        assertEquals(200, resp.status());
        assertEquals("User deactivated", resp.json().get("message").asText());
        verify(userDao).setInactive(7);
    }

    @Test
    void deleteWithInvalidId_returns400() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request("/api/v1/admin/user", null)
                .withParameter("id", "not-a-number");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doDelete(req.mock, resp.mock);

        assertEquals(400, resp.status());
        assertEquals("Invalid id", resp.json().get("error").asText());
        verify(userDao, never()).setInactive(anyInt());
    }
}
