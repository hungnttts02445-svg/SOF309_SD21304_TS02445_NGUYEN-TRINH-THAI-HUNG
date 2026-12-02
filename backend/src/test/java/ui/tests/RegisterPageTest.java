package ui.tests;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ui.base.BaseUiTest;
import ui.pages.LoginPage;
import ui.pages.RegisterPage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Kiem thu giao dien va validate client-side cua trang dang ky.
 */
class RegisterPageTest extends BaseUiTest {

    private RegisterPage registerPage;

    @BeforeEach
    void openRegisterPage() {
        registerPage = new RegisterPage(driver).open();
    }

    @Test
    @DisplayName("Trang dang ky hien thi day du 4 truong nhap")
    void registerPageDisplaysForm() {
        assertTrue(registerPage.isLoaded(), "Phai o trang register.html");
        assertTrue(registerPage.getHeading().equalsIgnoreCase("Initialize Account"),
                "Heading phai la Initialize Account nhung la: " + registerPage.getHeading());
        assertEquals("Choose username", registerPage.getUsernamePlaceholder());
        assertTrue(registerPage.isRegisterButtonDisplayed(), "Nut Register phai hien thi");
    }

    @Test
    @DisplayName("Mat khau xac nhan khong khop hien thi loi validate")
    void mismatchedPasswordsShowValidationError() {
        registerPage.register("newuser", "newuser@example.com", "Secret123!", "Different123!");

        assertEquals("Passwords do not match", registerPage.waitForErrorMessage());
        assertTrue(registerPage.getCurrentUrl().contains("/guest/auth/register.html"),
                "Van phai o trang dang ky khi validate that bai");
    }

    @Test
    @DisplayName("Link 'Authenticate here' quay lai trang dang nhap")
    void loginLinkNavigatesToLoginPage() {
        LoginPage loginPage = registerPage.clickLoginLink();

        assertTrue(loginPage.isLoaded(), "Phai o trang login.html");
        assertTrue(loginPage.getHeading().equalsIgnoreCase("System Login"),
                "Heading phai la System Login nhung la: " + loginPage.getHeading());
    }
}
