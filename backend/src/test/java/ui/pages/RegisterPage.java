package ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * Page Object cho trang đăng ký khách:
 * {@code /frontend/pages/guest/auth/register.html}.
 *
 * <p>Locator lấy trực tiếp từ {@code frontend/pages/guest/auth/register.html}
 * và hành vi validate từ {@code frontend/services/authUiService.js}.</p>
 */
public final class RegisterPage extends BasePage {

    public static final String URL = "/frontend/pages/guest/auth/register.html";

    private static final By HEADING = By.cssSelector(".auth-heading");
    private static final By REGISTER_FORM = By.id("registerForm");
    private static final By USERNAME_INPUT = By.id("regUsername");
    private static final By EMAIL_INPUT = By.id("regEmail");
    private static final By PASSWORD_INPUT = By.id("regPassword");
    private static final By CONFIRM_PASSWORD_INPUT = By.id("regConfirm");
    private static final By REGISTER_BUTTON = By.cssSelector("#registerForm button[type='submit']");
    private static final By ERROR_MESSAGE = By.id("registerError");
    private static final By LOGIN_LINK = By.cssSelector("#registerForm .auth-link a");

    public RegisterPage(WebDriver driver) {
        super(driver);
    }

    /** Mở trang đăng ký và chờ form sẵn sàng. */
    public RegisterPage open() {
        open(URL);
        return waitForLoaded();
    }

    public RegisterPage waitForLoaded() {
        visible(HEADING);
        visible(REGISTER_FORM);
        visible(USERNAME_INPUT);
        return this;
    }

    public boolean isLoaded() {
        return isVisibleNow(HEADING)
                && isVisibleNow(REGISTER_FORM)
                && getCurrentUrl().contains("/guest/auth/register.html");
    }

    public String getHeading() {
        return textOf(HEADING);
    }

    public RegisterPage enterUsername(String username) {
        type(USERNAME_INPUT, username);
        return this;
    }

    public RegisterPage enterEmail(String email) {
        type(EMAIL_INPUT, email);
        return this;
    }

    public RegisterPage enterPassword(String password) {
        type(PASSWORD_INPUT, password);
        return this;
    }

    public RegisterPage enterConfirmPassword(String confirmPassword) {
        type(CONFIRM_PASSWORD_INPUT, confirmPassword);
        return this;
    }

    /** Điền đầy đủ 4 trường và bấm nút "Register". */
    public RegisterPage register(String username, String email,
                                 String password, String confirmPassword) {
        enterUsername(username);
        enterEmail(email);
        enterPassword(password);
        enterConfirmPassword(confirmPassword);
        return submit();
    }

    /** Trường hợp mật khẩu xác nhận giống mật khẩu. */
    public RegisterPage register(String username, String email, String password) {
        return register(username, email, password, password);
    }

    public RegisterPage submit() {
        click(REGISTER_BUTTON);
        return this;
    }

    public String getUsernamePlaceholder() {
        return visible(USERNAME_INPUT).getAttribute("placeholder");
    }

    /** Chờ tới khi vùng lỗi có nội dung (ví dụ "Passwords do not match"). */
    public String waitForErrorMessage() {
        return wait.until(d -> {
            String message = d.findElement(ERROR_MESSAGE).getText().trim();
            return message.isEmpty() ? null : message;
        });
    }

    public boolean isRegisterButtonDisplayed() {
        return isVisibleNow(REGISTER_BUTTON);
    }

    /** Quay lại trang đăng nhập qua link "Authenticate here". */
    public LoginPage clickLoginLink() {
        click(LOGIN_LINK);
        waitForUrlContains("/guest/auth/login.html");
        return new LoginPage(driver).waitForLoaded();
    }
}
