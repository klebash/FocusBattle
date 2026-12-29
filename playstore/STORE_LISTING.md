# Google Play Store Listing — FocusBattle

## App Name (max 30 chars)
`FocusBattle: Football Focus`

## Short Description (max 80 chars)
`Stay focused, earn coins, sign legends, and compete in football focus leagues.`

## Full Description (max 4000 chars)
Turn every focus session into a football match.

FocusBattle is a focus timer built for football fans. Set your timer, lock in your concentration, earn coins, and build your dream 4-3-3 squad from hundreds of legendary players.

KEY FEATURES
- Focus Timer (5 to 90 minutes): Complete sessions to earn shared coins (+2 per minute).
- Strict Mode: Lock your phone or take a call with no penalty. Leaving the app during an active session triggers a Red Card. Optional floating focus banner over other apps.
- Single Player Squad Builder: Start with a balanced 65-OVR rookie XI and sign legends across 13 positions (GK, LB, CB, RB, CDM, CM, CAM, LM, RM, LW, RW, CF, ST) from the Transfer Market.
- Player Training: Train your owned players during focus sessions to earn stars (1 to 5) and boost their OVR (+1 per star).
- Online Multiplayer Leagues: Create a league or join friends with a 6-character invite code. Every league has its own club name, jersey color, and squad.
- Scheduled Kickoffs: Daily, 3-day, or Weekly matchdays kick off automatically at 22:00. Scores are calculated fairly from your ATT / MID / DEF ratings plus a live Focus Boost.
- Stats & History: Track total focus minutes, wins, red cards, and best streaks.

Stay focused. Build your squad. Win the league.

---

## Play Console Data Safety Answers
- **Does your app collect or share user data?** Yes
- **Is all data encrypted in transit?** Yes (HTTPS / TLS via Supabase)
- **Do you provide a way for users to request data deletion?** Yes (email listed in Privacy Policy)
- **Data types collected:**
  - App activity / Other user-generated content (club name, league membership, focus minutes, virtual squad) — *Required for app functionality*
  - Device or other IDs (anonymous Supabase UUID) — *Required for app functionality*
- **Data sold / shared for ads?** No

## `SYSTEM_ALERT_WINDOW` Review Justification
> FocusBattle is a productivity/focus timer app. The optional `SYSTEM_ALERT_WINDOW` permission is used strictly when the user enables Strict Mode and explicitly grants the permission, to display a temporary reminder banner if they switch to another app during an active focus session, helping them return and stay focused.

## Important Pre-Publish Checklist
1. **Replace support email** in `playstore/PRIVACY_POLICY.md` and host it at a public HTTPS URL (e.g. GitHub Pages).
2. **Back up your keystore** (`keystore/focusbattle-upload.jks` + `keystore.properties`) somewhere safe (Google Drive / password manager). If you lose it, you cannot push updates to the same Play Store listing.
3. **Upload graphics** from `playstore/`:
   - App Icon: `playstore/icon_512x512.png`
   - Feature Graphic: `playstore/feature_graphic_1024x500.png`
   - Phone screenshots: take 3–5 screenshots from your device (Mode Select, Focus Timer, Squad Pitch, Market, League Table).
4. **IP / Trademark Notice:** Because the player catalog currently includes real footballer names, consider replacing them with fictional/inspired names or securing appropriate rights before public Play Store launch.
5. **Release track:** Upload `app/build/outputs/bundle/release/app-release.aab` to **Internal Testing** first to test immediately with friends, then **Closed Testing** (12 testers for 14 days for new personal accounts) → **Production**.
