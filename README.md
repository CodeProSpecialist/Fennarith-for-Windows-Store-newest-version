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

## Build and run

With JDK 21 on PATH, run the following commands.

```powershell
.\gradlew.bat test
.\gradlew.bat run
```

The equivalent macOS or Linux commands are `./gradlew test` and `./gradlew run`.

## Build a Microsoft Store installer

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
