package com.framework.core.driver;

import com.framework.core.config.ConfigurationReader;
import com.framework.core.exceptions.FrameworkException;
import com.framework.core.logging.LogHelper;
import io.cucumber.java.Scenario;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.Capabilities;
import org.openqa.selenium.HasCapabilities;
import org.openqa.selenium.remote.AbstractDriverOptions;
import org.openqa.selenium.remote.RemoteWebDriver;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Template for a browser's lifecycle. Subclasses only describe how to build their driver;
 * Selenium Manager resolves the matching driver binary automatically.
 */
public abstract class DriverManager {

    protected static final Dimension WINDOW_SIZE = new Dimension(1920, 1080);

    // Selenium logs through java.util.logging; its CDP version warnings are noise because the
    // framework does not use DevTools. Held in a field so the level is not garbage collected.
    private static final Logger SELENIUM_LOGGER = Logger.getLogger("org.openqa.selenium");
    private static final String GRID_URL = ConfigurationReader.getGridUrl();

    static {
        SELENIUM_LOGGER.setLevel(Level.SEVERE);
    }

    // On a cold machine Selenium Manager downloads the browser/driver on first use; parallel
    // threads doing that at once collide on its cache. Serialize only until the first start succeeds.
    private static final Object FIRST_START_LOCK = new Object();
    private static volatile boolean binariesResolved;

    private WebDriver driver;

    protected abstract WebDriver createLocalDriver(boolean headless);

    protected abstract AbstractDriverOptions<?> buildOptions(boolean headless);

    public WebDriver getDriver(boolean headless) {
        if (driver == null) {
            if (binariesResolved) {
                driver = startDriver(headless);
            } else {
                synchronized (FIRST_START_LOCK) {
                    driver = startDriver(headless);
                    binariesResolved = true;
                }
            }
            driver.manage().window().setSize(WINDOW_SIZE);
        }
        return driver;
    }

    public WebDriver getDriver() {
        if (driver == null) {
            throw new IllegalStateException("Driver has not been started for this scenario");
        }
        return driver;
    }

    public void quitDriver() {
        if (driver != null) {
            driver.quit();
            driver = null;
        }
    }

    public void createScreenshot(Scenario scenario) {
        if (driver != null) {
            byte[] screenshot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            scenario.attach(screenshot, "image/png", scenario.getName() + " - failure");
        }
    }

    private WebDriver startDriver(boolean headless) {
        WebDriver newDriver;
        if (GRID_URL == null) {
            newDriver = createLocalDriver(headless);
        } else {
            try {
                newDriver = new RemoteWebDriver(new URL(GRID_URL), buildOptions(headless));
            } catch (MalformedURLException ex) {
                throw new FrameworkException("Bad URL provided in -Dgrid.url: " + GRID_URL, ex);
            }
        }
        Capabilities capabilities = ((HasCapabilities) newDriver).getCapabilities();
        LogHelper.info("[DriverSetUp] " + capabilities.getBrowserName() + " " + capabilities.getBrowserVersion()
                + " started " + (GRID_URL == null ? "locally" : "on the Grid at " + GRID_URL)
                + " (headless=" + headless + ")");
        return newDriver;
    }
}
