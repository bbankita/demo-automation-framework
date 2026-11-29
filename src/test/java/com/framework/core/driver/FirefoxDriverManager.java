package com.framework.core.driver;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;

public class FirefoxDriverManager extends DriverManager {

    @Override
    protected WebDriver createLocalDriver(boolean headless) {
        return new FirefoxDriver(buildOptions(headless));
    }

    @Override
    protected FirefoxOptions buildOptions(boolean headless) {
        FirefoxOptions options = new FirefoxOptions();
        if (headless) {
            options.addArguments("-headless");
        }
        options.addArguments("--width=" + WINDOW_SIZE.getWidth(), "--height=" + WINDOW_SIZE.getHeight());
        return options;
    }
}
