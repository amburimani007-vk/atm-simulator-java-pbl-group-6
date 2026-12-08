# Setup and Execution Guide for ATM Simulator

## 1. Install Java 21 LTS and JavaFX 21

1. Download a **JDK 21** installer or archive for your operating system and processor. Use [Oracle Java SE 21](https://www.oracle.com/java/technologies/javase/jdk21-archive-downloads.html) or [Eclipse Temurin 21](https://adoptium.net/temurin/releases/?version=21).
2. Run the installer or unpack the archive. Set `JAVA_HOME` to the JDK root and put its `bin` directory ahead of older Java versions on `PATH`. On macOS, for an installed JDK, run `export JAVA_HOME="$(/usr/libexec/java_home -v 21)"` followed by `export PATH="$JAVA_HOME/bin:$PATH"`.
3. Download the **JavaFX 21 SDK** from [Gluon](https://gluonhq.com/products/javafx/). Select the same OS and CPU architecture as your JDK. Apple silicon uses macOS AArch64, and Intel Macs use macOS x64. Extract the SDK. Its `lib` folder should contain `javafx.controls.jar`.
4. Open a fresh terminal. Both commands below should report version 21.

```text
java -version
javac -version
```

## 2. Set up the project directory

Keep the five Java files, `style.css` and the `data` folder together under `ATMSimulator`. Open a terminal in that folder. Update each example path to the actual location of your SDK's `lib` directory. `javafx.controls` resolves the required JavaFX Base and Graphics modules automatically.

## 3. Compile and run

### Windows Command Prompt

```bat
cd /d "C:\path\to\ATMSimulator"
set "PATH_TO_FX=C:\javafx-sdk-21\lib"
if not exist out mkdir out
javac --release 21 -encoding UTF-8 --module-path "%PATH_TO_FX%" --add-modules javafx.controls -d out *.java
java --module-path "%PATH_TO_FX%" --add-modules javafx.controls -cp "out;." ATMSimulatorApp
```

### Windows PowerShell

```powershell
Set-Location "C:\path\to\ATMSimulator"
$env:PATH_TO_FX = 'C:\javafx-sdk-21\lib'
New-Item -ItemType Directory -Force out | Out-Null
$sources = (Get-ChildItem -File -Filter '*.java').Name
javac --release 21 -encoding UTF-8 --module-path "$env:PATH_TO_FX" --add-modules javafx.controls -d out $sources
java --module-path "$env:PATH_TO_FX" --add-modules javafx.controls -cp "out;." ATMSimulatorApp
```

### Linux and macOS terminal

```bash
cd "/path/to/ATMSimulator"
export PATH_TO_FX="/path/to/javafx-sdk-21/lib"
mkdir -p out
javac --release 21 -encoding UTF-8 --module-path "$PATH_TO_FX" --add-modules javafx.controls -d out *.java
java --module-path "$PATH_TO_FX" --add-modules javafx.controls -cp "out:." ATMSimulatorApp
```

A build normally produces no terminal output. If compilation reports an error, resolve it before running the application. On Linux, start from a graphical desktop session with the platform libraries required by JavaFX. See the [OpenJFX setup documentation](https://openjfx.io/openjfx-docs/).

## 4. Run using IntelliJ IDEA

1. Open the existing folder as a plain Java project. Select JDK 21 in **File → Project Structure → Project** and mark the project folder as a Sources Root under **Modules → Sources**.
2. Under **Project Structure → Libraries**, add the JavaFX SDK's `lib` folder as a Java library and attach it to the module.
3. Add an **Application** run configuration for `ATMSimulatorApp`. Set its working directory to the folder containing `style.css`.
4. Under **Modify options → Add VM options**, enter `--module-path "/actual/path/to/javafx-sdk-21/lib" --add-modules javafx.controls`. On Windows, the quoted path can be `C:\javafx-sdk-21\lib`.
5. Run the configuration.

## 5. Run using Visual Studio Code

Install Microsoft's **Extension Pack for Java** and open the `ATMSimulator` folder. Select JDK 21 for the unmanaged folder through **Java: Configure Java Runtime**. For editing and debugging, create these two files under a local `.vscode` directory. Replace the SDK path in both. Forward slashes also work in Windows paths such as `C:/javafx-sdk-21/lib`.

`settings.json`

```json
{
  "java.project.sourcePaths": ["."],
  "java.project.outputPath": "out",
  "java.project.referencedLibraries": ["/actual/path/to/javafx-sdk-21/lib/*.jar"]
}
```

`launch.json`

```json
{
  "version": "0.2.0",
  "configurations": [
    {
      "type": "java",
      "name": "Run ATM Simulator",
      "request": "launch",
      "mainClass": "ATMSimulatorApp",
      "cwd": "${workspaceFolder}",
      "vmArgs": "--module-path \"/actual/path/to/javafx-sdk-21/lib\" --add-modules javafx.controls"
    }
  ]
}
```

Select **Run ATM Simulator** in Run and Debug. The commands in section 3 also work in the integrated terminal. [OpenJFX IDE setup](https://openjfx.io/openjfx-docs/).

## 6. Demo login

| Account number | Holder | Initial PIN | Initial balance |
| --- | --- | --- | ---: |
| 10010001 | Student One | 1234 | ₹10,000.00 |
| 10010002 | Student Two | 5678 | ₹5,000.00 |

PIN and balance changes persist in this project copy. To start a separate practice run, copy the project into a new folder and use a new, empty `data` directory in that copy.

## 7. Troubleshooting

| Message or symptom | What to check |
| --- | --- |
| `javac` is missing or reports a version below 21 | Install a JDK and check `JAVA_HOME` and `PATH`. |
| `module not found: javafx.controls` or JavaFX runtime components are missing | Use the JavaFX SDK's actual `lib` path and include `--add-modules javafx.controls` in the compile and run commands. |
| `Could not find or load main class ATMSimulatorApp` | Compile into `out` first and use the classpath shown for your operating system. |
| Native library or display error | Match JavaFX to the OS, JDK architecture and desktop session. |
| Unstyled interface or unfamiliar balances | Run from the folder containing `style.css` and the intended `data` directory. |
| Local records unavailable | Close any other instance using the same folder. Check file permissions and restore a matching CSV pair from a backup if a file is missing or damaged. |
| Local file error during a transaction | Reopen the application and check the latest balance and Mini Statement before retrying. Keep `pending.csv` in place if present so recovery can finish. |
| Unsupported atomic move | Use a writable local file system that supports atomic file replacement. |
