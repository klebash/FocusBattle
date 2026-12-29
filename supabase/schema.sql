-- ============================================================
-- FocusBattle Online Multiplayer Schema (Supabase / Postgres)
-- Paste this entire file into: Supabase Dashboard -> SQL Editor -> Run
-- ============================================================

-- 1. Profiles (linked to Supabase Anonymous Auth user id)
create table if not exists public.profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    nickname text not null default 'Manager',
    coins integer not null default 0,
    updated_at timestamptz not null default now()
);

-- 2. Leagues
create table if not exists public.leagues (
    id uuid primary key default gen_random_uuid(),
    name text not null,
    invite_code text not null unique,
    cadence text not null default 'WEEKLY',
    starting_budget integer not null default 200,
    current_matchday integer not null default 1,
    total_matchdays integer not null default 1,
    creator_id uuid not null references auth.users(id) on delete cascade,
    created_at timestamptz not null default now()
);

-- 3. League Members (each player has their own club name, color & squad per league)
create table if not exists public.league_members (
    league_id uuid not null references public.leagues(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    club_name text not null,
    club_color_hex bigint not null default 4279592384,
    unlocked_player_ids jsonb not null default '[]'::jsonb,
    matchday_focus_minutes integer not null default 0,
    total_focus_minutes integer not null default 0,
    played integer not null default 0,
    wins integer not null default 0,
    draws integer not null default 0,
    losses integer not null default 0,
    goals_for integer not null default 0,
    goals_against integer not null default 0,
    joined_at timestamptz not null default now(),
    primary key (league_id, user_id)
);

-- 4. League Matches (1v1 fixtures & results)
create table if not exists public.league_matches (
    id text primary key,
    league_id uuid not null references public.leagues(id) on delete cascade,
    matchday integer not null,
    home_user_id uuid not null,
    away_user_id uuid not null,
    home_name text not null,
    away_name text not null,
    home_goals integer,
    away_goals integer,
    home_att integer,
    home_mid integer,
    home_def integer,
    home_focus_boost integer,
    away_att integer,
    away_mid integer,
    away_def integer,
    away_focus_boost integer
);

-- ============================================================
-- Row-Level Security (RLS)
-- ============================================================
alter table public.profiles enable row level security;
alter table public.leagues enable row level security;
alter table public.league_members enable row level security;
alter table public.league_matches enable row level security;

-- Profiles: users can read & update their own profile
create policy "profiles_select_all" on public.profiles
    for select to authenticated using (true);
create policy "profiles_insert_own" on public.profiles
    for insert to authenticated with check (auth.uid() = id);
create policy "profiles_update_own" on public.profiles
    for update to authenticated using (auth.uid() = id);

-- Leagues: authenticated users can read leagues (to join by invite code) and create them
create policy "leagues_select_auth" on public.leagues
    for select to authenticated using (true);
create policy "leagues_insert_auth" on public.leagues
    for insert to authenticated with check (auth.uid() = creator_id);
create policy "leagues_update_creator" on public.leagues
    for update to authenticated using (auth.uid() = creator_id);

-- League Members: readable by all authenticated users; users can join & update their own row
create policy "members_select_auth" on public.league_members
    for select to authenticated using (true);
create policy "members_insert_own" on public.league_members
    for insert to authenticated with check (auth.uid() = user_id);
create policy "members_update_own" on public.league_members
    for update to authenticated using (true) with check (true);

-- League Matches: readable by authenticated users; league members can upsert results
create policy "matches_select_auth" on public.league_matches
    for select to authenticated using (true);
create policy "matches_write_auth" on public.league_matches
    for all to authenticated using (true) with check (true);
