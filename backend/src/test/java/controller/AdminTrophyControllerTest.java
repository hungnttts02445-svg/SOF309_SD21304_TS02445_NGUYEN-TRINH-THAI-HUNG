package controller;

import dao.TrophyDao;
import entity.Trophy;
import entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminTrophyControllerTest {

    @Mock
    private TrophyDao trophyDao;

    private AdminTrophyController controller;

    @BeforeEach
    void setUp() {
        controller = new AdminTrophyController();
        ServletTestSupport.inject(controller, "trophyDao", trophyDao);
    }

    @Test
    void getListWithoutSession_returns401() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request("/api/v1/admin/trophies", null);
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doGet(req.mock, resp.mock);

        assertEquals(401, resp.status());
        assertEquals("User not logged in", resp.json().get("error").asText());
        verify(trophyDao, never()).findAll();
    }

    @Test
    void getListWithSession_returnsTrophies() throws Exception {
        Trophy trophy = trophy(2, "Gold", "gold.png", "First place");
        when(trophyDao.findAll()).thenReturn(List.of(trophy));
        ServletTestSupport.Request req = authenticatedRequest("/api/v1/admin/trophies", null);
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doGet(req.mock, resp.mock);

        assertEquals(200, resp.status());
        assertEquals(2, resp.json().get("data").get(0).get("id").asInt());
        assertEquals("Gold", resp.json().get("data").get(0).get("name").asText());
        assertEquals("gold.png", resp.json().get("data").get(0).get("avatar").asText());
    }

    @Test
    void getOneWithInvalidId_returns400() throws Exception {
        ServletTestSupport.Request req = authenticatedRequest("/api/v1/admin/trophy", null)
                .withParameter("id", "bad");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doGet(req.mock, resp.mock);

        assertEquals(400, resp.status());
        assertEquals("Invalid id", resp.json().get("error").asText());
        verify(trophyDao, never()).findById(anyInt());
    }

    @Test
    void putUpdatesExistingTrophy() throws Exception {
        Trophy trophy = trophy(2, "Gold", "old.png", "First place");
        when(trophyDao.findById(2)).thenReturn(trophy);
        ServletTestSupport.Request req = authenticatedRequest("/api/v1/admin/trophy",
                "{\"name\":\"  Platinum  \",\"avatar\":\"new.png\",\"content\":\"Winner\"}")
                .withParameter("id", "2");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doPut(req.mock, resp.mock);

        assertEquals(200, resp.status());
        assertEquals("Trophy updated", resp.json().get("message").asText());
        assertEquals("Platinum", trophy.getTropName());
        assertEquals("new.png", trophy.getTropAvatar());
        assertEquals("Winner", trophy.getTropContent());
        verify(trophyDao).update(trophy);
    }

    @Test
    void deleteWithValidIdDeletesTrophy() throws Exception {
        ServletTestSupport.Request req = authenticatedRequest("/api/v1/admin/trophy", null)
                .withParameter("id", "2");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doDelete(req.mock, resp.mock);

        assertEquals(200, resp.status());
        assertEquals("Trophy deleted", resp.json().get("message").asText());
        verify(trophyDao).delete(2);
    }

    private ServletTestSupport.Request authenticatedRequest(String uri, String body) {
        ServletTestSupport.Request req = ServletTestSupport.request(uri, body);
        User user = new User();
        user.setUserId(1);
        req.session.put("user", user);
        return req;
    }

    private Trophy trophy(int id, String name, String avatar, String content) {
        Trophy trophy = new Trophy();
        trophy.setTropId(id);
        trophy.setTropName(name);
        trophy.setTropAvatar(avatar);
        trophy.setTropContent(content);
        return trophy;
    }
}
