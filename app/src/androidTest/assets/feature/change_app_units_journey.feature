Feature: User journey scenario to select a different unit system in app preferences

  Scenario: Unit system changed
    Given user has not changed unit system before
    And he has a plant in his garden
    When user open app from device home
    And open settings screen
    When he open the unit system preference selection menu
    Then app should show current selected system as "Metric"
    When he select the "Imperial" unit system
    Then app should change unit system to "Imperial"
    When he open his garden plant detail screen
    Then app should show its units data as imperial