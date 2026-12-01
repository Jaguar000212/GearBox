# GearBox tool UI redesign

The screenshots are references for visual hierarchy and interaction, not instructions to add the sample apps’ features. GearBox uses its own Android Material color roles, dark and dynamic color, back/navigation, labels, and privacy boundaries.

## Implementation and verification

The UI pass reviewed all 62 routes. Changes are on `main` in [PR #121](https://github.com/Jaguar000212/GearBox/pull/121) through [PR #130](https://github.com/Jaguar000212/GearBox/pull/130), with the final tree verified at [`f62bf0f`](https://github.com/Jaguar000212/GearBox/commit/f62bf0fa03c2e193d015d21773cb75264c013053). Screens with a clear primary action were kept rather than restyled for consistency alone.

Android build, lint and JVM tests passed. Focused Image Studio emulator checks passed on API 30. This does not certify real camera, microphone, sensor, or accessibility behavior, and the UI pass did not publish a Preview. For the physical-device pass, use the [short checklist](testing-guide.md#gearbox-ui-refresh-device-check).

## Shared decisions

- Give every screen one thing to look at first: the reading, the current task, or the result. Keep the one action most likely to be next nearby.
- Prefer standard Material buttons, chips, segmented controls and dialogs. Use custom drawing for real instruments such as a compass or pitch gauge. Never encode a state by color alone.
- Put short, actionable guidance under the relevant control. Keep validation and material warnings on screen. Put long explanations under **Tool information** or **Data**.
- Use big readable numbers, meaningful units, distinct but related cards, and predictable placement. Keep labels visible at larger font sizes and in narrow, landscape and RTL layouts; use a text equivalent for charts, dials and colors.
- Do not loosen explicit camera/microphone starts, local memory preferences, export confirmation, or draft replacement protection. Empty and unavailable readings must not look like zero.

## Catalog walkthrough

These groups cover all 62 tools for implementation and QA. They do not change the app’s categories or navigation.

| Screen pattern | Tools | What to check |
| --- | --- | --- |
| Live instruments | Compass, Pitch Tuner, Light Meter, Sound-level Meter, Barometer, Proximity Checker, Bubble Level, Battery Information, Sensor Checker, Screen Ruler, Flashlight | One big reading or direct control. Put live status and unit next to it; add a legible scale only if it helps interpret real data. Use a compact panel for device details. Do not imply calibration, true north, hearing exposure, or estimated capacity when the device does not provide it. |
| Camera and image | Magnifier, Barcode / QR Scanner, Image Studio, QR Generator, Color Picker, Color Blend | Preview-first. Controls next to the object they affect; options in a sheet, not an instruction wall. Live camera starts only on purpose. QR formats and exports use plainly named options and explicit review. |
| Numbers and conversion | Average, Loan, Age, Geometry, Percentage, Ratios, BMI, Tip, Discount, GST, Fuel Cost, Base Converter, Unit Converter, Number to Words, Number to Roman, Decimal to Fraction, Scientific Calculator, Aspect Ratio, Bill Splitter | Readable inputs and results, one next action, field-level error messages, related inputs grouped. Give results typographic weight. Keep limitations such as estimates, assumptions and health/tax context near the result where material. |
| Time and date | Date Calculator, Days Until, Deadline Planner, Time Zone Converter, Business-day Planner, Focus Timer, Timer / Stopwatch | Show dates and active clocks as the main result. Show only inputs relevant to the mode, situate day breaks and warnings close to the value, and keep Start/Stop/reset intentional. |
| Text and private utilities | Structured Formatter, Text Diff, Text Tools, Morse / Binary, Hash Generator, Password Generator | Distinguish editor and output, use plain action names, show only matching mode fields, retain existing privacy and sensitive Copy/Share protections. |
| Play and decide | Random Number, Tambola, Flip Coin, Spin the Bottle, Rock Paper Scissors, Dice, One of Two, Team Picker, Tic-Tac-Toe, Counter, Scoreboard, Chess Scoreboard, Decision Matrix | Use direct tap targets with the last roll, move, count or score prominent. Place reset/undo in a consistent position. Do not add settings to the first-use path. |

## Sequence

1. Compass establishes the large readable instrument pattern, with a rotating scale and a secondary Data view.
2. Apply the pattern to the remaining device samples (Pitch Tuner, Light Meter, Sound-level Meter, Battery Information and Sensor Checker). Use only the actual live signals the app already has. Keep permission and unavailable states as first-class screens. Battery uses a device-reported charge ring and quick-read tiles. Sensor Checker labels unavailable choices before selection and reveals readings only after an explicit start; it does not buffer sample history.
3. Rework the camera tools around the preview: Magnifier keeps zoom and freeze near the viewfinder, Barcode / QR Scanner adds a decorative aiming guide, and QR Generator offers Text and Website entry without changing the saved payload. Then walk the remaining utility, time, text and game routes. Reuse the shared patterns where they help; leave a clear screen alone instead of adding decoration just to change it.
4. Verify narrow and wide layout, enlarged text, TalkBack, dark/dynamic themes, offline behavior, denial and unavailable hardware. Use the [testing guide](testing-guide.md) for specific checks.

### Remaining device instruments

Barometer shows air pressure before the optional altitude estimate. Proximity makes near/far the headline, with the device-reported value secondary. Bubble Level keeps the dial and tolerance ahead of Angle Finder and its zero controls. Screen Ruler and Flashlight already have direct, labeled controls and retain their layouts; confirm them in the device walkthrough.

### Image and color tools

Image Studio starts with the source picker; collage sources stay in one compact gallery and the generated file gets a distinct Export preview card. Color Picker keeps the active swatch and current HEX up front and lets editing come before the saved palette. Color Blend gives the output swatch visual emphasis without changing the explicit Blend step or invalidation.

### Calculators and converters

Reviewed the 19 number and conversion routes. Base Converter now gives each base its own labeled value; Loan Calculator makes the estimated monthly repayment prominent; Scientific Calculator offers an optional starter expression and separates the answer from its full calculation summary. The shared label/value row stacks when narrow or at large text. The other 16 screens already distinguish their inputs and result or explicit calculation step: keep their current flows and verify those patterns in the testing guide. Formulas, rounding, history and copied/shared payloads are unchanged.

### Date and timer tools

Reviewed Date Calculator, Days Until, Deadline Planner, Time Zone Converter, Business-day Planner, Focus Timer, and Timer / Stopwatch. Focus Timer puts the current phase and countdown together; Deadline Planner surfaces the planned start date; Time Zone Converter makes the destination time and calendar date prominent, retaining the day-shift label and full conversion. Date Calculator, Days Until, Business-day Planner, and Timer / Stopwatch already keep the date/result or live clock visible with contextual controls. No changes to timer state, reminder scheduling, DST handling, or retention.

### Text and privacy tools

Reviewed Structured Formatter, Text Diff, Text Tools, Morse / Binary, Hash Generator and Password Generator. Formatter shows language-specific input examples and uses a code-friendly keyboard; Diff keeps explicit added/removed/equal labels and adds high-contrast row treatment; Text Tools puts the transformed text before Copy/Share; Hash separates editor and digest on wider screens. Morse / Binary and Password Generator already have distinct input-to-result flows and keep them. Changes do not alter local processing, retention, reviewed sharing, or sensitive clipboard behavior.

### Play, randomizers and decisions

Reviewed all 13 routes in this family. Dice puts Roll above the growing result; Tambola puts Call directly under the current number; Counter places counting controls before export actions; Team Picker groups its modes and puts participant editing ahead of drawing; Decision Matrix shows the top option or a tie before the complete report. Random Number, Flip Coin, Spin the Bottle, Rock Paper Scissors, One of Two, Tic-Tac-Toe, Scoreboard and Chess Scoreboard already present a clear primary interaction or game display. Randomness, scoring, resets, and retention are unchanged.

The six walkthrough groups cover 62 routes (11 instrument, 6 camera/image, 19 numeric, 7 date/time, 6 text/privacy, 13 play/decision). Source review and CI are not substitutes for the real-device checks in the testing guide.
