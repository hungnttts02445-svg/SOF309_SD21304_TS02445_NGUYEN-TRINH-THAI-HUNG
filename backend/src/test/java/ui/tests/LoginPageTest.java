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
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * Kiem thu giao dien va hanh vi client-side cua trang dang nhap.
 *
 * <p>Website can Firebase + backend de dang nhap that. De test duoc ca
 * <b>du lieu hop le</b> va <b>du lieu khong hop le</b> ma khong phu thuoc dich vu
 * ngoai, test thay ham {@code window.login} (lop service that) bang mot stub
 * ngay trong trinh duyet. Form, validate va dieu huong van la ma that cua trang;
 * chi ket qua goi Firebase/backend duoc gia lap.</p>
 *
 * <p>Du lieu hop le: stub tra ve thanh cong, trang phai chuyen sang
 * {@code /frontend/pages/user/home/index.html}. Du lieu khong hop le: stub tra ve
 * loi, trang phai hien dung thong bao va o lai trang dang nhap.</p>
 */
public class LoginPageTest extends BaseUiTest {

    private LoginPage loginPage;

    @BeforeMethod(alwaysRun = true)
    public void openLoginPage() {
        loginPage = new LoginPage(driver).open();
    }

    @Test(groups = "smoke",
            description = "Trang dang nhap hien thi day du form va nut OAuth")
    public void loginPageDisplaysForm() {
        assertTrue(loginPage.isLoaded(), "Phai o trang login.html");
        assertEquals(loginPage.getHeading().toLowerCase(Locale.ROOT), "System Login".toLowerCase(Locale.ROOT),
                "Heading phai la System Login nhung la: " + loginPage.getHeading());
        assertEquals(loginPage.getEmailPlaceholder(), "Enter email");
        assertEquals(loginPage.getPasswordPlaceholder(), "Enter password");
        assertTrue(loginPage.isLoginButtonDisplayed(), "Nut Authenticate phai hien thi");
        assertTrue(loginPage.isGoogleButtonDisplayed(), "Nut Google phai hien thi");
        assertTrue(loginPage.isGithubButtonDisplayed(), "Nut GitHub phai hien thi");
    }

    @Test(groups = "smoke", dependsOnMethods = "loginPageDisplaysForm",
            description = "Gui form rong hien thi thong bao loi, khong chuyen trang")
    public void submittingEmptyFormShowsError() {
        loginPage.submit();

        String message = loginPage.waitForErrorMessage();
        assertFalse(message.isBlank(), "Vung #loginError phai co noi dung");
        assertTrue(loginPage.getCurrentUrl().contains("/guest/auth/login.html"),
                "Van phai o trang dang nhap khi dang nhap that bai");
    }

    /**
     * Bo du lieu dang nhap: 3 tai khoan khong hop le (khong ton tai, bi khoa,
     * sai mat khau) va 1 tai khoan hop le. Moi bo du lieu duoc chay tren cung
     * mot kich ban de tranh lap code.
     */
    @DataProvider(name = "loginAccounts")
    public Object[][] loginAccounts() {
        return new Object[][]{
                {"ghost@devclimb.test", "WrongPass1!", false,
                        "Wrong email or password", "tai khoan khong ton tai"},
                {"locked@devclimb.test", "WrongPass2!", false,
                        "Wrong email or password", "tai khoan bi khoa"},
                {"admin@devclimb.test", "WrongPass3!", false,
                        "Wrong email or password", "sai mat khau"},
                {"member@devclimb.test", "Secret123!", true,
                        "", "tai khoan hop le"}
        };
    }

    @Test(dataProvider = "loginAccounts", groups = "regression",
            dependsOnMethods = "loginPageDisplaysForm",
            description = "Dang nhap voi nhieu bo du lieu hop le/khong hop le cho ket qua dung")
    public void loginWithAccountsFollowsExpectedOutcome(String email, String password,
                                                        boolean valid, String expectedError,
                                                        String scenario) {
        if (valid) {
            stubAuthenticatedSessionForNextPages();
        }
        stubLoginService(valid, expectedError);

        loginPage.login(email, password);

        if (valid) {
            wait.until(ExpectedConditions.urlContains("/frontend/pages/user/home/index.html"));
            wait.until(ExpectedConditions.titleContains("DEVCLIMB | Home"));
            assertTrue(driver.getCurrentUrl().contains("/pages/user/home/index.html"),
                    "Dang nhap hop le phai chuyen sang trang chu nguoi dung");
            return;
        }

        assertEquals(loginPage.waitForErrorMessage(), expectedError,
                "Thong bao loi khong dung cho truong hop: " + scenario);
        assertTrue(loginPage.getCurrentUrl().contains("/guest/auth/login.html"),
                "Phai o lai trang dang nhap voi truong hop: " + scenario);
        assertLoginServiceReceived(email, password);
    }

    @Test(groups = "regression", dependsOnMethods = "loginPageDisplaysForm",
            description = "Link 'Initialize one' chuyen sang trang dang ky")
    public void registerLinkNavigatesToRegisterPage() {
        RegisterPage registerPage = loginPage.clickRegisterLink();

        assertTrue(registerPage.isLoaded(), "Phai o trang register.html");
        assertEquals(registerPage.getHeading().toLowerCase(Locale.ROOT), "Initialize Account".toLowerCase(Locale.ROOT),
                "Heading phai la Initialize Account nhung la: " + registerPage.getHeading());
    }

    @Test(groups = "regression", dependsOnMethods = "loginPageDisplaysForm",
            description = "Link 'Recover access' chuyen sang trang quen mat khau")
    public void forgotPasswordLinkNavigatesToForgotPasswordPage() {
        loginPage.clickForgotPassword();

        assertTrue(loginPage.getCurrentUrl().contains("/guest/auth/forgot-password.html"),
                "URL phai la forgot-password.html nhung la: " + loginPage.getCurrentUrl());
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    /**
     * Thay dich vu {@code login(email, password)} cua website bang stub.
     *
     * <p>Stub ghi lai tham so nhan duoc vao {@code window.__lastLogin} de test
     * kiem chung form da gui dung du lieu, sau do tra ve thanh cong hoac loi
     * theo bo du lieu. Nho vay khong can Firebase/backend that.</p>
     */
    private void stubLoginService(boolean success, String errorMessage) {
        String script = """
                var success = arguments[0];
                var message = arguments[1];
                window.login = function (email, password) {
                  window.__lastLogin = { email: email, password: password };
                  return Promise.resolve(success ? {} : { error: message });
                };
                """;
        ((JavascriptExecutor) driver).executeScript(script, success, errorMessage);
    }

    /** Kiem tra du lieu form da duoc chuyen nguyen ven xuong lop service. */
    @SuppressWarnings("unchecked")
    private void assertLoginServiceReceived(String expectedEmail, String expectedPassword) {
        Object captured = ((JavascriptExecutor) driver).executeScript("return window.__lastLogin;");
        assertTrue(captured instanceof Map, "Form phai goi login() voi du lieu da nhap");

        Map<String, Object> values = (Map<String, Object>) captured;
        assertEquals(values.get("email"), expectedEmail, "Email gui xuong service khong dung");
        assertEquals(values.get("password"), expectedPassword, "Mat khau gui xuong service khong dung");
    }
}
