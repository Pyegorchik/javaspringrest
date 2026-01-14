-- Hotels
INSERT INTO hotels (name, address) VALUES ('Grand Plaza Hotel', '123 Main Street, New York');
INSERT INTO hotels (name, address) VALUES ('Ocean View Resort', '456 Beach Road, Miami');
INSERT INTO hotels (name, address) VALUES ('Mountain Lodge', '789 Peak Avenue, Denver');
INSERT INTO hotels (name, address) VALUES ('City Center Inn', '321 Downtown Blvd, Chicago');
INSERT INTO hotels (name, address) VALUES ('Sunset Paradise', '654 Coast Highway, Los Angeles');

-- Rooms for Grand Plaza Hotel (id=1)
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (1, '101', true, 5);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (1, '102', true, 3);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (1, '103', true, 8);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (1, '201', true, 2);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (1, '202', true, 10);

-- Rooms for Ocean View Resort (id=2)
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (2, '301', true, 1);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (2, '302', true, 0);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (2, '303', true, 4);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (2, '401', true, 7);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (2, '402', true, 6);

-- Rooms for Mountain Lodge (id=3)
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (3, 'A1', true, 3);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (3, 'A2', true, 5);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (3, 'B1', true, 2);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (3, 'B2', false, 0);

-- Rooms for City Center Inn (id=4)
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (4, '10', true, 9);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (4, '11', true, 4);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (4, '12', true, 1);

-- Rooms for Sunset Paradise (id=5)
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (5, 'Suite 1', true, 12);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (5, 'Suite 2', true, 8);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (5, 'Suite 3', true, 0);
