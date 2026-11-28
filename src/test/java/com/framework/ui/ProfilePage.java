package com.framework.ui;

import com.framework.core.driver.BrowserSession;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.util.List;

import static com.framework.core.config.ConfigurationReader.getConfigurations;

public class ProfilePage extends BasePage{

    private static final By profilePage = By.cssSelector("div.profile-page");
    private static final By articleTitles = By.cssSelector("div.article-preview a.preview-link h1");
    private static final By noArticlesInProfile = By.xpath("//div[@class='article-preview'][contains(normalize-space(), \"doesn't have articles.\")]");


    private static final String PROFILE_PAGE_URL = "/#/profile/%s";

    public ProfilePage(BrowserSession browserSession) {
        super(browserSession);
    }

    public void open(String username) {
        webDriver.navigate().to(getConfigurations().getWebUrl() + String.format(PROFILE_PAGE_URL, username));
    }

    public List<String> getArticleTitles() {
        waitUntil(ExpectedConditions.or(ExpectedConditions.visibilityOfAllElementsLocatedBy(articleTitles), ExpectedConditions.visibilityOfAllElementsLocatedBy(noArticlesInProfile)), "article titles");
        waitForAllVisible(articleTitles, "article titles");
        return webDriver.findElements(articleTitles).stream()
                .map(WebElement::getText)
                .collect(java.util.stream.Collectors.toList());
    }

    public void waitForProfilePageToLoad(String username) {
        waitUntil(ExpectedConditions.urlMatches(String.format(PROFILE_PAGE_URL, username)), "profile page");
        waitForVisible(profilePage, "profile page");
    }
}
