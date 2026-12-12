package com.mannyade.airport_demand_forecast.api;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.mannyade.airport_demand_forecast.forecast.BaselineForecast;
import com.mannyade.airport_demand_forecast.ingestion.OpenSkyProperties;

@RestController
@RequestMapping("/api/v1")
public class ForecastController {

    private static final ZoneId DUBLIN = ZoneId.of("Europe/Dublin");
    private static final int HISTORY_WEEKS = 8;
    private static final int MAX_DAYS = 14;

    private final JdbcClient jdbc;
    private final OpenSkyProperties props;

    public ForecastController(JdbcClient jdbc, OpenSkyProperties props) {
        this.jdbc = jdbc;
        this.props = props;
    }

    /** Expected movements in 15-minute windows for the Dublin-local days from..to inclusive. */
    @GetMapping("/forecast")
    public List<BaselineForecast.Window> forecast(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        if (to.isBefore(from) || !to.isBefore(from.plusDays(MAX_DAYS))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "to must be on or after from, covering at most " + MAX_DAYS + " days");
        }
        // History ends before the first forecast day and never includes the current, incomplete day
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        LocalDate historyEnd = from.isBefore(today) ? from : today;
        OffsetDateTime start = historyEnd.minusWeeks(HISTORY_WEEKS).atStartOfDay(DUBLIN).toOffsetDateTime();
        OffsetDateTime end = historyEnd.atStartOfDay(DUBLIN).toOffsetDateTime();

        List<BaselineForecast.Movement> history = jdbc.sql("""
                SELECT movement_time, direction
                FROM flight_movement
                WHERE airport_icao = :airport
                  AND movement_time >= :start AND movement_time < :end
                """)
                .param("airport", props.airportIcao())
                .param("start", start)
                .param("end", end)
                .query((rs, row) -> new BaselineForecast.Movement(
                        rs.getObject("movement_time", OffsetDateTime.class).toInstant(),
                        "ARRIVAL".equals(rs.getString("direction"))))
                .list();

        // Days that were never ingested are left out so they do not count as zero traffic
        Set<LocalDate> historyDays = history.stream()
                .map(m -> m.time().atZone(DUBLIN).toLocalDate())
                .collect(Collectors.toSet());

        List<BaselineForecast.Window> result = new ArrayList<>();
        for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) {
            List<BaselineForecast.Window> windows = BaselineForecast.forDay(day, historyDays, history, DUBLIN);
            if (windows.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Not enough history to forecast " + day);
            }
            result.addAll(windows);
        }
        return result;
    }
}
