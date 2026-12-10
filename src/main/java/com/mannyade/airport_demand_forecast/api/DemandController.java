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
public class DemandController {

    private static final ZoneId DUBLIN = ZoneId.of("Europe/Dublin");

    public record DemandWindow(OffsetDateTime windowStart, long arrivals, long departures) {
    }

    private final JdbcClient jdbc;
    private final OpenSkyProperties props;

    public DemandController(JdbcClient jdbc, OpenSkyProperties props) {
        this.jdbc = jdbc;
        this.props = props;
    }

    /** Observed movements in 15-minute windows for the Dublin-local days from..to inclusive. */
    @GetMapping("/demand")
    public List<DemandWindow> demand(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        if (to.isBefore(from)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "to must not be before from");
        }
        OffsetDateTime start = from.atStartOfDay(DUBLIN).toOffsetDateTime();
        OffsetDateTime end = to.plusDays(1).atStartOfDay(DUBLIN).toOffsetDateTime();

        return jdbc.sql("""
                SELECT date_bin('15 minutes', movement_time, TIMESTAMPTZ '2000-01-01 00:00:00+00') AS window_start,
                       count(*) FILTER (WHERE direction = 'ARRIVAL')   AS arrivals,
                       count(*) FILTER (WHERE direction = 'DEPARTURE') AS departures
                FROM flight_movement
                WHERE airport_icao = :airport
                  AND movement_time >= :start AND movement_time < :end
                GROUP BY 1
                ORDER BY 1
                """)
                .param("airport", props.airportIcao())
                .param("start", start)
                .param("end", end)
                .query(DemandWindow.class)
                .list();
    }
}
