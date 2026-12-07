package ui.base;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.BeforeSuite;

import java.time.Duration;
import java.util.Map;

/**
 * Lop nen cho moi Selenium Test TestNG.
 *
 * <p>Vong doi:</p>
 * <ul>
 *   <li>{@code @BeforeSuite}: khoi dong static server cho {@code frontend/} mot lan.</li>
 *   <li>{@code @BeforeMethod}: mo Chrome moi, tao {@link WebDriverWait} 10 giay.</li>
 *   <li>{@code @AfterMethod}: luon {@code driver.quit()} ke ca test fail.</li>
 * </ul>
 *
 * <p>Khong dung {@code Thread.sleep()}; moi cho doi di qua {@link WebDriverWait}.
 * Test con thao tac trang qua Page Object trong {@code ui.pages}.</p>
 */
public abstract class BaseUiTest {

    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(10);

    protected WebDriver driver;
    protected WebDriverWait wait;

    /** Chi khoi dong static server mot lan truoc khi ca suite chay. */
    @BeforeSuite(alwaysRun = true)
    public void startFrontendServer() {
        FrontendServer.ensureStarted();
    }

    @BeforeMethod(alwaysRun = true)
    public void setUp() {
        driver = DriverFactory.createChromeDriver();
        wait = new WebDriverWait(driver, DEFAULT_TIMEOUT);
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown() {
        if (driver != null) {
            try {
                driver.quit();
            } finally {
                driver = null;
            }
        }
    }

    /** Listener can driver de chup anh man hinh khi test fail. */
    public WebDriver getDriver() {
        return driver;
    }

    /**
     * Gia lap session da dang nhap cho cac trang {@code user/*} duoc mo tiep theo.
     *
     * <p>Khi test luong dang nhap/dang ky <b>thanh cong</b>, website chuyen sang
     * trang chu nguoi dung. Trang nay goi {@code getMe()}/{@code checkAuth()} de
     * kiem tra session; vi khong co backend that nen no se redirect nguoc ve
     * trang dang nhap. Helper nay chen mot script vao moi document moi de thay
     * hai ham do bang session gia, nho vay test kiem tra duoc ca buoc chuyen
     * trang ma khong can backend.</p>
     *
     * <p>Script chi tac dong trong pham vi test (CDP), khong sua source website.</p>
     */
    protected void stubAuthenticatedSessionForNextPages() {
        String script = """
                (function () {
                  function mockSession() {
                    return Promise.resolve({
                      username: 'selenium',
                      email: 'selenium@devclimb.test',
                      userIsadmin: false
                    });
                  }
                  function defineMock(name, value) {
                    try {
                      Object.defineProperty(window, name, {
                        configurable: false,
                        get: function () { return value; },
                        set: function () { /* bo qua viec gan lai tu script cua trang */ }
                      });
                    } catch (e) { /* trinh duyet cu khong ho tro: bo qua */ }
                  }
                  defineMock('getMe', mockSession);
                  defineMock('checkAuth', mockSession);
                  defineMock('redirectIfAuthenticated', function () { return Promise.resolve(); });
                })();
                """;
        ((ChromeDriver) driver).executeCdpCommand(
                "Page.addScriptToEvaluateOnNewDocument", Map.of("source", script));
    }
}
