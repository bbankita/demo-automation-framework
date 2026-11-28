package com.framework.ui;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.framework.model.UserResponse;
import com.framework.core.logging.LogHelper;
import com.framework.core.exceptions.FrameworkException;
import com.framework.core.driver.BrowserSession;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.util.regex.Pattern;

import static com.framework.core.config.ConfigurationReader.getConfigurations;


public class HomePage extends BasePage {

    private static final By homeButton = By.xpath("//a[contains(normalize-space(),'Home')]");
    private static final By homePage = By.cssSelector("div.home-page");

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final String HOME_PAGE_URL = getConfigurations().getWebUrl() + "/#/";

    public HomePage(BrowserSession browserSession) {
        super(browserSession);
    }

    public void open() {
        LogHelper.info("[Browser] Opening " + getConfigurations().getWebUrl());
        webDriver.get(getConfigurations().getWebUrl());
        waitForVisible(homeButton, "home button");
    }

    public void openAsLoggedIn(UserResponse userResponse) {
        open();
        LogHelper.info("[Browser] Injecting logged-in user into localStorage");
        String script = "var user = JSON.parse(arguments[0]);\n" +
                "window.localStorage.setItem('loggedUser', JSON.stringify({\n" +
                "    headers: { Authorization: 'Token ' + user.token },\n" +
                "    isAuth: true,\n" +
                "    loggedUser: user\n" +
                "}));";
        ((JavascriptExecutor) webDriver).executeScript(script, toJson(userResponse));
        webDriver.navigate().refresh();
    }

    private static String toJson(UserResponse userResponse) {
        try {
            return OBJECT_MAPPER.writeValueAsString(userResponse);
        } catch (JsonProcessingException e) {
            throw new FrameworkException("Could not serialize logged-in user " + userResponse.getEmail(), e);
        }
    }

    public void waitForHomePageToLoad() {
        waitUntil(ExpectedConditions.urlMatches(Pattern.quote(HOME_PAGE_URL) + "$"), "home page");
        waitForVisible(homePage, "home page");
    }
}
