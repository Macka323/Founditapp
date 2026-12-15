package com.example.foundit;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.foundit.data.model.Item;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Resolves North Macedonia map coordinates for lost and found {@link Item} listings.
 * Pure Java so it can be tested directly on the JVM.
 */
public final class ItemLocationResolver {

    public static final class Coordinates {
        public final double latitude;
        public final double longitude;

        public Coordinates(double latitude, double longitude) {
            this.latitude = latitude;
            this.longitude = longitude;
        }
    }

    private static final double EARTH_RADIUS_KM = 6371.0;
    private static final Coordinates SKOPJE_CENTER = new Coordinates(41.9981, 21.4254);

    private static final Map<String, Coordinates> LANDMARKS = new LinkedHashMap<>();
    private static final Map<String, Coordinates> CITIES = new LinkedHashMap<>();
    private static final Map<String, String> CITY_DISPLAY_NAMES = new LinkedHashMap<>();

    static {
        // Known landmarks in North Macedonia
        LANDMARKS.put("city park", new Coordinates(42.0053, 21.4214));
        LANDMARKS.put("macedonia square", new Coordinates(41.9959, 21.4314));
        LANDMARKS.put("east gate mall", new Coordinates(42.0005, 21.4547));
        LANDMARKS.put("širok sokak", new Coordinates(41.0297, 21.3347));
        LANDMARKS.put("sirok sokak", new Coordinates(41.0297, 21.3347));
        LANDMARKS.put("lakefront promenade", new Coordinates(41.1120, 20.7995));

        // Cities from mk_cities_array
        CITIES.put("skopje", SKOPJE_CENTER);
        CITIES.put("bitola", new Coordinates(41.0297, 21.3292));
        CITIES.put("kumanovo", new Coordinates(42.1322, 21.7144));
        CITIES.put("prilep", new Coordinates(41.3451, 21.5550));
        CITIES.put("tetovo", new Coordinates(42.0097, 20.9716));
        CITIES.put("veles", new Coordinates(41.7156, 21.7756));
        CITIES.put("štip", new Coordinates(41.7458, 22.1958));
        CITIES.put("stip", new Coordinates(41.7458, 22.1958));
        CITIES.put("ohrid", new Coordinates(41.1231, 20.8016));
        CITIES.put("gostivar", new Coordinates(41.7960, 20.9082));
        CITIES.put("strumica", new Coordinates(41.4375, 22.6433));

        CITY_DISPLAY_NAMES.put("skopje", "Skopje");
        CITY_DISPLAY_NAMES.put("bitola", "Bitola");
        CITY_DISPLAY_NAMES.put("kumanovo", "Kumanovo");
        CITY_DISPLAY_NAMES.put("prilep", "Prilep");
        CITY_DISPLAY_NAMES.put("tetovo", "Tetovo");
        CITY_DISPLAY_NAMES.put("veles", "Veles");
        CITY_DISPLAY_NAMES.put("štip", "Štip");
        CITY_DISPLAY_NAMES.put("stip", "Štip");
        CITY_DISPLAY_NAMES.put("ohrid", "Ohrid");
        CITY_DISPLAY_NAMES.put("gostivar", "Gostivar");
        CITY_DISPLAY_NAMES.put("strumica", "Strumica");
    }

    private ItemLocationResolver() {
    }

    @NonNull
    public static Coordinates resolveForItem(@NonNull Item item) {
        if (item.hasCoordinates()) {
            return new Coordinates(item.getLatitude(), item.getLongitude());
        }
        return resolve(item.getLocation(), item.getId());
    }

    @NonNull
    public static Coordinates resolve(@Nullable String location, @Nullable String stableSeed) {
        String normalized = location != null ? location.trim().toLowerCase(Locale.ROOT) : "";

        // Contextual landmarks
        if (normalized.contains("ohrid") && normalized.contains("old bazaar")) {
            return new Coordinates(41.1149, 20.8018);
        }
        if (normalized.contains("prilep") && normalized.contains("bus station")) {
            return new Coordinates(41.3451, 21.5550);
        }
        if (normalized.contains("kumanovo") && normalized.contains("main square")) {
            return new Coordinates(42.1322, 21.7144);
        }

        for (Map.Entry<String, Coordinates> entry : LANDMARKS.entrySet()) {
            if (normalized.contains(entry.getKey())) {
                return entry.getValue();
            }
        }

        for (Map.Entry<String, Coordinates> entry : CITIES.entrySet()) {
            if (normalized.contains(entry.getKey())) {
                return withDeterministicOffset(entry.getValue(), stableSeed);
            }
        }

        return withDeterministicOffset(SKOPJE_CENTER, stableSeed);
    }

    public static double distanceKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2)
                * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_KM * c;
    }

    @Nullable
    public static Coordinates getCityCoordinates(@Nullable String cityName) {
        if (cityName == null || cityName.trim().isEmpty()) {
            return null;
        }
        return CITIES.get(cityName.trim().toLowerCase(Locale.ROOT));
    }

    @Nullable
    public static String findNearestCityLabel(double lat, double lng, double maxDistanceKm) {
        String bestKey = null;
        double bestDist = Double.MAX_VALUE;
        for (Map.Entry<String, Coordinates> entry : CITIES.entrySet()) {
            Coordinates c = entry.getValue();
            double dist = distanceKm(lat, lng, c.latitude, c.longitude);
            if (dist <= maxDistanceKm && dist < bestDist) {
                bestDist = dist;
                bestKey = entry.getKey();
            }
        }
        return bestKey != null ? CITY_DISPLAY_NAMES.get(bestKey) : null;
    }

    @NonNull
    private static Coordinates withDeterministicOffset(
            @NonNull Coordinates base,
            @Nullable String stableSeed
    ) {
        if (stableSeed == null || stableSeed.trim().isEmpty()) {
            return base;
        }
        int hash = stableSeed.hashCode();
        // Map hash bits into [-0.005, +0.005] degrees (~550m max)
        double latOffset = (((hash & 0xFF) / 255.0) - 0.5) * 0.01;
        double lngOffset = ((((hash >> 8) & 0xFF) / 255.0) - 0.5) * 0.01;
        return new Coordinates(base.latitude + latOffset, base.longitude + lngOffset);
    }
}
