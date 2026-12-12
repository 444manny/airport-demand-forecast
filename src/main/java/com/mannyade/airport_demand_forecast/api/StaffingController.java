package com.mannyade.airport_demand_forecast.api;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.mannyade.airport_demand_forecast.forecast.ForecastService;
import com.mannyade.airport_demand_forecast.staffing.DepartureProfile;
import com.mannyade.airport_demand_forecast.staffing.ErlangC;

@RestController
@RequestMapping("/api/v1")
public class StaffingController {

    private static final ZoneId DUBLIN = ZoneId.of("Europe/Dublin");
    private static final int MAX_DAYS = 14;
    private static final double WINDOW_SECONDS = 900;

    public record StaffingWindow(OffsetDateTime windowStart, double passengers, int staff) {
    }

    private final ForecastService forecasts;

    public StaffingController(ForecastService forecasts) {
        this.forecasts = forecasts;
    }

    /** Security lanes needed for departing passengers, per 15-minute window. */
    @GetMapping("/staffing")
    public List<StaffingWindow> staffing(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam int serviceTimeSec,
            @RequestParam(defaultValue = "600") int targetWaitSec,
            @RequestParam(defaultValue = "0.9") double serviceLevel,
            @RequestParam(defaultValue = "160") int passengersPerDeparture) {
        require(!to.isBefore(from) && to.isBefore(from.plusDays(MAX_DAYS)),
                "to must be on or after from, covering at most " + MAX_DAYS + " days");
        require(serviceTimeSec >= 1 && serviceTimeSec <= 3600, "serviceTimeSec must be 1 to 3600");
        require(targetWaitSec >= 0 && targetWaitSec <= 7200, "targetWaitSec must be 0 to 7200");
        require(serviceLevel > 0 && serviceLevel < 1, "serviceLevel must be between 0 and 1");
        require(passengersPerDeparture >= 1 && passengersPerDeparture <= 600,
                "passengersPerDeparture must be 1 to 600");

        // The following day is needed for early departures that fill late-evening windows
        var flights = forecasts.forecast(from, to.plusDays(1));
        OffsetDateTime end = to.plusDays(1).atStartOfDay(DUBLIN).toOffsetDateTime();

        return DepartureProfile.passengers(flights, passengersPerDeparture).stream()
                .filter(w -> w.windowStart().isBefore(end))
                .map(w -> new StaffingWindow(w.windowStart(), w.passengers(),
                        ErlangC.requiredServers(w.passengers() / WINDOW_SECONDS,
                                serviceTimeSec, targetWaitSec, serviceLevel)))
                .toList();
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
    }
}
