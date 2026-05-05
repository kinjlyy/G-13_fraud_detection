# G-13 Fraud Detection System: Hackathon Demo Guide

This guide outlines the step-by-step process for demonstrating the end-to-end capabilities of the G-13 Risk Engine and authentication flows during a hackathon presentation.

## 0. Prerequisites & Setup
Before the presentation starts, ensure the following are running:
1.  **MySQL Server:** Running on port 3306 with `fraud_detection` schema accessible by `root` / `new_password`.
2.  **Redis Server:** Running on `localhost:6379`.
3.  **Backend:** Started via `mvn spring-boot:run`. Verify logs show `Tomcat started on port 8080`.
4.  **Frontend:** Started via `npm run dev` in the `frontend` directory. Access at `http://localhost:5173`.
5.  **ProtonVPN:** Installed and ready for the Impossible Travel simulation.
6.  **Email:** Have the inbox for `admin@g13.com` open (or whichever email you seeded/used to register) to show OTPs and Alerts.

*Note: Ensure the database is seeded. The backend will auto-seed `admin@g13.com` / `password123` on startup if tables are empty.*

---

## Scenario 1: The "Happy Path" (ALLOW)
*Demonstrates a normal login from a known device/location with low risk.*

1.  Open the frontend UI.
2.  Log in using `admin@g13.com` and `password123`.
3.  **Expected Behavior:** 
    *   The Risk Scanner animation plays briefly.
    *   Immediate redirect to the Dashboard.
    *   Dashboard shows "Welcome Back, Admin User!" and displays the location.
    *   Backend logs show `✅ LOGIN ALLOWED — Score: 0` (or `20` if it's the first time logging in from this device).
4.  Click **Sign Out**.

---

## Scenario 2: Multi-Factor Authentication (MFA)
*Demonstrates the Risk Engine dynamically requesting step-up authentication based on risk scoring (e.g., New Device / New Location).*

1.  **Trigger Condition:** Open a different browser (e.g., Edge or Firefox) or use an Incognito window to simulate a "New Device" (+20 risk). If you are using a VPN, change your country (+25 risk) to cross the MFA threshold (>30).
2.  Attempt login with the same credentials.
3.  **Expected Behavior:**
    *   UI redirects to the **Verify Identity** (OTP) page.
    *   The page shows a 5-minute countdown timer and the specific risk reasons (e.g., "New Device Detected").
    *   Backend logs show `🔐 MFA REQUIRED — Score: X`.
4.  Check your email inbox. Show the branded OTP email.
5.  Enter the 6-digit code in the UI.
6.  **Expected Behavior:**
    *   Redirect to Dashboard upon success.
    *   Backend logs show `✅ OTP verified successfully`.

---

## Scenario 3: Brute Force Attack (BLOCK)
*Demonstrates the velocity tracking and IP blocking capabilities.*

1.  Open a terminal and navigate to the `scripts` directory.
2.  Run the brute force simulator:
    ```bash
    bash brute_force_test.sh
    ```
3.  **Expected Behavior:**
    *   The script fires 10 rapid requests with wrong passwords.
    *   Observe the terminal output: Initial requests return `INVALID_CREDENTIALS`.
    *   As the velocity rule triggers (+30 risk), the score jumps.
    *   Eventually, the score exceeds 70, and requests return `BLOCKED`.
    *   Subsequent requests are blocked at the rate-limit/IP-block level before reaching the Risk Engine.
4.  **UI Verification:** Go back to the browser and try to log in normally (even with correct credentials).
    *   You will be immediately redirected to the **Access Blocked** page.
    *   The page displays a 30-minute unlock countdown and the reasons for the block.
5.  **Email Verification:** Check the inbox to show the Security Alert email triggered by the block.

---

## Scenario 4: Impossible Travel (BLOCK)
*Demonstrates the Haversine distance-over-time calculation.*

> *Note: You will need to manually clear the `blocked_ips` table and your IP's attempt counts in Redis if you are testing this immediately after Scenario 3.*

1.  Ensure you have a successful login recorded from your current location.
2.  Connect to **ProtonVPN** (or any VPN) and select a server in a distant country (e.g., Japan, USA).
3.  Attempt to log in via the UI.
4.  **Expected Behavior:**
    *   The Risk Engine calculates the distance between your last login and the VPN location.
    *   Because the distance is huge and the time elapsed is very short (less than 3 hours), the Impossible Travel rule triggers (+35 risk), likely pushing the total score (along with New Device +20 and New Country +25) over the BLOCK threshold (70).
    *   UI redirects to the Blocked page.
    *   Backend logs highlight the impossible travel calculation (e.g., `Impossible Travel: 9500km in 0.1h`).
