-- Users
-- Password for all: password123 (BCrypt encoded)
INSERT INTO users (username, password, role) VALUES ('admin', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ADMIN');
INSERT INTO users (username, password, role) VALUES ('john', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'USER');
INSERT INTO users (username, password, role) VALUES ('alice', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'USER');

-- Bookings (примеры в разных статусах)
INSERT INTO bookings (user_id, room_id, start_date, end_date, status, created_at, request_id) 
VALUES (2, 1, '2025-01-20', '2025-01-25', 'CONFIRMED', '2025-01-10 10:00:00', 'req-001');

INSERT INTO bookings (user_id, room_id, start_date, end_date, status, created_at, request_id) 
VALUES (3, 2, '2025-02-01', '2025-02-05', 'CONFIRMED', '2025-01-11 14:30:00', 'req-002');

INSERT INTO bookings (user_id, room_id, start_date, end_date, status, created_at, request_id) 
VALUES (2, 3, '2025-03-10', '2025-03-15', 'PENDING', '2025-01-12 09:15:00', 'req-003');

INSERT INTO bookings (user_id, room_id, start_date, end_date, status, created_at, request_id) 
VALUES (3, 5, '2025-01-15', '2025-01-18', 'CANCELLED', '2025-01-09 16:45:00', 'req-004');
