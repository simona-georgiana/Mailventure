-- Mailventure journey events (Supabase, Free plan).
--
-- Run this after 0001_init.sql. It is safe to run more than once.
--
-- Design:
--   * The sender's client plans the route and writes a deterministic event list.
--   * This function validates that the caller owns the letter and stores the
--     events once. Unique keys make retries and two-device races harmless.
--   * Event times are recomputed here from journey_start/journey_end and the
--     event progress, so a client can never move an event or the arrival time.
--   * RLS only allows the sender and recipient to read events. There is no
--     direct INSERT/UPDATE/DELETE policy: all writes go through the function.

create table if not exists public.journey_events (
    id uuid primary key default gen_random_uuid(),
    letter_id uuid not null references public.letters (id) on delete cascade,
    event_key text not null,
    sequence integer not null,
    event_type text not null,
    title text not null,
    narrative text not null,
    place_name text not null,
    country text not null,
    latitude double precision not null,
    longitude double precision not null,
    progress double precision not null,
    event_at timestamptz not null,
    created_at timestamptz not null default now(),
    constraint journey_events_key_length
        check (char_length(event_key) between 1 and 80),
    constraint journey_events_type
        check (event_type in (
            'DEPARTURE',
            'CITY_STOP',
            'CAFE',
            'REST',
            'MEETING',
            'WEATHER',
            'BORDER',
            'DELAY',
            'APPROACH',
            'ARRIVAL'
        )),
    constraint journey_events_sequence_range
        check (sequence between 0 and 64),
    constraint journey_events_progress_range
        check (progress >= 0.0 and progress <= 1.0),
    constraint journey_events_latitude_range
        check (latitude between -90.0 and 90.0),
    constraint journey_events_longitude_range
        check (longitude between -180.0 and 180.0),
    constraint journey_events_title_length
        check (char_length(title) between 1 and 120),
    constraint journey_events_narrative_length
        check (char_length(narrative) between 1 and 600),
    constraint journey_events_place_length
        check (char_length(place_name) between 1 and 80),
    constraint journey_events_country_length
        check (char_length(country) between 1 and 80),
    constraint journey_events_key_unique unique (letter_id, event_key),
    constraint journey_events_sequence_unique unique (letter_id, sequence)
);

create index if not exists journey_events_letter_time_idx
    on public.journey_events (letter_id, event_at);

alter table public.journey_events enable row level security;

drop policy if exists journey_events_select_involved on public.journey_events;
create policy journey_events_select_involved on public.journey_events
    for select to authenticated
    using (
        exists (
            select 1
            from public.letters l
            where l.id = journey_events.letter_id
              and (l.sender_id = auth.uid() or l.recipient_id = auth.uid())
        )
    );

-- Deliberately no INSERT/UPDATE/DELETE policies. The function below is the
-- only writer and it never touches public.letters.

revoke all on public.journey_events from anon;
grant select on public.journey_events to authenticated;

create or replace function public.sync_journey_events(
    p_letter_id uuid,
    p_events jsonb
)
returns integer
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user uuid := auth.uid();
    v_letter public.letters%rowtype;
    v_event jsonb;
    v_count integer := 0;
    v_key text;
    v_sequence integer;
    v_type text;
    v_progress double precision;
    v_latitude double precision;
    v_longitude double precision;
    v_title text;
    v_narrative text;
    v_place text;
    v_country text;
    v_at timestamptz;
begin
    if v_user is null then
        raise exception 'You must be signed in to sync a journey.';
    end if;

    select * into v_letter
    from public.letters
    where id = p_letter_id;

    if not found then
        raise exception 'Letter not found.';
    end if;

    if v_user <> v_letter.sender_id and v_user <> v_letter.recipient_id then
        raise exception 'You are not part of this journey.';
    end if;

    -- Only the sender persists the diary. The recipient can read it, but
    -- cannot inject narrative into the sender's journey.
    if v_user <> v_letter.sender_id then
        raise exception 'Only the sender can write this journey diary.';
    end if;

    if p_events is null or jsonb_typeof(p_events) <> 'array' then
        raise exception 'Events must be a JSON array.';
    end if;

    if jsonb_array_length(p_events) > 64 then
        raise exception 'A journey can have at most 64 events.';
    end if;

    for v_event in select * from jsonb_array_elements(p_events)
    loop
        v_key := btrim(coalesce(v_event ->> 'event_key', ''));
        v_sequence := (v_event ->> 'sequence')::integer;
        v_type := coalesce(v_event ->> 'event_type', '');
        v_progress := (v_event ->> 'progress')::double precision;
        v_latitude := (v_event ->> 'latitude')::double precision;
        v_longitude := (v_event ->> 'longitude')::double precision;
        v_title := btrim(coalesce(v_event ->> 'title', ''));
        v_narrative := btrim(coalesce(v_event ->> 'narrative', ''));
        v_place := btrim(coalesce(v_event ->> 'place_name', ''));
        v_country := btrim(coalesce(v_event ->> 'country', ''));

        if v_key = '' or char_length(v_key) > 80 then
            raise exception 'Invalid event key.';
        end if;
        if v_sequence is null or v_sequence < 0 or v_sequence > 64 then
            raise exception 'Invalid event sequence.';
        end if;
        if v_type not in (
            'DEPARTURE', 'CITY_STOP', 'CAFE', 'REST', 'MEETING', 'WEATHER',
            'BORDER', 'DELAY', 'APPROACH', 'ARRIVAL'
        ) then
            raise exception 'Unknown event type.';
        end if;
        if v_progress is null or v_progress < 0.0 or v_progress > 1.0 then
            raise exception 'Invalid event progress.';
        end if;
        if v_latitude is null or v_latitude < -90.0 or v_latitude > 90.0 then
            raise exception 'Invalid event latitude.';
        end if;
        if v_longitude is null or v_longitude < -180.0 or v_longitude > 180.0 then
            raise exception 'Invalid event longitude.';
        end if;
        if v_title = '' or v_narrative = '' or v_place = '' or v_country = '' then
            raise exception 'Event text cannot be empty.';
        end if;
        if char_length(v_title) > 120
            or char_length(v_narrative) > 600
            or char_length(v_place) > 80
            or char_length(v_country) > 80
        then
            raise exception 'Event text is too long.';
        end if;

        -- The server owns the clock. A client-supplied timestamp is ignored.
        v_at := v_letter.journey_start
            + ((v_letter.journey_end - v_letter.journey_start) * v_progress);

        insert into public.journey_events (
            letter_id,
            event_key,
            sequence,
            event_type,
            title,
            narrative,
            place_name,
            country,
            latitude,
            longitude,
            progress,
            event_at
        )
        values (
            p_letter_id,
            v_key,
            v_sequence,
            v_type,
            v_title,
            v_narrative,
            v_place,
            v_country,
            v_latitude,
            v_longitude,
            v_progress,
            v_at
        )
        on conflict do nothing;

        if found then
            v_count := v_count + 1;
        end if;
    end loop;

    return v_count;
end;
$$;

revoke all on function public.sync_journey_events(uuid, jsonb) from public;
revoke all on function public.sync_journey_events(uuid, jsonb) from anon;
grant execute on function public.sync_journey_events(uuid, jsonb) to authenticated;
