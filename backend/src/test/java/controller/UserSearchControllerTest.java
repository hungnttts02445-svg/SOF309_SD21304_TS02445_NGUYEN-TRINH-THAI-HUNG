package controller;

import dao.UserDao;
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

import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("UserSearchController - FR10 (tìm kiếm người dùng)")
class UserSearchControllerTest {

    private static final String ENDPOINT = "/api/v1/users";

    @Mock
    private UserDao userDao;

    private UserSearchController controller;

    @BeforeEach
    void setUp() {
        controller = new UserSearchController();
        ServletTestSupport.inject(controller, "userDao", userDao);
    }

    @ParameterizedTest(name = "page={0}, limit={1} -> page={2}, limit={3}")
    @DisplayName("Chuẩn hóa page/limit theo biên: <1 thành 1, >100 thành 100, sai số giữ mặc định")
    @CsvSource(value = {
            "0,10,1,10",
            "-5,10,1,10",
            "abc,10,1,10",
            "2,0,2,1",
            "2,-1,2,1",
            "2,101,2,100",
            "2,1000,2,100",
            "2,abc,2,10",
            "3,50,3,50",
            "NULL,NULL,1,10"
    }, nullValues = "NULL")
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    void paginationBoundaries_areNormalized(String pageParam, String limitParam,
                                           int expectedPage, int expectedLimit) throws Exception {
        when(userDao.countSearch("")).thenReturn(0L);
        when(userDao.search(anyInt(), anyInt(), anyString())).thenReturn(Collections.emptyList());
        ServletTestSupport.Request req = ServletTestSupport.request(ENDPOINT, null)
                .withParameter("page", pageParam)
                .withParameter("limit", limitParam);
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doGet(req.mock, resp.mock);

        assertEquals(expectedPage, resp.json().get("pagination").get("page").asInt());
        assertEquals(expectedLimit, resp.json().get("pagination").get("limit").asInt());
        verify(userDao).search(expectedPage, expectedLimit, "");
    }

    @ParameterizedTest(name = "total={0}, limit={1} -> totalPages={2}")
    @DisplayName("totalPages làm tròn lên theo công thức ceil(total / limit)")
    @CsvSource({
            "0,10,0",
            "1,10,1",
            "10,10,1",
            "11,10,2",
            "25,10,3",
            "5,1,5",
            "1,100,1"
    })
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    void totalPages_isCeiled(long total, int limit, int expectedTotalPages) throws Exception {
        when(userDao.countSearch("")).thenReturn(total);
        when(userDao.search(anyInt(), anyInt(), anyString())).thenReturn(Collections.emptyList());
        ServletTestSupport.Request req = ServletTestSupport.request(ENDPOINT, null)
                .withParameter("limit", String.valueOf(limit));
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doGet(req.mock, resp.mock);

        assertEquals(expectedTotalPages, resp.json().get("pagination").get("totalPages").asInt());
        assertEquals(total, resp.json().get("pagination").get("total").asLong());
    }

    @ParameterizedTest(name = "search=[{0}] -> [{1}]")
    @DisplayName("Từ khóa tìm kiếm được trim trước khi truy vấn")
    @CsvSource({
            "'  java  ','java'",
            "' java','java'",
            "'java  ','java'",
            "'java','java'"
    })
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    void searchKeyword_isTrimmed(String rawSearch, String expectedSearch) throws Exception {
        when(userDao.countSearch(expectedSearch)).thenReturn(0L);
        when(userDao.search(anyInt(), anyInt(), anyString())).thenReturn(Collections.emptyList());
        ServletTestSupport.Request req = ServletTestSupport.request(ENDPOINT, null)
                .withParameter("search", rawSearch);
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doGet(req.mock, resp.mock);

        verify(userDao).countSearch(expectedSearch);
        verify(userDao).search(1, 10, expectedSearch);
    }

    @Test
    @DisplayName("search rỗng/toàn khoảng trắng được coi như chuỗi rỗng")
    void blankSearch_becomesEmpty() throws Exception {
        when(userDao.countSearch("")).thenReturn(0L);
        when(userDao.search(anyInt(), anyInt(), anyString())).thenReturn(Collections.emptyList());
        ServletTestSupport.Request req = ServletTestSupport.request(ENDPOINT, null)
                .withParameter("search", "     ");
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doGet(req.mock, resp.mock);

        verify(userDao).countSearch("");
        assertTrue(resp.json().get("data").isEmpty());
    }

    @Test
    @DisplayName("Mỗi dòng dữ liệu được map đúng 7 cột sang JSON")
    void rows_areMappedToJsonFields() throws Exception {
        Object[] row = {7, "Alice", "alice.png", Boolean.TRUE, "Team A", 120L, 9};
        when(userDao.countSearch("")).thenReturn(1L);
        when(userDao.search(1, 10, "")).thenReturn(Collections.singletonList(row));
        ServletTestSupport.Request req = ServletTestSupport.request(ENDPOINT, null);
        ServletTestSupport.Response resp = ServletTestSupport.response();

        controller.doGet(req.mock, resp.mock);

        var item = resp.json().get("data").get(0);
        assertEquals(7, item.get("userId").asInt());
        assertEquals("Alice", item.get("displayName").asText());
        assertEquals("alice.png", item.get("avatar").asText());
        assertTrue(item.get("isAdmin").asBoolean(), "isAdmin phai duoc map thanh true");
        assertEquals("Team A", item.get("groupName").asText());
        assertEquals(120, item.get("totalScore").asInt());
        assertEquals(9, item.get("totalPuzzles").asInt());
    }

    @Test
    @DisplayName("Lỗi DAO khi đếm kết quả phải lan truyền ngoại lệ")
    void daoFailure_propagates() throws Exception {
        when(userDao.countSearch(anyString())).thenThrow(new RuntimeException("DB down"));
        ServletTestSupport.Request req = ServletTestSupport.request(ENDPOINT, null);
        ServletTestSupport.Response resp = ServletTestSupport.response();

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> controller.doGet(req.mock, resp.mock));
        assertEquals("DB down", ex.getMessage());
    }
}
