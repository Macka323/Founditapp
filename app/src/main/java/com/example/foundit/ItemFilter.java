package com.example.foundit;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.foundit.data.model.Item;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Pure filtering, sorting, and date-key utilities for {@link Item} listings.
 */
public final class ItemFilter {

    private static final String DATE_PATTERN = "MMM d, yyyy";

    public enum TypeFilter {
        ALL,
        FOUND,
        LOST
    }

    public enum SortOrder {
        DATE_DESC,
        DATE_ASC,
        NAME_ASC
    }

    public static final class Criteria {
        @NonNull
        public final String query;
        @NonNull
        public final TypeFilter typeFilter;
        @Nullable
        public final String city;
        @Nullable
        public final Integer fromDateKey;
        @Nullable
        public final Integer toDateKey;
        @NonNull
        public final SortOrder sortOrder;
        @Nullable
        public final Double centerLatitude;
        @Nullable
        public final Double centerLongitude;
        @Nullable
        public final Double radiusKm;

        public Criteria(
                @Nullable String query,
                @Nullable TypeFilter typeFilter,
                @Nullable String city,
                @Nullable Integer fromDateKey,
                @Nullable Integer toDateKey,
                @Nullable SortOrder sortOrder
        ) {
            this(query, typeFilter, city, fromDateKey, toDateKey, sortOrder, null, null, null);
        }

        public Criteria(
                @Nullable String query,
                @Nullable TypeFilter typeFilter,
                @Nullable String city,
                @Nullable Integer fromDateKey,
                @Nullable Integer toDateKey,
                @Nullable SortOrder sortOrder,
                @Nullable Double centerLatitude,
                @Nullable Double centerLongitude,
                @Nullable Double radiusKm
        ) {
            this.query = query != null ? query : "";
            this.typeFilter = typeFilter != null ? typeFilter : TypeFilter.ALL;
            this.city = city;
            this.fromDateKey = fromDateKey;
            this.toDateKey = toDateKey;
            this.sortOrder = sortOrder != null ? sortOrder : SortOrder.DATE_DESC;
            this.centerLatitude = centerLatitude;
            this.centerLongitude = centerLongitude;
            this.radiusKm = radiusKm;
        }

        public boolean hasRadiusFilter() {
            return centerLatitude != null
                    && centerLongitude != null
                    && radiusKm != null
                    && Double.isFinite(centerLatitude)
                    && Double.isFinite(centerLongitude)
                    && Double.isFinite(radiusKm)
                    && radiusKm > 0;
        }
    }

    private ItemFilter() {
    }

    public static int toDateKey(int year, int month1Based, int dayOfMonth) {
        return year * 10000 + month1Based * 100 + dayOfMonth;
    }

    @Nullable
    public static Integer parseItemDateKey(@Nullable String dateStr) {
        if (dateStr == null) {
            return null;
        }
        String trimmed = dateStr.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        SimpleDateFormat sdf = new SimpleDateFormat(DATE_PATTERN, Locale.US);
        sdf.setLenient(false);
        try {
            Date parsed = sdf.parse(trimmed);
            if (parsed == null) {
                return null;
            }
            Calendar cal = Calendar.getInstance(Locale.US);
            cal.setTime(parsed);
            return toDateKey(
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH) + 1,
                    cal.get(Calendar.DAY_OF_MONTH)
            );
        } catch (ParseException e) {
            return null;
        }
    }

    @NonNull
    public static String formatDateKey(int dateKey) {
        int year = dateKey / 10000;
        int month1Based = (dateKey / 100) % 100;
        int day = dateKey % 100;
        Calendar cal = Calendar.getInstance(Locale.US);
        cal.clear();
        cal.set(year, month1Based - 1, day);
        SimpleDateFormat sdf = new SimpleDateFormat(DATE_PATTERN, Locale.US);
        return sdf.format(cal.getTime());
    }

    @NonNull
    public static List<Item> filter(@Nullable List<Item> source, @Nullable Criteria criteria) {
        if (source == null || source.isEmpty()) {
            return new ArrayList<>();
        }
        Criteria effective = criteria != null
                ? criteria
                : new Criteria("", TypeFilter.ALL, null, null, null, SortOrder.DATE_DESC);

        String normalizedCity = effective.city != null
                ? effective.city.trim().toLowerCase(Locale.ROOT)
                : "";
        boolean filterByCity = !normalizedCity.isEmpty();
        boolean filterByRadius = effective.hasRadiusFilter();
        boolean filterByDate = effective.fromDateKey != null || effective.toDateKey != null;

        String trimmedQuery = effective.query.trim().toLowerCase(Locale.ROOT);
        String[] queryTokens = trimmedQuery.isEmpty() ? new String[0] : trimmedQuery.split("\\s+");

        List<Item> result = new ArrayList<>();
        for (Item item : source) {
            if (item == null) {
                continue;
            }
            if (effective.typeFilter == TypeFilter.FOUND && !item.isFound()) {
                continue;
            }
            if (effective.typeFilter == TypeFilter.LOST && item.isFound()) {
                continue;
            }
            if (filterByCity) {
                String loc = safeLower(item.getLocation());
                if (!loc.contains(normalizedCity)) {
                    continue;
                }
            }
            if (filterByRadius) {
                ItemLocationResolver.Coordinates coords = ItemLocationResolver.resolveForItem(item);
                double dist = ItemLocationResolver.distanceKm(
                        effective.centerLatitude,
                        effective.centerLongitude,
                        coords.latitude,
                        coords.longitude
                );
                if (dist > effective.radiusKm) {
                    continue;
                }
            }
            if (filterByDate) {
                Integer itemDateKey = parseItemDateKey(item.getDate());
                if (itemDateKey == null) {
                    continue;
                }
                if (effective.fromDateKey != null && itemDateKey < effective.fromDateKey) {
                    continue;
                }
                if (effective.toDateKey != null && itemDateKey > effective.toDateKey) {
                    continue;
                }
            }
            if (queryTokens.length > 0 && !matchesAllTokens(item, queryTokens)) {
                continue;
            }
            result.add(item);
        }

        Collections.sort(result, comparatorFor(effective.sortOrder));
        return result;
    }

    public static int countActiveFilters(@Nullable Criteria criteria) {
        if (criteria == null) {
            return 0;
        }
        int count = 0;
        if (criteria.typeFilter != TypeFilter.ALL) {
            count++;
        }
        if ((criteria.city != null && !criteria.city.trim().isEmpty()) || criteria.hasRadiusFilter()) {
            count++;
        }
        if (criteria.fromDateKey != null || criteria.toDateKey != null) {
            count++;
        }
        if (criteria.sortOrder != SortOrder.DATE_DESC) {
            count++;
        }
        return count;
    }

    private static boolean matchesAllTokens(@NonNull Item item, @NonNull String[] tokens) {
        String combined = safeLower(item.getName())
                + " " + safeLower(item.getDescription())
                + " " + safeLower(item.getLocation())
                + " " + safeLower(item.getContactName())
                + " " + safeLower(item.getDate());
        for (String token : tokens) {
            if (!combined.contains(token)) {
                return false;
            }
        }
        return true;
    }

    @NonNull
    private static String safeLower(@Nullable String value) {
        return value != null ? value.toLowerCase(Locale.ROOT) : "";
    }

    @NonNull
    private static Comparator<Item> comparatorFor(@NonNull SortOrder sortOrder) {
        switch (sortOrder) {
            case DATE_ASC:
                return (a, b) -> {
                    Integer da = parseItemDateKey(a.getDate());
                    Integer db = parseItemDateKey(b.getDate());
                    int ka = da != null ? da : Integer.MAX_VALUE;
                    int kb = db != null ? db : Integer.MAX_VALUE;
                    int cmp = Integer.compare(ka, kb);
                    return cmp != 0 ? cmp : compareNames(a, b);
                };
            case NAME_ASC:
                return ItemFilter::compareNames;
            case DATE_DESC:
            default:
                return (a, b) -> {
                    Integer da = parseItemDateKey(a.getDate());
                    Integer db = parseItemDateKey(b.getDate());
                    int ka = da != null ? da : 0;
                    int kb = db != null ? db : 0;
                    int cmp = Integer.compare(kb, ka);
                    return cmp != 0 ? cmp : compareNames(a, b);
                };
        }
    }

    private static int compareNames(@NonNull Item a, @NonNull Item b) {
        String na = a.getName() != null ? a.getName() : "";
        String nb = b.getName() != null ? b.getName() : "";
        return na.compareToIgnoreCase(nb);
    }
}
