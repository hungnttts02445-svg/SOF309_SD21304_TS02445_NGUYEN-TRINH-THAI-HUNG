package controller;

import dao.MaintenanceDao;
import entity.Maintenance;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("PublicMaintenanceController - FR16 (công bố trạng thái bảo trì)")
class PublicMaintenanceControllerTest {

    private static final String ENDPOINT = "/api/v1/maintenance";

    @Mock
    private MaintenanceDao maintenanceDao;

    private PublicMaintenanceController controller;

    @BeforeEach
    void setUp() {
        controller = new PublicMaintenanceController();
        ServletTestSupport.inject(controller, "maintenanceDao", maintenanceDao);
    }

    @ParameterizedTest(name = "maintEnabled={0} -> enabled={1}")
    @DisplayName("Trả đúng cờ enabled theo cấu hình bảo trì")
    @CsvSource({
            "true,true",
            "false,false"
    })
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    void maintenanceFlag_isReturned(boolean storedValue, boolean expected) throws Exception {
        Maintenance maintenance = new Maintenance();
        maintenance.setMaintEnabled(storedValue);
        when(maintenanceDao.get()).thenReturn(maintenance);
        ServletTestSupport.Request req = ServletTestSupport.request(ENDPOINT, null);
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doGet(req.mock, resp.mock);

        assertEquals(200, resp.status());
        assertEquals(expected, resp.json().get("enabled").asBoolean());
    }

    @Test
    @DisplayName("Chưa có bản ghi cấu hình thì mặc định không bảo trì")
    void noConfiguration_defaultsToDisabled() throws Exception {
        when(maintenanceDao.get()).thenReturn(null);
        ServletTestSupport.Request req = ServletTestSupport.request(ENDPOINT, null);
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doGet(req.mock, resp.mock);

        assertEquals(200, resp.status());
        assertFalse(resp.json().get("enabled").asBoolean());
    }

    @Test
    @DisplayName("Lỗi DAO phải lan truyền ngoại lệ")
    void daoFailure_propagates() throws Exception {
        when(maintenanceDao.get()).thenThrow(new RuntimeException("DB down"));
        ServletTestSupport.Request req = ServletTestSupport.request(ENDPOINT, null);
        ServletTestSupport.Response resp = ServletTestSupport.response();

        assertThrows(RuntimeException.class, () -> controller.doGet(req.mock, resp.mock));
    }
}
