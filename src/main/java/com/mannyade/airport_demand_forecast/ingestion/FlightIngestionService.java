package com.mannyade.airport_demand_forecast.ingestion;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
public class FlightIngestionService {

    private static final String SOURCE = "opensky";

    private final OpenSkyClient client;
    private final OpenSkyProperties props;
    private final JdbcClient jdbc;

    public FlightIngestionService(OpenSkyClient client, OpenSkyProperties props, JdbcClient jdbc) {
        this.client = client;
        this.props = props;
        this.jdbc = jdbc;
    }

    /** Stores arrivals and departures in the window and returns the number of new rows. */
    public int ingest(Instant begin, Instant end) {
        OffsetDateTime ingestedAt = OffsetDateTime.now(ZoneOffset.UTC);
        int inserted = 0;
        for (String direction : List.of("arrival", "departure")) {
            for (OpenSkyClient.Flight f : client.fetch(direction, begin, end)) {
                if (f.icao24() == null || f.firstSeen() == null || f.lastSeen() == null) {
                    continue;
                }
                long movement = direction.equals("arrival") ? f.lastSeen() : f.firstSeen();
                String callsign = f.callsign() == null ? null : f.callsign().trim();
                inserted += jdbc.sql("""
                        INSERT INTO flight_movement
                            (ingested_at, source, airport_icao, direction, icao24, callsign,
                             first_seen, last_seen, est_departure_airport, est_arrival_airport, movement_time)
                        VALUES
                            (:ingestedAt, :source, :airport, :direction, :icao24, :callsign,
                             :firstSeen, :lastSeen, :dep, :arr, :movement)
                        ON CONFLICT DO NOTHING
                        """)
                        .param("ingestedAt", ingestedAt)
                        .param("source", SOURCE)
                        .param("airport", props.airportIcao())
                        .param("direction", direction.toUpperCase())
                        .param("icao24", f.icao24())
                        .param("callsign", callsign)
                        .param("firstSeen", toUtc(f.firstSeen()))
                        .param("lastSeen", toUtc(f.lastSeen()))
                        .param("dep", f.estDepartureAirport())
                        .param("arr", f.estArrivalAirport())
                        .param("movement", toUtc(movement))
                        .update();
            }
        }
        return inserted;
    }

    /** True when both arrivals and departures are already stored for the window. */
    public boolean isIngested(Instant begin, Instant end) {
        long directions = jdbc.sql("""
                SELECT count(DISTINCT direction)
                FROM flight_movement
                WHERE airport_icao = :airport
                  AND movement_time >= :begin AND movement_time < :end
                """)
                .param("airport", props.airportIcao())
                .param("begin", begin.atOffset(ZoneOffset.UTC))
                .param("end", end.atOffset(ZoneOffset.UTC))
                .query(Long.class)
                .single();
        return directions == 2;
    }

    private static OffsetDateTime toUtc(long epochSeconds) {
        return OffsetDateTime.ofInstant(Instant.ofEpochSecond(epochSeconds), ZoneOffset.UTC);
    }
}
