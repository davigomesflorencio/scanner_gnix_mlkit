-- Free-use counter for the watermark and signature features, one row per user and feature.
-- Run this in the Supabase SQL editor (or with `supabase db push`).

create table if not exists public.usage (
  user_id    uuid not null references auth.users (id) on delete cascade,
  feature    text not null check (feature in ('WATERMARK', 'SIGNATURE')),
  used       integer not null default 0 check (used >= 0),
  updated_at timestamptz not null default now(),
  primary key (user_id, feature)
);

alter table public.usage enable row level security;

-- A user can only read their own counters. There are NO insert/update/delete policies on purpose:
-- the only way to change a counter is register_usage() below, which can only add to it,
-- so a modified app cannot reset it.
drop policy if exists usage_select_own on public.usage;
create policy usage_select_own on public.usage
  for select to authenticated
  using (user_id = (select auth.uid()));

revoke all on public.usage from anon, authenticated;
grant select on public.usage to authenticated;

create or replace function public.register_usage(p_feature text, p_amount integer default 1)
returns integer
language plpgsql
security definer
set search_path = public
as $$
declare
  uid   uuid := auth.uid();
  total integer;
begin
  if uid is null then
    raise exception 'not authenticated' using errcode = '28000';
  end if;
  if p_feature not in ('WATERMARK', 'SIGNATURE') then
    raise exception 'invalid feature: %', p_feature using errcode = '22023';
  end if;
  if p_amount < 1 or p_amount > 10 then
    raise exception 'invalid amount: %', p_amount using errcode = '22023';
  end if;

  insert into public.usage as u (user_id, feature, used)
  values (uid, p_feature, p_amount)
  on conflict (user_id, feature)
  do update set used = u.used + p_amount, updated_at = now()
  returning u.used into total;

  return total;
end;
$$;

revoke all on function public.register_usage(text, integer) from public, anon;
grant execute on function public.register_usage(text, integer) to authenticated;
