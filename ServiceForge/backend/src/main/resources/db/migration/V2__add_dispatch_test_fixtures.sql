INSERT INTO technicians (id, name, region)
VALUES
    (4, 'Taylor Quinn', 'Central'),
    (5, 'Morgan Chen', 'West');

INSERT INTO parts (id, name, on_hand_quantity)
VALUES
    ('FLT-16', 'Test HVAC Air Filter 16x20', 5),
    ('TEST-LOW-1', 'Test Low-stock Capacitor', 1);

INSERT INTO jobs (technician_id, customer_name, start_time, end_time, status)
VALUES
    (4, 'Test - HVAC Filter Inspection',
     CURRENT_DATE + TIME '09:00', CURRENT_DATE + TIME '10:00', 'SCHEDULED'),
    (4, 'Test - HVAC Afternoon Service',
     CURRENT_DATE + TIME '14:00', CURRENT_DATE + TIME '15:00', 'SCHEDULED'),
    (5, 'Test - Appliance Repair',
     CURRENT_DATE + TIME '10:00', CURRENT_DATE + TIME '11:00', 'SCHEDULED');

INSERT INTO reservations (id, job_id, part_id, quantity, user_id, request_id, created_at, status)
SELECT '00000000-0000-4000-8000-000000000001',
       job.id,
       'FLT-16',
       1,
       'test-dispatcher',
       'seed-test-reservation-1',
       CURRENT_TIMESTAMP,
       'ACTIVE'
FROM jobs job
WHERE job.customer_name = 'Test - HVAC Filter Inspection'
  AND NOT EXISTS (
      SELECT 1
      FROM reservations
      WHERE request_id = 'seed-test-reservation-1'
  );
