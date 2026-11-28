package com.driveease.booking.service.distance;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Replaceable road distance calculation provider.
 * Connects to a configurable road routing API (e.g. OSRM or OpenRouteService or Geoapify),
 * with support for coordinate and city-based road routing.
 */
@Service
public class RoadDistanceCalculationServiceImpl implements DistanceCalculationService {

    private static final Logger log = LoggerFactory.getLogger(RoadDistanceCalculationServiceImpl.class);

    private static final Pattern COORD_PATTERN =
            Pattern.compile("^\\s*(-?\\d+(?:\\.\\d+)?)\\s*[,\\s]\\s*(-?\\d+(?:\\.\\d+)?)\\s*$");

    // Curated road distance table between major hubs (for resilience when offline or geocoder unavailable)
    private static final Map<String, BigDecimal> KNOWN_ROAD_DISTANCES = Map.ofEntries(
            Map.entry("hyderabad_bangalore", new BigDecimal("569.50")),
            Map.entry("bangalore_hyderabad", new BigDecimal("569.50")),
            Map.entry("mumbai_pune", new BigDecimal("148.80")),
            Map.entry("pune_mumbai", new BigDecimal("148.80")),
            Map.entry("delhi_jaipur", new BigDecimal("280.20")),
            Map.entry("jaipur_delhi", new BigDecimal("280.20")),
            Map.entry("chennai_bangalore", new BigDecimal("346.00")),
            Map.entry("bangalore_chennai", new BigDecimal("346.00")),
            Map.entry("delhi_agra", new BigDecimal("233.00")),
            Map.entry("agra_delhi", new BigDecimal("233.00")),
            Map.entry("hyderabad_vijayawada", new BigDecimal("275.00")),
            Map.entry("vijayawada_hyderabad", new BigDecimal("275.00"))
    );

    // Approximate known city coordinates for OSRM road routing: [lon, lat]
    private static final Map<String, double[]> KNOWN_COORDINATES = Map.of(
            "hyderabad", new double[]{78.4867, 17.3850},
            "bangalore", new double[]{77.5946, 12.9716},
            "mumbai", new double[]{72.8777, 19.0760},
            "pune", new double[]{73.8567, 18.5204},
            "delhi", new double[]{77.1025, 28.7041},
            "jaipur", new double[]{75.7873, 26.9124},
            "chennai", new double[]{80.2707, 13.0827},
            "vijayawada", new double[]{80.6480, 16.5062},
            "agra", new double[]{78.0081, 27.1767}
    );

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String routingApiUrl;
    private final String apiKey;
    private final boolean providerEnabled;

    public RoadDistanceCalculationServiceImpl(
            ObjectMapper objectMapper,
            @Value("${driveease.distance.provider.url:https://router.project-osrm.org}") String routingApiUrl,
            @Value("${driveease.distance.provider.api-key:}") String apiKey,
            @Value("${driveease.distance.provider.timeout-ms:5000}") int timeoutMs,
            @Value("${driveease.distance.provider.enabled:true}") boolean providerEnabled) {

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeoutMs);
        factory.setReadTimeout(timeoutMs);

        this.restTemplate = new RestTemplate(factory);
        this.objectMapper = objectMapper;
        this.routingApiUrl = routingApiUrl;
        this.apiKey = apiKey;
        this.providerEnabled = providerEnabled;
    }

    @Override
    public BigDecimal calculateDistance(String sourcePlace, String destinationPlace) {
        if (sourcePlace == null || sourcePlace.trim().isEmpty()) {
            throw new IllegalArgumentException("Source place cannot be empty");
        }
        if (destinationPlace == null || destinationPlace.trim().isEmpty()) {
            throw new IllegalArgumentException("Destination place cannot be empty");
        }

        String src = sourcePlace.trim();
        String dest = destinationPlace.trim();

        if (src.equalsIgnoreCase(dest)) {
            throw new IllegalArgumentException("Source and destination cannot be the same place");
        }

        // 1. Check if direct coordinates provided (lat,lon)
        double[] srcCoords = parseCoordinates(src);
        double[] destCoords = parseCoordinates(dest);

        // 2. Resolve known cities if coordinates not directly given
        if (srcCoords == null) {
            srcCoords = KNOWN_COORDINATES.get(src.toLowerCase());
        }
        if (destCoords == null) {
            destCoords = KNOWN_COORDINATES.get(dest.toLowerCase());
        }

        // 3. If routing provider is enabled and coordinates are available, call road routing API
        if (providerEnabled && srcCoords != null && destCoords != null) {
            try {
                return fetchRoadDistance(srcCoords, destCoords);
            } catch (Exception e) {
                log.warn("Road routing API call failed ({}), checking fallback road distance lookup: {}",
                        e.getMessage(), e.getClass().getSimpleName());
            }
        }

        // 4. Fallback to curated known road distance table
        String key = src.toLowerCase() + "_" + dest.toLowerCase();
        BigDecimal knownDistance = KNOWN_ROAD_DISTANCES.get(key);
        if (knownDistance != null) {
            return knownDistance.setScale(2, RoundingMode.HALF_UP);
        }

        // 5. If provider failed or place is unknown
        throw new DistanceCalculationException(
                "Unable to calculate road distance between '" + sourcePlace + "' and '" + destinationPlace +
                "'. Routing provider is unavailable or location was not recognized."
        );
    }

    private BigDecimal fetchRoadDistance(double[] src, double[] dest) {
        // OSRM format: /route/v1/driving/{lon1},{lat1};{lon2},{lat2}?overview=false
        String url = String.format("%s/route/v1/driving/%.6f,%.6f;%.6f,%.6f?overview=false",
                routingApiUrl, src[0], src[1], dest[0], dest[1]);

        try {
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                throw new DistanceCalculationException("Routing API returned non-success response: " + response.getStatusCode());
            }

            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode routes = root.path("routes");
            if (!routes.isArray() || routes.isEmpty()) {
                throw new DistanceCalculationException("No road route found between locations");
            }

            double distanceMeters = routes.get(0).path("distance").asDouble();
            if (distanceMeters <= 0) {
                throw new DistanceCalculationException("Road route distance returned by provider is zero or negative");
            }

            // Convert meters to kilometers and round to 2 decimals
            BigDecimal distanceKm = BigDecimal.valueOf(distanceMeters / 1000.0)
                    .setScale(2, RoundingMode.HALF_UP);

            return distanceKm;

        } catch (ResourceAccessException e) {
            throw new DistanceCalculationException("Routing API request timed out or connection failed: " + e.getMessage(), e);
        } catch (RestClientResponseException e) {
            throw new DistanceCalculationException("Routing API error (" + e.getStatusCode() + "): " + e.getResponseBodyAsString(), e);
        } catch (Exception e) {
            if (e instanceof DistanceCalculationException) {
                throw (DistanceCalculationException) e;
            }
            throw new DistanceCalculationException("Failed to parse routing API response: " + e.getMessage(), e);
        }
    }

    private double[] parseCoordinates(String input) {
        Matcher matcher = COORD_PATTERN.matcher(input);
        if (matcher.matches()) {
            double lat = Double.parseDouble(matcher.group(1));
            double lon = Double.parseDouble(matcher.group(2));
            // Return [lon, lat] for GeoJSON/OSRM standard
            return new double[]{lon, lat};
        }
        return null;
    }
}
