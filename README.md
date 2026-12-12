![CI](https://github.com/444manny/airport-demand-forecast/actions/workflows/ci.yml/badge.svg)

# Airport Demand Forecast

Forecasts flight demand at Dublin Airport in 15-minute windows from observed
flight movements, then converts that demand into a staffing recommendation.

## Status

Ingestion, flights, demand and baseline forecast endpoints are working. Staffing is next.

## API (v1)

- GET /api/v1/health
- GET /api/v1/flights?date=&direction=
- GET /api/v1/demand?from=&to=
- GET /api/v1/forecast?from=&to=

## Running

Copy `.env.example` to `.env`, fill in the values and add `OPENSKY_CLIENT_ID`
and `OPENSKY_CLIENT_SECRET`.

    docker compose up -d
    ./mvnw spring-boot:run

To load past days, set `AIRPORT_OPENSKY_BACKFILL_DAYS`:

    AIRPORT_OPENSKY_BACKFILL_DAYS=60 ./mvnw spring-boot:run

## Stack

Java 21, Spring Boot, PostgreSQL, Docker Compose, Flyway

## Data

Flight data from the [OpenSky Network](https://opensky-network.org), used for
research and non-commercial purposes. It covers observed movements only, with no
schedules, terminals or passenger counts. No data from any employer's systems is used.
