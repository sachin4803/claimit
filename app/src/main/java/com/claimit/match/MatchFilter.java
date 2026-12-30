package com.claimit.match;

/** Step 1 of matching: remove reports that cannot be the same item. */
public final class MatchFilter {

    /** People are often a day out about when they lost something. */
    static final int DAYS_OF_DOUBT = 1;
    private static final double EARTH_RADIUS_KM = 6371.0;

    private MatchFilter() {
    }

    public static boolean canMatch(ItemFacts lost, int searchDistanceKm, ItemFacts found) {
        return !found.date().isBefore(lost.date().minusDays(DAYS_OF_DOUBT))
                && distanceKm(lost.latitude(), lost.longitude(), found.latitude(), found.longitude())
                <= searchDistanceKm;
    }

    /** Distance along the surface of the earth (haversine formula). */
    public static double distanceKm(double latitude1, double longitude1, double latitude2, double longitude2) {
        double halfLatitude = Math.toRadians(latitude2 - latitude1) / 2;
        double halfLongitude = Math.toRadians(longitude2 - longitude1) / 2;
        double a = Math.pow(Math.sin(halfLatitude), 2)
                + Math.cos(Math.toRadians(latitude1)) * Math.cos(Math.toRadians(latitude2))
                * Math.pow(Math.sin(halfLongitude), 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.min(1, Math.sqrt(a)));
    }
}
