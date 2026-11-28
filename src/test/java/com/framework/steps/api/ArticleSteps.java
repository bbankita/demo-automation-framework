package com.framework.steps.api;

import com.framework.api.ArticleApi;
import com.framework.api.UserApi;
import com.framework.model.User;
import com.framework.context.ArticleContext;
import com.framework.context.CommonContext;
import com.framework.db.queries.ArticleQueries;
import com.framework.model.Article;
import com.framework.model.ArticleResponse;
import com.framework.utilities.TestDataFactory;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import org.assertj.core.api.SoftAssertions;

import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

public class ArticleSteps {

    private final ArticleContext articleContext;
    private final CommonContext commonContext;
    private final ArticleApi articleApi;
    private final ArticleQueries articleQueries;

    private final UserApi userApi;

    public ArticleSteps(ArticleContext articleContext, ArticleApi articleApi, CommonContext commonContext, ArticleQueries articleQueries, UserApi userApi) {
        this.articleContext = articleContext;
        this.articleApi = articleApi;
        this.commonContext = commonContext;
        this.articleQueries = articleQueries;
        this.userApi = userApi;
    }

    @Given("I have published an article")
    public void iHavePublishedAnArticle() {
        publish(TestDataFactory.createArticle());
    }

    // Creates the article (requires 201), makes it the scenario's current article and tracks its slug for cleanup
    private void publish(Article article) {
        ArticleResponse articleResponse = articleApi.createArticle(article);
        articleContext.setCurrentArticleResponse(articleResponse);
        articleContext.setCurrentArticle(article);
        articleContext.addCreatedSlug(articleResponse.getSlug());
        articleContext.setCurrentArticleSlug(articleResponse.getSlug());
    }

    @When("I send a request to create an article with:")
    public void iSendARequestToCreateAnArticleWith(Article article) {
        Response response = articleApi.createArticleRaw(article);
        articleContext.setCurrentArticle(article);
        if (response.statusCode() == 201) {
            articleContext.addCreatedSlug(response.jsonPath().getString("article.slug"));
        }
    }

    @And("the response article should match the submitted article")
    public void theResponseArticleShouldMatchTheSubmittedArticle() {
        Article expectedArticle = articleContext.getCurrentArticle();
        ArticleResponse articleResponse = commonContext.getResponseAs("article", ArticleResponse.class);
        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(articleResponse.getTitle()).as("Article title in response").isEqualTo(expectedArticle.getTitle());
        softly.assertThat(articleResponse.getDescription()).as("Description in response").isEqualTo(expectedArticle.getDescription());
        softly.assertThat(articleResponse.getTagList()).as("Article Tags in response").containsExactlyInAnyOrderElementsOf(expectedArticle.getTagList());
        softly.assertThat(articleResponse.getBody()).as("Article Body in response").isEqualTo(expectedArticle.getBody());
        softly.assertAll();
    }

    @And("the response article author should be {string}")
    public void theResponseArticleAuthorShouldBe(String authorName) {
        ArticleResponse articleResponse = commonContext.getResponseAs("article", ArticleResponse.class);
        assertThat(articleResponse.getAuthor().getUsername()).as("Author name in response").isEqualTo(authorName);
    }

    @And("the article should be stored in the database with a slug derived from its title")
    public void theArticleShouldBeStoredInTheDatabaseWithASlugDerivedFromItsTitle() {
        Article expectedArticle = articleContext.getCurrentArticle();
        String expectedSlug = toSlug(expectedArticle.getTitle());
        assertThat(articleQueries.getSlugByTitle(expectedArticle.getTitle())).as("slug in DB for title " + expectedArticle.getTitle()).contains(expectedSlug);

    }

    // Coverts title in format "Sample: Test_Article_mwgb-e9c" to slug "sample--test-article-mwb-e9c"
    private static String toSlug(String title) {
        return title.trim().toLowerCase(Locale.ROOT)
                .replaceAll("\\W|_", "-");
    }

    @Given("I have an article payload missing the {string} field")
    public void iHaveAnArticlePayloadMissingTheField(String field) {
        Article.Builder builder = TestDataFactory.createArticle().toBuilder();
        switch (field) {
            case "title":
                builder.title(null);
                break;
            case "description":
                builder.description(null);
                break;
            case "body":
                builder.body(null);
                break;
            default:
                throw new IllegalArgumentException("Unknown article field: " + field);
        }
        articleContext.setCurrentArticle(builder.build());
    }

    @When("I send a request to create the article")
    public void iSendARequestToCreateTheArticle() {
        articleApi.createArticleRaw(articleContext.getCurrentArticle());
    }

    @When("I send a request to create another article with the same title")
    public void iSendARequestToCreateAnotherArticleWithTheSameTitle() {
        Article duplicate = TestDataFactory.createArticle().toBuilder()
                .title(articleContext.getCurrentArticle().getTitle())
                .build();
        articleApi.createArticleRaw(duplicate);
        articleContext.setCurrentArticle(duplicate);
    }

    @When("I send a request to get the article by its slug")
    public void iSendARequestToGetTheArticleByItsSlug() {
        articleApi.getArticleBySlugRaw(articleContext.getCurrentArticleSlug());
    }

    @Given("I have published an article with a unique tag")
    public void iHavePublishedAnArticleWithAUniqueTag() {
        String uniqueTag= TestDataFactory.uniqueArticleTag();
        Article articleWithUniqueTag = TestDataFactory.createArticle().toBuilder().tagList(List.of(uniqueTag)).build();
        publish(articleWithUniqueTag);
    }

    @When("I send a request to list articles with that tag")
    public void iSendARequestToListArticlesWithThatTag() {
        String uniqueTag = articleContext.getCurrentArticle().getTagList().get(0);
        articleApi.listArticlesByTag(uniqueTag);
    }

    @And("the article list should contain only the published article")
    public void theArticleListShouldContainOnlyThePublishedArticle() {
        List<ArticleResponse> articleResponses = commonContext.getResponse().jsonPath().getList("articles", ArticleResponse.class);
        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(articleResponses).as("Number of article matching tag").hasSize(1);
        softly.assertThat(commonContext.getResponse().jsonPath().getInt("articlesCount")).as("articlesCount in response").isEqualTo(1);
        softly.assertThat(articleResponses.get(0).getTagList()).as("Article Tags in response").containsExactlyInAnyOrderElementsOf(articleContext.getCurrentArticle().getTagList());
        softly.assertThat(articleResponses.get(0).getSlug()).as("Article Slug is").isEqualTo(articleContext.getCurrentArticleSlug());
        softly.assertAll();
    }

    @When("I send a request to update the article title to a new unique title")
    public void iSendARequestToUpdateTheArticleTitleToANewUniqueTitle() {
        String uniqueArticleTitle = TestDataFactory.uniqueArticleTitle();
        Article article = articleContext.getCurrentArticle().toBuilder().title(uniqueArticleTitle).build();
        String oldSlug = articleContext.getCurrentArticleSlug();
        Response response = articleApi.updateArticleRaw(article, oldSlug);
        if (response.statusCode() == 200) {
            String newSlug = response.jsonPath().getString("article.slug");
            articleContext.setCurrentArticle(article);
            articleContext.setCurrentArticleSlug(newSlug);
            articleContext.updatedTrackedSlug(oldSlug, newSlug);
        }
    }

    @And("the response article title should be the new title")
    public void theResponseArticleTitleShouldBeTheNewTitle() {
        ArticleResponse articleResponse = commonContext.getResponse().jsonPath().getObject("article", ArticleResponse.class);
        assertThat(articleResponse.getTitle()).as("Updated Article title").isEqualTo(articleContext.getCurrentArticle().getTitle());
    }

    @When("I send a request to delete the article")
    public void iSendARequestToDeleteTheArticle() {
        Response response = articleApi.deleteArticleRaw(articleContext.getCurrentArticleSlug());
        if(response.getStatusCode() == 200) {
            articleContext.removeTrackedSlug(articleContext.getCurrentArticleSlug());
        }
    }

    @And("the article should be removed from the database")
    public void theArticleShouldBeRemovedFromTheDatabase() {
        assertThat(articleQueries.getArticleBySlug(articleContext.getCurrentArticleSlug())).as("Article by slug: "+articleContext.getCurrentArticleSlug()).isEmpty();
    }

    @When("{string} with password {string} sends a request to {word} the article")
    public void userSendsARequestToTheArticle(String email, String password, String action) {
        User user = User.builder().email(email).password(password).build();
        String slug = articleContext.getCurrentArticleSlug();
        switch (action) {
            case "update":
                Article article = articleContext.getCurrentArticle().toBuilder().title(TestDataFactory.uniqueArticleTitle()).build();
                Response updateResponse = userApi.actAs(user, () -> articleApi.updateArticleRaw(article, slug));
                // if the update wrongly succeeds the slug changes; keep tracking it so cleanup still finds it
                if (updateResponse.statusCode() == 200) {
                    articleContext.updatedTrackedSlug(slug, updateResponse.jsonPath().getString("article.slug"));
                }
                break;
            case "delete":
                Response deleteResponse = userApi.actAs(user, () -> articleApi.deleteArticleRaw(slug));
                if (deleteResponse.statusCode() == 200) {
                    articleContext.removeTrackedSlug(slug);
                }
                break;
            default:
                throw new IllegalArgumentException("Unsupported article action: " + action);
        }
    }

    @When("I send a request to {word} the article with slug {string}")
    public void iSendARequestToTheArticleWithSlug(String action, String slug) {
        switch (action) {
            case "get":
                articleApi.getArticleBySlugRaw(slug);
                break;
            case "update":
                articleApi.updateArticleRaw(TestDataFactory.createArticle(), slug);
                break;
            case "delete":
                articleApi.deleteArticleRaw(slug);
                break;
            default:
                throw new IllegalArgumentException("Unsupported article action: " + action);
        }
    }
}
