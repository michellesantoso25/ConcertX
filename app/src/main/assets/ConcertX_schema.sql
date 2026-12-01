PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS Users (
    UserID INTEGER PRIMARY KEY AUTOINCREMENT,
    Email VARCHAR(255) NOT NULL,
    Username VARCHAR(255) NOT NULL UNIQUE,
    PhoneNumber VARCHAR(255) NOT NULL,
    Password VARCHAR(255) NOT NULL
);

CREATE TABLE IF NOT EXISTS Concerts (
    ConcertID INTEGER PRIMARY KEY,
    Title VARCHAR(255) NOT NULL,
    Artist VARCHAR(255),
    Venue VARCHAR(255) NOT NULL,
    City VARCHAR(255) NOT NULL,
    Latitude REAL NOT NULL,
    Longitude REAL NOT NULL,
    Date VARCHAR(255) NOT NULL,
    Price INTEGER NOT NULL CHECK (Price >= 0),
    Image VARCHAR(255),
    Description VARCHAR(255),
    Stock INTEGER NOT NULL DEFAULT 0 CHECK (Stock >= 0)
);

CREATE TABLE IF NOT EXISTS "Transaction" (
    TransactionID INTEGER PRIMARY KEY AUTOINCREMENT,
    UserId INTEGER NOT NULL,
    ConcertId INTEGER NOT NULL,
    Quantity INTEGER NOT NULL CHECK (Quantity > 0),
    FOREIGN KEY (UserId) REFERENCES Users(UserID) ON UPDATE CASCADE ON DELETE CASCADE,
    FOREIGN KEY (ConcertId) REFERENCES Concerts(ConcertID) ON UPDATE CASCADE ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_transaction_userid ON "Transaction"(UserId);
CREATE INDEX IF NOT EXISTS idx_transaction_concertid ON "Transaction"(ConcertId);
CREATE INDEX IF NOT EXISTS idx_concerts_title ON Concerts(Title);
CREATE INDEX IF NOT EXISTS idx_concerts_artist ON Concerts(Artist);
CREATE INDEX IF NOT EXISTS idx_concerts_city ON Concerts(City);
