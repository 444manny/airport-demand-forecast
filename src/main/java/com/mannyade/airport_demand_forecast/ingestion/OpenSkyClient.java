package com.mannyade.airport_demand_forecast.ingestion;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Client for the OpenSky Network flights endpoints. Uses OAuth2 client
 * credentials when configured, otherwise falls back to anonymous access.
 */
@Component
public class OpenSkyClient {

    public record Flight(
            String icao24,
            Long firstSeen,
            String estDepartureAirport,
            Long lastSeen,
            String estArrivalAirport,
            String callsign) {
    }

    private final OpenSkyProperties props;
    private final RestClient api;
    private final RestClient auth;

    private String token;
    private Instant tokenExpiry = Instant.EPOCH;

    public OpenSkyClient(OpenSkyProperties props) {
        this.props = props;
        this.api = RestClient.builder().baseUrl(props.baseUrl()).build();
        this.auth = RestClient.create();
    }

    /** Direction is "arrival" or "departure". OpenSky limits the window to 2 days. */
    public List<Flight> fetch(String direction, Instant begin, Instant end) {
        try {
            Flight[] result = api.get()
                    .uri(u -> u.path("/flights/{direction}")
                            .queryParam("airport", props.airportIcao())
                            .queryParam("begin", begin.getEpochSecond())
                            .queryParam("end", end.getEpochSecond())
                            .build(direction))
                    .headers(h -> {
                        String bearer = bearerToken();
                        if (bearer != null) {
                            h.setBearerAuth(bearer);
                        }
                    })
                    .retrieve()
                    .body(Flight[].class);
            return result == null ? List.of() : List.of(result);
        } catch (HttpClientErrorException.NotFound e) {
            // OpenSky answers 404 when the window contains no flights
            return List.of();
        } catch (HttpClientErrorException.Forbidden e) {
            throw new IllegalStateException(
                    "OpenSky refused the request: historical flights need valid API client credentials", e);
        }
    }

    private synchronized String bearerToken() {
        if (props.clientId() == null || props.clientId().isBlank()) {
            return null;
        }
        if (Instant.now().isAfter(tokenExpiry)) {
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("grant_type", "client_credentials");
            form.add("client_id", props.clientId());
            form.add("client_secret", props.clientSecret());

            Map<String, Object> response = auth.post()
                    .uri(props.tokenUrl())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {
                    });

            token = (String) response.get("access_token");
            long ttl = ((Number) response.get("expires_in")).longValue();
            tokenExpiry = Instant.now().plusSeconds(Math.max(ttl - 60, 0));
        }
        return token;
    }
}
