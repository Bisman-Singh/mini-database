# Mini Database Engine

A simple database engine with SQL-like query support, B-tree indexing, and CSV-based persistence.

## Features

- SQL-like query language (CREATE, INSERT, SELECT, UPDATE, DELETE, DROP)
- B-tree indexes for fast lookups
- CSV file storage
- Interactive REPL with command history
- Pretty-printed table output with box-drawing characters
- Column types: STRING, INT, FLOAT

## Building

```bash
make build
```

## Usage

```bash
# Interactive REPL
java -cp out Main

# Run demo
make run

# Custom data directory
java -cp out Main --data-dir /path/to/data
```

## Supported Queries

```sql
CREATE TABLE users (id INT, name STRING, age INT);
INSERT INTO users VALUES (1, 'Alice', 30);
SELECT * FROM users WHERE age = 30 ORDER BY name ASC LIMIT 10;
UPDATE users SET age = 31 WHERE name = 'Alice';
DELETE FROM users WHERE id = 1;
CREATE INDEX ON users (name);
DROP TABLE users;
```

## Clean

```bash
make clean
```

<sub><sup>Originally developed and tested locally during learning. Later organized and pushed to GitHub for portfolio visibility.</sup></sub>
