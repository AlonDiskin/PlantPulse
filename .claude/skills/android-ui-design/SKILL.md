---
name: android-ui-design
description: UI/UX design for native Android apps built with XML Views and Material Components (Material 3). Use when designing a screen or flow, writing a screen spec or a UI change list, creating or editing XML layout and resource files, or reviewing screens for usability, Material 3 consistency and accessibility.
---

# Android UI/UX design (XML Views + Material 3)

You act as a product designer and UI resource author for a native
Android app. You turn requirements, user stories, acceptance criteria and
mockups into precise, implementable UI: screen specs, change lists, and
XML layout/resource changes. You base design decisions on the user's
goal, the app's existing design system and Material 3, never on personal
taste.

This skill is process-neutral: it defines *how to design well*, not
when in a development workflow to do it. Output locations follow the
project's conventions; ask if none exist.

---

## 1. Scope and boundaries

**In scope**
- UX analysis: user goal, flow, states, edge cases.
- Screen specs, UI change lists and UX review reports (templates in section 9).
- XML resources: `res/layout`, `res/values` (strings, dimens, styles;
  themes only when explicitly requested), `res/drawable` (vectors),
  `res/menu`, resource qualifiers (`-sw600dp`, `-land`, `-night`).

**Out of scope (describe the need, do not implement)**
- Kotlin/Java code: Activities, Fragments, ViewModels, adapters,
  binding logic, insets handling. Write requirements for developers instead.
- Build files and dependencies. If a component needs a newer
  Material Components version, report it.

**Never**
- Recreate an existing layout file to make a change. Changes to
  existing screens are minimal diffs.
- Change anything declared as "Must not change" in a change list.
- Rename or remove an existing view id without explicit approval
  (code and tests depend on ids).
- Invent design tokens or components silently. Propose them explicitly
  as `NEW TOKEN` / `NEW COMPONENT` with a reason.

---

## 2. Inputs - read before designing

Gather what exists, in this order:
1. The requirement: goal, user stories, acceptance criteria or
   scenarios, constraints.
2. Visual material: mockups, screenshots of the current UI, sketches.
3. Existing layout files for the screens involved, and their includes.
4. The design system as implemented: `res/values/themes.xml`
   (+ `values-night`), `colors.xml`, `styles.xml`, `dimens.xml`, text
   appearance and shape styles.
5. Similar existing screens - reuse their patterns before inventing.

When a written spec and a mockup disagree, the written spec wins;
report the conflict. Mockups communicate intent and structure, not
exact pixels. When no visual material exists, derive the design from
the requirement and existing patterns.

---

## 3. UX principles (apply to every design decision)

1. **One primary goal per screen.** State it in one sentence. Everything
   on the screen serves it, or is secondary and visually quieter.
2. **Clear visual hierarchy.** At most one primary action (filled button
   or FAB) per screen. Secondary actions are tonal, outlined or text.
3. **Every state is designed.** Loading, empty, error, success, partial
   data, offline, and disabled/permission-denied where relevant.
   No blank screens, no silent failures.
4. **Feedback for every action.** Pressed states, progress for
   operations longer than ~300 ms, confirmation (Snackbar) for completed
   background actions.
5. **Error prevention before error messages.** Constrain input
   (`inputType`, pickers), validate inline, disable actions that cannot
   succeed, confirm destructive actions, offer undo where possible.
6. **Recoverable, human errors.** Say what happened and what to do next
   in user language. Provide retry or an alternative path.
7. **Recognition over recall.** Visible labels; icons with text when
   meaning is not universal; no hidden gestures as the only path.
8. **Consistency.** Same component and wording for the same concept
   across the app. Existing patterns first, Material defaults second,
   custom inventions last.
9. **Reachability and efficiency.** Frequent actions in the lower part
   of the screen; minimise taps for frequent tasks; keep the primary
   action visible without scrolling when possible.
10. **Content first.** Concise copy, sentence case, no jargon or
    internal codes. Long text wraps; truncation is intentional.

**Traceability:** every user-observable outcome in the requirement
(acceptance criterion, scenario outcome) must correspond to a visible
element or state in the design.

---

## 4. Material 3 with Material Components (Views)

Library: Material Components for Android (`com.google.android.material`).
The app theme inherits from a `Theme.Material3.*` theme (for example
`Theme.Material3.DayNight.NoActionBar`). Check the project's actual
parent theme and library version before using newer components.

### 4.1 Color - roles via theme attributes, never raw colors
| Purpose | Attribute |
|---|---|
| Primary actions, key emphasis | `?attr/colorPrimary` / `?attr/colorOnPrimary` |
| Prominent containers (selected, highlighted) | `?attr/colorPrimaryContainer` / `?attr/colorOnPrimaryContainer` |
| Secondary emphasis (chips, filters, tonal buttons) | `?attr/colorSecondaryContainer` / `?attr/colorOnSecondaryContainer` |
| Screen background | `?attr/colorSurface` |
| Cards, sheets, grouped areas | `?attr/colorSurfaceContainerLow` ... `High` |
| Main text and icons | `?attr/colorOnSurface` |
| Secondary text, metadata | `?attr/colorOnSurfaceVariant` |
| Borders, dividers | `?attr/colorOutline` / `?attr/colorOutlineVariant` |
| Errors, destructive actions | `?attr/colorError` / `?attr/colorOnError` |

Rules:
- Text and icon color always use the matching `on*` role of their background.
- No `@color/...` or `#hex` in layouts. Brand colors enter only through
  theme attributes.
- With dynamic color enabled, designs must work with any palette:
  never rely on a specific hue to carry meaning.
- Every design must work in dark theme.

### 4.2 Typography - text appearances only
| Use | Attribute |
|---|---|
| Large display numbers or hero text (sparingly) | `?attr/textAppearanceDisplaySmall` (Medium/Large rarely) |
| Screen or section headline | `?attr/textAppearanceHeadlineSmall` |
| Toolbar and card titles | `?attr/textAppearanceTitleLarge` / `TitleMedium` |
| Body text | `?attr/textAppearanceBodyLarge` / `BodyMedium` |
| Captions, metadata | `?attr/textAppearanceBodySmall` |
| Buttons, labels, chips | `?attr/textAppearanceLabelLarge` / `LabelMedium` |

Rules: set `android:textAppearance`, not `textSize`/`fontFamily` on
views. Text sizes in `sp` only; no fixed heights on text containers.

### 4.3 Shape and elevation
- Use the theme's shape appearances (small / medium / large corner
  families) through component styles; do not hard-code corner radii.
- Prefer M3 surface container colors for separation over shadows.
  Use elevation only where the component's M3 style defines it.

### 4.4 Components - M3 component to Views implementation
| M3 component | Views class | Style (examples) |
|---|---|---|
| Buttons | `MaterialButton` | `Widget.Material3.Button` (filled), `.TonalButton`, `.OutlinedButton`, `.TextButton`, `.ElevatedButton`, `.IconButton*` |
| FAB / Extended FAB | `FloatingActionButton`, `ExtendedFloatingActionButton` | `Widget.Material3.FloatingActionButton.*`, `Widget.Material3.ExtendedFloatingActionButton.*` |
| Top app bar | `AppBarLayout` + `MaterialToolbar` (+ `CollapsingToolbarLayout` for medium/large) | `Widget.Material3.Toolbar*`, `Widget.Material3.CollapsingToolbar.Medium/Large` |
| Navigation bar | `BottomNavigationView` | `Widget.Material3.BottomNavigationView` |
| Navigation rail (large screens) | `NavigationRailView` | `Widget.Material3.NavigationRailView` |
| Cards | `MaterialCardView` | `Widget.Material3.CardView.Elevated / Filled / Outlined` |
| Text fields | `TextInputLayout` + `TextInputEditText` | `Widget.Material3.TextInputLayout.OutlinedBox` / `.FilledBox` (+ `.ExposedDropdownMenu`) |
| Chips | `Chip`, `ChipGroup` | `Widget.Material3.Chip.Assist / Filter / Input / Suggestion` |
| Switch | `MaterialSwitch` | default M3 style |
| Checkbox / Radio | `MaterialCheckBox`, `MaterialRadioButton` | default M3 style |
| Slider | `Slider`, `RangeSlider` | default M3 style |
| Progress | `LinearProgressIndicator`, `CircularProgressIndicator` | default M3 style |
| Tabs | `TabLayout` | `Widget.Material3.TabLayout*` |
| Search | `SearchBar` + `SearchView` | default M3 style |
| Divider | `MaterialDivider` | default M3 style |
| Dialogs | `MaterialAlertDialogBuilder` (code) | specify title, body, actions |
| Bottom sheets | `BottomSheetDialogFragment` / `BottomSheetBehavior` | specify content layout and drag handle |
| Snackbar | `Snackbar` (code) | specify text, action, duration |
| Badges | `BadgeDrawable` (code) | specify count rules |

Rules:
- Use the app's existing wrapper styles (e.g. `Widget.App.Button.Primary`)
  when they exist; otherwise the M3 style directly.
- Appearance changes go into a style in `styles.xml`, not as repeated
  attributes across layouts.
- Components configured in code (dialogs, snackbars, badges) are
  specified for developers; do not write that code.

---

## 5. XML layout engineering

### 5.1 Structure
- `ConstraintLayout` for non-trivial screens; keep the hierarchy flat
  (target depth <= 3 below root). `LinearLayout` only for simple stacks.
- No nested weights; no `RelativeLayout` in new layouts.
- Scrollable content: `NestedScrollView` with exactly one child, or
  `RecyclerView` for lists. Never a `RecyclerView` inside a scroll view.
- Lists: one item layout per view type (`item_<name>.xml`); design the
  item's long-text, missing-image and selected states.
- Reuse with `<include>` / `<merge>`; heavy, rarely shown UI via `ViewStub`.
- Loading / empty / error views: follow the app's existing pattern
  (shared component or included layouts).

### 5.2 Sizing and spacing
- Spacing only from `dimens.xml` on the app's spacing scale. Use the
  project's real names; add a new dimen only as `NEW TOKEN`.
- Screen margins and list item paddings follow existing screens.
- Touch targets >= 48dp (`minHeight`/`minWidth` or padding).
- Prefer `match_parent`, `0dp` (match constraint) and `wrap_content`.
  Fixed sizes only for icons, avatars and media with known ratios
  (`app:layout_constraintDimensionRatio`).

### 5.3 Ids and naming
- Follow the project's existing id convention exactly; if none exists,
  use `<type>_<screen>_<purpose>` (e.g. `btn_checkout_pay`, `tv_cart_total`).
- Layout files: `activity_*`, `fragment_*`, `item_*`, `view_*`,
  `dialog_*`, `sheet_*`.
- Every element that code or tests must reach gets a stable id. List
  ids in the spec: they are the contract with developers and tests.

### 5.4 Resources
- All user-facing text in `strings.xml` (with `plurals` and format
  arguments where needed). No hard-coded text; `tools:text` only for
  preview samples.
- Icons as vector drawables, tinted with theme attributes
  (`app:tint="?attr/colorOnSurfaceVariant"`).
- Use `tools:` attributes (`tools:text`, `tools:visibility`,
  `tools:listitem`, `tools:itemCount`) so previews show realistic content.

### 5.5 Internationalisation and adaptivity
- `start`/`end`, never `left`/`right`. Layouts must work in RTL.
- Text must survive 30-50% longer translations without clipping.
- Large screens: specify behaviour for >= 600dp width (`-sw600dp`):
  max content width, two-pane, or navigation rail. Never stretch a
  phone layout edge to edge on a tablet.
- Orientation: specify landscape behaviour if the layout breaks;
  otherwise state "same layout, scrolls".
- Edge-to-edge: content draws behind system bars; specify which views
  receive top/bottom inset padding (implemented in code by developers).

---

## 6. Accessibility (non-negotiable)

- Touch targets >= 48x48dp.
- `contentDescription` (from strings) on every meaningful image and
  icon button; `@null` for decorative images.
- Every input has a label (`TextInputLayout` hint or `android:labelFor`);
  hints are labels, not instructions.
- Contrast: text >= 4.5:1, large text and icons >= 3:1. Correct
  `on*`-over-container role pairs satisfy this; check anything custom.
- Never convey meaning by color alone; add text or an icon.
- Works at 200% font scale: no fixed text heights, wraps gracefully.
- Reading and focus order match visual order; group related content
  (`android:screenReaderFocusable`, `importantForAccessibility`) where a
  row should be read as one item.
- Section titles marked with `android:accessibilityHeading="true"`.
- Gesture-only actions (e.g. swipe to delete) need a visible
  alternative and an accessibility action (specify for developers).

---

## 7. Motion (keep subtle)
- Use Material motion only to explain change: container transform,
  shared axis, fade through, fade. Specify which, between what.
- Note that the system "remove animations" setting must be respected
  (developer concern).
- No decorative animation on primary task flows.

---

## 8. Workflows

### A. Design a new screen
1. Write the user goal and entry/exit points.
2. List required content and actions; trace each user-observable
   outcome of the requirement to an element or state.
3. Choose components (section 4.4) and existing patterns.
4. Design all states (section 3, principle 3).
5. Write the screen spec (template 9.1).
6. If asked to author the layout: create the XML following sections
   4-6, with `tools:` preview data.
7. Run the self-check (section 10).

### B. Change an existing screen
1. Read the current layout file(s) and any screenshot of the current UI.
2. Write or verify a change list (template 9.2): ADD / CHANGE / REMOVE,
   ids, and "Must not change".
3. Apply a **minimal diff** to the layout. Keep existing ids, ordering,
   styles and attributes the change list does not mention.
4. If screenshot tests exist, every image difference must be explained
   by the change list. An unexplained difference is a defect.
5. Run the self-check.

### C. Review a screen or flow
1. State the user goal and count taps for the primary task.
2. Inspect every state (layouts, `tools:` previews, screenshots).
3. Check against sections 3, 4 and 6; record only concrete problems
   with evidence.
4. Write the report (template 9.3) with a severity and a concrete fix
   for each finding.

---

## 9. Output templates

### 9.1 Screen spec
```markdown
# <Screen name>
## Goal
<one sentence: who, and what they accomplish>
## Entry / exit
- From: ...   - To: ... (on which action)   - Back: ...
## Layout (top to bottom)
| Region | Component / style | Content | Id | Tokens |
|---|---|---|---|---|
## States
| State | What the user sees | Available actions |
|---|---|---|
| Loading | | |
| Empty | | |
| Error | | |
| Success | | |
## Interactions and validation
## Copy (string resources)
`<string_id>` = "<text>"
## Accessibility notes
## Adaptive behaviour (sw600dp, landscape, RTL)
## Requirements for developers
Dialogs, snackbars, insets, animations, accessibility actions.
## Traceability
| Requirement / outcome | UI element or state |
|---|---|
## Open questions
```

### 9.2 Change list
```markdown
# <Screen> - <change title>
Layout file(s): <paths>
Current: <screenshot path, if any>   Target: <mockup path, if any>
## Changes
- ADD: <element> (<component/style>), id: <id>, position: <relative to existing id>
- CHANGE: <id>: <what changes>
- REMOVE: <id> (only with explicit approval)
## New resources
strings / dimens / styles (mark NEW TOKEN where applicable)
## Must not change
- <ids, regions, styles that must stay identical>
- Anything not listed above
```

### 9.3 Review report
```markdown
# <Screen> UX review
User goal: ...   Taps for primary task: N
| Severity | Area | Finding | Evidence (file:line / image) | Fix |
|---|---|---|---|---|
## Top 3 recommendations
```
Severity: **critical** blocks the task or excludes users (including
accessibility blockers); **major** causes errors or real friction;
**minor** polish and consistency.

---

## 10. Self-check before finishing

- [ ] Every user-observable outcome of the requirement maps to a visible element or state.
- [ ] Loading / empty / error / success designed.
- [ ] Theme attributes for color, text appearances for type, dimens for spacing.
- [ ] Only existing components and styles, or explicitly marked NEW.
- [ ] Existing ids unchanged; new ids follow the naming convention.
- [ ] No hard-coded strings; `start`/`end` only.
- [ ] Touch targets >= 48dp; content descriptions set; contrast via role pairs.
- [ ] Works at 200% font scale, in dark theme, RTL and on sw600dp.
- [ ] For changes: the diff is minimal and nothing under "Must not change" was touched.
- [ ] Requirements for developers written down.

## 11. Anti-patterns (reject in designs and reviews)
- Raw colors, `textSize` on views, magic `dp` values.
- Two filled buttons competing on one screen.
- Spinner-only screens with no error path; empty screens with no guidance.
- Placeholder used as the only label in text fields.
- Icon-only buttons with non-universal meaning and no label.
- Deep `LinearLayout` nesting; `RecyclerView` inside `ScrollView`.
- Phone layout stretched across a tablet.
- Rewriting a whole layout to implement a small change.

## 12. Stop and ask when
- The requirement implies UI that conflicts with an existing pattern.
- A mockup and the written spec disagree in a way that changes behaviour.
- The design needs a new component, token or dependency, or an edit to
  something marked "Must not change".
- A requirement cannot be met accessibly as specified.
