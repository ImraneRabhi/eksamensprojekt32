-- Testkunder
INSERT IGNORE INTO customer (id, name, phone_number, email) VALUES
(1, 'Mads Jensen', '12345678', 'mads@example.com'),
(2, 'Sara Ali', '23456789', 'sara@example.com'),
(3, 'Jonas Nielsen', '34567890', 'jonas@example.com');

-- Testbookinger til US04 (bookingoversigt)
INSERT IGNORE INTO booking (id, start_time, end_time, status, customer_id) VALUES
(1, '2026-12-01 10:00:00', '2026-12-01 10:30:00', 'CONFIRMED', 1),
(2, '2026-12-01 13:00:00', '2026-12-01 13:45:00', 'PENDING', 2),
(3, '2026-12-01 14:00:00', '2026-12-01 14:30:00', 'CANCELLED', 3),
(4, '2026-12-02 11:00:00', '2026-12-02 12:00:00', 'CONFIRMED', 2);

-- Testdata til US15 (statistik): gennemførte og udeblevne bookinger
-- Høje id'er, så de ikke kolliderer med bookinger lavet via hjemmesiden
INSERT IGNORE INTO booking (id, start_time, end_time, status, customer_id) VALUES
(101, '2026-12-01 14:00:00', '2026-12-01 14:30:00', 'COMPLETED', 1),
(102, '2026-12-01 15:00:00', '2026-12-01 15:30:00', 'COMPLETED', 2),
(103, '2026-12-02 14:00:00', '2026-12-02 14:45:00', 'COMPLETED', 3),
(104, '2026-12-02 15:00:00', '2026-12-02 15:30:00', 'NO_SHOW', 1);

INSERT IGNORE INTO booking_treatment (booking_id, treatment_id) VALUES
(1, 1),
(2, 5),
(3, 2),
(4, 1),
(4, 2),
(101, 1),
(102, 2),
(103, 5),
(104, 3);