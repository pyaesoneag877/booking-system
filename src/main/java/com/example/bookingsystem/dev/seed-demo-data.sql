-- Demo data for the dashboard: about a month of past bookings for one business.
-- Safe to run again: it replaces the previous demo bookings of that business.

delete from booking where organization_id = :org and notes = 'demo-data';

insert into customer (organization_id, full_name, email)
select :org, 'Demo Customer ' || n, 'demo' || n || '-org' || :org || '@example.com'
from generate_series(1, 15) as n
    on conflict do nothing;

with res as (
    select array_agg(id order by id) as ids
    from resource where organization_id = :org and active
), cust as (
    select array_agg(id order by id) as ids
    from customer where organization_id = :org
), slots as (
    select days.d, hrs.h, random() as r0, random() as r1, random() as r2, random() as r3
    from generate_series(1, 30) as days(d),
         unnest(array[9, 10, 11, 13, 14, 15, 16, 17]) as hrs(h)
)
insert into booking (organization_id, resource_id, customer_id, start_time, end_time,
                     status, notes, public_token)
select :org,
       res.ids[1 + floor(power(slots.r1, 2) * cardinality(res.ids))::int],
       cust.ids[1 + floor(slots.r2 * cardinality(cust.ids))::int],
       ((current_date - slots.d) + make_interval(hours => slots.h)) at time zone :'tz',
    ((current_date - slots.d) + make_interval(hours => slots.h + 1)) at time zone :'tz',
    case when slots.r3 < 0.65 then 'COMPLETED'
         when slots.r3 < 0.75 then 'NO_SHOW'
         when slots.r3 < 0.90 then 'CANCELLED'
         else 'COMPLETED' end,
       'demo-data',
       gen_random_uuid()::text
from slots, res, cust
where slots.r0 < case when slots.h in (10, 11, 14, 15) then 0.8 else 0.3 end;