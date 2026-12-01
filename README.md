# Fennarith-for-Windows-Store-newest-version
Fennarith for Windows Store newest version

Fennarith is an offline desktop solver with worked steps, structured math tools,
function plots and lessons. It shares a snapshot of the Kotlin math engine with
Fennarith Algebra Solver Pro for Android.
The engine is based on Android commit `9092158`.

## College Math

The College Math tab contains 800 numbered computational challenges for each
of 61 course tracks. Pick a course and problem, then show the computed answer
and method. Challenges are reproducible variants of defined problem families,
such as modular exponentiation, heat-equation eigenmodes, matrix determinants
and higher-order residues. Proof and capstone tracks use computational tasks
such as finding counterexamples or checking an identity on a concrete input.

For custom inputs, the Tools tab includes exact binomial coefficients, modular
powers and integer matrix determinants alongside the existing calculators.
The test suite runs all 48,800 challenge prompts and checks additional known
answers. These exercises cover selected methods within each course.

## Screenshots

Fennarith opens in a 1024 × 768 window (smaller screens get 96% of the space).

**Calculator** — equation solver, fraction entry, conversions, quick operations, memory A/B/C and a keypad with MC/MR/M+/M−
![Calculator](docs/screenshots/calculator.png)

**Solve** — answer cards with steps, Copy to paper and Check my answer, beside the neon keypad (Matrices, Calculus, Greek, Advanced)
![Solve](docs/screenshots/solve.png)

**Math Tutor** — quick topics, step-by-step solutions, live graph, formula reference, lessons and course progress
![Math Tutor](docs/screenshots/math-tutor.png)

**Graphing**
![Graphing](docs/screenshots/graphing.png)

**Tools**
![Tools](docs/screenshots/tools.png)

**College Math**
![College Math](docs/screenshots/college-math.png)

**Formulas** and **Reference**
![Formulas](docs/screenshots/formulas.png)
![Reference](docs/screenshots/reference.png)

**💡 Show Tips** and **➡ Helpful Next Step info** are in the header on every page. Helpful Next Step info
reveals the solution to the problem you are working on one step at a time, so you can try each step first.
![Helpful Next Step info](docs/screenshots/next-step.png)

**Settings** — Microsoft Store license, Restore purchase, Check for updates, decimal places and About
![Settings](docs/screenshots/settings.png)

Fennarith for Windows has no ads and no Google AdMob code. It is a 30-day free
trial; after that it must be purchased from the Microsoft Store.

## Homework features (Solve tab)

Built for a long night of pencil-and-paper homework:

- **Enter solves**, Shift+Enter adds a line. The equation box holds 800 lines
  of 500 characters and scrolls; the whole input side scrolls too.
- **Problem #** labels each answer card (#14, #15, ...) and counts up.
- **✍ Copy to paper** shows one step at a time in very large text
  (Back/Next, arrow keys or Space).
- **My answer / Check it** checks the answer you got on paper: solutions as
  sets of values, expressions by value, integrals up to the constant C.
- **A− / A+** answer text size, **study clock** with a problems-done count
  and a break reminder every 50 minutes.
- **Saved history**: the session comes back when Fennarith reopens.
  **Save / Print homework** writes a printable page to Documents.
- **How do I type this?** shows typing examples.
- The Android app's keypad, colours and answer-card feed, plus Pop Out Math
  Keyboard.

## Free trial: remember this

**Fennarith has a 30-day free trial in the Microsoft Store, the same as Duskarith.**

- **Turn it on in Partner Center** for every submission: Pricing and
  availability > Free trial > **30 days**. The app does not decide the
  trial length; the Microsoft Store license does.
- **It needs the MSIX build** (`packaging\build-msix.ps1`). Microsoft Store
  trials, purchases and Restore purchase only exist for MSIX packages. The MSI
  build (`packaging\build-msi.ps1`) has no Store license, so it runs fully
  unlocked with no trial.
- **Days 1–29 are silent.** Not one message about the trial or buying until
  day 30. On day 30 the Settings page shows the days left and a reminder
  appears once a day.
- **When the trial ends**, a license window replaces the app with Buy
  Fennarith, Check license again and Restore purchase. Closing it asks first,
  then closes Fennarith.
- **The trial start** is saved once, never overwritten, in a hidden
  `.fennarith-trial` folder in the package's own data folder
  (`%LOCALAPPDATA%\Packages\<Fennarith package>\LocalState`).
- **Settings tab:** Restore purchase, Check for updates, and About, which
  opens the About window.
- **Store updates** are checked 15 seconds after start and every 15 minutes
  (within Duskarith's Store fetch limits); a found update shows "A new version
  of Fennarith is available" with Open Microsoft Store.
- Store checks run in a separate PowerShell helper (`store-helper.ps1`), so a
  Store problem can never crash Fennarith. A failed check keeps Fennarith
  running on the last good license.

## Build and run

With JDK 21 on PATH, run the following commands.

```powershell
.\gradlew.bat test
.\gradlew.bat run
```

The equivalent macOS or Linux commands are `./gradlew test` and `./gradlew run`.

## Build a Microsoft Store installer

**GitHub builds both installers.** Every push to main runs *Build Windows MSI*
and *Build Windows MSIX (Microsoft Store)*; download them from the run's
Artifacts. The MSIX is unsigned on purpose: Microsoft signs it when you submit
it. It uses Fennarith's Partner Center identity (Name
`DavidRoark.FennarithAlgebraSolverPro`, Publisher
`CN=28C55DE4-AEDA-474C-8D0D-12391530CEC3`, David Roark), also saved in
`packaging\msix\store-identity.txt`. Run the MSIX workflow by hand to choose
the version: the first upload is 1.0.0.0, and each later upload must be higher.

**For the free trial, submit the MSIX build:** run `.\packaging\build-msix.ps1`
(JDK 21 and the Windows 11 SDK 10.0.26100.0) and upload `build\Fennarith.msix`
in Partner Center. The MSI path below still works, but an MSI has no Microsoft
Store license, so it cannot have a free trial or Restore purchase.

This project uses the Microsoft Store's Win32 MSI submission path. On a Windows
build machine, install JDK 21 and WiX Toolset 3 and put both on PATH. Then run the packaging script.

```powershell
.\packaging\build-msi.ps1
```

The unsigned installer is written under `build/msi`. It includes a Java runtime.
The GitHub Actions workflow builds the x64 MSI and verifies silent installation
and uninstallation.

### Prepare a signed Store release

1. Use the packaging script's Gradle build and jpackage application options
   with `jpackage --type app-image` to generate the application image.
2. Verify Authenticode signatures on the PE files in that image. Sign any
   unsigned or untrusted files with a code-signing certificate trusted by
   Microsoft and timestamp the signatures.
3. Run `jpackage --type msi --app-image <image>` with the script's installer
   options. Sign and timestamp the resulting MSI, then verify silent
   installation and uninstallation on a clean Windows machine.
4. In Partner Center, use the EXE/MSI submission path and choose MSI and x64
   on the Packages page. Provide a direct, versioned HTTPS URL for the signed
   MSI. Microsoft Store uses `/qn` for MSI installations.
   [Microsoft package requirements](https://learn.microsoft.com/en-us/windows/apps/publish/publish-your-app/msi/app-package-requirements)

Update the Gradle and installer versions together for each release. Keep the
upgrade UUID stable for future versions.

The desktop program and its solver run locally without ads, accounts or network
features. The build downloads its dependencies.

## Update the math engine

Copy the Kotlin files in Android's `app/src/main/java/com/fennarith/solver/engine`
to `src/main/kotlin/com/fennarith/solver/engine` and run the engine regression
suite. The Windows repository needs only the platform-independent math source
and tests from Android.

## License

Copyright © 2026 David Roark.

Fennarith Algebra Solver Pro for Windows is free software: you can redistribute
it and/or modify it under the terms of the GNU General Public License as
published by the Free Software Foundation, version 3 of the License. It is
distributed WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See [LICENSE](LICENSE)
for the full text.

Fennarith includes the Symja math engine (matheclipse-core), also licensed
under GPL-3.0. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for all
third-party components and their licenses.
