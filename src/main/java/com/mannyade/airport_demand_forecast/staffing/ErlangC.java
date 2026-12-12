package com.mannyade.airport_demand_forecast.staffing;

/** Erlang C queueing model for a single queue served by identical servers. */
public final class ErlangC {

    private ErlangC() {
    }

    /**
     * Fewest servers for which at least serviceLevel of arrivals wait no longer
     * than targetWaitSec.
     *
     * @param arrivalsPerSec mean arrival rate
     * @param serviceTimeSec mean time to serve one arrival
     * @param serviceLevel   fraction between 0 and 1, exclusive
     */
    public static int requiredServers(double arrivalsPerSec, double serviceTimeSec,
            double targetWaitSec, double serviceLevel) {
        double load = arrivalsPerSec * serviceTimeSec;
        if (load <= 0) {
            return 0;
        }
        // Erlang B by recursion, which stays stable for large server counts
        double blocking = 1.0;
        for (int servers = 1;; servers++) {
            blocking = load * blocking / (servers + load * blocking);
            if (servers <= load) {
                continue;
            }
            double waitProbability = servers * blocking / (servers - load * (1 - blocking));
            double withinTarget = 1 - waitProbability
                    * Math.exp(-(servers - load) * targetWaitSec / serviceTimeSec);
            if (withinTarget >= serviceLevel) {
                return servers;
            }
        }
    }
}
