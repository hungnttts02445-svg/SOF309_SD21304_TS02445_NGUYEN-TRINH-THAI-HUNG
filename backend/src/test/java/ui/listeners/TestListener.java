package ui.listeners;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.testng.ITestListener;
import org.testng.ITestResult;
import org.testng.Reporter;
import ui.base.BaseUiTest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * TestNG listener: tu dong chup man hinh khi mot test that bai.
 *
 * <p>Trien khai {@link ITestListener} va duoc dang ky trong {@code testng.xml}.
 * Khi test FAIL, listener lay WebDriver tu {@link BaseUiTest#getDriver()} va luu
 * anh PNG vao {@code screenshots/}. Ten file gom ten class + ten test case + thoi
 * gian de de nhan biet va tranh ghi de.</p>
 */
public class TestListener implements ITestListener {

    private static final DateTimeFormatter TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

    @Override
    public void onTestFailure(ITestResult result) {
        Object instance = result.getInstance();
        if (!(instance instanceof BaseUiTest test)) {
            Reporter.log("Khong the chup anh: test khong ke thua BaseUiTest", true);
            return;
        }

        WebDriver driver = test.getDriver();
        if (!(driver instanceof TakesScreenshot screenshot)) {
            Reporter.log("Khong the chup anh: driver khong ho tro TakesScreenshot", true);
            return;
        }

        try {
            Path directory = screenshotDirectory();
            Files.createDirectories(directory);
            Path destination = directory.resolve(fileName(result));
            Files.copy(screenshot.getScreenshotAs(OutputType.FILE).toPath(),
                    destination, StandardCopyOption.REPLACE_EXISTING);
            Reporter.log("Da luu anh loi: " + destination.toAbsolutePath(), true);
        } catch (IOException | RuntimeException e) {
            Reporter.log("Chup anh that bai: " + e.getMessage(), true);
        }
    }

    private static Path screenshotDirectory() {
        String configured = System.getProperty("screenshot.dir");
        if (configured != null && !configured.isBlank()) {
            return Path.of(configured).toAbsolutePath().normalize();
        }

        Path current = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();
        for (Path candidate = current; candidate != null; candidate = candidate.getParent()) {
            if (Files.isRegularFile(candidate.resolve("testng.xml"))
                    || Files.isRegularFile(candidate.resolve("frontend").resolve("index.html"))) {
                return candidate.resolve("screenshots");
            }
        }
        return Path.of("screenshots").toAbsolutePath().normalize();
    }

    private static String fileName(ITestResult result) {
        String className = result.getTestClass() == null
                ? "Test"
                : result.getTestClass().getRealClass().getSimpleName();
        String methodName = result.getName() == null || result.getName().isBlank()
                ? "test"
                : result.getName();
        String safeName = (className + "_" + methodName).replaceAll("[^A-Za-z0-9._-]", "_");
        return safeName + "_" + LocalDateTime.now().format(TIMESTAMP) + ".png";
    }
}
