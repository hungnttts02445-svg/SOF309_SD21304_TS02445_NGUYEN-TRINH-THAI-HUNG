package ui.tests;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import ui.base.BaseUiTest;
import ui.pages.LoginPage;
import ui.pages.RegisterPage;

import java.util.Map;
import java.util.Locale;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * Kiem thu giao dien va validate client-side cua trang dang ky.
 *
 * <p>Test kiem tra ca <b>du lieu khong hop le</b> (mat khau xac nhan khong khop,
 * email da ton tai) va <b>du lieu hop le</b> (form hop le duoc gui xuong service
 * va chuyen sang trang chu). Firebase/backend duoc thay bang stub
 * {@code window.register} de test khong phu thuoc dich vu ngoai.</p>
 */
public class RegisterPageTest extends BaseUiTest {

    private RegisterPage registerPage;

    @BeforeMethod(alwaysRun = true)
    public void openRegisterPage() {
        registerPage = new RegisterPage(driver).open();
    }

    @Test(groups = "smoke",
            description = "Trang dang ky hien thi day du 4 truong nhap")
    public void registerPageDisplaysForm() {
        assertTrue(registerPage.isLoaded(), "Phai o trang register.html");
        assertEquals(registerPage.getHeading().toLowerCase(Locale.ROOT), "Initialize Account".toLowerCase(Locale.ROOT),
                "Heading phai la Initialize Account nhung la: " + registerPage.getHeading());
        assertEquals(registerPage.getUsernamePlaceholder(), "Choose username");
        assertTrue(registerPage.isRegisterButtonDisplayed(), "Nut Register phai hien thi");
    }

    /**
     * Bo du lieu dang ky:
     * <ul>
     *   <li>2 bo khong hop le: mat khau xac nhan khong khop, email da ton tai.</li>
     *   <li>1 bo hop le: du lieu dung dinh dang, service gia lap tra ve thanh cong.</li>
     * </ul>
     */
    @DataProvider(name = "registrationAccounts")
    public Object[][] registrationAccounts() {
        return new Object[][]{
                {"newuser", "newuser@example.com", "Secret123!", "Different123!", false,
                        "Passwords do not match", "mat khau xac nhan khong khop"},
                {"existinguser", "taken@example.com", "Secret123!", "Secret123!", false,
                        "Email already registered", "email da duoc dang ky"},
                {"freshuser", "fresh@example.com", "Secret123!", "Secret123!", true,
                        "", "du lieu dang ky hop le"}
        };
    }

    @Test(dataProvider = "registrationAccounts", groups = "regression",
            dependsOnMethods = "registerPageDisplaysForm",
            description = "Dang ky voi nhieu bo du lieu hop le/khong hop le cho ket qua dung")
    public void registerWithAccountsFollowsExpectedOutcome(String username, String email,
                                                           String password, String confirmPassword,
                                                           boolean valid, String expectedError,
                                                           String scenario) {
        if (valid) {
            stubAuthenticatedSessionForNextPages();
        }
        stubRegisterService(valid, expectedError);

        registerPage.register(username, email, password, confirmPassword);

        if (valid) {
            wait.until(ExpectedConditions.urlContains("/frontend/pages/user/home/index.html"));
            wait.until(ExpectedConditions.titleContains("DEVCLIMB | Home"));
            assertTrue(driver.getCurrentUrl().contains("/pages/user/home/index.html"),
                    "Dang ky hop le phai chuyen sang trang chu nguoi dung");
            return;
        }

        assertEquals(registerPage.waitForErrorMessage(), expectedError,
                "Thong bao loi khong dung cho truong hop: " + scenario);
        assertTrue(registerPage.getCurrentUrl().contains("/guest/auth/register.html"),
                "Van phai o trang dang ky voi truong hop: " + scenario);

        // Mat khau khong khop bi chan ngay tai client, khong goi service.
        if ("Email already registered".equals(expectedError)) {
            assertRegisterServiceReceived(username, email, password);
        }
    }

    @Test(groups = "regression", dependsOnMethods = "registerPageDisplaysForm",
            description = "Link 'Authenticate here' quay lai trang dang nhap")
    public void loginLinkNavigatesToLoginPage() {
        LoginPage loginPage = registerPage.clickLoginLink();

        assertTrue(loginPage.isLoaded(), "Phai o trang login.html");
        assertEquals(loginPage.getHeading().toLowerCase(Locale.ROOT), "System Login".toLowerCase(Locale.ROOT),
                "Heading phai la System Login nhung la: " + loginPage.getHeading());
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    /**
     * Thay dich vu {@code register(email, password, username)} cua website bang stub.
     *
     * <p>Stub ghi lai tham so vao {@code window.__lastRegister} roi tra ve thanh
     * cong/loi theo bo du lieu, de test kiem tra ca nhanh hop le lan khong hop le
     * ma khong can Firebase/backend.</p>
     */
    private void stubRegisterService(boolean success, String errorMessage) {
        String script = """
                var success = arguments[0];
                var message = arguments[1];
                window.register = function (email, password, username) {
                  window.__lastRegister = { email: email, password: password, username: username };
                  return Promise.resolve(success ? {} : { error: message });
                };
                """;
        ((JavascriptExecutor) driver).executeScript(script, success, errorMessage);
    }

    /** Kiem tra du lieu form da duoc chuyen nguyen ven xuong lop service. */
    @SuppressWarnings("unchecked")
    private void assertRegisterServiceReceived(String expectedUsername, String expectedEmail,
                                               String expectedPassword) {
        Object captured = ((JavascriptExecutor) driver).executeScript("return window.__lastRegister;");
        assertTrue(captured instanceof Map, "Form phai goi register() voi du lieu da nhap");

        Map<String, Object> values = (Map<String, Object>) captured;
        assertEquals(values.get("username"), expectedUsername, "Username gui xuong service khong dung");
        assertEquals(values.get("email"), expectedEmail, "Email gui xuong service khong dung");
        assertEquals(values.get("password"), expectedPassword, "Mat khau gui xuong service khong dung");
    }
}
