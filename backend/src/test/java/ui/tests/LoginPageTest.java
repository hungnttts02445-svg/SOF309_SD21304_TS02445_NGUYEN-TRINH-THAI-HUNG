package ui.tests;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ui.base.BaseUiTest;
import ui.pages.LoginPage;
import ui.pages.RegisterPage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Kiem thu giao dien va cac hanh vi client-side cua trang dang nhap.
 *
 * <p>Cac test nay khong can tai khoan that: chi kiem tra form, link dieu huong
 * va vung thong bao loi. Viec dang nhap thanh cong can Firebase + backend nen
 * khong dua vao bo test UI tu dong.</p>
 */
class LoginPageTest extends BaseUiTest {

    private LoginPage loginPage;

    @BeforeEach
    void openLoginPage() {
        loginPage = new LoginPage(driver).open();
    }

    @Test
    @DisplayName("Trang dang nhap hien thi day du form va nut OAuth")
    void loginPageDisplaysForm() {
        assertTrue(loginPage.isLoaded(), "Phai o trang login.html");
        assertTrue(loginPage.getHeading().equalsIgnoreCase("System Login"),
                "Heading phai la System Login nhung la: " + loginPage.getHeading());
        assertEquals("Enter email", loginPage.getEmailPlaceholder());
        assertEquals("Enter password", loginPage.getPasswordPlaceholder());
        assertTrue(loginPage.isLoginButtonDisplayed(), "Nut Authenticate phai hien thi");
        assertTrue(loginPage.isGoogleButtonDisplayed(), "Nut Google phai hien thi");
        assertTrue(loginPage.isGithubButtonDisplayed(), "Nut GitHub phai hien thi");
    }

    @Test
    @DisplayName("Gui form rong hien thi thong bao loi, khong chuyen trang")
    void submittingEmptyFormShowsError() {
        loginPage.submit();

        String message = loginPage.waitForErrorMessage();
        assertFalse(message.isBlank(), "Vung #loginError phai co noi dung");
        assertTrue(loginPage.getCurrentUrl().contains("/guest/auth/login.html"),
                "Van phai o trang dang nhap khi dang nhap that bai");
    }

    @Test
    @DisplayName("Link 'Initialize one' chuyen sang trang dang ky")
    void registerLinkNavigatesToRegisterPage() {
        RegisterPage registerPage = loginPage.clickRegisterLink();

        assertTrue(registerPage.isLoaded(), "Phai o trang register.html");
        assertTrue(registerPage.getHeading().equalsIgnoreCase("Initialize Account"),
                "Heading phai la Initialize Account nhung la: " + registerPage.getHeading());
    }

    @Test
    @DisplayName("Link 'Recover access' chuyen sang trang quen mat khau")
    void forgotPasswordLinkNavigatesToForgotPasswordPage() {
        loginPage.clickForgotPassword();

        assertTrue(loginPage.getCurrentUrl().contains("/guest/auth/forgot-password.html"),
                "URL phai la forgot-password.html nhung la: " + loginPage.getCurrentUrl());
    }
}
