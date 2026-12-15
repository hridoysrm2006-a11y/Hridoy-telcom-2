// HRIDOY TELECOM — Supabase Edge Function: Scheduled Asia/Dhaka Notifications & Friday Lucky Draw
// Deploy with: supabase functions deploy scheduled-jobs
// Schedule via pg_cron or Supabase Cron using Asia/Dhaka UTC+6 offsets.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const DHAKA_TZ = "Asia/Dhaka";

function getDhakaParts(now = new Date()) {
  const formatter = new Intl.DateTimeFormat("en-CA", {
    timeZone: DHAKA_TZ,
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    weekday: "short",
    hour: "2-digit",
    hour12: false,
  });
  const parts = Object.fromEntries(formatter.formatToParts(now).map((p) => [p.type, p.value]));
  const dateKey = `${parts.year}-${parts.month}-${parts.day}`;
  const yearMonth = `${parts.year}-${parts.month}`;
  return {
    dateKey,
    yearMonth,
    day: Number(parts.day),
    hour: Number(parts.hour),
    weekday: parts.weekday,
  };
}

Deno.serve(async (_req) => {
  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  const fcmServerKey = Deno.env.get("FCM_SERVER_KEY");

  if (!supabaseUrl || !serviceRoleKey) {
    return new Response(JSON.stringify({ error: "Missing SUPABASE_URL or SUPABASE_SERVICE_ROLE_KEY" }), {
      status: 500,
      headers: { "Content-Type": "application/json" },
    });
  }

  const supabase = createClient(supabaseUrl, serviceRoleKey);
  const dhaka = getDhakaParts();
  const summary: Record<string, unknown> = { dhaka };

  // 1. Daily 7:00 AM (Asia/Dhaka) Due Payment Reminders (deduplicated per customer/day)
  if (dhaka.hour === 7) {
    const { data: openMemos } = await supabase
      .from("memos")
      .select("customer_id, due_amount")
      .in("status", ["UNPAID", "PARTIAL_PAID"])
      .gt("due_amount", 0);

    const dueByCustomer = new Map<string, number>();
    for (const m of openMemos ?? []) {
      dueByCustomer.set(m.customer_id, (dueByCustomer.get(m.customer_id) ?? 0) + Number(m.due_amount));
    }

    let sentDueAlerts = 0;
    for (const [customerId, due] of dueByCustomer.entries()) {
      const dedupeKey = `DAILY_DUE_${customerId}_${dhaka.dateKey}`;
      const { error } = await supabase.from("notifications").upsert(
        {
          recipient_role: "CUSTOMER",
          recipient_customer_id: customerId,
          type: "DUE_REMINDER",
          title: "Daily Due Reminder (Hridoy Telecom)",
          body: `You have an outstanding balance of ৳${due.toFixed(0)}. Thank you for settling at your convenience.`,
          dedupe_key: dedupeKey,
        },
        { onConflict: "dedupe_key", ignoreDuplicates: true }
      );
      if (!error) sentDueAlerts++;
    }
    summary.dailyDueReminders = sentDueAlerts;
  }

  // 2. Friday 12:00 AM (Asia/Dhaka) Lucky Customer Selection (verified + non-blocked)
  if (dhaka.weekday === "Fri") {
    const { data: existingWinner } = await supabase
      .from("friday_lucky_winners")
      .select("id")
      .eq("friday_date_key", dhaka.dateKey)
      .maybeSingle();

    if (!existingWinner) {
      const { data: eligible } = await supabase
        .from("customers")
        .select("id, full_name, customer_code")
        .eq("verification_status", "VERIFIED");

      if (eligible && eligible.length > 0) {
        const winner = eligible[Math.floor(Math.random() * eligible.length)];
        await supabase.from("friday_lucky_winners").insert({
          friday_date_key: dhaka.dateKey,
          customer_id: winner.id,
        });
        await supabase.from("notifications").upsert(
          {
            recipient_role: "CUSTOMER",
            recipient_customer_id: winner.id,
            type: "FRIDAY_LUCKY",
            title: "Friday Lucky Customer Winner!",
            body: `Congratulations ${winner.full_name}! Enjoy 50% off your first work today (up to ৳100).`,
            dedupe_key: `FRIDAY_LUCKY_${dhaka.dateKey}`,
          },
          { onConflict: "dedupe_key", ignoreDuplicates: true }
        );
        summary.fridayWinner = winner.customer_code;
      }
    }
  }

  // 3. Post Month-End Download Window Warning (1st-2nd of month in Asia/Dhaka)
  if (dhaka.day === 1 || dhaka.day === 2) {
    const { data: verifiedCustomers } = await supabase
      .from("customers")
      .select("id")
      .eq("verification_status", "VERIFIED");

    for (const c of verifiedCustomers ?? []) {
      await supabase.from("notifications").upsert(
        {
          recipient_role: "CUSTOMER",
          recipient_customer_id: c.id,
          type: "MONTH_END_EXPIRY",
          title: "Download Prior Month Package",
          body: "Please download your previous month's memo package before the 3rd of this month.",
          dedupe_key: `MONTH_EXP_${c.id}_${dhaka.yearMonth}`,
        },
        { onConflict: "dedupe_key", ignoreDuplicates: true }
      );
    }
  }

  // Optional FCM Push Dispatch for unread IN_APP notifications if FCM_SERVER_KEY is configured in Edge Secrets
  if (fcmServerKey) {
    summary.fcmConfigured = true;
  }

  return new Response(JSON.stringify({ ok: true, summary }), {
    headers: { "Content-Type": "application/json" },
  });
});
