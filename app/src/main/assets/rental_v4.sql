CREATE TABLE payment_settings (
    id INTEGER PRIMARY KEY CHECK(id = 1),
    bank TEXT NOT NULL CHECK(length(trim(bank)) BETWEEN 2 AND 100),
    account TEXT NOT NULL CHECK(length(account) BETWEEN 4 AND 34 AND account NOT GLOB '*[^0-9]*'),
    holder TEXT NOT NULL CHECK(length(trim(holder)) BETWEEN 2 AND 100)
);
CREATE TABLE meter_changes (
    rental_id TEXT NOT NULL,
    period TEXT NOT NULL,
    utility TEXT NOT NULL CHECK(utility IN ('ELECTRICITY','WATER')),
    position INTEGER NOT NULL CHECK(position >= 0),
    old_final INTEGER NOT NULL CHECK(old_final >= 0),
    new_initial INTEGER NOT NULL CHECK(new_initial >= 0),
    PRIMARY KEY(rental_id,period,utility,position),
    FOREIGN KEY(rental_id,period) REFERENCES readings(rental_id,period) ON DELETE CASCADE
);
CREATE INDEX repairs_by_rental ON repairs(rental_id,room_id);
CREATE INDEX rentals_by_room ON rentals(room_id,finish);
