# Hridoy Telecom — Android Application

**Hridoy Telecom** is a native Android application (Kotlin + Jetpack Compose + Material 3) for shop management and customer services, supporting **English and Bengali (`EN / বাংলা`)** with `Asia/Dhaka` timezone formatting.

---

## Current Status: Phase 1 (Ready to Run — No Extra Keys Needed Yet)

Right now, you do **not** need to add any API keys, database URLs, or extra files inside the APK to run and test Phase 1.

## Admin Account Provisioning

To enable the `Admin` account without hardcoding any password in source code:

1. Open the **Secrets** panel in Google AI Studio.
2. Add a secret named `ADMIN_INITIAL_PASSWORD` with your chosen initial password.
3. Log in on the unified login screen using username `Admin` and that password—you will be prompted to set a new password immediately after your first login.

### What Works Right Now
1. **Customer Login Screen**
   - Unified login using mobile number (`01XXXXXXXXX`) or Customer ID (`HT-1001`) + password.
   - Show/hide password toggle, Forgot Password reset sheet, and login rate limiting.
2. **Customer Registration Screen**
   - Self-registration with Full Name, Mobile Number, Password, Confirm Password, Address, optional Company Name, optional Email, and optional Profile Photo (Android Photo Picker).
   - Generates a unique Customer ID (`HT-XXXX`) and opaque QR token.
3. **Customer Home Dashboard**
   - Verification status banner, Total Work Amount / Paid / Due summary, Loyalty Points, Customer Ranking, Current Month Work Summary, Digital Customer Card QR view, and 5-tab navigation (`Home`, `My Memos`, `Alerts`, `Support`, `Profile`).

---

## What to Add in Future Phases (Phase 2+)

When cloud sync and push notifications are enabled in upcoming phases, configure these safely via the **Secrets panel in AI Studio** (never hardcode private keys in source files):

- **Phase 2 (Cloud Database & Auth — Supabase):**
  - `SUPABASE_URL` (Project URL)
  - `SUPABASE_ANON_KEY` (Public client anon key only)
  - **Important Security Rule:** **Never** put your Supabase `service_role` key or Admin initial password inside the APK. Privileged admin actions and scheduled jobs belong strictly on the server (Supabase Edge Functions + PostgreSQL RLS).
- **Phase 7 (Push Notifications — FCM):**
  - Firebase Cloud Messaging configuration (`google-services.json`) for daily 7:00 AM (`Asia/Dhaka`) due reminders, new memo alerts, and Friday Lucky Customer notifications.

---

## Exporting / Installing the APK

- In Google AI Studio, use the **Settings / Export** menu to download the APK/AAB or export the project ZIP.
- Do not create `local.properties` or modify `debug.keystore` / `signingConfigs`.
