package com.mannyade.airport_demand_forecast.api;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.mannyade.airport_demand_forecast.forecast.BaselineForecast;
import com.mannyade.airport_demand_forecast.forecast.ForecastService;

@RestController
@RequestMapping("/api/v1")
public class ForecastController {

    private static final int MAX_DAYS = 14;

    private final ForecastService forecasts;

    public ForecastController(ForecastService forecasts) {
        this.forecasts = forecasts;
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
        return forecasts.forecast(from, to);
    }
}
