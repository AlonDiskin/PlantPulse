Feature: User journey scenario to show plant diagnostics results in detail screen.

  Scenario: Plant care stats shown
    Given user has plant in his garden
    And plant has saved light diagnostic
    And scheduled reminder
    When he open app from device home
    And open garden screen
    And select to view first listed plant detail
    Then app should show that plant has a scheduled reminder
    And Latest light diagnostic status