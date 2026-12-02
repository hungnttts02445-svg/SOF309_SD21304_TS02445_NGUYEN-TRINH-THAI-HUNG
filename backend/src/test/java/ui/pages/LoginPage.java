package ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * Page Object cho trang đăng nhập khách:
 * {@code /frontend/pages/guest/auth/login.html}.
 *
 * <p>Locator lấy trực tiếp từ {@code frontend/pages/guest/auth/login.html}
 * và hành vi từ {@code frontend/services/authUiService.js}.</p>
 */
public final class LoginPage extends BasePage {

    public static final String URL = "/frontend/pages/guest/auth/login.html";

    private static final By HEADING = By.cssSelector(".auth-heading");
    private static final By LOGIN_FORM = By.id("loginForm");
    private static final By EMAIL_INPUT = By.id("email");
    private static final By PASSWORD_INPUT = By.id("password");
    private static final By LOGIN_BUTTON = By.cssSelector("#loginForm button[type='submit']");
    private static final By ERROR_MESSAGE = By.id("loginError");
    private static final By FORGOT_PASSWORD_LINK = By.cssSelector("#loginForm .auth-forgot-link a");
    private static final By REGISTER_LINK = By.cssSelector("#loginForm .auth-link a");
    private static final By GOOGLE_BUTTON = By.id("googleBtn");
    private static final By GITHUB_BUTTON = By.id("githubBtn");

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    /** Mở trang đăng nhập và chờ form sẵn sàng. */
    public LoginPage open() {
        open(URL);
        return waitForLoaded();
    }

    public LoginPage waitForLoaded() {
        visible(HEADING);
        visible(LOGIN_FORM);
        visible(EMAIL_INPUT);
        return this;
    }

    public boolean isLoaded() {
        return isVisibleNow(HEADING)
                && isVisibleNow(LOGIN_FORM)
                && getCurrentUrl().contains("/guest/auth/login.html");
    }

    public String getHeading() {
        return textOf(HEADING);
    }

    public LoginPage enterEmail(String email) {
        type(EMAIL_INPUT, email);
        return this;
    }

    public LoginPage enterPassword(String password) {
        type(PASSWORD_INPUT, password);
        return this;
    }

    /** Điền email + mật khẩu và bấm nút "Authenticate". */
    public LoginPage login(String email, String password) {
        enterEmail(email);
        enterPassword(password);
        return submit();
    }

    public LoginPage submit() {
        click(LOGIN_BUTTON);
        return this;
    }

    public String getEmailPlaceholder() {
        return visible(EMAIL_INPUT).getAttribute("placeholder");
    }

    public String getPasswordPlaceholder() {
        return visible(PASSWORD_INPUT).getAttribute("placeholder");
    }

    /** Chờ tới khi vùng lỗi có nội dung (dùng cho case sai tài khoản). */
    public String waitForErrorMessage() {
        return wait.until(d -> {
            String message = d.findElement(ERROR_MESSAGE).getText().trim();
            return message.isEmpty() ? null : message;
        });
    }

    public boolean isLoginButtonDisplayed() {
        return isVisibleNow(LOGIN_BUTTON);
    }

    public boolean isGoogleButtonDisplayed() {
        return isVisibleNow(GOOGLE_BUTTON);
    }

    public boolean isGithubButtonDisplayed() {
        return isVisibleNow(GITHUB_BUTTON);
    }

    public void clickGoogleLogin() {
        click(GOOGLE_BUTTON);
    }

    public void clickGithubLogin() {
        click(GITHUB_BUTTON);
    }

    public void clickForgotPassword() {
        click(FORGOT_PASSWORD_LINK);
        waitForUrlContains("/guest/auth/forgot-password.html");
    }

    /** Chuyển sang trang đăng ký qua link "Initialize one". */
    public RegisterPage clickRegisterLink() {
        click(REGISTER_LINK);
        waitForUrlContains("/guest/auth/register.html");
        return new RegisterPage(driver).waitForLoaded();
    }
}
