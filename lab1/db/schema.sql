CREATE TABLE IF NOT EXISTS human (
    id BIGSERIAL PRIMARY KEY,
    name TEXT NOT NULL CHECK (length(trim(name)) > 0)
);

CREATE TABLE IF NOT EXISTS city (
    id BIGSERIAL PRIMARY KEY,
    name TEXT NOT NULL CHECK (length(trim(name)) > 0),
    coord_x DOUBLE PRECISION NOT NULL CHECK (coord_x > -617),
    coord_y INTEGER NOT NULL CHECK (coord_y > -73),
    creation_date TIMESTAMPTZ NOT NULL DEFAULT now(),
    area BIGINT NOT NULL CHECK (area > 0),
    population BIGINT NOT NULL CHECK (population >= 0),
    establishment_date TIMESTAMP NULL,
    capital BOOLEAN NULL,
    meters_above_sea_level DOUBLE PRECISION NOT NULL,
    climate TEXT NOT NULL,
    government TEXT NOT NULL,
    standard_of_living TEXT NOT NULL,
    governor_id BIGINT NULL REFERENCES human(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_city_name ON city(name);
CREATE INDEX IF NOT EXISTS idx_city_governor ON city(governor_id);
