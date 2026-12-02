package ui.tests;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.support.ui.ExpectedConditions;
import ui.base.BaseUiTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Smoke test cho hạ tầng Selenium:
 * xác nhận Chrome mở được, WebDriver điều khiển được DOM và WebDriverWait hoạt động.
 *
 * <p>Không phụ thuộc frontend/backend đang chạy nên có thể dùng để kiểm tra
 * môi trường local hoặc CI.</p>
 */
class DriverSmokeTest extends BaseUiTest {

    @Test
    @DisplayName("Chrome mở được và WebDriverWait chờ DOM sẵn sàng")
    void chromeOpensAndWaitsForDom() {
        driver.get("data:text/html,<html><head><title>DevClimb Smoke</title></head>"
                + "<body><h1 id='ready' style='display:none'>ready</h1></body></html>");

        // Element bị ẩn lúc đầu, sau đó hiện ra bằng JS để kiểm tra WebDriverWait thật sự chờ.
        ((JavascriptExecutor) driver).executeScript(
                "window.setTimeout(function(){document.getElementById('ready').style.display='block';}, 300);");

        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("ready")));

        assertEquals("DevClimb Smoke", driver.getTitle());
        assertTrue(driver.findElement(By.id("ready")).isDisplayed());
    }
}
