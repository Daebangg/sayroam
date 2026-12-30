package com.daebangg.sayroam.place.infrastructure.persistence;

import com.daebangg.sayroam.place.domain.Coordinate;
import com.daebangg.sayroam.place.domain.NamedPlaces;
import com.daebangg.sayroam.place.domain.Place;
import com.daebangg.sayroam.place.domain.Region;
import com.daebangg.sayroam.place.domain.RegionPath;
import com.daebangg.sayroam.place.domain.SearchArea;
import com.daebangg.sayroam.place.domain.SearchKind;

import java.util.List;

interface PlaceRepositoryCustom {
    NamedPlaces findNamed(List<String> words);

    List<Place> findNearby(List<String> words, SearchKind kind, SearchArea area);

    List<Place> findFamousSights(Region region, int size);

    RegionPath findRegionPathAt(Coordinate coordinate);
}
