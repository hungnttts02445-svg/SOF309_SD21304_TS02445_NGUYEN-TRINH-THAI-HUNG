package ui.tests;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ui.base.BaseUiTest;
import ui.pages.HomePage;
import ui.pages.LoginPage;
import ui.pages.PuzzlePage;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Kiem thu trang chu va dieu huong guest bang link that tren navbar.
 */
class HomePageTest extends BaseUiTest {

    private HomePage homePage;

    @BeforeEach
    void openHomePage() {
        homePage = new HomePage(driver).open();
    }

    @Test
    @DisplayName("Trang chu tai duoc voi tieu de va navbar guest")
    void homePageLoads() {
        assertTrue(homePage.isLoaded(), "URL phai la /frontend/index.html");
        assertTrue(driver.getTitle().contains("DEVCLIMB"), "Title phai chua DEVCLIMB");
        assertTrue(homePage.isLogoDisplayed(), "Logo DevClimb phai hien thi");
        assertTrue(homePage.getNavLabels().containsAll(
                        List.of("TEAM", "PUZZLES", "CONTEST", "ANNOUNCEMENTS", "LOGIN")),
                "Navbar phai co du 5 muc: " + homePage.getNavLabels());
    }

    @Test
    @DisplayName("Bam LOGIN tren navbar mo trang dang nhap")
    void navigateToLoginFromNavbar() {
        LoginPage loginPage = homePage.clickLogin();

        assertTrue(loginPage.isLoaded(), "Phai o trang login.html");
        assertTrue(loginPage.getHeading().equalsIgnoreCase("System Login"),
                "Heading phai la System Login nhung la: " + loginPage.getHeading());
    }

    @Test
    @DisplayName("Bam PUZZLES tren navbar mo trang danh sach bai tap")
    void navigateToPuzzlesFromNavbar() {
        PuzzlePage puzzlePage = homePage.clickPuzzles();

        assertTrue(puzzlePage.isLoaded(), "Phai o trang puzzle/index.html");
        assertTrue(puzzlePage.getHeading().equalsIgnoreCase("Puzzles"),
                "Heading phai la Puzzles nhung la: " + puzzlePage.getHeading());
    }
}
