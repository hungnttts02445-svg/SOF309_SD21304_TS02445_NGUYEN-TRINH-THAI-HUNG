package ui.tests;

import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import ui.base.BaseUiTest;
import ui.pages.HomePage;
import ui.pages.LoginPage;
import ui.pages.PuzzlePage;

import java.util.List;
import java.util.Locale;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * Kiem thu trang chu va dieu huong guest bang link that tren navbar.
 */
public class HomePageTest extends BaseUiTest {

    private HomePage homePage;

    @BeforeMethod(alwaysRun = true)
    public void openHomePage() {
        homePage = new HomePage(driver).open();
    }

    @Test(groups = "smoke", description = "Trang chu tai duoc voi tieu de va navbar guest")
    public void homePageLoads() {
        assertTrue(homePage.isLoaded(), "URL phai la /frontend/index.html");
        assertTrue(driver.getTitle().contains("DEVCLIMB"), "Title phai chua DEVCLIMB");
        assertTrue(homePage.isLogoDisplayed(), "Logo DevClimb phai hien thi");
        assertTrue(homePage.getNavLabels().containsAll(
                        List.of("TEAM", "PUZZLES", "CONTEST", "ANNOUNCEMENTS", "LOGIN")),
                "Navbar phai co du 5 muc: " + homePage.getNavLabels());
    }

    @Test(groups = "smoke", dependsOnMethods = "homePageLoads",
            description = "Bam LOGIN tren navbar mo trang dang nhap")
    public void navigateToLoginFromNavbar() {
        LoginPage loginPage = homePage.clickLogin();

        assertTrue(loginPage.isLoaded(), "Phai o trang login.html");
        assertEquals(loginPage.getHeading().toLowerCase(Locale.ROOT), "System Login".toLowerCase(Locale.ROOT),
                "Heading phai la System Login nhung la: " + loginPage.getHeading());
    }

    @Test(groups = "regression", dependsOnMethods = "homePageLoads",
            description = "Bam PUZZLES tren navbar mo trang danh sach bai tap")
    public void navigateToPuzzlesFromNavbar() {
        PuzzlePage puzzlePage = homePage.clickPuzzles();

        assertTrue(puzzlePage.isLoaded(), "Phai o trang puzzle/index.html");
        assertEquals(puzzlePage.getHeading().toLowerCase(Locale.ROOT), "Puzzles".toLowerCase(Locale.ROOT),
                "Heading phai la Puzzles nhung la: " + puzzlePage.getHeading());
    }
}
