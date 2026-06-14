# Kiosk Test Data — Quick Reference

## Test Accounts

| # | Account Number | Customer Name          | MPIN | Account Type | Balance      |
|---|---------------|------------------------|------|-------------|-------------|
| 1 | 30021000001   | Venkata Ramana Reddy   | 1234 | SAVINGS     | ₹45,230.50  |
| 2 | 30021000002   | Lakshmi Devi Pallavi   | 1234 | SAVINGS     | ₹12,750.75  |
| 3 | 30021000003   | Srinivasa Rao Boppana  | 1234 | SAVINGS     | ₹78,500.00  |
| 4 | 30021000004   | Padmavathi Kondapalli  | 1234 | SAVINGS     | ₹5,890.25   |
| 5 | 30021000005   | Suresh Babu Maddila    | 1234 | SAVINGS     | ₹67,340.80  |

## RD Accounts

| Account Number | Customer Name          | Balance      |
|---------------|------------------------|-------------|
| 5002100001    | Venkata Ramana Reddy   | ₹24,000.00  |
| 5002100002    | Srinivasa Rao Boppana  | ₹36,000.00  |

## How to Test

1. Open **http://localhost:5173** in Chrome
2. Select a language (English / Telugu / Hindi)
3. Say any account number from above (e.g. "three zero zero two one zero zero zero zero one")
4. Enter MPIN: **1234**
5. Pick a service from the home screen

## Available Services

| Service                  | What it does                                  |
|--------------------------|-----------------------------------------------|
| Balance Inquiry          | Speaks your current balance                   |
| Mini Statement           | Reads last 5 transactions                     |
| Cheque Book Request      | Submits a cheque book request                 |
| KYC Update               | Updates phone/address/Aadhaar                 |
| Loan Application         | Applies for Personal/Home/Agri/Education loan |
| FD Enrollment            | Opens a Fixed Deposit                         |
| RD Enrollment            | Starts a Recurring Deposit                    |
| New Customer Registration| Registers a new customer                      |

## Sample Transactions (per savings account)

Each account has 10 transactions of these types:
- UPI credit from Ravi Kumar — ₹1,500
- ATM Withdrawal SBI ATM Kurnool — ₹2,000
- NEFT from Sai Enterprises — ₹15,000
- Electricity Bill APSPDCL — ₹1,250
- UPI to Lakshmi General Store — ₹450
- ATM Withdrawal SBI Main Branch — ₹5,000
- Salary Credit June 2026 — ₹28,000
- UPI to Ganesh Medical Store — ₹780
- Mobile Recharge Jio — ₹349
- UPI from Suresh (Rent) — ₹3,000

## Notes

- **MPIN lockout**: 3 wrong attempts → account locked
- **Claude API key**: Set in `kiosk-backend/src/main/resources/application.properties` (`claude.api.key=...`) for conversation flows to work
- **Voice**: Chrome required for Web Speech API
