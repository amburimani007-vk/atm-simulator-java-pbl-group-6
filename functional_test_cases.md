# Functional Test Cases

Executed on macOS Apple silicon with Microsoft OpenJDK 21.0.8 and JavaFX 21.0.12. The checks used disposable folders. The service and CSV checks exercised the project classes directly. The GUI checks interacted with the controls in a running JavaFX window. The published CSVs contain the original demo data.

| Test ID | Scenario | Input / Action | Expected Outcome | Actual Outcome | Status |
| --- | --- | --- | --- | --- | --- |
| T01 | First launch | Open an empty data folder | Create the account and transaction CSVs | Both files were created | Pass |
| T02 | Valid login | 10010001 and PIN 1234 | Open Student One’s dashboard | Dashboard displayed Student One and masked number 0001 | Pass |
| T03 | Empty login | Submit blank fields | Ask for credentials | Account number and PIN prompt appeared | Pass |
| T04 | Invalid account | Try abc, then 10010009 | Reject malformed and unknown numbers | Format and unknown-account errors returned | Pass |
| T05 | Incorrect PIN | 10010001 and PIN 0000 | Reject login | Incorrect PIN message appeared | Pass |
| T06 | Balance enquiry | Open Student One’s balance | Show ₹10,000.00 | Screen displayed ₹10,000.00 | Pass |
| T07 | Valid deposit | Confirm deposit of 1500.50 | Save the deposit and show ₹11,500.50 | Success message and updated balance appeared | Pass |
| T08 | Nonnumeric deposit | Submit abc | Reject nonnumeric input | Numeric amount message appeared | Pass |
| T09 | Zero or negative amount | Submit 0, then -50 | Require a positive amount | Both inputs returned the positive amount error | Pass |
| T10 | Excess decimal places | Submit 12.345 | Allow at most two decimal places | Precision error returned | Pass |
| T11 | Valid withdrawal | Confirm withdrawal of 1000 | Save the withdrawal and show ₹10,500.50 | Success message and remaining balance appeared | Pass |
| T12 | Insufficient balance | Submit a withdrawal of 20000 | Reject it and preserve balance and history | Error appeared. Balance and transaction count were unchanged | Pass |
| T13 | Mini statement isolation | View history for each account | Show each account’s own rows, newest first | Student One saw withdrawal then deposit. Student Two saw an empty table | Pass |
| T14 | Incorrect current PIN | Change PIN with current PIN 9999 | Reject the change | Current PIN error returned | Pass |
| T15 | Invalid new PIN | Try 12a4, then confirm 4321 with 4322 | Reject an invalid format or mismatch | Distinct format and mismatch errors returned | Pass |
| T16 | Valid PIN change | Change 1234 to 4321 | Save the new hash and salt and accept the new PIN | New hash and salt saved. The old PIN failed and the new PIN worked | Pass |
| T17 | Logout | Confirm Logout | Clear credentials and end the session | Login showed empty fields. The service rejected access without a session | Pass |
| T18 | Reopen records | Reopen the folder after cash moves and PIN change | Retain the balance, history and revised PIN | PIN 4321 worked and the ₹10,500.50 balance and two rows were retained | Pass |
| T19 | Write failure and recovery | Replace the live history target with a directory during a deposit, then restore it and reopen | Surface the write failure and recover the pending cash operation once | Save raised an I/O error. Reopening posted one ₹10.25 deposit and removed the journal | Pass |
| T20 | Missing CSV | Temporarily remove transactions.csv | Report the missing file and preserve the dataset | Startup failed with the missing path and did not create a replacement file | Pass |
| T21 | Malformed CSV | Append an invalid transaction row | Report malformed local data | Startup identified the malformed row in transactions.csv | Pass |
| T22 | Quick amounts | Select ₹500, ₹1,000, ₹2,000 and ₹5,000 | Fill the exact selected amount | All four buttons filled their corresponding values | Pass |
| T23 | Data folder lock | Open the same folder twice | Reject the second writer | A second FileManager received a folder-in-use error | Pass |
| T24 | Resize the statement | Reduce the window to 780 × 550 | Resize the table within the window | The table resized within the content width | Pass |
| T25 | Cancel a deposit | Cancel the confirmation, then confirm the same amount | Post only the confirmed deposit | The cancel step showed no receipt. The history contained just one deposit | Pass |
| T26 | Clear login | Enter the account number and PIN, then select Clear | Empty both login inputs | Both inputs were empty | Pass |

**Result:** 26 passed.
