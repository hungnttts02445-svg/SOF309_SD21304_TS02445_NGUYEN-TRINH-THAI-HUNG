package controller;

import dao.WarningDao;
import entity.Warning;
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
class AdminWarningControllerTest {

    @Mock
    private WarningDao warningDao;

    private AdminWarningController controller;

    @BeforeEach
    void setUp() {
        controller = new AdminWarningController();
        ServletTestSupport.inject(controller, "warningDao", warningDao);
    }

    @Test
    void getListReturnsWarningsAndPagination() throws Exception {
        Warning warning = warning(4, "spam");
        when(warningDao.count()).thenReturn(1L);
        when(warningDao.findAll(1, 10)).thenReturn(List.of(warning));
        ServletTestSupport.Request req = ServletTestSupport.request("/api/v1/admin/warnings", null);
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doGet(req.mock, resp.mock);

        assertEquals(200, resp.status());
        assertEquals(1, resp.json().get("pagination").get("total").asInt());
        assertEquals(4, resp.json().get("data").get(0).get("warnId").asInt());
        assertEquals("spam", resp.json().get("data").get(0).get("reason").asText());
    }

    @Test
    void getOneWithInvalidId_returns400() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request("/api/v1/admin/warning", null)
                .withParameter("id", "bad");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doGet(req.mock, resp.mock);

        assertEquals(400, resp.status());
        assertEquals("Invalid id", resp.json().get("error").asText());
        verify(warningDao, never()).findById(anyInt());
    }

    @Test
    void putUpdatesWarningByDeactivatingAndRecreatingIt() throws Exception {
        Warning warning = warning(4, "old reason");
        when(warningDao.findById(4)).thenReturn(warning);
        ServletTestSupport.Request req = ServletTestSupport.request("/api/v1/admin/warning",
                "{\"reason\":\"updated reason\",\"isActive\":false}")
                .withParameter("id", "4");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doPut(req.mock, resp.mock);

        assertEquals(200, resp.status());
        assertEquals("Warning updated", resp.json().get("message").asText());
        assertEquals("updated reason", warning.getWarnReason());
        verify(warningDao).deactivate(4);
        verify(warningDao).create(warning);
    }

    @Test
    void deleteWithValidIdDeactivatesWarning() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request("/api/v1/admin/warning", null)
                .withParameter("id", "4");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doDelete(req.mock, resp.mock);

        assertEquals(200, resp.status());
        assertEquals("Warning deactivated", resp.json().get("message").asText());
        verify(warningDao).deactivate(4);
    }

    @Test
    void deleteWithoutId_returns400() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request("/api/v1/admin/warning", null);
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doDelete(req.mock, resp.mock);

        assertEquals(400, resp.status());
        assertEquals("id is required", resp.json().get("error").asText());
        verify(warningDao, never()).deactivate(anyInt());
    }

    private Warning warning(int id, String reason) {
        Warning warning = new Warning();
        warning.setWarnId(id);
        warning.setWarnReason(reason);
        warning.setWarnIsactive(true);
        warning.setWarnAuthorid(1);
        warning.setUserId(7);
        return warning;
    }
}
