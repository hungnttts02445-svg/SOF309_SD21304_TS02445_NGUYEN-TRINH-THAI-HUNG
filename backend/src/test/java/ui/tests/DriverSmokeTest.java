package ui.tests;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.testng.annotations.Test;
import ui.base.BaseUiTest;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * Smoke test cho ha tang Selenium:
 * xac nhan Chrome mo duoc, WebDriver dieu khien duoc DOM va WebDriverWait hoat dong.
 *
 * <p>Khong phu thuoc frontend/backend dang chay nen co the dung de kiem tra
 * moi truong local hoac CI.</p>
 */
public class DriverSmokeTest extends BaseUiTest {

    @Test(groups = "smoke", description = "Chrome mo duoc va WebDriverWait cho DOM san sang")
    public void chromeOpensAndWaitsForDom() {
        driver.get("data:text/html,<html><head><title>DevClimb Smoke</title></head>"
                + "<body><h1 id='ready' style='display:none'>ready</h1></body></html>");

        // Element bi an luc dau, sau do hien ra bang JS de kiem tra WebDriverWait that su cho.
        ((JavascriptExecutor) driver).executeScript(
                "window.setTimeout(function(){document.getElementById('ready').style.display='block';}, 300);");

        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("ready")));

        assertEquals(driver.getTitle(), "DevClimb Smoke");
        assertTrue(driver.findElement(By.id("ready")).isDisplayed());
    }
}
