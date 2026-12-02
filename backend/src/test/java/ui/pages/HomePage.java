package ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.util.List;

/**
 * Page Object cho trang chu DevClimb: {@code /frontend/index.html}.
 *
 * <p>Dung cho cac test dieu huong: mo trang chu, kiem tra navbar guest va
 * di chuyen sang trang Login / Puzzles bang link that tren giao dien.</p>
 */
public final class HomePage extends BasePage {

    public static final String URL = "/frontend/index.html";

    private static final By NAVBAR = By.cssSelector(".navbar-devclimb");
    private static final By NAV_LINKS = By.cssSelector(".navbar-devclimb .nav-links a");
    private static final By LOGO = By.cssSelector(".navbar-devclimb .nav-logo-link");
    private static final By HERO = By.cssSelector(".hero-devclimb");

    public HomePage(WebDriver driver) {
        super(driver);
    }

    /** Mo trang chu va cho navbar + hero san sang. */
    public HomePage open() {
        open(URL);
        return waitForLoaded();
    }

    public HomePage waitForLoaded() {
        visible(NAVBAR);
        visible(HERO);
        return this;
    }

    public boolean isLoaded() {
        return isVisibleNow(NAVBAR)
                && isVisibleNow(HERO)
                && getCurrentUrl().contains("/frontend/index.html");
    }

    public boolean isLogoDisplayed() {
        return isVisibleNow(LOGO);
    }

    public List<String> getNavLabels() {
        return textsOf(NAV_LINKS);
    }

    /** Bam link LOGIN tren navbar, tra ve trang dang nhap. */
    public LoginPage clickLogin() {
        click(navLink("LOGIN"));
        waitForUrlContains("/guest/auth/login.html");
        return new LoginPage(driver).waitForLoaded();
    }

    /** Bam link PUZZLES tren navbar, tra ve trang danh sach bai tap. */
    public PuzzlePage clickPuzzles() {
        click(navLink("PUZZLES"));
        waitForUrlContains("/guest/puzzle/index.html");
        return new PuzzlePage(driver).waitForLoaded();
    }

    private static By navLink(String label) {
        return By.xpath("//nav[contains(@class,'navbar-devclimb')]"
                + "//a[normalize-space()=" + xpathLiteral(label) + "]");
    }
}
