-- Mailventure backend schema for Supabase (Free plan).
--
-- Run this file in the Supabase SQL editor, or with the Supabase CLI:
--   supabase db push
--
-- The file is safe to run more than once. It creates:
--   * profiles        - public travelling identity (handle + display name)
--   * cities          - seeded city catalogue used by the server
--   * letters         - journey metadata, readable by sender and recipient
--   * letter_contents - the words, released only after the journey ends
--
-- Security model:
--   * Row Level Security is enabled on every table.
--   * The client only ever uses the public `anon` key and a user access token.
--   * Journey timestamps are computed here, on the server, never by the client.
--   * A recipient can only read letter contents once now() >= journey_end.

create extension if not exists pgcrypto;

-- ---------------------------------------------------------------------------
-- Tables
-- ---------------------------------------------------------------------------

create table if not exists public.profiles (
    id uuid primary key references auth.users (id) on delete cascade,
    handle text not null,
    display_name text not null,
    created_at timestamptz not null default now(),
    constraint profiles_handle_format check (handle = lower(handle)),
    constraint profiles_handle_length check (char_length(handle) between 3 and 20),
    constraint profiles_handle_charset check (handle ~ '^[a-z0-9_]+$'),
    constraint profiles_display_name_length check (char_length(display_name) between 1 and 40)
);

create unique index if not exists profiles_handle_key on public.profiles (handle);

create table if not exists public.cities (
    id text primary key,
    name text not null,
    country text not null,
    latitude double precision not null,
    longitude double precision not null
);

create table if not exists public.letters (
    id uuid primary key default gen_random_uuid(),
    sender_id uuid not null references public.profiles (id) on delete cascade,
    recipient_id uuid not null references public.profiles (id) on delete cascade,
    origin_city_id text not null references public.cities (id),
    destination_city_id text not null references public.cities (id),
    transport text not null,
    personality text not null,
    adventure_level text not null,
    journey_start timestamptz not null default now(),
    journey_end timestamptz not null,
    created_at timestamptz not null default now(),
    is_read boolean not null default false,
    constraint letters_different_cities check (origin_city_id <> destination_city_id),
    constraint letters_journey_order check (journey_end > journey_start)
);

create index if not exists letters_sender_idx on public.letters (sender_id, created_at desc);
create index if not exists letters_recipient_idx on public.letters (recipient_id, created_at desc);

create table if not exists public.letter_contents (
    letter_id uuid primary key references public.letters (id) on delete cascade,
    message text not null,
    constraint letter_contents_length check (char_length(message) between 1 and 300)
);

-- ---------------------------------------------------------------------------
-- Row Level Security
-- ---------------------------------------------------------------------------

alter table public.profiles enable row level security;
alter table public.cities enable row level security;
alter table public.letters enable row level security;
alter table public.letter_contents enable row level security;

-- Profiles: any signed-in traveller can discover others by handle, but only
-- the owner can create or change their own row.
drop policy if exists profiles_select on public.profiles;
create policy profiles_select on public.profiles
    for select to authenticated
    using (true);

drop policy if exists profiles_insert_own on public.profiles;
create policy profiles_insert_own on public.profiles
    for insert to authenticated
    with check (id = auth.uid());

drop policy if exists profiles_update_own on public.profiles;
create policy profiles_update_own on public.profiles
    for update to authenticated
    using (id = auth.uid())
    with check (id = auth.uid());

-- Cities: read-only reference data.
drop policy if exists cities_select on public.cities;
create policy cities_select on public.cities
    for select to anon, authenticated
    using (true);

-- Letters: visible to the two people involved. No direct inserts: every letter
-- is created through create_letter() so the server owns the journey.
drop policy if exists letters_select_involved on public.letters;
create policy letters_select_involved on public.letters
    for select to authenticated
    using (sender_id = auth.uid() or recipient_id = auth.uid());

-- There is deliberately no UPDATE policy on letters. The recipient marks a
-- letter read through mark_letter_read(), which only touches is_read. This
-- stops a modified client from rewriting journey_end to unlock a sealed letter.

-- Contents: the sender always reads their own words. The recipient only reads
-- them once the journey has ended. This is the core delivery rule.
drop policy if exists letter_contents_select on public.letter_contents;
create policy letter_contents_select on public.letter_contents
    for select to authenticated
    using (
        exists (
            select 1
            from public.letters l
            where l.id = letter_contents.letter_id
              and (
                  l.sender_id = auth.uid()
                  or (l.recipient_id = auth.uid() and now() >= l.journey_end)
              )
        )
    );

-- ---------------------------------------------------------------------------
-- Server-authoritative letter creation
-- ---------------------------------------------------------------------------

create or replace function public.create_letter(
    p_recipient_handle text,
    p_message text,
    p_origin_city_id text,
    p_destination_city_id text,
    p_transport text,
    p_personality text,
    p_adventure_level text
)
returns uuid
language plpgsql
security definer
set search_path = public
as $$
declare
    v_sender uuid := auth.uid();
    v_recipient uuid;
    v_origin public.cities%rowtype;
    v_destination public.cities%rowtype;
    v_distance_km double precision;
    v_speed double precision;
    v_handling double precision;
    v_personality_factor double precision;
    v_adventure_factor double precision;
    v_duration_ms bigint;
    v_start timestamptz := now();
    v_end timestamptz;
    v_letter_id uuid;
begin
    if v_sender is null then
        raise exception 'You must be signed in to send a letter.';
    end if;

    if not exists (select 1 from public.profiles where id = v_sender) then
        raise exception 'Choose your handle before sending a letter.';
    end if;

    if p_message is null or char_length(btrim(p_message)) = 0 then
        raise exception 'The letter cannot be empty.';
    end if;
    if char_length(p_message) > 300 then
        raise exception 'The letter cannot be longer than 300 characters.';
    end if;

    select id into v_recipient
    from public.profiles
    where handle = lower(btrim(p_recipient_handle));

    if v_recipient is null then
        raise exception 'No traveller found with that handle.';
    end if;
    if v_recipient = v_sender then
        raise exception 'You cannot send a letter to yourself.';
    end if;

    select * into v_origin from public.cities where id = p_origin_city_id;
    if not found then
        raise exception 'Unknown origin city.';
    end if;
    select * into v_destination from public.cities where id = p_destination_city_id;
    if not found then
        raise exception 'Unknown destination city.';
    end if;
    if v_origin.id = v_destination.id then
        raise exception 'Origin and destination must be different.';
    end if;

    v_speed := case p_transport
        when 'WALKING' then 4.5
        when 'BICYCLE' then 16.0
        when 'CAR' then 65.0
        when 'TRAIN' then 110.0
        when 'BOAT' then 30.0
        when 'AIRPLANE' then 750.0
        else null
    end;
    if v_speed is null then
        raise exception 'Unknown transport.';
    end if;

    v_handling := case p_transport
        when 'WALKING' then 6.0
        when 'BICYCLE' then 4.0
        when 'CAR' then 5.0
        when 'TRAIN' then 3.0
        when 'BOAT' then 10.0
        when 'AIRPLANE' then 4.0
        else null
    end;

    v_personality_factor := case p_personality
        when 'REGULAR' then 1.0
        when 'RUSHER' then 0.86
        when 'DAYDREAMER' then 1.24
        when 'CHATTERBOX' then 1.15
        else null
    end;
    if v_personality_factor is null then
        raise exception 'Unknown messenger.';
    end if;

    v_adventure_factor := case p_adventure_level
        when 'CALM' then 0.95
        when 'CURIOUS' then 1.0
        when 'WILD' then 1.14
        else null
    end;
    if v_adventure_factor is null then
        raise exception 'Unknown adventure level.';
    end if;

    -- Haversine distance, mirroring JourneyMath.distanceKm on the client.
    v_distance_km := 6371.0 * 2.0 * asin(sqrt(
        power(sin(radians(v_destination.latitude - v_origin.latitude) / 2.0), 2)
        + cos(radians(v_origin.latitude))
          * cos(radians(v_destination.latitude))
          * power(sin(radians(v_destination.longitude - v_origin.longitude) / 2.0), 2)
    ));

    -- Mirror JourneyMath.estimatedDurationMillis: travel + handling, shaped by
    -- personality and adventure, clamped between 30 minutes and 30 days.
    v_duration_ms := round(
        (v_distance_km / v_speed + v_handling)
        * v_personality_factor
        * v_adventure_factor
        * 3600000.0
    )::bigint;
    v_duration_ms := greatest(1800000, least(v_duration_ms, 2592000000));
    v_end := v_start + (v_duration_ms * interval '1 millisecond');

    insert into public.letters (
        sender_id,
        recipient_id,
        origin_city_id,
        destination_city_id,
        transport,
        personality,
        adventure_level,
        journey_start,
        journey_end
    )
    values (
        v_sender,
        v_recipient,
        v_origin.id,
        v_destination.id,
        p_transport,
        p_personality,
        p_adventure_level,
        v_start,
        v_end
    )
    returning id into v_letter_id;

    insert into public.letter_contents (letter_id, message)
    values (v_letter_id, btrim(p_message));

    return v_letter_id;
end;
$$;

revoke all on function public.create_letter(text, text, text, text, text, text, text)
    from public;
revoke all on function public.create_letter(text, text, text, text, text, text, text)
    from anon;
grant execute on function public.create_letter(text, text, text, text, text, text, text)
    to authenticated;

-- Mark a received letter as read. Only the recipient can do this.
create or replace function public.mark_letter_read(p_letter_id uuid)
returns void
language sql
security definer
set search_path = public
as $$
    update public.letters
    set is_read = true
    where id = p_letter_id
      and recipient_id = auth.uid();
$$;

revoke all on function public.mark_letter_read(uuid) from public;
revoke all on function public.mark_letter_read(uuid) from anon;
grant execute on function public.mark_letter_read(uuid) to authenticated;

-- ---------------------------------------------------------------------------
-- Seed the city catalogue (mirrors shared/.../data/Cities.kt)
-- ---------------------------------------------------------------------------

insert into public.cities (id, name, country, latitude, longitude) values
    ('london', 'London', 'United Kingdom', 51.5074, -0.1278),
    ('paris', 'Paris', 'France', 48.8566, 2.3522),
    ('lisbon', 'Lisbon', 'Portugal', 38.7223, -9.1393),
    ('madrid', 'Madrid', 'Spain', 40.4168, -3.7038),
    ('rome', 'Rome', 'Italy', 41.9028, 12.4964),
    ('berlin', 'Berlin', 'Germany', 52.5200, 13.4050),
    ('vienna', 'Vienna', 'Austria', 48.2082, 16.3738),
    ('prague', 'Prague', 'Czechia', 50.0755, 14.4378),
    ('athens', 'Athens', 'Greece', 37.9838, 23.7275),
    ('istanbul', 'Istanbul', 'Türkiye', 41.0082, 28.9784),
    ('edinburgh', 'Edinburgh', 'United Kingdom', 55.9533, -3.1883),
    ('dublin', 'Dublin', 'Ireland', 53.3498, -6.2603),
    ('reykjavik', 'Reykjavik', 'Iceland', 64.1466, -21.9426),
    ('marrakech', 'Marrakech', 'Morocco', 31.6295, -7.9811),
    ('cairo', 'Cairo', 'Egypt', 30.0444, 31.2357),
    ('cape_town', 'Cape Town', 'South Africa', -33.9249, 18.4241),
    ('nairobi', 'Nairobi', 'Kenya', -1.2921, 36.8219),
    ('dubai', 'Dubai', 'United Arab Emirates', 25.2048, 55.2708),
    ('mumbai', 'Mumbai', 'India', 19.0760, 72.8777),
    ('new_delhi', 'New Delhi', 'India', 28.6139, 77.2090),
    ('bangkok', 'Bangkok', 'Thailand', 13.7563, 100.5018),
    ('singapore', 'Singapore', 'Singapore', 1.3521, 103.8198),
    ('beijing', 'Beijing', 'China', 39.9042, 116.4074),
    ('seoul', 'Seoul', 'South Korea', 37.5665, 126.9780),
    ('tokyo', 'Tokyo', 'Japan', 35.6762, 139.6503),
    ('sydney', 'Sydney', 'Australia', -33.8688, 151.2093),
    ('auckland', 'Auckland', 'New Zealand', -36.8485, 174.7633),
    ('new_york', 'New York', 'United States', 40.7128, -74.0060),
    ('san_francisco', 'San Francisco', 'United States', 37.7749, -122.4194),
    ('chicago', 'Chicago', 'United States', 41.8781, -87.6298),
    ('vancouver', 'Vancouver', 'Canada', 49.2827, -123.1207),
    ('mexico_city', 'Mexico City', 'Mexico', 19.4326, -99.1332),
    ('cartagena', 'Cartagena', 'Colombia', 10.3910, -75.4794),
    ('lima', 'Lima', 'Peru', -12.0464, -77.0428),
    ('santiago', 'Santiago', 'Chile', -33.4489, -70.6693),
    ('rio_de_janeiro', 'Rio de Janeiro', 'Brazil', -22.9068, -43.1729),
    ('buenos_aires', 'Buenos Aires', 'Argentina', -34.6037, -58.3816),
    ('honolulu', 'Honolulu', 'United States', 21.3069, -157.8583)
on conflict (id) do update set
    name = excluded.name,
    country = excluded.country,
    latitude = excluded.latitude,
    longitude = excluded.longitude;
