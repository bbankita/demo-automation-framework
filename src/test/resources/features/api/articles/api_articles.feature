@api @articles
Feature: Articles API
  As an author
  I want to create, read, update and delete my articles through the API
  So that the frontend can manage article content

  Background:
    Given an existing registered user exists with credentials:
      | email                  | password          | username      |
      | articleAuthor@mail.com | ArticleAuthor123! | ArticleAuthor |
      | articleReader@mail.com | ArticleReader123! | ArticleReader |
    And I am authenticated as "articleAuthor@mail.com" with password "ArticleAuthor123!"

  @smoke
  Scenario: Successfully create an article
    When I send a request to create an article with:
      | title    | description | body     | tags     |
      | <random> | <random>    | <random> | <random> |
    Then the response status code should be 201
    And Response matches schema "article-response.json"
    And the response article should match the submitted article
    And the response article author should be "ArticleAuthor"
    And the article should be stored in the database with a slug derived from its title

  Scenario Outline: Fail to create an article when a required field is missing
    Given I have an article payload missing the "<field>" field
    When I send a request to create the article
    Then the response status code should be 422
    And the response error should contain "<error>"

    Examples:
      | field       | error                       |
      | title       | A title is required         |
      | description | A description is required   |
      | body        | An article body is required |

  Scenario: Fail to create an article with a title that already exists
    Given I have published an article
    When I send a request to create another article with the same title
    Then the response status code should be 422
    And the response error should contain "Title already exists.. "

  Scenario: Fail to create an article without logging in
    Given I set the Authorization header to ""
    When I send a request to create an article with:
      | title    | description | body     | tags     |
      | <random> | <random>    | <random> | <random> |
    Then the response status code should be 401
    And the response error should contain "You need to login first!"

  @smoke
  Scenario: Retrieve an article by its slug
    Given I have published an article
    When I send a request to get the article by its slug
    Then the response status code should be 200
    And Response matches schema "article-response.json"
    And the response article should match the submitted article

  Scenario: List articles filtered by tag
    Given I have published an article with a unique tag
    When I send a request to list articles with that tag
    Then the response status code should be 200
    And the article list should contain only the published article

  Scenario: Update the title of an article
    Given I have published an article
    When I send a request to update the article title to a new unique title
    Then the response status code should be 200
    And the response article title should be the new title
    And the article should be stored in the database with a slug derived from its title

  @smoke
  Scenario: Delete an article
    Given I have published an article
    When I send a request to delete the article
    Then the response status code should be 200
    And the response message should contain "Article deleted successfully"
    And the article should be removed from the database

  Scenario Outline: Fail to <action> an article the user did not write
    Given I have published an article
    When "articleReader@mail.com" with password "ArticleReader123!" sends a request to <action> the article
    Then the response status code should be 403
    And the response error should contain "You are not the author of this article"

    Examples:
      | action |
      | update |
      | delete |

  Scenario Outline: Fail to <action> an article that does not exist
    When I send a request to <action> the article with slug "no-such-article-slug"
    Then the response status code should be 404
    And the response error should contain "Article not found "

    Examples:
      | action |
      | get    |
      | update |
      | delete |
