package ui.tests;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.JavascriptExecutor;
import ui.base.BaseUiTest;
import ui.pages.PuzzlePage;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Kiem thu trang danh sach bai tap (Puzzles).
 *
 * <p>Phan cau truc (search, filter, header) chay tren DOM that cua trang.
 * Phan du lieu duoc nap bang chinh API {@code window.puzzleTable.setData(...)}
 * cua component, va {@code window.fetch} duoc thay bang stub tra ve du lieu mau.
 * Nho vay test kiem tra duoc render dong, tim kiem, loc va phan trang ma khong
 * phu thuoc backend/MySQL dang chay hay khong.</p>
 */
class PuzzlePageTest extends BaseUiTest {

    private PuzzlePage puzzlePage;

    @BeforeEach
    void openPuzzlePage() {
        puzzlePage = new PuzzlePage(driver).open();
    }

    @Test
    @DisplayName("Trang Puzzles hien thi dung cau truc bang va bo loc")
    void puzzlePageDisplaysTableStructure() {
        assertTrue(puzzlePage.isLoaded(), "Phai o trang puzzle/index.html");
        assertTrue(puzzlePage.getHeading().equalsIgnoreCase("Puzzles"),
                "Heading phai la Puzzles nhung la: " + puzzlePage.getHeading());
        assertEquals("Search puzzles...", puzzlePage.getSearchPlaceholder());
        assertTrue(puzzlePage.isSearchBoxDisplayed());
        assertTextsIgnoreCase(List.of("#", "Title", "Language", "Difficulty"),
                puzzlePage.getColumnHeaders());
        assertEquals(2, puzzlePage.getFilterCount());
        assertTrue(puzzlePage.getFilterText(1).equalsIgnoreCase("Difficulty"),
                "Filter 1 phai la Difficulty nhung la: " + puzzlePage.getFilterText(1));
        assertTrue(puzzlePage.getFilterText(2).equalsIgnoreCase("Language"),
                "Filter 2 phai la Language nhung la: " + puzzlePage.getFilterText(2));
    }

    @Test
    @DisplayName("Dropdown Difficulty co du cac lua chon Easy/Medium/Hard")
    void difficultyFilterShowsExpectedOptions() {
        puzzlePage.openFilterMenu(1);

        assertTrue(puzzlePage.isFilterMenuOpen(1), "Menu Difficulty phai mo");
        assertTextsIgnoreCase(List.of("None", "Easy", "Medium", "Hard"),
                puzzlePage.getFilterOptions(1));
    }

    @Test
    @DisplayName("Dropdown Language co du cac lua chon Python/Javascript/PHP")
    void languageFilterShowsExpectedOptions() {
        puzzlePage.openFilterMenu(2);

        assertTrue(puzzlePage.isFilterMenuOpen(2), "Menu Language phai mo");
        assertTextsIgnoreCase(List.of("None", "Python", "Javascript", "PHP"),
                puzzlePage.getFilterOptions(2));
    }

    @Test
    @DisplayName("Bang render dong du lieu va link toi trang giai bai")
    void tableRendersRowsAndLinks() {
        renderRows(samplePuzzles(), 1, 1);

        assertEquals(2, puzzlePage.getRowCount());
        assertEquals(List.of("Two Sum", "Binary Search"), puzzlePage.getRowTitles());
        assertEquals(List.of("Python", "Javascript"), puzzlePage.getRowLanguages());
        assertEquals(List.of("Easy", "Medium"), puzzlePage.getRowDifficulties());
        assertTrue(puzzlePage.getRowLinks().get(0).endsWith("solve/index.html?id=1"),
                "Dong dau phai link toi solve?id=1 nhung la: " + puzzlePage.getRowLinks().get(0));
    }

    @Test
    @DisplayName("Phan trang hien thi dung so trang va trang hien tai")
    void paginationReflectsCurrentPage() {
        renderRows(samplePuzzles(), 2, 3);

        assertTextsIgnoreCase(List.of("First", "Prev", "1", "2", "3", "Next", "Last"),
                puzzlePage.getPageLinkLabels());
        assertEquals("2", puzzlePage.getActivePageNumber());
    }

    @Test
    @DisplayName("Bam Next chuyen sang trang 2 va render lai du lieu")
    void nextPageUpdatesActivePage() {
        stubPuzzleApi();
        renderRows(samplePuzzles(), 1, 3);
        assertEquals("1", puzzlePage.getActivePageNumber());

        puzzlePage.clickNextPage();

        String activePage = puzzlePage.getActivePageNumber();
        assertEquals("2", activePage, "Sau khi bam Next phai o trang 2 nhung la " + activePage);
        assertTrue(puzzlePage.getRowCount() > 0, "Trang 2 phai co du lieu");
    }

    @Test
    @DisplayName("Tim kiem theo tieu de chi hien thi bai phu hop")
    void searchFiltersRowsByTitle() {
        stubPuzzleApi();
        renderRows(samplePuzzles(), 1, 1);

        puzzlePage.searchFor("Binary");

        assertEquals(List.of("Binary Search"), puzzlePage.getRowTitles());
    }

    @Test
    @DisplayName("Loc Difficulty=Easy chi hien thi bai Easy")
    void difficultyFilterRendersMatchingRows() {
        stubPuzzleApi();
        renderRows(samplePuzzles(), 1, 1);
        puzzlePage.selectDifficulty("Easy");

        assertTrue(puzzlePage.getFilterText(1).equalsIgnoreCase("Easy"),
                "Filter Difficulty phai la Easy nhung la: " + puzzlePage.getFilterText(1));
        assertEquals(List.of("Two Sum", "Valid Parentheses"), puzzlePage.getRowTitles());
        assertEquals(List.of("Easy", "Easy"), puzzlePage.getRowDifficulties());
    }

    @Test
    @DisplayName("Tim kiem khong co ket qua hien thi trang thai rong")
    void emptySearchShowsEmptyState() {
        stubPuzzleApi();
        renderRows(samplePuzzles(), 1, 1);

        puzzlePage.searchFor("khong-co-bai-nao");

        assertTrue(puzzlePage.isEmptyStateDisplayed(), "Phai hien thi .pt-empty");
        assertEquals("No puzzles found.", puzzlePage.getEmptyMessage());
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    /**
     * Nap du lieu mau bang API that cua component (khong qua network).
     */
    private void renderRows(List<Map<String, Object>> rows, int page, int totalPages) {
        Map<String, Object> pagination = new HashMap<>();
        pagination.put("page", page);
        pagination.put("totalPages", totalPages);
        pagination.put("total", rows.size());
        pagination.put("limit", 6);

        Map<String, Object> response = new HashMap<>();
        response.put("data", rows);
        response.put("pagination", pagination);

        ((JavascriptExecutor) driver)
                .executeScript("window.puzzleTable.setData(arguments[0]);", response);
        puzzlePage.waitForTableData();
    }

    /**
     * Thay {@code window.fetch} bang stub doc tham so search/difficulty/page
     * va tra ve du lieu mau, de test cac thao tac tren UI ma khong can backend.
     */
    private void stubPuzzleApi() {
        String script = """
                window.__testPuzzles = [
                  { id: 1, title: 'Two Sum', language: 'Python', difficulty: 'Easy' },
                  { id: 2, title: 'Binary Search', language: 'Javascript', difficulty: 'Medium' },
                  { id: 3, title: 'Valid Parentheses', language: 'PHP', difficulty: 'Easy' }
                ];
                window.fetch = function (url) {
                  var query = String(url);
                  var pageMatch = query.match(/[?&]page=(\\d+)/);
                  var searchMatch = query.match(/[?&]search=([^&]*)/);
                  var difficultyMatch = query.match(/[?&]difficulty=([^&]*)/);
                  var page = pageMatch ? parseInt(pageMatch[1], 10) : 1;
                  var search = searchMatch ? decodeURIComponent(searchMatch[1]).toLowerCase() : '';
                  var difficulty = difficultyMatch ? decodeURIComponent(difficultyMatch[1]) : '';
                  var data = window.__testPuzzles.filter(function (puzzle) {
                    var matchesSearch = !search || puzzle.title.toLowerCase().indexOf(search) !== -1;
                    var matchesDifficulty = !difficulty || puzzle.difficulty === difficulty;
                    return matchesSearch && matchesDifficulty;
                  });
                  return Promise.resolve({
                    json: function () {
                      return Promise.resolve({
                        data: data,
                        pagination: { page: page, totalPages: 3, total: data.length, limit: 6 }
                      });
                    }
                  });
                };
                """;
        ((JavascriptExecutor) driver).executeScript(script);
    }

    private static List<Map<String, Object>> samplePuzzles() {
        return List.of(
                Map.of("id", 1, "title", "Two Sum", "language", "Python", "difficulty", "Easy"),
                Map.of("id", 2, "title", "Binary Search", "language", "Javascript", "difficulty", "Medium")
        );
    }

    /** So sanh danh sach text khong phan biet hoa/thuong (CSS co the uppercase). */
    private static void assertTextsIgnoreCase(List<String> expected, List<String> actual) {
        assertEquals(expected.size(), actual.size(),
                "So luong text khong khop. Expected=" + expected + ", actual=" + actual);
        for (int i = 0; i < expected.size(); i++) {
            String expectedValue = expected.get(i);
            String actualValue = actual.get(i);
            assertTrue(expectedValue.equalsIgnoreCase(actualValue),
                    "Tai vi tri " + i + " mong doi '" + expectedValue + "' nhung la '" + actualValue + "'");
        }
    }
}
