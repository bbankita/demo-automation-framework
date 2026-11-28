@ui @conduit @articles
Feature: Article authoring
  As an author
  I want to write, edit and delete my articles

  Background:
    Given I am authenticated as user "standardConduitUser"

  @smoke
  Scenario: Author publishes an article with tags
    Given I am on the Editor page
    And I publish an article with:
      | title    | description   | body                                 | tags             |
      | <unique> | Short summary | Body in **markdown** with *emphasis* | selenium,testing |
    Then the article page should show the title, author as "standardConduitUser" and rendered body
    And the article should display the tags:
      | selenium |
      | testing  |

  Scenario: Author edits an existing article
    Given I have published an article
    And I am on the Article Page
    When I change the article title to a new unique title
    Then the article page should show the new title
    And the article should be reachable at its updated URL

  @smoke
  Scenario: Author deletes an article
    Given I have published an article
    And I am on the Article Page
    When I click button to delete the article from the article page
    Then I should see a delete article confirmation alert
    When I confirm the deletion
    Then I should be redirected to the home page
    And the article should no longer exist
    And the article should no longer appear in the profile

  Scenario: Publishing without a title shows a validation error
    Given I am on the Editor page
    When I try to publish an article without a title
    Then the title should be flagged as required
    And the user should remain on the editor page

#  Scenario: Non-author does not see edit or delete controls
#    Given another user has published an article via the API
#    When the user opens that article
#    Then the "Edit Article" and "Delete Article" buttons should not be displayed