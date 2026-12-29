# Privacy Policy — FocusBattle

**Last updated:** December 30, 2026

FocusBattle respects your privacy. This policy explains what data the app collects, how it is used, and how you can request deletion.

## 1. Data We Collect
- **Anonymous Account Identifier:** When you use online Multiplayer Leagues, the app uses **Supabase Anonymous Authentication** to generate a random UUID (`user_id`). No email, password, phone number, or real name is required.
- **User-Chosen Club & League Data:** Your chosen club name, jersey color, unlocked virtual players, virtual coins, focus session durations, and league standings are stored in our Supabase (PostgreSQL) database to power multiplayer leagues.
- **Local Device Storage:** Focus history, settings, and offline progress are stored locally on your device using Android `SharedPreferences`.

## 2. Permissions Used
- **`INTERNET`:** Required to sync multiplayer league data with Supabase.
- **`VIBRATE`:** Optional haptic feedback.
- **`SYSTEM_ALERT_WINDOW` (Display over other apps — Optional):** Used **only** if you explicitly enable Strict Mode and grant the permission in Android Settings, to display a focus reminder banner when you leave the app during an active focus session.

## 3. Data Sharing & Advertising
- FocusBattle does **not** sell your personal data.
- FocusBattle does **not** display third-party ads or use advertising SDKs.
- Data is stored securely on **Supabase** cloud infrastructure over HTTPS.

## 4. Data Retention & Deletion
- You can clear all local app data anytime from **Android Settings → Apps → FocusBattle → Storage → Clear Data** or by uninstalling the app.
- To request deletion of your online league data (UUID, club row, and league membership), email us at: `kleanthisbashalli@gmail.com`.

## 5. Children's Privacy
FocusBattle is suitable for general audiences and does not knowingly collect personal contact information from children under 13.

## 6. Contact
If you have questions about this Privacy Policy, contact: `kleanthisbashalli@gmail.com`.
