package ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.ArrayList;
import java.util.List;

/**
 * Page Object cho trang danh sách bài tập (Puzzles).
 *
 * <p>Website DevClimb không có chức năng "Product" nên dùng PuzzlePage thay cho
 * ProductPage. Trang khách và trang người dùng dùng chung component
 * {@code frontend/components/puzzle-table.js} và cùng cấu trúc DOM, chỉ khác URL.</p>
 *
 * <p>Locator được lấy từ HTML/JS thực tế:
 * {@code frontend/pages/guest/puzzle/index.html},
 * {@code frontend/pages/user/puzzle/index.html} và
 * {@code frontend/components/puzzle-table.js}.</p>
 */
public final class PuzzlePage extends BasePage {

    public static final String GUEST_URL = "/frontend/pages/guest/puzzle/index.html";
    public static final String USER_URL = "/frontend/pages/user/puzzle/index.html";

    private static final By PAGE_HEADING = By.cssSelector(".page-title");
    private static final By TABLE_CONTAINER = By.id("puzzle-table");
    private static final By SEARCH_INPUT = By.id("pt-input-puzzle-table");
    private static final By FILTER_TOGGLES = By.cssSelector("#puzzle-table .pt-filter-row .dropdown-toggle");
    private static final By COLUMN_HEADERS = By.cssSelector("#puzzle-table .pt-table-header span");
    private static final By LIST_ITEMS = By.cssSelector("#pt-list-puzzle-table > *");
    private static final By ROWS = By.cssSelector("#pt-list-puzzle-table .pt-row");
    private static final By ROW_TITLES = By.cssSelector("#pt-list-puzzle-table .pt-row-title");
    private static final By EMPTY_STATE = By.cssSelector("#pt-list-puzzle-table .pt-empty");
    private static final By PAGE_LINKS = By.cssSelector("#pt-pagination-puzzle-table .pt-page");
    private static final By ACTIVE_PAGE = By.cssSelector("#pt-pagination-puzzle-table .pt-page.pt-active");
    private static final By ROW_LANGUAGES = By.cssSelector("#pt-list-puzzle-table .pt-row > span:nth-child(3)");
    private static final By ROW_DIFFICULTIES = By.cssSelector("#pt-list-puzzle-table .pt-row > span:nth-child(4)");
    private static final By ROW_LINKS = By.cssSelector("#pt-list-puzzle-table > a");

    /** Tiền tố XPath cho dropdown lọc thứ {@code n} trong {@code .pt-filter-row}. */
    private static final String FILTER_DROPDOWN_XPATH =
            "(//div[contains(@class,'pt-filter-row')]/div[contains(@class,'dropdown')])[";

    public PuzzlePage(WebDriver driver) {
        super(driver);
    }

    /** Mở danh sách bài tập dành cho khách. */
    public PuzzlePage open() {
        return openGuest();
    }

    public PuzzlePage openGuest() {
        open(GUEST_URL);
        return waitForLoaded();
    }

    public PuzzlePage openUser() {
        open(USER_URL);
        return waitForLoaded();
    }

    public PuzzlePage waitForLoaded() {
        visible(PAGE_HEADING);
        visible(TABLE_CONTAINER);
        visible(SEARCH_INPUT);
        return this;
    }

    public boolean isLoaded() {
        return isVisibleNow(PAGE_HEADING)
                && isVisibleNow(TABLE_CONTAINER)
                && getCurrentUrl().contains("/puzzle/index.html");
    }

    public String getHeading() {
        return textOf(PAGE_HEADING);
    }

    public String getSearchPlaceholder() {
        return visible(SEARCH_INPUT).getAttribute("placeholder");
    }

    public boolean isSearchBoxDisplayed() {
        return isVisibleNow(SEARCH_INPUT);
    }

    public int getFilterCount() {
        return all(FILTER_TOGGLES).size();
    }

    public String getFilterText(int index) {
        List<String> labels = textsOf(FILTER_TOGGLES);
        return index >= 1 && index <= labels.size() ? labels.get(index - 1) : "";
    }

    /** Nhập từ khoá và nhấn Enter, sau đó chờ bảng render lại. */
    public PuzzlePage searchFor(String keyword) {
        WebElement oldItem = firstListItemOrNull();
        WebElement input = visible(SEARCH_INPUT);
        input.clear();
        input.sendKeys(keyword);
        input.sendKeys(Keys.ENTER);
        waitForStaleness(oldItem);
        return waitForTableData();
    }

    /** Bấm nút kính lúp cạnh ô tìm kiếm. */
    public PuzzlePage clickSearchButton() {
        WebElement oldItem = firstListItemOrNull();
        click(By.cssSelector("#puzzle-table .pt-search-box button"));
        waitForStaleness(oldItem);
        return waitForTableData();
    }

    public PuzzlePage clearSearch() {
        return searchFor("");
    }

    /**
     * Chọn một option trong dropdown lọc.
     *
     * @param index  1 = Difficulty, 2 = Language (thứ tự trong {@code pt-filter-row})
     * @param option "Easy", "Medium", "Hard", "Python", "Javascript", "PHP" hoặc "None"
     */
    public PuzzlePage selectFilter(int index, String option) {
        WebElement oldItem = firstListItemOrNull();
        openFilterMenu(index);
        click(filterOption(index, option));
        waitForStaleness(oldItem);
        return waitForTableData();
    }

    public PuzzlePage selectDifficulty(String difficulty) {
        return selectFilter(1, difficulty);
    }

    public PuzzlePage selectLanguage(String language) {
        return selectFilter(2, language);
    }

    /** Chờ tới khi bảng có ít nhất một dòng dữ liệu hoặc hiện trạng thái rỗng. */
    public PuzzlePage waitForTableData() {
        wait.until(d -> !d.findElements(ROWS).isEmpty()
                || !d.findElements(EMPTY_STATE).isEmpty());
        return this;
    }

    public int getRowCount() {
        return all(ROWS).size();
    }

    public List<String> getRowTitles() {
        return textsOf(ROW_TITLES);
    }

    public List<String> getColumnHeaders() {
        return textsOf(COLUMN_HEADERS);
    }

    public boolean isEmptyStateDisplayed() {
        return isVisibleNow(EMPTY_STATE);
    }

    public String getEmptyMessage() {
        return textOf(EMPTY_STATE);
    }

    public String getActivePageNumber() {
        return textOf(ACTIVE_PAGE);
    }

    public List<String> getPageLinkLabels() {
        return textsOf(PAGE_LINKS);
    }

    /** Bấm một link phân trang theo nhãn: First, Prev, Next, Last hoặc số trang. */
    public PuzzlePage clickPage(String label) {
        WebElement oldItem = firstListItemOrNull();
        By pageLink = By.xpath(
                "//div[@id='pt-pagination-puzzle-table']//a[contains(@class,'pt-page')"
                        + " and normalize-space()=" + xpathLiteral(label) + "]");
        click(pageLink);
        waitForStaleness(oldItem);
        return waitForTableData();
    }

    public PuzzlePage clickFirstPage() {
        return clickPage("First");
    }

    public PuzzlePage clickPreviousPage() {
        return clickPage("Prev");
    }

    public PuzzlePage clickNextPage() {
        return clickPage("Next");
    }

    public PuzzlePage clickLastPage() {
        return clickPage("Last");
    }

    /** Mo dropdown loc theo thu tu: 1 = Difficulty, 2 = Language. */
    public PuzzlePage openFilterMenu(int index) {
        List<WebElement> toggles = all(FILTER_TOGGLES);
        if (index < 1 || index > toggles.size()) {
            throw new IllegalArgumentException("Khong co dropdown loc thu " + index);
        }
        toggles.get(index - 1).click();
        wait.until(d -> {
            List<WebElement> menus = d.findElements(filterMenu(index));
            return !menus.isEmpty() && menus.get(0).isDisplayed();
        });
        return this;
    }

    public boolean isFilterMenuOpen(int index) {
        List<WebElement> menus = all(filterMenu(index));
        return !menus.isEmpty() && menus.get(0).isDisplayed();
    }

    /** Danh sach lua chon hien co cua dropdown: None + cac option cua trang. */
    public List<String> getFilterOptions(int index) {
        return textsOf(filterOptions(index));
    }

    public List<String> getRowLanguages() {
        return textsOf(ROW_LANGUAGES);
    }

    public List<String> getRowDifficulties() {
        return textsOf(ROW_DIFFICULTIES);
    }

    /** Href cua tung dong bai tap (moi dong duoc boc trong the <a>). */
    public List<String> getRowLinks() {
        List<String> hrefs = new ArrayList<>();
        for (WebElement link : all(ROW_LINKS)) {
            hrefs.add(link.getAttribute("href"));
        }
        return hrefs;
    }

    private static By filterMenu(int index) {
        return By.xpath(FILTER_DROPDOWN_XPATH + index + "]//*[contains(@class,'dropdown-menu')]");
    }

    private static By filterOptions(int index) {
        return By.xpath(FILTER_DROPDOWN_XPATH + index + "]//a[contains(@class,'dropdown-item')]");
    }

    private static By filterOption(int index, String option) {
        return By.xpath(FILTER_DROPDOWN_XPATH + index
                + "]//a[contains(@class,'dropdown-item') and normalize-space()="
                + xpathLiteral(option) + "]");
    }

    private WebElement firstListItemOrNull() {
        List<WebElement> items = all(LIST_ITEMS);
        return items.isEmpty() ? null : items.get(0);
    }
}
