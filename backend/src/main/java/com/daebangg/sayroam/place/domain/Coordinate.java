package com.daebangg.sayroam.place.domain;

import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Embeddable
public record Coordinate(
        @Column(name = "latitude", nullable = false, precision = 10, scale = SCALE)
        BigDecimal latitude,

        @Column(name = "longitude", nullable = false, precision = 10, scale = SCALE)
        BigDecimal longitude
) {

    private static final int SCALE = 7;
    private static final BigDecimal MAX_LATITUDE = BigDecimal.valueOf(90);
    private static final BigDecimal MAX_LONGITUDE = BigDecimal.valueOf(180);
    static final double KM_PER_DEGREE = 111.32;
    // 극점에서 경도 범위를 0으로 나누지 않게 하는 하한
    private static final double MIN_LONGITUDE_SCALE = 0.01;

    public Coordinate {
        if (latitude == null || longitude == null
                || latitude.abs().compareTo(MAX_LATITUDE) > 0 || longitude.abs().compareTo(MAX_LONGITUDE) > 0) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }

    static Coordinate centerOf(List<Coordinate> coordinates) {
        return new Coordinate(average(coordinates.stream().map(Coordinate::latitude).toList()),
                average(coordinates.stream().map(Coordinate::longitude).toList()));
    }

    private static BigDecimal average(List<BigDecimal> values) {
        return values.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(values.size()), SCALE, RoundingMode.HALF_UP);
    }

    /** 위도 1도의 거리에 대한 경도 1도의 거리 비율. 위도가 높을수록 짧아진다. */
    public double longitudeScale() {
        return Math.max(Math.cos(Math.toRadians(latitude.doubleValue())), MIN_LONGITUDE_SCALE);
    }

    /** 국내 여행 거리에서는 지구를 평면으로 봐도 차이가 작다. */
    public double distanceKmTo(Coordinate other) {
        double latitudeDegrees = latitude.doubleValue() - other.latitude.doubleValue();
        double longitudeDegrees = (longitude.doubleValue() - other.longitude.doubleValue()) * longitudeScale();
        return Math.hypot(latitudeDegrees, longitudeDegrees) * KM_PER_DEGREE;
    }
}
