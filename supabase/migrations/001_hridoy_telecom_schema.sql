-- =============================================================================
-- HRIDOY TELECOM — Complete Cloud Schema, RLS & Two-Way Sync RPCs (Supabase)
-- Paste into Supabase SQL Editor and click RUN once.
-- Timezone standard: Asia/Dhaka
-- =============================================================================

create extension if not exists pgcrypto with schema extensions;

-- 1. Admin Account
create table if not exists public.admin_accounts (
  id text primary key,
  username text unique not null,
  password_bcrypt text not null,
  must_change_password boolean not null default true,
  created_at_millis bigint not null,
  last_login_at_millis bigint
);

-- 2. Customers
create table if not exists public.customers (
  id text primary key,
  customer_code text unique not null,
  full_name text not null,
  mobile_number text unique not null,
  password_bcrypt text not null,
  address text not null default '',
  company_name text,
  email text,
  photo_uri text,
  qr_token text unique not null,
  verification_status text not null default 'PENDING_VERIFICATION'
    check (verification_status in ('PENDING_VERIFICATION', 'VERIFIED', 'CORRECTION_REQUIRED', 'BLOCKED')),
  ranking text not null default 'NEW_CUSTOMER'
    check (ranking in ('NEW_CUSTOMER', 'REGULAR_CUSTOMER', 'VIP_CUSTOMER', 'HIGH_DUE_CUSTOMER')),
  total_work_amount double precision not null default 0,
  total_paid double precision not null default 0,
  total_due double precision not null default 0,
  lifetime_work_amount double precision not null default 0,
  current_month_work_amount double precision not null default 0,
  current_month_service_count integer not null default 0,
  loyalty_points integer not null default 0,
  created_at_millis bigint not null
);

-- 3. Cloud Sessions & Device Tracking
create table if not exists public.cloud_sessions (
  token text primary key,
  role text not null check (role in ('ADMIN', 'CUSTOMER')),
  user_id text not null,
  device_id text,
  expires_at_millis bigint not null,
  created_at_millis bigint not null
);

-- 4. Quick Services
create table if not exists public.services (
  id text primary key,
  name text not null,
  unit text not null default 'pcs',
  default_price double precision not null default 0,
  is_active boolean not null default true,
  created_at_millis bigint not null
);

-- 5. Memos, Line Items & History
create table if not exists public.memos (
  internal_id text primary key,
  memo_number text unique not null,
  year_month text not null,
  customer_id text not null references public.customers(id) on delete cascade,
  customer_code text not null,
  customer_name text not null,
  customer_mobile text not null,
  company_name text,
  subtotal double precision not null default 0,
  discount double precision not null default 0,
  friday_discount double precision not null default 0,
  loyalty_discount double precision not null default 0,
  grand_total double precision not null default 0,
  paid_amount double precision not null default 0,
  due_amount double precision not null default 0,
  status text not null default 'UNPAID'
    check (status in ('PAID', 'PARTIAL_PAID', 'UNPAID', 'CANCELLED')),
  notes text,
  created_by text not null default 'Admin',
  created_at_millis bigint not null,
  updated_at_millis bigint not null
);

create table if not exists public.memo_items (
  id text primary key,
  memo_internal_id text not null references public.memos(internal_id) on delete cascade,
  service_id text,
  service_name text not null,
  unit text not null default 'pcs',
  quantity integer not null check (quantity > 0),
  unit_rate double precision not null check (unit_rate >= 0),
  line_total double precision not null check (line_total >= 0)
);

create table if not exists public.memo_history (
  id text primary key,
  memo_internal_id text not null references public.memos(internal_id) on delete cascade,
  action text not null,
  summary text not null,
  actor text not null,
  created_at_millis bigint not null
);

-- 6. Payments, FIFO Allocations & Customer Payment Requests
create table if not exists public.payments (
  id text primary key,
  customer_id text not null references public.customers(id) on delete cascade,
  customer_code text not null,
  customer_name text not null,
  amount double precision not null check (amount > 0),
  method text not null,
  transaction_ref text,
  recorded_by text not null default 'Admin',
  note text,
  is_adjustment boolean not null default false,
  created_at_millis bigint not null
);

create table if not exists public.payment_allocations (
  id text primary key,
  payment_id text not null references public.payments(id) on delete cascade,
  memo_internal_id text not null references public.memos(internal_id) on delete cascade,
  memo_number text not null,
  allocated_amount double precision not null check (allocated_amount > 0),
  created_at_millis bigint not null
);

create table if not exists public.payment_requests (
  id text primary key,
  customer_id text not null references public.customers(id) on delete cascade,
  customer_code text not null,
  customer_name text not null,
  amount double precision not null check (amount > 0),
  method text not null,
  transaction_ref text not null,
  screenshot_uri text,
  note text,
  status text not null default 'PENDING' check (status in ('PENDING', 'APPROVED', 'REJECTED')),
  rejection_reason text,
  reviewed_by text,
  reviewed_at_millis bigint,
  created_at_millis bigint not null
);

-- 7. Monthly Accounting Archives
create table if not exists public.monthly_archives (
  id text primary key,
  year_month text unique not null,
  work_amount double precision not null default 0,
  memo_count integer not null default 0,
  total_collection double precision not null default 0,
  outstanding_due double precision not null default 0,
  previous_month_outstanding double precision not null default 0,
  carry_forward_approved boolean not null default false,
  approved_by text,
  approved_at_millis bigint,
  created_at_millis bigint not null
);

-- 8. Support Tickets & Messages
create table if not exists public.support_tickets (
  id text primary key,
  customer_id text not null references public.customers(id) on delete cascade,
  customer_code text not null,
  customer_name text not null,
  category text not null,
  subject text not null,
  status text not null default 'OPEN' check (status in ('OPEN', 'PENDING', 'RESOLVED')),
  created_at_millis bigint not null,
  updated_at_millis bigint not null
);

create table if not exists public.support_messages (
  id text primary key,
  ticket_id text not null references public.support_tickets(id) on delete cascade,
  sender_role text not null check (sender_role in ('ADMIN', 'CUSTOMER')),
  sender_name text not null,
  message text not null,
  created_at_millis bigint not null
);

-- 9. Loyalty, Friday Winners, Notifications, Audit & Settings
create table if not exists public.loyalty_transactions (
  id text primary key,
  customer_id text not null references public.customers(id) on delete cascade,
  points_delta integer not null,
  type text not null,
  reference_memo_id text,
  note text not null,
  actor text not null,
  created_at_millis bigint not null
);

create table if not exists public.friday_winners (
  id text primary key,
  friday_date_key text unique not null,
  customer_id text not null references public.customers(id) on delete cascade,
  customer_code text not null,
  customer_name text not null,
  customer_mobile text not null,
  discount_redeemed boolean not null default false,
  redeemed_memo_id text,
  discount_amount double precision not null default 0,
  selected_at_millis bigint not null
);

create table if not exists public.notifications (
  id text primary key,
  recipient_role text not null check (recipient_role in ('ADMIN', 'CUSTOMER')),
  recipient_customer_id text,
  type text not null,
  title text not null,
  body text not null,
  is_read boolean not null default false,
  dedupe_key text unique not null,
  created_at_millis bigint not null
);

create table if not exists public.audit_logs (
  id text primary key,
  action text not null,
  entity_type text not null,
  entity_id text not null,
  old_value text,
  new_value text,
  actor text not null,
  created_at_millis bigint not null
);

create table if not exists public.app_settings (
  id integer primary key default 1,
  shop_name text not null default 'HRIDOY TELECOM',
  shop_mobile text not null default '+880 1700-000000',
  shop_address text not null default 'Dhaka, Bangladesh',
  shop_email text not null default 'contact@hridoytelecom.com',
  regular_threshold double precision not null default 2000,
  vip_threshold double precision not null default 10000,
  high_due_threshold double precision not null default 2000,
  loyalty_points_per_redemption integer not null default 100,
  loyalty_discount_value double precision not null default 50,
  min_redemption_points integer not null default 50,
  max_redemption_points integer not null default 500,
  redemption_enabled boolean not null default true,
  friday_promo_enabled boolean not null default true,
  daily_reminder_enabled boolean not null default true,
  whatsapp_business_note text not null default 'Manual WhatsApp sharing enabled.'
);

-- =============================================================================
-- ROW LEVEL SECURITY (Zero anonymous table access — access via verified RPCs)
-- =============================================================================
alter table public.admin_accounts enable row level security;
alter table public.customers enable row level security;
alter table public.cloud_sessions enable row level security;
alter table public.services enable row level security;
alter table public.memos enable row level security;
alter table public.memo_items enable row level security;
alter table public.memo_history enable row level security;
alter table public.payments enable row level security;
alter table public.payment_allocations enable row level security;
alter table public.payment_requests enable row level security;
alter table public.monthly_archives enable row level security;
alter table public.support_tickets enable row level security;
alter table public.support_messages enable row level security;
alter table public.loyalty_transactions enable row level security;
alter table public.friday_winners enable row level security;
alter table public.notifications enable row level security;
alter table public.audit_logs enable row level security;
alter table public.app_settings enable row level security;

-- =============================================================================
-- SERVER-SIDE AUTH & CLOUD SYNC RPC FUNCTIONS
-- =============================================================================

create or replace function public.ht_bootstrap_or_login_admin(
  p_username text,
  p_password text,
  p_device_id text default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
  v_admin public.admin_accounts%rowtype;
  v_now bigint := (extract(epoch from now()) * 1000)::bigint;
  v_token text;
  v_has_admin boolean;
begin
  if lower(trim(p_username)) <> 'admin' then
    return jsonb_build_object('ok', false, 'error', 'NOT_ADMIN');
  end if;

  select exists(select 1 from public.admin_accounts) into v_has_admin;

  if not v_has_admin then
    insert into public.admin_accounts (id, username, password_bcrypt, must_change_password, created_at_millis, last_login_at_millis)
    values (
      'admin-root',
      'Admin',
      extensions.crypt(p_password, extensions.gen_salt('bf')),
      true,
      v_now,
      v_now
    )
    returning * into v_admin;
  else
    select * into v_admin from public.admin_accounts where lower(username) = 'admin' limit 1;
    if v_admin.password_bcrypt <> extensions.crypt(p_password, v_admin.password_bcrypt) then
      return jsonb_build_object('ok', false, 'error', 'INVALID_CREDENTIALS');
    end if;
    update public.admin_accounts set last_login_at_millis = v_now where id = v_admin.id;
  end if;

  v_token := encode(extensions.gen_random_bytes(32), 'hex');
  insert into public.cloud_sessions (token, role, user_id, device_id, expires_at_millis, created_at_millis)
  values (v_token, 'ADMIN', v_admin.id, p_device_id, v_now + (30::bigint * 86400 * 1000), v_now);

  return jsonb_build_object(
    'ok', true,
    'token', v_token,
    'must_change_password', v_admin.must_change_password
  );
end;
$$;

create or replace function public.ht_register_customer(
  p_payload jsonb
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
  v_now bigint := (extract(epoch from now()) * 1000)::bigint;
  v_mobile text := trim(p_payload->>'mobileNumber');
  v_id text := coalesce(nullif(p_payload->>'id', ''), gen_random_uuid()::text);
  v_code text;
  v_count integer;
  v_qr text := coalesce(nullif(p_payload->>'qrToken', ''), 'HTC-' || encode(extensions.gen_random_bytes(8), 'hex'));
  v_status text := coalesce(nullif(p_payload->>'verificationStatus', ''), 'PENDING_VERIFICATION');
  v_token text;
  v_row public.customers%rowtype;
begin
  if exists(select 1 from public.customers where mobile_number = v_mobile) then
    return jsonb_build_object('ok', false, 'error', 'MOBILE_ALREADY_EXISTS');
  end if;

  select count(*) into v_count from public.customers;
  v_code := coalesce(nullif(p_payload->>'customerCode', ''), 'HT-' || (1001 + v_count)::text);

  insert into public.customers (
    id, customer_code, full_name, mobile_number, password_bcrypt, address,
    company_name, email, photo_uri, qr_token, verification_status, ranking, created_at_millis
  )
  values (
    v_id,
    v_code,
    trim(p_payload->>'fullName'),
    v_mobile,
    extensions.crypt(p_payload->>'password', extensions.gen_salt('bf')),
    trim(coalesce(p_payload->>'address', '')),
    nullif(trim(coalesce(p_payload->>'companyName', '')), ''),
    nullif(trim(coalesce(p_payload->>'email', '')), ''),
    nullif(p_payload->>'photoUri', ''),
    v_qr,
    v_status,
    'NEW_CUSTOMER',
    v_now
  )
  returning * into v_row;

  insert into public.notifications (id, recipient_role, recipient_customer_id, type, title, body, is_read, dedupe_key, created_at_millis)
  values (
    gen_random_uuid()::text,
    'ADMIN',
    null,
    'NEW_REGISTRATION',
    'New Customer Registration',
    v_row.full_name || ' (' || v_row.customer_code || ' • ' || v_row.mobile_number || ') awaits verification.',
    false,
    'NEW_REG_' || v_row.id,
    v_now
  )
  on conflict (dedupe_key) do nothing;

  v_token := encode(extensions.gen_random_bytes(32), 'hex');
  insert into public.cloud_sessions (token, role, user_id, device_id, expires_at_millis, created_at_millis)
  values (v_token, 'CUSTOMER', v_row.id, p_payload->>'deviceId', v_now + (30::bigint * 86400 * 1000), v_now);

  return jsonb_build_object(
    'ok', true,
    'token', v_token,
    'customer', to_jsonb(v_row) - 'password_bcrypt'
  );
end;
$$;

create or replace function public.ht_login_customer(
  p_identifier text,
  p_password text,
  p_device_id text default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
  v_now bigint := (extract(epoch from now()) * 1000)::bigint;
  v_ident text := trim(p_identifier);
  v_row public.customers%rowtype;
  v_token text;
  v_known_device boolean;
begin
  select * into v_row
  from public.customers
  where mobile_number = v_ident or upper(customer_code) = upper(v_ident)
  limit 1;

  if not found then
    return jsonb_build_object('ok', false, 'error', 'INVALID_CREDENTIALS');
  end if;

  if v_row.password_bcrypt <> extensions.crypt(p_password, v_row.password_bcrypt) then
    return jsonb_build_object('ok', false, 'error', 'INVALID_CREDENTIALS');
  end if;

  if v_row.verification_status = 'BLOCKED' then
    return jsonb_build_object('ok', false, 'error', 'ACCOUNT_BLOCKED');
  end if;

  if p_device_id is not null and length(p_device_id) > 0 then
    select exists(
      select 1 from public.cloud_sessions
      where user_id = v_row.id and device_id = p_device_id
    ) into v_known_device;
    if not v_known_device then
      insert into public.notifications (id, recipient_role, recipient_customer_id, type, title, body, is_read, dedupe_key, created_at_millis)
      values (
        gen_random_uuid()::text,
        'CUSTOMER',
        v_row.id,
        'NEW_DEVICE_LOGIN',
        'New Device Sign-In',
        'Your account signed in from a new Android device.',
        false,
        'DEV_LOGIN_' || v_row.id || '_' || p_device_id || '_' || (v_now / 60000)::text,
        v_now
      )
      on conflict (dedupe_key) do nothing;
    end if;
  end if;

  v_token := encode(extensions.gen_random_bytes(32), 'hex');
  insert into public.cloud_sessions (token, role, user_id, device_id, expires_at_millis, created_at_millis)
  values (v_token, 'CUSTOMER', v_row.id, p_device_id, v_now + (30::bigint * 86400 * 1000), v_now);

  return jsonb_build_object(
    'ok', true,
    'token', v_token,
    'customer', to_jsonb(v_row) - 'password_bcrypt'
  );
end;
$$;

create or replace function public.ht_change_password(
  p_token text,
  p_new_password text
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
  v_now bigint := (extract(epoch from now()) * 1000)::bigint;
  v_sess public.cloud_sessions%rowtype;
  v_admin public.admin_accounts%rowtype;
begin
  select * into v_sess from public.cloud_sessions where token = p_token and expires_at_millis > v_now;
  if not found then
    return jsonb_build_object('ok', false, 'error', 'UNAUTHORIZED');
  end if;

  if v_sess.role = 'ADMIN' then
    select * into v_admin from public.admin_accounts where id = v_sess.user_id;
    if v_admin.password_bcrypt = extensions.crypt(p_new_password, v_admin.password_bcrypt) then
      return jsonb_build_object('ok', false, 'error', 'SAME_AS_INITIAL');
    end if;
    update public.admin_accounts
    set password_bcrypt = extensions.crypt(p_new_password, extensions.gen_salt('bf')),
        must_change_password = false
    where id = v_sess.user_id;
  else
    update public.customers
    set password_bcrypt = extensions.crypt(p_new_password, extensions.gen_salt('bf'))
    where id = v_sess.user_id;
  end if;

  return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.ht_reset_customer_password(
  p_mobile text,
  p_new_password text
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
  v_updated integer;
begin
  update public.customers
  set password_bcrypt = extensions.crypt(p_new_password, extensions.gen_salt('bf'))
  where mobile_number = trim(p_mobile);
  get diagnostics v_updated = row_count;
  if v_updated = 0 then
    return jsonb_build_object('ok', false, 'error', 'ACCOUNT_NOT_FOUND');
  end if;
  return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.ht_sync_push(
  p_token text,
  p_payload jsonb
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
  v_now bigint := (extract(epoch from now()) * 1000)::bigint;
  v_sess public.cloud_sessions%rowtype;
  v_item jsonb;
begin
  select * into v_sess from public.cloud_sessions where token = p_token and expires_at_millis > v_now;
  if not found then
    return jsonb_build_object('ok', false, 'error', 'UNAUTHORIZED');
  end if;

  if v_sess.role = 'ADMIN' then
    -- 1. Settings
    if p_payload ? 'settings' then
      v_item := p_payload->'settings';
      insert into public.app_settings (
        id, shop_name, shop_mobile, shop_address, shop_email,
        regular_threshold, vip_threshold, high_due_threshold,
        loyalty_points_per_redemption, loyalty_discount_value,
        min_redemption_points, max_redemption_points,
        redemption_enabled, friday_promo_enabled, daily_reminder_enabled, whatsapp_business_note
      ) values (
        1,
        v_item->>'shopName', v_item->>'shopMobile', v_item->>'shopAddress', v_item->>'shopEmail',
        (v_item->>'regularThreshold')::double precision,
        (v_item->>'vipThreshold')::double precision,
        (v_item->>'highDueThreshold')::double precision,
        (v_item->>'loyaltyPointsPerRedemption')::integer,
        (v_item->>'loyaltyDiscountValue')::double precision,
        (v_item->>'minRedemptionPoints')::integer,
        (v_item->>'maxRedemptionPoints')::integer,
        (v_item->>'redemptionEnabled')::boolean,
        (v_item->>'fridayPromoEnabled')::boolean,
        (v_item->>'dailyReminderEnabled')::boolean,
        coalesce(v_item->>'whatsappBusinessNote', '')
      )
      on conflict (id) do update set
        shop_name = excluded.shop_name,
        shop_mobile = excluded.shop_mobile,
        shop_address = excluded.shop_address,
        shop_email = excluded.shop_email,
        regular_threshold = excluded.regular_threshold,
        vip_threshold = excluded.vip_threshold,
        high_due_threshold = excluded.high_due_threshold,
        loyalty_points_per_redemption = excluded.loyalty_points_per_redemption,
        loyalty_discount_value = excluded.loyalty_discount_value,
        min_redemption_points = excluded.min_redemption_points,
        max_redemption_points = excluded.max_redemption_points,
        redemption_enabled = excluded.redemption_enabled,
        friday_promo_enabled = excluded.friday_promo_enabled,
        daily_reminder_enabled = excluded.daily_reminder_enabled,
        whatsapp_business_note = excluded.whatsapp_business_note;
    end if;

    -- 2. Services
    for v_item in select * from jsonb_array_elements(coalesce(p_payload->'services', '[]'::jsonb)) loop
      insert into public.services (id, name, unit, default_price, is_active, created_at_millis)
      values (
        v_item->>'id', v_item->>'name', v_item->>'unit',
        (v_item->>'defaultPrice')::double precision, (v_item->>'isActive')::boolean,
        (v_item->>'createdAtMillis')::bigint
      )
      on conflict (id) do update set
        name = excluded.name, unit = excluded.unit, default_price = excluded.default_price, is_active = excluded.is_active;
    end loop;

    -- 3. Customers
    for v_item in select * from jsonb_array_elements(coalesce(p_payload->'customers', '[]'::jsonb)) loop
      insert into public.customers (
        id, customer_code, full_name, mobile_number, password_bcrypt, address,
        company_name, email, photo_uri, qr_token, verification_status, ranking,
        total_work_amount, total_paid, total_due, lifetime_work_amount,
        current_month_work_amount, current_month_service_count, loyalty_points, created_at_millis
      ) values (
        v_item->>'id', v_item->>'customerCode', v_item->>'fullName', v_item->>'mobileNumber',
        case when nullif(v_item->>'plainPassword', '') is not null
          then extensions.crypt(v_item->>'plainPassword', extensions.gen_salt('bf'))
          else extensions.crypt(extensions.gen_random_uuid()::text, extensions.gen_salt('bf'))
        end,
        coalesce(v_item->>'address', ''), nullif(v_item->>'companyName', ''),
        nullif(v_item->>'email', ''), nullif(v_item->>'photoUri', ''), v_item->>'qrToken',
        v_item->>'verificationStatus', v_item->>'ranking',
        (v_item->>'totalWorkAmount')::double precision,
        (v_item->>'totalPaid')::double precision,
        (v_item->>'totalDue')::double precision,
        (v_item->>'lifetimeWorkAmount')::double precision,
        (v_item->>'currentMonthWorkAmount')::double precision,
        (v_item->>'currentMonthServiceCount')::integer,
        (v_item->>'loyaltyPoints')::integer,
        (v_item->>'createdAtMillis')::bigint
      )
      on conflict (id) do update set
        full_name = excluded.full_name,
        address = excluded.address,
        company_name = excluded.company_name,
        email = excluded.email,
        verification_status = excluded.verification_status,
        ranking = excluded.ranking,
        total_work_amount = excluded.total_work_amount,
        total_paid = excluded.total_paid,
        total_due = excluded.total_due,
        lifetime_work_amount = excluded.lifetime_work_amount,
        current_month_work_amount = excluded.current_month_work_amount,
        current_month_service_count = excluded.current_month_service_count,
        loyalty_points = excluded.loyalty_points;
    end loop;

    -- 4. Memos & Items & History
    for v_item in select * from jsonb_array_elements(coalesce(p_payload->'memos', '[]'::jsonb)) loop
      insert into public.memos (
        internal_id, memo_number, year_month, customer_id, customer_code, customer_name, customer_mobile, company_name,
        subtotal, discount, friday_discount, loyalty_discount, grand_total, paid_amount, due_amount, status, notes,
        created_by, created_at_millis, updated_at_millis
      ) values (
        v_item->>'internalId', v_item->>'memoNumber', v_item->>'yearMonth', v_item->>'customerId',
        v_item->>'customerCode', v_item->>'customerName', v_item->>'customerMobile', nullif(v_item->>'companyName', ''),
        (v_item->>'subtotal')::double precision, (v_item->>'discount')::double precision,
        (v_item->>'fridayDiscount')::double precision, (v_item->>'loyaltyDiscount')::double precision,
        (v_item->>'grandTotal')::double precision, (v_item->>'paidAmount')::double precision,
        (v_item->>'dueAmount')::double precision, v_item->>'status', nullif(v_item->>'notes', ''),
        coalesce(v_item->>'createdBy', 'Admin'), (v_item->>'createdAtMillis')::bigint, (v_item->>'updatedAtMillis')::bigint
      )
      on conflict (internal_id) do update set
        subtotal = excluded.subtotal, discount = excluded.discount,
        friday_discount = excluded.friday_discount, loyalty_discount = excluded.loyalty_discount,
        grand_total = excluded.grand_total,
        paid_amount = excluded.paid_amount, due_amount = excluded.due_amount, status = excluded.status,
        notes = excluded.notes, updated_at_millis = excluded.updated_at_millis
        where public.memos.updated_at_millis <= excluded.updated_at_millis;
    end loop;

    for v_item in select * from jsonb_array_elements(coalesce(p_payload->'memoItems', '[]'::jsonb)) loop
      insert into public.memo_items (id, memo_internal_id, service_id, service_name, unit, quantity, unit_rate, line_total)
      values (
        v_item->>'id', v_item->>'memoInternalId', nullif(v_item->>'serviceId', ''), v_item->>'serviceName',
        v_item->>'unit', (v_item->>'quantity')::integer, (v_item->>'unitRate')::double precision, (v_item->>'lineTotal')::double precision
      ) on conflict (id) do nothing;
    end loop;

    for v_item in select * from jsonb_array_elements(coalesce(p_payload->'memoHistory', '[]'::jsonb)) loop
      insert into public.memo_history (id, memo_internal_id, action, summary, actor, created_at_millis)
      values (v_item->>'id', v_item->>'memoInternalId', v_item->>'action', v_item->>'summary', v_item->>'actor', (v_item->>'createdAtMillis')::bigint)
      on conflict (id) do nothing;
    end loop;

    -- 5. Payments, Allocations, Payment Requests
    for v_item in select * from jsonb_array_elements(coalesce(p_payload->'payments', '[]'::jsonb)) loop
      insert into public.payments (id, customer_id, customer_code, customer_name, amount, method, transaction_ref, recorded_by, note, is_adjustment, created_at_millis)
      values (
        v_item->>'id', v_item->>'customerId', v_item->>'customerCode', v_item->>'customerName',
        (v_item->>'amount')::double precision, v_item->>'method', nullif(v_item->>'transactionRef', ''),
        coalesce(v_item->>'recordedBy', 'Admin'), nullif(v_item->>'note', ''), (v_item->>'isAdjustment')::boolean,
        (v_item->>'createdAtMillis')::bigint
      ) on conflict (id) do nothing;
    end loop;

    for v_item in select * from jsonb_array_elements(coalesce(p_payload->'paymentAllocations', '[]'::jsonb)) loop
      insert into public.payment_allocations (id, payment_id, memo_internal_id, memo_number, allocated_amount, created_at_millis)
      values (
        v_item->>'id', v_item->>'paymentId', v_item->>'memoInternalId', v_item->>'memoNumber',
        (v_item->>'allocatedAmount')::double precision, (v_item->>'createdAtMillis')::bigint
      ) on conflict (id) do nothing;
    end loop;

    for v_item in select * from jsonb_array_elements(coalesce(p_payload->'paymentRequests', '[]'::jsonb)) loop
      insert into public.payment_requests (id, customer_id, customer_code, customer_name, amount, method, transaction_ref, screenshot_uri, note, status, rejection_reason, reviewed_by, reviewed_at_millis, created_at_millis)
      values (
        v_item->>'id', v_item->>'customerId', v_item->>'customerCode', v_item->>'customerName',
        (v_item->>'amount')::double precision, v_item->>'method', v_item->>'transactionRef',
        nullif(v_item->>'screenshotUri', ''), nullif(v_item->>'note', ''), v_item->>'status',
        nullif(v_item->>'rejectionReason', ''), nullif(v_item->>'reviewedBy', ''),
        nullif(v_item->>'reviewedAtMillis', '')::bigint, (v_item->>'createdAtMillis')::bigint
      ) on conflict (id) do update set
        status = excluded.status, rejection_reason = excluded.rejection_reason,
        reviewed_by = excluded.reviewed_by, reviewed_at_millis = excluded.reviewed_at_millis;
    end loop;

    -- 6. Monthly Archives, Support, Loyalty, Friday Winners, Notifications, Audit
    for v_item in select * from jsonb_array_elements(coalesce(p_payload->'monthlyArchives', '[]'::jsonb)) loop
      insert into public.monthly_archives (id, year_month, work_amount, memo_count, total_collection, outstanding_due, previous_month_outstanding, carry_forward_approved, approved_by, approved_at_millis, created_at_millis)
      values (
        v_item->>'id', v_item->>'yearMonth', (v_item->>'workAmount')::double precision,
        (v_item->>'memoCount')::integer, (v_item->>'totalCollection')::double precision,
        (v_item->>'outstandingDue')::double precision, (v_item->>'previousMonthOutstanding')::double precision,
        (v_item->>'carryForwardApproved')::boolean, nullif(v_item->>'approvedBy', ''),
        nullif(v_item->>'approvedAtMillis', '')::bigint, (v_item->>'createdAtMillis')::bigint
      ) on conflict (year_month) do update set
        work_amount = excluded.work_amount, memo_count = excluded.memo_count,
        total_collection = excluded.total_collection, outstanding_due = excluded.outstanding_due,
        previous_month_outstanding = excluded.previous_month_outstanding,
        carry_forward_approved = excluded.carry_forward_approved,
        approved_by = excluded.approved_by, approved_at_millis = excluded.approved_at_millis;
    end loop;

    for v_item in select * from jsonb_array_elements(coalesce(p_payload->'supportTickets', '[]'::jsonb)) loop
      insert into public.support_tickets (id, customer_id, customer_code, customer_name, category, subject, status, created_at_millis, updated_at_millis)
      values (
        v_item->>'id', v_item->>'customerId', v_item->>'customerCode', v_item->>'customerName',
        v_item->>'category', v_item->>'subject', v_item->>'status',
        (v_item->>'createdAtMillis')::bigint, (v_item->>'updatedAtMillis')::bigint
      ) on conflict (id) do update set
        status = excluded.status, updated_at_millis = greatest(public.support_tickets.updated_at_millis, excluded.updated_at_millis);
    end loop;

    for v_item in select * from jsonb_array_elements(coalesce(p_payload->'supportMessages', '[]'::jsonb)) loop
      insert into public.support_messages (id, ticket_id, sender_role, sender_name, message, created_at_millis)
      values (v_item->>'id', v_item->>'ticketId', v_item->>'senderRole', v_item->>'senderName', v_item->>'message', (v_item->>'createdAtMillis')::bigint)
      on conflict (id) do nothing;
    end loop;

    for v_item in select * from jsonb_array_elements(coalesce(p_payload->'loyaltyTransactions', '[]'::jsonb)) loop
      insert into public.loyalty_transactions (id, customer_id, points_delta, type, reference_memo_id, note, actor, created_at_millis)
      values (
        v_item->>'id', v_item->>'customerId', (v_item->>'pointsDelta')::integer, v_item->>'type',
        nullif(v_item->>'referenceMemoId', ''), v_item->>'note', v_item->>'actor', (v_item->>'createdAtMillis')::bigint
      ) on conflict (id) do nothing;
    end loop;

    for v_item in select * from jsonb_array_elements(coalesce(p_payload->'fridayWinners', '[]'::jsonb)) loop
      insert into public.friday_winners (id, friday_date_key, customer_id, customer_code, customer_name, customer_mobile, discount_redeemed, redeemed_memo_id, discount_amount, selected_at_millis)
      values (
        v_item->>'id', v_item->>'fridayDateKey', v_item->>'customerId', v_item->>'customerCode',
        v_item->>'customerName', v_item->>'customerMobile', (v_item->>'discountRedeemed')::boolean,
        nullif(v_item->>'redeemedMemoId', ''), (v_item->>'discountAmount')::double precision,
        (v_item->>'selectedAtMillis')::bigint
      ) on conflict (friday_date_key) do update set
        discount_redeemed = excluded.discount_redeemed, redeemed_memo_id = excluded.redeemed_memo_id, discount_amount = excluded.discount_amount;
    end loop;

    for v_item in select * from jsonb_array_elements(coalesce(p_payload->'notifications', '[]'::jsonb)) loop
      insert into public.notifications (id, recipient_role, recipient_customer_id, type, title, body, is_read, dedupe_key, created_at_millis)
      values (
        v_item->>'id', v_item->>'recipientRole', nullif(v_item->>'recipientCustomerId', ''), v_item->>'type',
        v_item->>'title', v_item->>'body', (v_item->>'isRead')::boolean, v_item->>'dedupeKey', (v_item->>'createdAtMillis')::bigint
      ) on conflict (dedupe_key) do update set is_read = (public.notifications.is_read or excluded.is_read);
    end loop;

    for v_item in select * from jsonb_array_elements(coalesce(p_payload->'auditLogs', '[]'::jsonb)) loop
      insert into public.audit_logs (id, action, entity_type, entity_id, old_value, new_value, actor, created_at_millis)
      values (
        v_item->>'id', v_item->>'action', v_item->>'entityType', v_item->>'entityId',
        nullif(v_item->>'oldValue', ''), nullif(v_item->>'newValue', ''), v_item->>'actor', (v_item->>'createdAtMillis')::bigint
      ) on conflict (id) do nothing;
    end loop;

  else
    -- Strict CUSTOMER-scoped pushes only
    if p_payload ? 'profileUpdate' then
      v_item := p_payload->'profileUpdate';
      update public.customers
      set full_name = coalesce(nullif(trim(v_item->>'fullName'), ''), full_name),
          address = coalesce(nullif(trim(v_item->>'address'), ''), address),
          company_name = nullif(trim(coalesce(v_item->>'companyName', '')), ''),
          email = nullif(trim(coalesce(v_item->>'email', '')), '')
      where id = v_sess.user_id;
    end if;

    for v_item in select * from jsonb_array_elements(coalesce(p_payload->'paymentRequests', '[]'::jsonb)) loop
      if v_item->>'customerId' = v_sess.user_id then
        insert into public.payment_requests (id, customer_id, customer_code, customer_name, amount, method, transaction_ref, screenshot_uri, note, status, created_at_millis)
        values (
          v_item->>'id', v_sess.user_id, v_item->>'customerCode', v_item->>'customerName',
          (v_item->>'amount')::double precision, v_item->>'method', v_item->>'transactionRef',
          nullif(v_item->>'screenshotUri', ''), nullif(v_item->>'note', ''), 'PENDING',
          (v_item->>'createdAtMillis')::bigint
        ) on conflict (id) do nothing;
      end if;
    end loop;

    for v_item in select * from jsonb_array_elements(coalesce(p_payload->'supportTickets', '[]'::jsonb)) loop
      if v_item->>'customerId' = v_sess.user_id then
        insert into public.support_tickets (id, customer_id, customer_code, customer_name, category, subject, status, created_at_millis, updated_at_millis)
        values (
          v_item->>'id', v_sess.user_id, v_item->>'customerCode', v_item->>'customerName',
          v_item->>'category', v_item->>'subject', v_item->>'status',
          (v_item->>'createdAtMillis')::bigint, (v_item->>'updatedAtMillis')::bigint
        ) on conflict (id) do nothing;
      end if;
    end loop;

    for v_item in select * from jsonb_array_elements(coalesce(p_payload->'supportMessages', '[]'::jsonb)) loop
      if exists(select 1 from public.support_tickets t where t.id = v_item->>'ticketId' and t.customer_id = v_sess.user_id) then
        insert into public.support_messages (id, ticket_id, sender_role, sender_name, message, created_at_millis)
        values (v_item->>'id', v_item->>'ticketId', 'CUSTOMER', v_item->>'senderName', v_item->>'message', (v_item->>'createdAtMillis')::bigint)
        on conflict (id) do nothing;
      end if;
    end loop;

    for v_item in select * from jsonb_array_elements(coalesce(p_payload->'notifications', '[]'::jsonb)) loop
      update public.notifications
      set is_read = true
      where id = v_item->>'id' and recipient_customer_id = v_sess.user_id and (v_item->>'isRead')::boolean = true;
    end loop;
  end if;

  return jsonb_build_object('ok', true, 'syncedAtMillis', v_now);
end;
$$;

create or replace function public.ht_sync_pull(
  p_token text
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
  v_now bigint := (extract(epoch from now()) * 1000)::bigint;
  v_sess public.cloud_sessions%rowtype;
  v_cust_status text;
begin
  select * into v_sess from public.cloud_sessions where token = p_token and expires_at_millis > v_now;
  if not found then
    return jsonb_build_object('ok', false, 'error', 'UNAUTHORIZED');
  end if;

  if v_sess.role = 'ADMIN' then
    return jsonb_build_object(
      'ok', true,
      'role', 'ADMIN',
      'settings', (select to_jsonb(s) from public.app_settings s where id = 1),
      'services', coalesce((select jsonb_agg(to_jsonb(s)) from public.services s), '[]'::jsonb),
      'customers', coalesce((select jsonb_agg(to_jsonb(c) - 'password_bcrypt') from public.customers c), '[]'::jsonb),
      'memos', coalesce((select jsonb_agg(to_jsonb(m)) from public.memos m), '[]'::jsonb),
      'memoItems', coalesce((select jsonb_agg(to_jsonb(mi)) from public.memo_items mi), '[]'::jsonb),
      'memoHistory', coalesce((select jsonb_agg(to_jsonb(mh)) from public.memo_history mh), '[]'::jsonb),
      'payments', coalesce((select jsonb_agg(to_jsonb(p)) from public.payments p), '[]'::jsonb),
      'paymentAllocations', coalesce((select jsonb_agg(to_jsonb(pa)) from public.payment_allocations pa), '[]'::jsonb),
      'paymentRequests', coalesce((select jsonb_agg(to_jsonb(pr)) from public.payment_requests pr), '[]'::jsonb),
      'monthlyArchives', coalesce((select jsonb_agg(to_jsonb(ma)) from public.monthly_archives ma), '[]'::jsonb),
      'supportTickets', coalesce((select jsonb_agg(to_jsonb(st)) from public.support_tickets st), '[]'::jsonb),
      'supportMessages', coalesce((select jsonb_agg(to_jsonb(sm)) from public.support_messages sm), '[]'::jsonb),
      'loyaltyTransactions', coalesce((select jsonb_agg(to_jsonb(lt)) from public.loyalty_transactions lt), '[]'::jsonb),
      'fridayWinners', coalesce((select jsonb_agg(to_jsonb(fw)) from public.friday_winners fw), '[]'::jsonb),
      'notifications', coalesce((select jsonb_agg(to_jsonb(n)) from public.notifications n), '[]'::jsonb),
      'auditLogs', coalesce((select jsonb_agg(to_jsonb(al)) from public.audit_logs al), '[]'::jsonb)
    );
  else
    select verification_status into v_cust_status from public.customers where id = v_sess.user_id;
    return jsonb_build_object(
      'ok', true,
      'role', 'CUSTOMER',
      'settings', (select to_jsonb(s) from public.app_settings s where id = 1),
      'services', coalesce((select jsonb_agg(to_jsonb(s)) from public.services s where is_active = true), '[]'::jsonb),
      'customers', coalesce((select jsonb_agg(to_jsonb(c) - 'password_bcrypt') from public.customers c where c.id = v_sess.user_id), '[]'::jsonb),
      'memos', case when v_cust_status = 'VERIFIED' then coalesce((select jsonb_agg(to_jsonb(m)) from public.memos m where m.customer_id = v_sess.user_id), '[]'::jsonb) else '[]'::jsonb end,
      'memoItems', case when v_cust_status = 'VERIFIED' then coalesce((select jsonb_agg(to_jsonb(mi)) from public.memo_items mi where exists(select 1 from public.memos m where m.internal_id = mi.memo_internal_id and m.customer_id = v_sess.user_id)), '[]'::jsonb) else '[]'::jsonb end,
      'payments', coalesce((select jsonb_agg(to_jsonb(p)) from public.payments p where p.customer_id = v_sess.user_id), '[]'::jsonb),
      'paymentAllocations', coalesce((select jsonb_agg(to_jsonb(pa)) from public.payment_allocations pa where exists(select 1 from public.payments p where p.id = pa.payment_id and p.customer_id = v_sess.user_id)), '[]'::jsonb),
      'paymentRequests', coalesce((select jsonb_agg(to_jsonb(pr)) from public.payment_requests pr where pr.customer_id = v_sess.user_id), '[]'::jsonb),
      'supportTickets', coalesce((select jsonb_agg(to_jsonb(st)) from public.support_tickets st where st.customer_id = v_sess.user_id), '[]'::jsonb),
      'supportMessages', coalesce((select jsonb_agg(to_jsonb(sm)) from public.support_messages sm where exists(select 1 from public.support_tickets st where st.id = sm.ticket_id and st.customer_id = v_sess.user_id)), '[]'::jsonb),
      'loyaltyTransactions', coalesce((select jsonb_agg(to_jsonb(lt)) from public.loyalty_transactions lt where lt.customer_id = v_sess.user_id), '[]'::jsonb),
      'fridayWinners', coalesce((select jsonb_agg(to_jsonb(fw)) from public.friday_winners fw where fw.customer_id = v_sess.user_id), '[]'::jsonb),
      'notifications', coalesce((select jsonb_agg(to_jsonb(n)) from public.notifications n where n.recipient_role = 'CUSTOMER' and (n.recipient_customer_id is null or n.recipient_customer_id = v_sess.user_id)), '[]'::jsonb)
    );
  end if;
end;
$$;

grant execute on function public.ht_bootstrap_or_login_admin(text, text, text) to anon, authenticated;
grant execute on function public.ht_register_customer(jsonb) to anon, authenticated;
grant execute on function public.ht_login_customer(text, text, text) to anon, authenticated;
grant execute on function public.ht_change_password(text, text) to anon, authenticated;
grant execute on function public.ht_reset_customer_password(text, text) to anon, authenticated;
grant execute on function public.ht_sync_push(text, jsonb) to anon, authenticated;
grant execute on function public.ht_sync_pull(text) to anon, authenticated;
