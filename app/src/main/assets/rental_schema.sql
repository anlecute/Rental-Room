CREATE TABLE rooms (
    id TEXT PRIMARY KEY NOT NULL,
    number TEXT NOT NULL COLLATE NOCASE UNIQUE,
    floor INTEGER NOT NULL, rent INTEGER NOT NULL CHECK(rent >= 0),
    area REAL, description TEXT NOT NULL,
    electricity INTEGER, water INTEGER
);
CREATE TABLE rentals (
    id TEXT PRIMARY KEY NOT NULL,
    room_id TEXT NOT NULL REFERENCES rooms(id),
    tenant TEXT NOT NULL, phone TEXT, national_id TEXT, start TEXT, finish TEXT,
    deposit INTEGER CHECK(deposit >= 0), initial_e INTEGER, initial_w INTEGER, legacy_payment TEXT,
    UNIQUE(room_id,id)
);
CREATE UNIQUE INDEX one_active_rental ON rentals(room_id) WHERE finish IS NULL;
CREATE TABLE inventory (
    id TEXT PRIMARY KEY NOT NULL, room_id TEXT NOT NULL REFERENCES rooms(id),
    name TEXT NOT NULL, condition TEXT NOT NULL CHECK(condition IN ('GOOD','DAMAGED','LOST')),
    quantity INTEGER NOT NULL DEFAULT 1 CHECK(quantity > 0), owner TEXT, notes TEXT,
    active INTEGER NOT NULL DEFAULT 1 CHECK(active IN (0,1)),
    UNIQUE(room_id,id)
);
CREATE TABLE rates (
    period TEXT PRIMARY KEY NOT NULL,
    electricity INTEGER NOT NULL CHECK(electricity >= 0), water INTEGER NOT NULL CHECK(water >= 0)
);
INSERT INTO rates VALUES ('0001-01',3500,18000);
CREATE TABLE readings (
    rental_id TEXT NOT NULL REFERENCES rentals(id), period TEXT NOT NULL,
    recorded TEXT NOT NULL, electricity INTEGER NOT NULL, water INTEGER NOT NULL,
    rate_e INTEGER NOT NULL, rate_w INTEGER NOT NULL,
    PRIMARY KEY(rental_id,period)
);
CREATE TABLE bills (
    id TEXT PRIMARY KEY NOT NULL, rental_id TEXT NOT NULL REFERENCES rentals(id),
    period TEXT NOT NULL, rent INTEGER NOT NULL CHECK(rent >= 0),
    utilities INTEGER NOT NULL CHECK(utilities >= 0), paid_at TEXT,
    UNIQUE(rental_id,period)
);
CREATE TABLE bill_charges (
    id TEXT PRIMARY KEY NOT NULL, bill_id TEXT NOT NULL REFERENCES bills(id),
    kind TEXT NOT NULL, label TEXT NOT NULL, amount INTEGER NOT NULL CHECK(amount >= 0)
);
CREATE TABLE repairs (
    id TEXT PRIMARY KEY NOT NULL, room_id TEXT NOT NULL REFERENCES rooms(id),
    rental_id TEXT, item_id TEXT, name TEXT NOT NULL, condition TEXT,
    description TEXT NOT NULL, created TEXT NOT NULL, updated TEXT NOT NULL,
    status TEXT NOT NULL, estimated INTEGER, actual INTEGER, notes TEXT,
    FOREIGN KEY(room_id,rental_id) REFERENCES rentals(room_id,id),
    FOREIGN KEY(room_id,item_id) REFERENCES inventory(room_id,id)
);
CREATE TABLE settlements (
    rental_id TEXT PRIMARY KEY NOT NULL REFERENCES rentals(id),
    previous_e INTEGER NOT NULL, previous_w INTEGER NOT NULL, final_e INTEGER NOT NULL, final_w INTEGER NOT NULL,
    rate_e INTEGER NOT NULL, rate_w INTEGER NOT NULL, utility_cost INTEGER NOT NULL,
    unpaid INTEGER NOT NULL, deductions INTEGER NOT NULL, balance INTEGER NOT NULL
);
CREATE TABLE settlement_lines (
    rental_id TEXT NOT NULL REFERENCES settlements(rental_id), kind TEXT NOT NULL,
    source_id TEXT NOT NULL, label TEXT NOT NULL, amount INTEGER, condition TEXT,
    PRIMARY KEY(rental_id,kind,source_id)
);
CREATE VIEW room_status AS
    SELECT rooms.*, rentals.id AS rental_id, tenant, phone, national_id, start, deposit,
           CASE WHEN EXISTS(SELECT 1 FROM bills WHERE rental_id=rentals.id AND paid_at IS NULL) THEN 'Unpaid'
                WHEN EXISTS(SELECT 1 FROM bills WHERE rental_id=rentals.id) THEN 'Paid'
                ELSE legacy_payment END AS payment
    FROM rooms LEFT JOIN rentals ON rooms.id=rentals.room_id AND finish IS NULL;
