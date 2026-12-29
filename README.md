# FocusBattle

**Turn every focus session into a football match.**

FocusBattle is an Android focus timer app built with **Kotlin & Jetpack Compose** inspired by Forest — except instead of planting trees, you earn coins and build your dream **4-3-3 football squad** from 488 legendary players.

## Features
- **Focus Timer (5–90 min):** Complete sessions to earn shared coins (`+2 ★` per minute).
- **Strict Mode:** Locking your phone or taking a call never penalizes you. Leaving the app during an active session triggers a Red Card (with optional `SYSTEM_ALERT_WINDOW` floating banner over other apps).
- **Single Player:** Start with a balanced **65-OVR starter XI** (zero empty positions), sign legends from the **488-player Transfer Market**, and train owned players (`1★ → 5★`, `+1 OVR` per star).
- **Online Multiplayer Leagues (Supabase):** Create or join leagues with a 6-character code, customize your club name & jersey color per league, and compete in scheduled **22:00** matchdays (Daily, Every 3 Days, Weekly) powered by fair `ATT / MID / DEF + Focus Boost` match simulation.
- **Automatic Background Sync:** Seamless Supabase sync across devices with zero layout flicker.

## Download & Install
Grab the latest signed APK from [**GitHub Releases**](../../releases/latest) (`FocusBattle-v1.0.0.apk`), allow installation from this source when prompted, and start playing right away — online leagues are already connected.

## Tech Stack
- Kotlin, Jetpack Compose, Material 3
- Custom Canvas graphics & stylized chibi player avatars
- Supabase Anonymous Auth & PostgreSQL (REST API)
- Local persistence (`SharedPreferences` + `Gson`)

## Privacy Policy
See [playstore/PRIVACY_POLICY.md](playstore/PRIVACY_POLICY.md).
