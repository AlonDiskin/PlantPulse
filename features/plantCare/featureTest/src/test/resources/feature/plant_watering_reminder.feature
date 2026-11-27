Feature: User garden plants water reminder

  # Rule: show plant recommended watering

  @recommended-watering
  Scenario: Watering recommendation shown
    Given user has plant in his garden
    When he open water reminder scheduler screen for plant
    Then app should show the recommended watering for plant


  # Rule: provide watering reminder editing

  @new-reminder-scheduled
  Scenario: New reminder scheduled
    Given user has a plant in his garden
    And plant has no existing reminder
    When he open water reminder scheduler screen for plant
    Then app should show empty reminder editing fields
    When user select to create a reminder withe the message 'Water my Snake plant'
    And with repetition of once a week, at 12:00
    And with device default notification sound
    And select to schedule reminder
    Then app should schedule watering reminder according to user selected configuration

  @reschedule-existing-reminder
  Scenario Outline: Existing reminder rescheduled
    Given user has a plant in his garden
    And existing reminder for that plant
    When he open water reminder scheduler screen for plant
    Then app should show reminder edit with existing detail
    When user change reminder "<change_config>"
    And select to save changes
    Then app should reschedule existing app according to changes
    Examples:
      | change_config |
      | message       |
      | recurrence    |

  @cancel-reminder
  Scenario: Reminder canceled
    Given user has an existing scheduled reminder
    When he open water reminder scheduler screen for plant
    And select to cancel reminder
    Then app should cancel the scheduled reminder

  # Rule: reminder notification shown

  @notification-shown
  Scenario: Reminder notification shown
    Given user has a scheduled reminder
    When reminder scheduled time arrive
    Then device should show notification according to reminder settings
