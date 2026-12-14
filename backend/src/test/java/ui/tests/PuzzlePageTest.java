package ui.tests;

import org.openqa.selenium.JavascriptExecutor;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import ui.base.BaseUiTest;
import ui.pages.PuzzlePage;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * Kiem thu trang danh sach bai tap (Puzzles).
 *
 * <p>Phan cau truc (search, filter, header) chay tren DOM that cua trang.
 * Phan du lieu duoc nap bang chinh API {@code window.puzzleTable.setData(...)}
 * cua component, va {@code window.fetch} duoc thay bang stub tra ve du lieu mau.
 * Nho vay test kiem tra duoc render dong, tim kiem, loc va phan trang ma khong
 * phu thuoc backend/MySQL dang chay hay khong.</p>
 */
public class PuzzlePageTest extends BaseUiTest {

    private PuzzlePage puzzlePage;

    @BeforeMethod(alwaysRun = true)
    public void openPuzzlePage() {
        puzzlePage = new PuzzlePage(driver).open();
    }

    @Test(groups = "smoke",
            description = "Trang Puzzles hien thi dung cau truc bang va bo loc")
    public void puzzlePageDisplaysTableStructure() {
        assertTrue(puzzlePage.isLoaded(), "Phai o trang puzzle/index.html");
        assertEquals(puzzlePage.getHeading().toLowerCase(Locale.ROOT), "Puzzles".toLowerCase(Locale.ROOT),
                "Heading phai la Puzzles nhung la: " + puzzlePage.getHeading());
        assertEquals(puzzlePage.getSearchPlaceholder(), "Search puzzles...");
        assertTrue(puzzlePage.isSearchBoxDisplayed());
        assertTextsIgnoreCase(List.of("#", "Title", "Language", "Difficulty"),
                puzzlePage.getColumnHeaders());
        assertEquals(puzzlePage.getFilterCount(), 2);
        assertEquals(puzzlePage.getFilterText(1).toLowerCase(Locale.ROOT), "Difficulty".toLowerCase(Locale.ROOT),
                "Filter 1 phai la Difficulty nhung la: " + puzzlePage.getFilterText(1));
        assertEquals(puzzlePage.getFilterText(2).toLowerCase(Locale.ROOT), "Language".toLowerCase(Locale.ROOT),
                "Filter 2 phai la Language nhung la: " + puzzlePage.getFilterText(2));
    }

    @Test(groups = "regression", dependsOnMethods = "puzzlePageDisplaysTableStructure",
            description = "Dropdown Difficulty co du cac lua chon Easy/Medium/Hard")
    public void difficultyFilterShowsExpectedOptions() {
        puzzlePage.openFilterMenu(1);

        assertTrue(puzzlePage.isFilterMenuOpen(1), "Menu Difficulty phai mo");
        assertTextsIgnoreCase(List.of("None", "Easy", "Medium", "Hard"),
                puzzlePage.getFilterOptions(1));
    }

    @Test(groups = "regression", dependsOnMethods = "puzzlePageDisplaysTableStructure",
            description = "Dropdown Language co du cac lua chon Python/Javascript/PHP")
    public void languageFilterShowsExpectedOptions() {
        puzzlePage.openFilterMenu(2);

        assertTrue(puzzlePage.isFilterMenuOpen(2), "Menu Language phai mo");
        assertTextsIgnoreCase(List.of("None", "Python", "Javascript", "PHP"),
                puzzlePage.getFilterOptions(2));
    }

    @Test(groups = "smoke", dependsOnMethods = "puzzlePageDisplaysTableStructure",
            description = "Bang render dong du lieu va link toi trang giai bai")
    public void tableRendersRowsAndLinks() {
        renderRows(samplePuzzles(), 1, 1);

        assertEquals(puzzlePage.getRowCount(), 2);
        assertEquals(puzzlePage.getRowTitles(), List.of("Two Sum", "Binary Search"));
        assertEquals(puzzlePage.getRowLanguages(), List.of("Python", "Javascript"));
        assertEquals(puzzlePage.getRowDifficulties(), List.of("Easy", "Medium"));
        assertTrue(puzzlePage.getRowLinks().get(0).endsWith("solve/index.html?id=1"),
                "Dong dau phai link toi solve?id=1 nhung la: " + puzzlePage.getRowLinks().get(0));
    }

    @Test(groups = "regression", dependsOnMethods = "tableRendersRowsAndLinks",
            description = "Phan trang hien thi dung so trang va trang hien tai")
    public void paginationReflectsCurrentPage() {
        renderRows(samplePuzzles(), 2, 3);

        assertTextsIgnoreCase(List.of("First", "Prev", "1", "2", "3", "Next", "Last"),
                puzzlePage.getPageLinkLabels());
        assertEquals(puzzlePage.getActivePageNumber(), "2");
    }

    @Test(groups = "regression", dependsOnMethods = "paginationReflectsCurrentPage",
            description = "Bam Next chuyen sang trang 2 va render lai du lieu")
    public void nextPageUpdatesActivePage() {
        stubPuzzleApi();
        renderRows(samplePuzzles(), 1, 3);
        assertEquals(puzzlePage.getActivePageNumber(), "1");

        puzzlePage.clickNextPage();

        String activePage = puzzlePage.getActivePageNumber();
        assertEquals(activePage, "2", "Sau khi bam Next phai o trang 2 nhung la " + activePage);
        assertTrue(puzzlePage.getRowCount() > 0, "Trang 2 phai co du lieu");
    }

    @Test(groups = "regression", dependsOnMethods = "tableRendersRowsAndLinks",
            description = "Tim kiem theo tieu de chi hien thi bai phu hop")
    public void searchFiltersRowsByTitle() {
        stubPuzzleApi();
        renderRows(samplePuzzles(), 1, 1);

        puzzlePage.searchFor("Binary");

        assertEquals(puzzlePage.getRowTitles(), List.of("Binary Search"));
    }

    @Test(groups = "regression", dependsOnMethods = "tableRendersRowsAndLinks",
            description = "Loc Difficulty=Easy chi hien thi bai Easy")
    public void difficultyFilterRendersMatchingRows() {
        stubPuzzleApi();
        renderRows(samplePuzzles(), 1, 1);
        puzzlePage.selectDifficulty("Easy");

        assertEquals(puzzlePage.getFilterText(1).toLowerCase(Locale.ROOT), "Easy".toLowerCase(Locale.ROOT),
                "Filter Difficulty phai la Easy nhung la: " + puzzlePage.getFilterText(1));
        assertEquals(puzzlePage.getRowTitles(), List.of("Two Sum", "Valid Parentheses"));
        assertEquals(puzzlePage.getRowDifficulties(), List.of("Easy", "Easy"));
    }

    @Test(groups = "regression", dependsOnMethods = "searchFiltersRowsByTitle",
            description = "Tim kiem khong co ket qua hien thi trang thai rong")
    public void emptySearchShowsEmptyState() {
        stubPuzzleApi();
        renderRows(samplePuzzles(), 1, 1);

        puzzlePage.searchFor("khong-co-bai-nao");

        assertTrue(puzzlePage.isEmptyStateDisplayed(), "Phai hien thi .pt-empty");
        assertEquals(puzzlePage.getEmptyMessage(), "No puzzles found.");
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    /** Nap du lieu mau bang API that cua component (khong qua network). */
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
        assertEquals(actual.size(), expected.size(),
                "So luong text khong khop. Expected=" + expected + ", actual=" + actual);
        for (int i = 0; i < expected.size(); i++) {
            String expectedValue = expected.get(i);
            String actualValue = actual.get(i);
            assertTrue(expectedValue.equalsIgnoreCase(actualValue),
                    "Tai vi tri " + i + " mong doi '" + expectedValue + "' nhung la '" + actualValue + "'");
        }
    }
}
