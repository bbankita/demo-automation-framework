package com.framework.steps.transformers;

import com.framework.model.Article;
import com.framework.model.User;
import com.framework.utilities.TestDataFactory;
import io.cucumber.java.DataTableType;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class DataTableTransformers {

    /** Title only: a generated, traceable title such as test_article-<runTag>-<uuid8>. */
    private static final String UNIQUE = "<unique>";
    /** Any article column: realistic Faker content (the title still gets the unique suffix). */
    private static final String RANDOM = "<random>";

    @DataTableType
    public User userRegistrationEntryTransformer(Map<String, String> row) {
        return User.builder()
                .email(row.get("email"))
                .password(row.get("password"))
                .username(row.get("username")).build();
    }

    @DataTableType
    public Article articleEntryTransformer(Map<String, String> row) {
        String title = UNIQUE.equals(row.get("title"))
                ? TestDataFactory.uniqueArticleTitle()
                : resolve(row.get("title"), TestDataFactory::realisticArticleTitle);
        return Article.builder()
                .title(title)
                .description(resolve(row.get("description"), TestDataFactory::realisticArticleDescription))
                .body(resolve(row.get("body"), TestDataFactory::realisticArticleBody))
                .tagList(resolveTags(row.get("tags"))).build();
    }

    private static String resolve(String cell, Supplier<String> generator) {
        return RANDOM.equals(cell) ? generator.get() : cell;
    }

    private static List<String> resolveTags(String cell) {
        if (cell == null) {
            return null;
        }
        if (RANDOM.equals(cell)) {
            return TestDataFactory.realisticArticleTags();
        }
        return Arrays.stream(cell.split(","))
                .map(String::trim)
                .collect(Collectors.toList());
    }

}
