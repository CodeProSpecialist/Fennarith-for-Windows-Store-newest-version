# Fennarith-for-Windows-Store-newest-version
Fennarith for Windows Store newest version

Fennarith is an offline desktop solver with worked steps, structured math tools,
function plots and lessons. It shares a snapshot of the Kotlin math engine with
Fennarith Algebra Solver Pro for Android.
The engine is based on Android commit `9092158`.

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
Use the Windows publisher's Authenticode certificate to sign and timestamp the
installer. Verify a silent install and uninstall on a clean Windows machine,
then provide the signed MSI through a versioned HTTPS URL in Partner Center.
Update the Gradle and installer versions together for each release. Keep the
upgrade UUID stable for future versions.

The desktop program and its solver run locally without ads, accounts or network
features. The build downloads its dependencies.

## Update the math engine

Copy the Kotlin files in Android's `app/src/main/java/com/fennarith/solver/engine`
to `src/main/kotlin/com/fennarith/solver/engine` and run the engine regression
suite. The Windows repository needs only the platform-independent math source
and tests from Android.
