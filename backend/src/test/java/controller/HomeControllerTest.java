package controller;

import dao.TeamDao;
import dao.UserDao;
import entity.Team;
import entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("HomeController - FR03 (dữ liệu trang chủ)")
class HomeControllerTest {

    private static final String ENDPOINT = "/api/v1/home";

    @Mock
    private UserDao userDao;

    @Mock
    private TeamDao teamDao;

    private HomeController controller;

    @BeforeEach
    void setUp() {
        controller = new HomeController();
        ServletTestSupport.inject(controller, "userDao", userDao);
        ServletTestSupport.inject(controller, "teamDao", teamDao);
    }

    @Test
    @DisplayName("Chưa đăng nhập trả 401")
    void withoutSession_returns401() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request(ENDPOINT, null);
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doGet(req.mock, resp.mock);

        assertEquals(401, resp.status());
        assertEquals("Not authenticated", resp.json().get("error").asText());
        verifyNoInteractions(userDao, teamDao);
    }

    @Test
    @DisplayName("User trong session không còn trong DB trả 404")
    void deletedUser_returns404() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request(ENDPOINT, null);
        req.session.put("user", user(1, "user01", false));
        when(userDao.findById(1)).thenReturn(null);
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doGet(req.mock, resp.mock);

        assertEquals(404, resp.status());
        assertEquals("User not found", resp.json().get("error").asText());
    }

    @Test
    @DisplayName("User chưa vào team: team=null, danh sách rỗng")
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    void userWithoutTeam_returnsEmptyCollections() throws Exception {
        User user = user(1, "user01", true);
        ServletTestSupport.Request req = ServletTestSupport.request(ENDPOINT, null);
        req.session.put("user", user);
        when(userDao.findById(1)).thenReturn(user);
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doGet(req.mock, resp.mock);

        assertEquals(200, resp.status());
        assertEquals("user01", resp.json().get("displayName").asText());
        assertTrue(resp.json().get("isAdmin").asBoolean());
        assertTrue(resp.json().get("team").isNull());
        assertTrue(resp.json().get("weeklyPuzzles").isEmpty());
        assertTrue(resp.json().get("teamActivity").isEmpty());
        verifyNoInteractions(teamDao);
    }

    @Test
    @DisplayName("User có team: trả thông tin team, top member và hoạt động tuần")
    void userWithTeam_returnsTeamDashboard() throws Exception {
        User user = user(1, "user01", false);
        Team team = new Team();
        team.setTeamId(7);
        team.setTeamName("Team Alpha");
        user.setTeam(team);

        List<Object[]> topRows = Collections.singletonList(
                new Object[]{1, "Alice", "alice.png", 120, Boolean.FALSE, "trophy.png"});
        List<Map<String, Object>> weekly = Collections.singletonList(
                Map.of("puzzleId", 10, "name", "Two Sum"));
        List<Map<String, Object>> activity = Collections.singletonList(
                Map.of("userId", 1, "action", "solved"));

        when(userDao.findById(1)).thenReturn(user);
        when(teamDao.getTopMembers(7, 6)).thenReturn(topRows);
        when(teamDao.getWeeklyPuzzles(7)).thenReturn(weekly);
        when(teamDao.getTeamActivity(7, 1)).thenReturn(activity);

        ServletTestSupport.Request req = ServletTestSupport.request(ENDPOINT, null);
        req.session.put("user", user);
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doGet(req.mock, resp.mock);

        assertEquals(200, resp.status());
        assertEquals(7, resp.json().get("team").get("teamId").asInt());
        assertEquals("Team Alpha", resp.json().get("team").get("name").asText());
        assertEquals("Alice", resp.json().get("team").get("topMembers").get(0).get("displayName").asText());
        assertEquals(1, resp.json().get("team").get("topMembers").get(0).get("rank").asInt());
        assertEquals("trophy.png",
                resp.json().get("team").get("topMembers").get(0).get("selectedTrophyAvatar").asText());
        assertEquals(1, resp.json().get("weeklyPuzzles").size());
        assertEquals(1, resp.json().get("teamActivity").size());
        assertFalse(resp.json().get("isAdmin").asBoolean());
    }

    @Test
    @DisplayName("Lỗi DAO khi lấy top member phải lan truyền ngoại lệ")
    void teamDaoFailure_propagates() throws Exception {
        User user = user(1, "user01", false);
        Team team = new Team();
        team.setTeamId(7);
        team.setTeamName("Team Alpha");
        user.setTeam(team);

        when(userDao.findById(1)).thenReturn(user);
        when(teamDao.getTopMembers(7, 6)).thenThrow(new RuntimeException("DB down"));

        ServletTestSupport.Request req = ServletTestSupport.request(ENDPOINT, null);
        req.session.put("user", user);
        ServletTestSupport.Response resp = ServletTestSupport.response();

        assertThrows(RuntimeException.class, () -> controller.doGet(req.mock, resp.mock));
    }

    private User user(int id, String name, boolean admin) {
        User user = new User();
        user.setUserId(id);
        user.setUserName(name);
        user.setUserIsadmin(admin);
        return user;
    }
}
