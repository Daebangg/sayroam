package com.daebangg.sayroam.place.domain;

/** 중심에서 반경 안쪽을 감싸는 네모 범위. 모서리는 반경보다 멀다. */
public record SearchArea(Coordinate center, double radiusKm) {
    private static final double NEAR_RADIUS_KM = 3;
    private static final double WIDE_RADIUS_KM = 20;

    public static SearchArea near(Coordinate center) {
        return new SearchArea(center, NEAR_RADIUS_KM);
    }

    public static SearchArea wide(Coordinate center) {
        return new SearchArea(center, WIDE_RADIUS_KM);
    }

    public double radiusDegrees() {
        return radiusKm / Coordinate.KM_PER_DEGREE;
    }

    public double minLatitude() {
        return center.latitude().doubleValue() - radiusDegrees();
    }

    public double maxLatitude() {
        return center.latitude().doubleValue() + radiusDegrees();
    }

    public double minLongitude() {
        return center.longitude().doubleValue() - longitudeDelta();
    }

    public double maxLongitude() {
        return center.longitude().doubleValue() + longitudeDelta();
    }

    private double longitudeDelta() {
        return radiusDegrees() / center.longitudeScale();
    }
}
