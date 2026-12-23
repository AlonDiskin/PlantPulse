Feature: User journey scenario to select a different theme in app preferences

  Scenario: App theme changed
    Given user has not changed app theme before
    When user open app from device home
    And open settings screen
    When he open the app theme preference selection menu
    Then app should show current selected theme as "Light"
    When he select the "Dark" theme
    Then app should change app theme to "Dark"