# Hridoy Telecom — Android Application

**Hridoy Telecom** is a production-ready native Android application (Kotlin + Jetpack Compose + Material 3) built for shop management and customer services, supporting **English & Bengali (`EN / বাংলা`)** in **Bangladesh timezone (`Asia/Dhaka`)**.

---

## Implemented Features (All Phases Complete)

### 1. Unified Authentication & Role Routing
- **Single Unified Login Screen**: Accepts Customer Mobile Number (`01XXXXXXXXX`), Customer ID (`HT-XXXX`), or `Admin` username without displaying role toggles or Admin login hints.
- **Secure Role Routing & Rate Limiting**: Session persistence via DataStore, login rate limiting after failed attempts, password reset sheet, and mandatory first-login password change for `Admin`.
- **Customer Registration**: Self-registration (with Photo Picker via `PickVisualMedia`) and Admin-assisted creation generating unique `HT-XXXX` IDs and opaque QR card tokens.

### 2. Admin Panel
- **Command Dashboard**: Real-time KPIs (Total Customers, Verified, Pending Review, Total/Paid/Due Memos, Today's Work, Monthly Work, Monthly Collection, Prior Month Due), High-Due alerts, Notification Center with unread badge, and Quick Actions.
- **Customer Management & Digital QR Scanner**: Search customers, verify/request correction/block/unblock profiles, create customers, inspect lifetime ledger/payment history, record FIFO payments & auditable corrections, adjust loyalty points, send WhatsApp due reminders, and scan customer Digital QR Cards using **CameraX + ZXing**.
- **Quick Services & Transactional Memo Generator**: Manage quick telecom services (`Photocopy`, `Color Print`, `Lamination`, `Compose`, `Online Application`, `SIM / Recharge`, etc.), generate non-resetting 4-digit sequential memos (`1001+`) with unlimited rows, discounts, Friday 50% promo (up to ৳100), loyalty points redemption, edit/duplicate/cancel with full audit history, PDF export, Android Print (`PrintManager`), and WhatsApp sharing.
- **Operations & Reports**: Monthly accounting (`Asia/Dhaka`) with manual Carry-Forward approvals (no duplicate debt), **PDF & Excel CSV** exports, Customer Payment Request review (`Approve & FIFO` / `Reject`), Support ticket replies, Friday Lucky Customer draw, Announcements, Audit Logs, and Full JSON Backup / Restore via Android SAF.

### 3. Customer Portal
- **Financial & Loyalty Home**: Total Work / Paid / Due summary, Loyalty Points (10 pts / ৳1,000 + ledger & redemption rate), Automatic Customer Ranking (`New`, `Regular`, `VIP`, `High Due`), Friday Lucky Winner banner, and Digital Customer Card with scannable QR code.
- **Monthly Work Summary**: Strictly displays **Service Name, Quantity, Total Amount, and Total Work Amount** (omitting Paid/Due/Cash details) + downloadable Work Summary PDF.
- **Verified-Gated My Memos & Payments**: Individual Memo PDF/Print/WhatsApp sharing, **A4 Landscape 2-per-page Monthly Package PDF** with automatic 2-day post-month-end download expiry (`Asia/Dhaka`), bKash/Nagad/Cash/Bank Payment Request submission with screenshot upload, and Official Payment Receipt PDFs.
- **Notification Center & Support Tickets**: Read/unread tracking and full support messaging threads.

---

## Secrets & Backend Configuration

Configure credentials safely in the **AI Studio Secrets panel** (never hardcode keys in source code or `.env`):

1. `ADMIN_INITIAL_PASSWORD` — Initial password for the `Admin` account (forced password change occurs on first login).
2. `SUPABASE_URL` — Your Supabase project URL (`https://<project-ref>.supabase.co`).
3. `SUPABASE_ANON_KEY` — Your Supabase public client `anon` key.

> **Security Rule:** Never put Supabase `service_role` keys inside the APK or `.env.example`.

---

## Supabase Backend & Scheduled Jobs Setup

Ready-to-deploy backend artifacts are included in the repository:
- **PostgreSQL Schema, RLS & FIFO RPC**: `supabase/migrations/001_hridoy_telecom_schema.sql`
- **Asia/Dhaka Scheduled Edge Function**: `supabase/functions/scheduled-jobs/index.ts`

To deploy to Supabase:
1. Run `supabase db push` (or execute `001_hridoy_telecom_schema.sql` in the Supabase SQL Editor).
2. Set `FCM_SERVER_KEY` (optional, for push dispatch) in Supabase Edge Function Secrets and deploy `supabase functions deploy scheduled-jobs`.
3. Schedule `scheduled-jobs` hourly (and daily at 01:00 UTC = 07:00 AM `Asia/Dhaka`).

---

## GitHub Actions Direct APK Build

A ready-to-run workflow is included at `.github/workflows/build-apk.yml`.

1. Push this project to GitHub (or export ZIP and upload/push to your repository).
2. *(Optional for live Cloud Sync inside GitHub-built APKs)* Go to your GitHub repo **Settings → Secrets and variables → Actions → New repository secret** and add:
   - `SUPABASE_URL`
   - `SUPABASE_ANON_KEY`
   - `ADMIN_INITIAL_PASSWORD`
3. Open the **Actions** tab → **Build Hridoy Telecom APK** (runs automatically on every push to `main`/`master`, or click **Run workflow** manually).
4. Once finished, download **`HridoyTelecom-APK`** (`HridoyTelecom.apk`) directly from the **Artifacts** section at the bottom of the workflow run.

