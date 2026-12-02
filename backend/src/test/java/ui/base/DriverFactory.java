package ui.base;

import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Khởi tạo ChromeDriver cho Selenium 4.
 *
 * <p>Selenium 4.6+ có Selenium Manager tự tải ChromeDriver đúng phiên bản Chrome,
 * nên không cần cài chromedriver thủ công. Nếu máy đã có driver riêng, truyền:</p>
 *
 * <pre>
 *   mvn test -Dwebdriver.chrome.driver="C:\path\to\chromedriver.exe"
 * </pre>
 *
 * <p>Các system property hỗ trợ:</p>
 * <ul>
 *   <li>{@code -Dheadless=true} — chạy Chrome ẩn (CI/GitHub Actions).</li>
 *   <li>{@code -Dchrome.binary="C:\...\chrome.exe"} — chỉ định Chrome khác.</li>
 *   <li>{@code -Dblock.thirdparty=false} — cho phép tải CDN thật thay vì chặn.</li>
 * </ul>
 */
public final class DriverFactory {

    private static final Duration PAGE_LOAD_TIMEOUT = Duration.ofSeconds(30);
    private static final Duration SCRIPT_TIMEOUT = Duration.ofSeconds(30);

    private static final List<String> BLOCKED_URLS = List.of(
            "*://*.gstatic.com/*",
            "*://*.googleapis.com/*",
            "*://unpkg.com/*",
            "*://*.unpkg.com/*"
    );

    private DriverFactory() {
    }

    public static WebDriver createChromeDriver() {
        String configuredDriver = System.getProperty("webdriver.chrome.driver");
        if (configuredDriver != null && !configuredDriver.isBlank()) {
            System.setProperty("webdriver.chrome.driver", configuredDriver);
        }

        ChromeOptions options = new ChromeOptions();

        String chromeBinary = System.getProperty("chrome.binary");
        if (chromeBinary != null && !chromeBinary.isBlank()) {
            options.setBinary(chromeBinary);
        }

        if (isHeadless()) {
            options.addArguments("--headless=new");
        }

        options.addArguments(
                "--window-size=1440,900",
                "--disable-gpu",
                "--no-sandbox",
                "--disable-dev-shm-usage",
                "--remote-allow-origins=*",
                "--lang=en-US"
        );
        options.setPageLoadStrategy(PageLoadStrategy.NORMAL);

        WebDriver driver = new ChromeDriver(options);
        // Không dùng implicit wait; toàn bộ đồng bộ xử lý bằng WebDriverWait ở BasePage/BaseUiTest.
        driver.manage().timeouts().pageLoadTimeout(PAGE_LOAD_TIMEOUT);
        driver.manage().timeouts().scriptTimeout(SCRIPT_TIMEOUT);
        blockThirdPartyResources(driver);
        return driver;
    }

    /**
     * Chặn các CDN bên ngoài (Firebase SDK, GSAP, Google Fonts) để test UI
     * chạy offline và ổn định.
     *
     * <p>Trang DevClimb nạp Firebase/GSAP từ Internet trước khi phát sự kiện
     * {@code deps-ready}. Nếu mạng chậm, bảng puzzle có thể chưa được khởi tạo
     * trong thời gian chờ của test. Chặn các URL này khiến request thất bại
     * ngay lập tức, nhờ đó {@code deps-ready} bắn nhanh và DOM ổn định.</p>
     *
     * <p>Có thể tắt bằng {@code -Dblock.thirdparty=false} khi cần kiểm tra
     * hành vi với CDN thật.</p>
     */
    private static void blockThirdPartyResources(WebDriver driver) {
        if (!Boolean.parseBoolean(System.getProperty("block.thirdparty", "true"))) {
            return;
        }
        if (!(driver instanceof ChromeDriver chromeDriver)) {
            return;
        }

        chromeDriver.executeCdpCommand("Network.enable", Map.of());
        chromeDriver.executeCdpCommand("Network.setBlockedURLs", Map.of("urls", BLOCKED_URLS));
    }

    private static boolean isHeadless() {
        return Boolean.parseBoolean(System.getProperty("headless", "false"))
                || "true".equalsIgnoreCase(System.getenv("CI"));
    }
}
