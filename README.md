# Venn Deposit Service

## Overview
This project implements the deposit/funds load operations using Java 17 and Spring Boot 3.

The application processes line-delimited JSON load attempts and decides whether each attempt is accepted based on per-customer velocity limits.

Input is read from a file, and output is written to a file in the required JSON format.

## Business Rules Implemented
Each customer is constrained by:

1. Daily amount limit: `$5,000` (UTC day)
2. Weekly amount limit: `$20,000` (UTC week starting Monday)
3. Daily count limit: maximum `3` accepted loads per UTC day

Additional rules:

1. Input is processed in chronological order
2. Duplicate `id` for the same `customer_id` is ignored after first occurrence (no output line for duplicates)
3. Day boundary is midnight UTC
4. Week boundary is Monday 00:00:00 UTC

## Tech Stack
1. Java 17
2. Spring Boot `3.5.11`
3. Spring Data JPA
4. H2 in-memory relational database
5. Spring Cache + Caffeine
6. JUnit 5 + Spring Boot Test + Mockito
7. Maven

## Project Structure
`src/main/java/ca/venn/deposit`

1. `DepositApplication`  
   Bootstraps the app and enables caching + properties.
2. `io/DepositProcessor`  
   File runner (`CommandLineRunner`) that reads input and writes output.
3. `service/LoadDepositService`  
   Core business logic for limit checks and persistence.
4. `delegate/LoadDepositCache`  
   Spring cache abstraction for duplicate checks and aggregate usage.
5. `domain/CustomerDayUsage`  
   Value object for daily accepted amount + daily accepted count.
6. `repository/LoadDepositRepository`  
   JPA repository with aggregate queries.
7. `entity/*`  
   `LoadDeposit`
8. `dto/*`
    Request/response DTOs.
9. `util/AmountParser`  
    Parses and validates dollar amounts into cents.
10. `util/TimeUtil`
    Converts time to UTC and extracts dates.
11. `config/CacheConfig`  
    Configures named Caffeine-backed caches.
12. `config/CacheProperties`  
    Externalized cache tuning properties.

`src/test/java/com/venn/assignment`

1. `LoadDepositServiceTest`  
   End-to-end business rule coverage.
2. `LoadDepositCacheTest`  
   Cache behavior and write-through updates.
3. `LoadDepositRepository`
   Spring data queries tests.
4. `AmountParserTest`
   Amount validation tests

## How It Works
For each input line:

1. Parse JSON into `LoadRequest`
2. Check duplicate (`customer_id + id`) via cache-backed lookup
3. Resolve UTC day and week-start (Monday)
4. Read cached daily/weekly aggregates (DB fallback on cache miss, using UTC `[start, end)` ranges on `time_utc`)
5. Evaluate acceptance rules
6. Persist attempt in H2
7. Update caches on accepted attempts
8. Write output line only for non-duplicate attempts

## Caching Strategy
This project uses Spring Boot caching capabilities with Caffeine as the provider.

### Cache Names
1. `seenLoads`  
   Key: `customer_id|load_id`  
   Value: `boolean` (seen/duplicate)
2. `dailyUsage`  
   Key: `customer_id|utcDay`  
   Value: `CustomerDayUsage`
3. `weeklyUsage`  
   Key: `customer_id|weekStart`  
   Value: accepted weekly amount in cents

### Why this helps
1. Reduces repeated DB reads for duplicate checks
2. Reduces repeated DB aggregate queries for hot customers/days/weeks
3. Uses write-through updates on accepted loads to keep cache consistent during run

### Tunable Cache Settings
Defined in `application.properties`:

1. `app.cache.seen-loads-max-size=2000000`
2. `app.cache.usage-max-size=1000000`
3. `app.cache.seen-loads-expire-minutes=1440`
4. `app.cache.usage-expire-minutes=180`

## Data Model
Table: `load_deposit`

Fields include:

1. `load_id`
2. `customer_id`
3. `amount_cents`
4. `time_utc`
5. `accepted`

Constraints and indexing:

1. Unique: `(customer_id, load_id)` for duplicate protection
2. Composite index on `(customer_id, accepted, time_utc)` for aggregate range scans

## Build and Run
From project root: `d:\Workspace\venn-deposit-service`

### Build
```powershell
mvn clean install
```

### Run with default paths
```powershell
java -jar target\deposit-1.0.0.jar
```
Default behavior:

1. Reads from `input.txt` in project root
2. Writes to `output.txt` in project root

### Run with custom paths
```powershell
java -jar target\deposit-1.0.0.jar "c:\path\to\input.txt" "c:\path\to\output.txt"
```

## Input and Output Contract
### Input line format
```json
{"id":"1234","customer_id":"5678","load_amount":"$123.45","time":"2018-01-01T00:00:00Z"}
```

### Output line format
```json
{"id":"1234","customer_id":"5678","accepted":true}
```

## Testing
Run all tests:

```powershell
mvn test
```

Current suite covers:

1. Daily amount limit
2. Weekly amount limit
3. Daily count limit
4. Duplicate handling
5. Week rollover behavior
6. Cache hit/miss behavior for duplicate and aggregate lookups
7. UTC boundary behavior (`[start, end)` day/week windows)
8. Service validation for missing required fields
9. Repository range-query correctness and accepted-only filtering
10. Concurrency/idempotency for duplicate `customer_id + load_id`
11. Parameterized amount parsing coverage for valid and invalid formats

## Configuration Notes
`application.properties` currently uses:

1. H2 in-memory DB
2. `spring.jpa.hibernate.ddl-auto=create-drop` (recreates schema per run)
3. Root logging level `INFO`

## Troubleshooting
1. If `input.txt` is missing, app logs and exits without processing. 
2. Invalid input lines are skipped with warning logs. 
3. Duplicate entries for same `customer_id + id` intentionally produce no output line.

## Example Verification

```powershell
java -jar target\deposit-1.0.0.jar "c:\Users\venn\deposits\Input.txt" "c:\Users\venn\deposits\output.txt"
```

Compare against expected output file after run.