# ATM Simulator Using JavaFX and File Handling

CSEL202 Java Programming PBL · Group 6 · VVITU

This desktop simulation supports demo account login, balance enquiry, deposits, withdrawals, mini statements, PIN changes and logout. It uses JavaFX and stores fictional account records and transactions in local CSV files.

## Run the application

Install Java 21 and a JavaFX 21 SDK for your platform. From the repository directory, set the JavaFX SDK library path and compile the five Java files. This example is for macOS or Linux.

```bash
export PATH_TO_FX="/path/to/javafx-sdk-21/lib"
mkdir -p out
javac --release 21 -encoding UTF-8 --module-path "$PATH_TO_FX" --add-modules javafx.controls -d out *.java
java --module-path "$PATH_TO_FX" --add-modules javafx.controls -cp "out:." ATMSimulatorApp
```

The app creates the demo CSV files in its local `data/` folder on first launch.

| Demo account | PIN | Opening balance |
| --- | --- | --- |
| 10010001 | 1234 | ₹10,000.00 |
| 10010002 | 5678 | ₹5,000.00 |

## Submission files

- [Project report](ATM_Simulator_Project_Report.pdf)
- [PowerPoint presentation](ATM_Simulator_Group_6.pptx)
- [Setup instructions for Windows, macOS and Linux](setup_and_run_instructions.md)
- [Functional test results](functional_test_cases.md)
