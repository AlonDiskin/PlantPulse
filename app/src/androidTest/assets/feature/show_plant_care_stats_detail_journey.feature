Feature: User journey scenario to show plant diagnostics results in detail screen.

  Scenario: Plant care stats shown
    Given user has plants in his garden
    When he open app from device home
    And open garden screen
    And select to view first listed plant detail
    When he schedule water reminder for plant
    And Save current light diagnostic for plant
    When he open plant detail screen
    Then app should show that plant has a scheduled reminder
    And Latest light diagnostic status