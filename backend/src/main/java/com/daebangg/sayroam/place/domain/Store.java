package com.daebangg.sayroam.place.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "store")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Store {
    @Getter
    @Id
    @Column(length = 20)
    private String id;

    @Getter
    @Embedded
    private PlaceName name;

    @Getter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PlaceCategory category;

    @Column(name = "industry_code", nullable = false, length = 6)
    private String industryCode;

    @Getter
    @Column(nullable = false)
    private String address;

    @Getter
    @Embedded
    private Coordinate coordinate;

    Store(String id, PlaceName name, PlaceCategory category,
          String industryCode, String address, Coordinate coordinate) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.industryCode = industryCode;
        this.address = address;
        this.coordinate = coordinate;
    }

    public Place toPlace() {
        return Place.store(id, name, category, industryCode, address, coordinate);
    }
}
