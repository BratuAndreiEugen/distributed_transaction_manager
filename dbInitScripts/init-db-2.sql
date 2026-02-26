CREATE TABLE IF NOT EXISTS travel_insurances (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    holder_full_name VARCHAR(255) NOT NULL,
    destination VARCHAR(255) NOT NULL,
    start_date TIMESTAMP NOT NULL,
    end_date TIMESTAMP NOT NULL,
    insurance_type VARCHAR(100) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO travel_insurances (holder_full_name, destination, start_date, end_date, insurance_type) VALUES
('John Doe', 'London', '2026-05-15 00:00:00', '2026-05-25 00:00:00', 'HEALTH'),
('Alice Smith', 'Berlin', '2026-07-01 00:00:00', '2026-07-10 00:00:00', 'DAMAGES');