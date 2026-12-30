package com.daebangg.sayroam.place.application.service;

import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.place.application.dto.PlaceSearchItem;
import com.daebangg.sayroam.place.application.dto.PlaceSearchQuery;
import com.daebangg.sayroam.place.domain.Coordinate;
import com.daebangg.sayroam.place.domain.NameLookup;
import com.daebangg.sayroam.place.domain.NamedPlaces;
import com.daebangg.sayroam.place.domain.Place;
import com.daebangg.sayroam.place.domain.PlaceName;
import com.daebangg.sayroam.place.domain.PlaceRepository;
import com.daebangg.sayroam.place.domain.PlaceSource;
import com.daebangg.sayroam.place.domain.RegionPath;
import com.daebangg.sayroam.place.domain.RegionTable;
import com.daebangg.sayroam.place.domain.SearchArea;
import com.daebangg.sayroam.place.domain.SearchCondition;
import com.daebangg.sayroam.place.domain.error.PlaceErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PlaceService {
    private final PlaceRepository placeRepository;
    private final RegionTable regionTable;

    @Transactional(readOnly = true)
    public List<PlaceSearchItem> search(PlaceSearchQuery query) {
        NameLookup names = new NameLookup(placeRepository::findNamed);
        List<String> words = query.keyword().splitWords(regionTable, names);       // 경주맛집 -> 경주, 맛집
        RegionPath here = placeRepository.findRegionPathAt(query.center());
        SearchCondition condition = SearchCondition.of(words, regionTable, query.center(), here);
        return findPlaces(condition, names).stream().map(PlaceSearchItem::from).toList();
    }

    private List<Place> findPlaces(SearchCondition condition, NameLookup names) {
        if (condition.isEmpty()) {
            return List.of();
        }
        if (condition.wantsRegionSights()) {                                       // 경주 관광지, 해운대
            return placeRepository.findFamousSights(condition.region(), SearchCondition.RESULT_SIZE);
        }
        return condition.hasKind() ? findByKind(condition, names) : findByName(condition, names);
    }

    // 경주 맛집, 황리단길 카페
    private List<Place> findByKind(SearchCondition condition, NameLookup names) {
        NamedPlaces named = names.find(condition.words());
        List<Place> nearby = findNearby(condition, named);
        Optional<Coordinate> spot = nearby.isEmpty() ? named.gatheringSpot(condition.region()) : Optional.empty();
        if (spot.isEmpty()) {
            return condition.best(named, nearby);
        }
        SearchCondition moved = condition.aroundSpot(spot.get());                  // 황리단길 둘레의 카페
        return moved.best(NamedPlaces.NONE, findNearby(moved, NamedPlaces.NONE));
    }

    // 불국사, 홍대 샤브샤브
    private List<Place> findByName(SearchCondition condition, NameLookup names) {
        NamedPlaces named = names.find(condition.words());
        if (condition.mayStartWithNeighborhood(named)) {
            Optional<Coordinate> spot = names.find(condition.firstWord()).gatheringSpot(condition.region());
            if (spot.isPresent()) {
                SearchCondition moved = condition.aroundFirstWord(spot.get());     // 홍대 둘레의 샤브샤브
                NamedPlaces namedAround = names.find(moved.words());
                return moved.best(namedAround, findNearby(moved, namedAround));
            }
        }
        return condition.best(named, findNearby(condition, named));
    }

    private List<Place> findNearby(SearchCondition condition, NamedPlaces named) {
        List<Place> nearby = placeRepository.findNearby(condition.words(), condition.kind(),
                SearchArea.near(condition.center()));
        return condition.needsWiderArea(nearby, named)
                ? placeRepository.findNearby(condition.words(), condition.kind(), SearchArea.wide(condition.center()))
                : nearby;
    }

    @Transactional(readOnly = true)
    public Long register(PlaceSource source, String sourceId) {
        return placeRepository.findBySourceAndSourceId(source, sourceId)
                .orElseThrow(() -> new BusinessException(PlaceErrorCode.PLACE_NOT_FOUND))
                .getId();
    }

    @Transactional
    public Long registerCustom(String name, Coordinate coordinate) {
        return placeRepository.save(Place.custom(PlaceName.from(name), coordinate)).getId();
    }
}
