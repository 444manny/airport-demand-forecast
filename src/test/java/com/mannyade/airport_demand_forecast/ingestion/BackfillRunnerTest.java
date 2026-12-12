package com.mannyade.airport_demand_forecast.ingestion;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;

class BackfillRunnerTest {

    private final FlightIngestionService service = mock(FlightIngestionService.class);

    private void backfill(int days) {
        OpenSkyProperties props = new OpenSkyProperties(null, null, null, null, "EIDW", false, days);
        new BackfillRunner(service, props).backfill();
    }

    @Test
    void doesNothingWhenDisabled() {
        backfill(0);
        verify(service, never()).ingest(any(), any());
    }

    @Test
    void skipsDaysAlreadyStored() {
        when(service.isIngested(any(), any())).thenReturn(true, false, false);
        backfill(3);
        verify(service, times(2)).ingest(any(), any());
    }

    @Test
    void stopsWhenCreditsRunOut() {
        when(service.ingest(any(), any())).thenThrow(HttpClientErrorException.create(
                HttpStatus.TOO_MANY_REQUESTS, "Too Many Requests", new HttpHeaders(), new byte[0], null));
        backfill(5);
        verify(service, times(1)).ingest(any(), any());
    }
}
