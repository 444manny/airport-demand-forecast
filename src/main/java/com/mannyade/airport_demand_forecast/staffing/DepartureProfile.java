package com.mannyade.airport_demand_forecast.staffing;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.IntStream;

import com.mannyade.airport_demand_forecast.forecast.BaselineForecast;

/**
 * Turns departing flights into passengers reaching security, by spreading each
 * flight's passengers over the windows before it leaves.
 */
public final class DepartureProfile {

    public record PassengerWindow(OffsetDateTime windowStart, double passengers) {
    }

    private static final int FIRST_LEAD_WINDOW = 2;

    /**
     * Assumed share of passengers arriving 30, 45, ... 135 minutes before
     * departure. Not fitted to observed data.
     */
    private static final double[] SHARES = { 0.08, 0.12, 0.18, 0.20, 0.17, 0.12, 0.08, 0.05 };

    private DepartureProfile() {
    }

    /**
     * @param flights consecutive 15-minute windows, including any later windows
     *                whose departures reach back into the earlier ones
     */
    public static List<PassengerWindow> passengers(List<BaselineForecast.Window> flights,
            double passengersPerDeparture) {
        double[] totals = new double[flights.size()];
        for (int departure = 0; departure < flights.size(); departure++) {
            double passengers = flights.get(departure).departures() * passengersPerDeparture;
            for (int i = 0; i < SHARES.length; i++) {
                int arrival = departure - FIRST_LEAD_WINDOW - i;
                if (arrival >= 0) {
                    totals[arrival] += passengers * SHARES[i];
                }
            }
        }
        return IntStream.range(0, flights.size())
                .mapToObj(i -> new PassengerWindow(flights.get(i).windowStart(), totals[i]))
                .toList();
    }
}
