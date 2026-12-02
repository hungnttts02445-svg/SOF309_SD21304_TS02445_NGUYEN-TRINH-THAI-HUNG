package ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.ElementNotInteractableException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Lớp cha cho toàn bộ Page Object của DevClimb.
 *
 * <p>Chứa các thao tác dùng chung: mở URL, chờ element, click, nhập liệu,
 * lấy text và kiểm tra trạng thái hiển thị. Nhờ vậy các Page Object con
 * chỉ cần khai báo locator và nghiệp vụ đặc thù của từng trang.</p>
 *
 * <p>Frontend mặc định chạy bằng Live Server tại {@code http://localhost:5500}.
 * Có thể đổi bằng system property {@code -Dbase.url=http://127.0.0.1:5500}.</p>
 */
public abstract class BasePage {

    private static final String DEFAULT_BASE_URL = "http://localhost:5500";
    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(10);

    protected final WebDriver driver;
    protected final WebDriverWait wait;

    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, DEFAULT_TIMEOUT);
    }

    /** Địa chỉ gốc của frontend, cho phép override khi chạy CI/local khác cổng. */
    protected String baseUrl() {
        return System.getProperty("base.url", DEFAULT_BASE_URL);
    }

    /** Mở một đường dẫn tương đối, ví dụ {@code /frontend/pages/guest/auth/login.html}. */
    public void open(String path) {
        driver.get(baseUrl() + path);
    }

    protected WebElement visible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    protected WebElement clickable(By locator) {
        return wait.until(ExpectedConditions.elementToBeClickable(locator));
    }

    /**
     * Cuộn element vào giữa viewport rồi bấm.
     *
     * <p>Với trang dài (auth page + footer), link có thể nằm sát mép dưới màn hình
     * khiến Chrome báo {@code ElementClickInterceptedException}. Cuộn vào giữa
     * trước khi bấm giúp thao tác ổn định; nếu vẫn bị chặn (element nằm ngoài
     * vùng nhìn thấy), dùng JS click làm phương án dự phòng.</p>
     */
    protected void click(By locator) {
        WebElement element = clickable(locator);
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block:'center', inline:'center'});", element);
        try {
            element.click();
        } catch (ElementNotInteractableException e) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", element);
        }
    }

    protected void type(By locator, String text) {
        WebElement element = visible(locator);
        element.clear();
        element.sendKeys(text);
    }

    protected String textOf(By locator) {
        return visible(locator).getText().trim();
    }

    protected List<WebElement> all(By locator) {
        return driver.findElements(locator);
    }

    /**
     * Lấy text của mọi element khớp locator.
     *
     * <p>Một số khối có animation fade-in (opacity 0 → 1) nên Chrome có thể trả
     * về {@code getText()} rỗng dù DOM đã có nội dung. Khi đó đọc thêm
     * {@code textContent} để tránh flaky.</p>
     */
    protected List<String> textsOf(By locator) {
        List<String> values = new ArrayList<>();
        for (WebElement element : all(locator)) {
            String text = element.getText().trim();
            if (text.isEmpty()) {
                Object content = ((JavascriptExecutor) driver)
                        .executeScript("return arguments[0].textContent;", element);
                text = content == null ? "" : content.toString().trim();
            }
            values.add(text);
        }
        return values;
    }

    /** Kiểm tra ngay lập tức, không chờ — phù hợp cho {@code isLoaded()}. */
    protected boolean isVisibleNow(By locator) {
        List<WebElement> elements = driver.findElements(locator);
        return !elements.isEmpty() && elements.get(0).isDisplayed();
    }

    protected void waitForUrlContains(String fragment) {
        wait.until(ExpectedConditions.urlContains(fragment));
    }

    /**
     * Chờ một element cũ bị DOM thay thế (stale).
     * Dùng sau thao tác tìm kiếm/lọc để biết bảng đã render lại dữ liệu mới.
     */
    protected void waitForStaleness(WebElement oldElement) {
        if (oldElement != null) {
            wait.until(ExpectedConditions.stalenessOf(oldElement));
        }
    }

    public String getCurrentUrl() {
        return driver.getCurrentUrl();
    }

    /**
     * Tạo literal XPath an toàn cho chuỗi có thể chứa dấu nháy đơn/kép.
     * Ví dụ: {@code Two Sum} -> {@code 'Two Sum'}.
     */
    protected static String xpathLiteral(String value) {
        if (!value.contains("'")) {
            return "'" + value + "'";
        }
        if (!value.contains("\"")) {
            return "\"" + value + "\"";
        }
        return "concat('" + value.replace("'", "',\"'\",'") + "')";
    }
}
