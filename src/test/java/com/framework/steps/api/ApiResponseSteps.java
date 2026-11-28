package com.framework.steps.api;

import com.framework.context.CommonContext;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Then;
import io.restassured.response.Response;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;

public class ApiResponseSteps {

    private static final String SCHEMA_DIR = "schemas/";

    private final CommonContext commonContext;

    public ApiResponseSteps(CommonContext commonContext) {
        this.commonContext = commonContext;
    }

    @Then("Response field {string} equals {string}")
    public void responseFieldEquals(String jsonPath, String expectedValue) {
        assertThat(commonContext.getResponse().jsonPath().getString(jsonPath))
                .as("Response field '%s'", jsonPath)
                .isEqualTo(expectedValue);
    }

    @Then("Response matches schema {string}")
    public void responseMatchesSchema(String schemaFile) {
        commonContext.getResponse().then().assertThat().body(matchesJsonSchemaInClasspath(SCHEMA_DIR + schemaFile));
    }

    @And("the response error should contain {string}")
    public void theResponseErrorShouldContain(String expectedError) {
        assertFieldMessagesContain("errors", expectedError);
    }

    @And("the response message should contain {string}")
    public void theResponseMessageShouldContain(String expectedMessage) {
        assertFieldMessagesContain("message", expectedMessage);
    }

    // Conduit nests texts as {"<field>": {"<key>": ["text", ...]}}; collects every text under the field
    private void assertFieldMessagesContain(String field, String expected) {
        Response response = commonContext.getResponse();
        Map<String, Object> entries = response.jsonPath().getMap(field);
        assertThat(entries).as("%s in body: %s", field, response.asString()).isNotNull();

        List<String> messages = new ArrayList<>();
        entries.values().forEach(value -> {
            if (value instanceof Collection) {
                ((Collection<?>) value).forEach(message -> messages.add(String.valueOf(message)));
            } else {
                messages.add(String.valueOf(value));
            }
        });
        assertThat(messages)
                .withFailMessage("Expected %s \"%s\" but the response returned %s", field, expected, messages)
                .contains(expected);
    }

    @Then("the response status code should be {int}")
    public void theResponseStatusCodeShouldBe(int expectedStatusCode) {
        assertThat(commonContext.getResponseStatusCode())
                .as("Response status code. Body: %s", commonContext.getResponse().asString())
                .isEqualTo(expectedStatusCode);
    }

}
