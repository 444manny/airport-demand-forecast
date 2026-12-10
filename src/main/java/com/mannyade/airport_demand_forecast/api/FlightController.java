package com.mannyade.airport_demand_forecast.api;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.mannyade.airport_demand_forecast.ingestion.OpenSkyProperties;

@RestController
@RequestMapping("/api/v1")
public class FlightController {

    private static final ZoneId DUBLIN = ZoneId.of("Europe/Dublin");

    public record FlightRow(
            String icao24,
            String callsign,
            String direction,
            OffsetDateTime movementTime,
            String estDepartureAirport,
            String estArrivalAirport) {
    }

    private final JdbcClient jdbc;
    private final OpenSkyProperties props;

    public FlightController(JdbcClient jdbc, OpenSkyProperties props) {
        this.jdbc = jdbc;
        this.props = props;
    }

    @GetMapping("/flights")
    public List<FlightRow> flights(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String direction) {
        String dir = direction == null ? null : direction.toUpperCase();
        if (dir != null && !dir.equals("ARRIVAL") && !dir.equals("DEPARTURE")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "direction must be ARRIVAL or DEPARTURE");
        }
        OffsetDateTime start = date.atStartOfDay(DUBLIN).toOffsetDateTime();
        OffsetDateTime end = date.plusDays(1).atStartOfDay(DUBLIN).toOffsetDateTime();

        return jdbc.sql("""
                SELECT icao24, callsign, direction, movement_time,
                       est_departure_airport, est_arrival_airport
                FROM flight_movement
                WHERE airport_icao = :airport
                  AND movement_time >= :start AND movement_time < :end
                  AND (CAST(:direction AS VARCHAR) IS NULL OR direction = :direction)
                ORDER BY movement_time
                LIMIT 2000
                """)
                .param("airport", props.airportIcao())
                .param("start", start)
                .param("end", end)
                .param("direction", dir)
                .query(FlightRow.class)
                .list();
    }
}
