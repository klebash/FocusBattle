package com.focusbattle.app.data

/**
 * Paste your Supabase Project URL and Anon (public) key below to activate
 * real online multiplayer leagues!
 *
 * Where to find them:
 * Supabase Dashboard -> Project Settings -> API -> Project URL & anon public key.
 *
 * Also remember to:
 * 1) Enable "Anonymous Sign-Ins" under Authentication -> Providers -> Anonymous.
 * 2) Run supabase/schema.sql in Supabase Dashboard -> SQL Editor.
 */
object SupabaseConfig {
    const val SUPABASE_URL: String = "https://lphdwvpfimoazieqmxze.supabase.co"
    const val SUPABASE_ANON_KEY: String = "sb_publishable_HxBldPnoe-obCeRPwgMq4g_y_D4vS8b"

    val isConfigured: Boolean
        get() = SUPABASE_URL.startsWith("https://") &&
            !SUPABASE_URL.contains("YOUR_PROJECT") &&
            SUPABASE_ANON_KEY.isNotBlank() &&
            !SUPABASE_ANON_KEY.contains("YOUR_ANON_KEY")
}
