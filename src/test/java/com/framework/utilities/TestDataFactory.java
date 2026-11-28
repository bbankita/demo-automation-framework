package com.framework.utilities;

import com.framework.model.Article;
import com.framework.model.User;
import com.framework.core.config.UserCredentials;
import net.datafaker.Faker;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static com.framework.core.config.ConfigurationReader.getConfigurations;

/**
 * Builds unique test data for Conduit users and articles, with Datafaker filling in passwords and article content.
 * <p>
 * {@link #RUN_TAG} is the class-load timestamp in upper-case base 36, so it is set once per JVM. Usernames and
 * article titles embed it as {@code test_user-<runTag>-<uuid8>} and {@code test_article-<runTag>-<uuid8>}, both
 * lower-cased, and a random UUID fragment keeps records within a run distinct. Conduit has no delete endpoint for
 * users, so nothing is cleaned up automatically. The tag only makes leftover records traceable to the run that
 * created them.
 */
public final class TestDataFactory {

    public static final String RUN_TAG = Long.toString(System.currentTimeMillis(), 36).toUpperCase();

    private static final Faker FAKER = new Faker();

    // Conduit silently drops tags of 2 characters or fewer
    private static final int MIN_TAG_LENGTH = 3;
    private static final int TAG_COUNT = 3;
    private static final int BODY_PARAGRAPHS = 3;

    private TestDataFactory() {
    }

    public static User randomConduitUser() {
        String username = ("TEST_USER-" +RUN_TAG + "-" + UUID.randomUUID().toString().substring(0, 8)).toLowerCase();
        return User.builder()
                .username(username)
                .email(username + "@example.test")
                .password(FAKER.internet().password(12, 20, true, true, true))
                .build();
    }

    public static String uniqueArticleTitle(){
        return ("TEST_ARTICLE-" +RUN_TAG + "-" + UUID.randomUUID().toString().substring(0, 8)).toLowerCase();
    }

    public static String realisticArticleTitle() {
        return FAKER.book().title() + " " + uniqueArticleTitle();
    }

    public static String realisticArticleDescription() {
        return FAKER.lorem().sentence();
    }

    public static String realisticArticleBody() {
        return String.join("\n\n", FAKER.lorem().paragraphs(BODY_PARAGRAPHS));
    }

    public static List<String> realisticArticleTags() {
        Set<String> tags = new LinkedHashSet<>();
        while (tags.size() < TAG_COUNT) {
            String tag = FAKER.hacker().noun().toLowerCase();
            if (tag.length() >= MIN_TAG_LENGTH && !tag.contains(" ")) {
                tags.add(tag);
            }
        }
        return new ArrayList<>(tags);
    }

    public static String uniqueArticleTag(){
        return ("TEST_ARTICLE_TAG-" +RUN_TAG + "-" + UUID.randomUUID().toString().substring(0, 8)).toLowerCase();
    }

    public static Article createArticle() {
        return Article.builder()
                .title(uniqueArticleTitle())
                .body(realisticArticleBody())
                .description(realisticArticleDescription())
                .tagList(realisticArticleTags()).build();
    }

    public static User configuredUser(String userKey){
        UserCredentials userCredentials = getConfigurations().getUser(userKey);
        return User.builder()
                .email(userCredentials.getEmail())
                .password(userCredentials.getPassword())
                .build();
    }
}
