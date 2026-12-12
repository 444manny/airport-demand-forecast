package com.mannyade.airport_demand_forecast.forecast;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Baseline forecast: each 15-minute window is the average of the windows at the
 * same local time on the same weekday in the history.
 */
public final class BaselineForecast {

    public record Movement(Instant time, boolean arrival) {
    }

    public record Window(OffsetDateTime windowStart, double arrivals, double departures, int sampleDays) {
    }

    private BaselineForecast() {
    }

    /**
     * Forecasts one local day. Sample days are the dates in historyDays that share
     * the target's weekday, including those with no movements in a given window.
     * Returns an empty list when there are no sample days.
     */
    public static List<Window> forDay(LocalDate day, Set<LocalDate> historyDays,
            List<Movement> history, ZoneId zone) {
        Set<LocalDate> samples = historyDays.stream()
                .filter(d -> d.getDayOfWeek() == day.getDayOfWeek())
                .collect(Collectors.toSet());
        if (samples.isEmpty()) {
            return List.of();
        }

        Map<LocalTime, int[]> totals = new HashMap<>();
        for (Movement m : history) {
            ZonedDateTime local = m.time().atZone(zone);
            if (!samples.contains(local.toLocalDate())) {
                continue;
            }
            LocalTime slot = LocalTime.of(local.getHour(), local.getMinute() / 15 * 15);
            totals.computeIfAbsent(slot, k -> new int[2])[m.arrival() ? 0 : 1]++;
        }

        List<Window> windows = new ArrayList<>();
        ZonedDateTime end = day.plusDays(1).atStartOfDay(zone);
        for (ZonedDateTime t = day.atStartOfDay(zone); t.isBefore(end); t = t.plusMinutes(15)) {
            int[] count = totals.getOrDefault(t.toLocalTime(), new int[2]);
            windows.add(new Window(t.toOffsetDateTime(),
                    (double) count[0] / samples.size(),
                    (double) count[1] / samples.size(),
                    samples.size()));
        }
        return windows;
    }
}
