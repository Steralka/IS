CREATE TABLE IF NOT EXISTS human (
    id BIGSERIAL PRIMARY KEY,
    name TEXT NOT NULL CHECK (length(trim(name)) > 0)
);

CREATE TABLE IF NOT EXISTS app_user (
    id BIGSERIAL PRIMARY KEY,
    username TEXT NOT NULL UNIQUE CHECK (length(trim(username)) > 0),
    passwordhash TEXT NOT NULL,
    role TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS city (
    id BIGSERIAL PRIMARY KEY,
    name TEXT NOT NULL CHECK (length(trim(name)) > 0),
    coord_x DOUBLE PRECISION NOT NULL CHECK (coord_x > -617),
    coord_y INTEGER NOT NULL CHECK (coord_y > -73),
    creation_date TIMESTAMPTZ NOT NULL DEFAULT now(),
    area BIGINT NOT NULL CHECK (area > 0),
    population BIGINT NOT NULL CHECK (population >= 0),
    establishment_date DATE NULL,
    capital BOOLEAN NULL,
    meters_above_sea_level DOUBLE PRECISION NOT NULL,
    climate TEXT NOT NULL,
    government TEXT NOT NULL,
    standard_of_living TEXT NOT NULL,
    governor_id BIGINT NULL REFERENCES human(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS import_operation (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    status TEXT NOT NULL,
    start_time TIMESTAMPTZ NOT NULL,
    end_time TIMESTAMPTZ NULL,
    created_count BIGINT NULL,
    error_message TEXT NULL
);

CREATE INDEX IF NOT EXISTS idx_city_name ON city(name);
CREATE INDEX IF NOT EXISTS idx_city_governor ON city(governor_id);
CREATE INDEX IF NOT EXISTS idx_import_op_user ON import_operation(user_id);
CREATE INDEX IF NOT EXISTS idx_import_op_status ON import_operation(status);
CREATE INDEX IF NOT EXISTS idx_import_op_start_time ON import_operation(start_time DESC);


INSERT INTO app_user (username, passwordhash, role) 
SELECT 'admin', 'admin', 'ADMIN'
WHERE NOT EXISTS(SELECT 1 FROM app_user WHERE username = 'admin');

INSERT INTO app_user (username, passwordhash, role)
SELECT 'user1', 'admin', 'USER'
WHERE NOT EXISTS(SELECT 1 FROM app_user WHERE username = 'user1');

INSERT INTO app_user (username, passwordhash, role)
SELECT 'user2', 'admin', 'USER'
WHERE NOT EXISTS(SELECT 1 FROM app_user WHERE username = 'user2');
