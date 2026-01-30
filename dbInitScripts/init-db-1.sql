CREATE TABLE IF NOT EXISTS users (
    id SERIAL PRIMARY KEY,
    full_name VARCHAR(255) NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    user_type VARCHAR(50) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS flights (
    id SERIAL PRIMARY KEY,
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
    id SERIAL PRIMARY KEY,
    seat_number INT NOT NULL,
    user_id INT NOT NULL,
    flight_id INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_flight FOREIGN KEY (flight_id) REFERENCES flights(id)
);

INSERT INTO users (full_name, email, password, user_type) VALUES
('John Doe', 'john@example.com', 'hashed_pass_1', 'CUSTOMER'),
('Admin Jane', 'admin@sky.com', 'hashed_pass_2', 'ADMIN');

INSERT INTO flights (departure, destination, airline, departure_date, arrival_date,total_seats, available_seats, price) VALUES
('New York', 'London', 'TransAtlantic', '2026-05-15 10:00:00', '2026-05-15 18:00:00', 200, 199, 450),
('Tokyo', 'Paris', 'GlobalAir', '2026-06-20 22:30:00', '2026-06-21 10:00:00', 300, 300, 800);

INSERT INTO tickets (seat_number, user_id, flight_id) VALUES (12, 1, 1);