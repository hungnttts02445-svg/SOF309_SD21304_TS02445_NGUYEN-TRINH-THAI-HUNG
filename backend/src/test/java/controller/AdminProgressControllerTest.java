package controller;

import dao.ProgressDao;
import entity.Progress;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.sql.Timestamp;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminProgressControllerTest {

    // userRepository
    // user: username, userid, useremail, userpassword.
    // user: "alice", 2, alice@gmail.com, 123456 < mock
    // 1. ket noi truc tiep controlelrtest toi database -> Co nhieu data cung luc
    // maf khong phai setup. Bat loi la se ton thoi gian connect, co the co du lieu
    // nguy hiem trong qua trinh test.
    // 2. su dung mock.

    @Mock
    private ProgressDao progressDao;

    private AdminProgressController controller;

    @BeforeEach
    void setUp() {
        controller = new AdminProgressController();
        ServletTestSupport.inject(controller, "progressDao", progressDao);
    }

    @Test
    void getByUser_returnsProgressRows() throws Exception {
        Progress progress = progress(8, 3, 12);
        when(progressDao.findByUserId(3)).thenReturn(List.of(progress));
        boolean a = true;
        float b = 2.3;
        ServletTestSupport.Request req = ServletTestSupport.request("/api/v1/admin/progress", null)
                .withParameter("user", "3");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doGet(req.mock, resp.mock);

        assertEquals(200, resp.status());
        assertEquals(8, resp.json().get("data").get(0).get("progId").asInt());
        assertEquals(3, resp.json().get("data").get(0).get("userId").asInt());
        assertEquals(12, resp.json().get("data").get(0).get("puzId").asInt());
        verify(progressDao).findByUserId(3);
    }

    // lay user khong hop le < cach test
    // tra ve 400 khong query < key qua
    @Test
    void getWithInvalidUser_returns400WithoutQuery() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request("/api/v1/admin/progress", null)
                .withParameter("user", "abc");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doGet(req.mock, resp.mock);

        assertEquals(400, resp.status());
        assertEquals("Invalid user id", resp.json().get("error").asText());
        verify(progressDao, never()).findByUserId(3);
    }

    @Test
    void postWithRequiredFields_createsProgress() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request("/api/v1/admin/progress",
                "{\"userId\":3,\"puzId\":12,\"progTime\":45,\"progCode\":\"print(1)\"}");
        ServletTestSupport.Response resp = ServletTestSupport.response();
        ArgumentCaptor<Progress> captor = ArgumentCaptor.forClass(Progress.class);

        controller.doPost(req.mock, resp.mock);

        verify(progressDao).create(captor.capture());
        assertEquals(3, captor.getValue().getUserId());
        assertEquals(12, captor.getValue().getPuzId());
        assertEquals(45, captor.getValue().getProgTime());
        assertEquals("print(1)", captor.getValue().getProgCode());
        assertEquals(200, resp.status());
        assertEquals("Progress created", resp.json().get("message").asText());
    }

    // tao thieu truong bat buoc < cach test
    // tra ve 400 < key qua
    @Test
    void postWithoutRequiredFields_returns400() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request("/api/v1/admin/progress",
                "{\"userId\":3}");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doPost(req.mock, resp.mock);

        assertEquals(400, resp.status());
        assertEquals("userId and puzId are required", resp.json().get("error").asText());
        verify(progressDao, never()).create(any(Progress.class));
    }

    @Test
    void putUpdatesExistingProgress() throws Exception {
        Progress progress = progress(8, 3, 12);
        when(progressDao.findByUserId(8)).thenReturn(List.of(progress));
        ServletTestSupport.Request req = ServletTestSupport.request("/api/v1/admin/progress",
                "{\"progTime\":60,\"progCode\":\"updated\"}").withParameter("id", "8");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doPut(req.mock, resp.mock);

//assertEquals(expected, source);
//expected == resource

        assertEquals(200, resp.status());
        assertEquals("Progress updated", resp.json().get("message").asText());
        assertEquals(60, progress.getProgTime());
        assertEquals("updated", progress.getProgCode());
        verify(progressDao).update(progress);
    }

    @Test
    void deleteWithoutIdDeletesAllProgress() throws Exception {
        ServletTestSupport.Request req = ServletTestSupport.request("/api/v1/admin/progress", null);
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doDelete(req.mock, resp.mock);

        assertEquals(200, resp.status());
        assertEquals("All progress deleted", resp.json().get("message").asText());
        verify(progressDao).deleteAll();
    }

    private Progress progress(int id, int userId, int puzzleId) {
        Progress progress = new Progress();
        progress.setProgId(id);
        progress.setUserId(userId);
        progress.setPuzId(puzzleId);
        progress.setProgDate(Timestamp.valueOf("2026-01-02 12:00:00"));
        progress.setProgTime(45);
        progress.setProgCode("original");
        return progress;
    }
}
