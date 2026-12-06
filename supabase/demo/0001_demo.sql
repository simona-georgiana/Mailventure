-- Mailventure DEMO project only.
--
-- Apply this file ONLY to the separate, disposable demo Supabase project.
-- Never run it against the production Mailventure project: it shortens every
-- journey created there.
--
-- Order for a new demo project:
--   1. Run supabase/migrations/0001_init.sql (same schema, RLS and rules).
--   2. Create the two demo users in Authentication > Users.
--   3. Run this file in the SQL editor.
--
-- What it changes:
--   * create_letter() keeps every validation and security rule, but maps the
--     server-calculated duration into a 90-150 second showcase window. The
--     client still cannot write journey_start or journey_end.
--   * The two demo profiles are seeded so one-tap sign-in lands in the app.
--
-- Journey timestamps are still calculated entirely on this server. Recipients
-- still cannot read the words before journey_end, even in the demo project.

-- ---------------------------------------------------------------------------
-- Fast journeys, server-side and demo-only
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

    -- The normal production calculation, kept identical.
    v_duration_ms := round(
        (v_distance_km / v_speed + v_handling)
        * v_personality_factor
        * v_adventure_factor
        * 3600000.0
    )::bigint;

    -- Demo-only compression: preserve the relative shape of the real journey
    -- while every letter arrives within 90-150 seconds. This is still computed
    -- on the server and stored in journey_end; the client never supplies it.
    v_duration_ms := 90000 + round(
        (greatest(1800000, least(v_duration_ms, 2592000000)) - 1800000)::double precision
        / (2592000000 - 1800000)::double precision
        * 60000.0
    )::bigint;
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

-- ---------------------------------------------------------------------------
-- Seed the two showcase profiles
-- ---------------------------------------------------------------------------
-- Create these users first in Authentication > Users, with "Auto Confirm
-- User" enabled. Re-running this block is safe.

insert into public.profiles (id, handle, display_name)
select id, 'ada_demo', 'Ada'
from auth.users
where email = 'mailventure.demo.sender@example.com'
on conflict do nothing;

insert into public.profiles (id, handle, display_name)
select id, 'sam_demo', 'Sam'
from auth.users
where email = 'mailventure.demo.recipient@example.com'
on conflict do nothing;
