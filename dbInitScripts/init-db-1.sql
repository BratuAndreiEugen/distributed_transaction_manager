CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    full_name VARCHAR(255) NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    user_type VARCHAR(50) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS flights (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    departure VARCHAR(100) NOT NULL,
    destination VARCHAR(100) NOT NULL,
    airline VARCHAR(100) NOT NULL,
    departure_date TIMESTAMP NOT NULL,
    arrival_date TIMESTAMP NOT NULL,
    total_seats INT NOT NULL,
    available_seats INT NOT NULL,
    price INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS tickets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    seat_number INT NOT NULL,
    user_id UUID NOT NULL,
    flight_id UUID NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_flight FOREIGN KEY (flight_id) REFERENCES flights(id)
);

INSERT INTO users (id, full_name, email, password, user_type) VALUES
('5ba42048-6b5c-4148-9e76-a0c0da4e18ea', 'John Doe', 'john@example.com', 'hashed_pass_1', 'CUSTOMER'),
('6da54a29-5113-4319-b27b-caa0c7c6b295', 'Admin Jane', 'admin@sky.com', 'hashed_pass_2', 'ADMIN');

INSERT INTO flights (id, departure, destination, airline, departure_date, arrival_date,total_seats, available_seats, price) VALUES
('30325aed-3b9a-484c-a70b-407fd733d5e3', 'New York', 'London', 'TransAtlantic', '2026-05-15 10:00:00', '2026-05-15 18:00:00', 200, 199, 450),
('28913499-d3d5-4437-80a4-a4a66b41c80a', 'Tokyo', 'Paris', 'GlobalAir', '2026-06-20 22:30:00', '2026-06-21 10:00:00', 300, 300, 800);

INSERT INTO tickets (seat_number, user_id, flight_id) VALUES (12, '5ba42048-6b5c-4148-9e76-a0c0da4e18ea', '30325aed-3b9a-484c-a70b-407fd733d5e3');