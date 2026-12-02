package ui.base;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * Lớp nền cho mọi Selenium Test JUnit 5.
 *
 * <p>Vòng đời trình duyệt:</p>
 * <ul>
 *   <li>{@code @BeforeEach}: mở Chrome mới, tạo {@link WebDriverWait} 10 giây.</li>
 *   <li>{@code @AfterEach}: luôn {@code driver.quit()} kể cả test fail.</li>
 * </ul>
 *
 * <p>Không dùng {@code Thread.sleep()}; mọi chờ đợi đi qua {@link WebDriverWait}.
 * Test con thao tác trang qua Page Object trong {@code ui.pages}.</p>
 */
@ExtendWith(FrontendServerExtension.class)
public abstract class BaseUiTest {

    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(10);

    protected WebDriver driver;
    protected WebDriverWait wait;

    @BeforeEach
    void setUp() {
        driver = DriverFactory.createChromeDriver();
        wait = new WebDriverWait(driver, DEFAULT_TIMEOUT);
    }

    @AfterEach
    void tearDown() {
        if (driver != null) {
            try {
                driver.quit();
            } finally {
                driver = null;
            }
        }
    }
}
