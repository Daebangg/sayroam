package com.daebangg.sayroam.place.application.service;

import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import com.daebangg.sayroam.place.application.dto.PlaceSearchQuery;
import com.daebangg.sayroam.place.application.dto.PlaceSearchResult;
import com.daebangg.sayroam.place.application.port.out.PlaceCatalog;
import com.daebangg.sayroam.place.domain.Coordinate;
import com.daebangg.sayroam.place.domain.Place;
import com.daebangg.sayroam.place.domain.PlaceName;
import com.daebangg.sayroam.place.domain.PlaceRepository;
import com.daebangg.sayroam.place.domain.PlaceSource;
import com.daebangg.sayroam.place.domain.Store;
import com.daebangg.sayroam.place.domain.StoreRepository;
import com.daebangg.sayroam.place.domain.error.PlaceErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PlaceService {
    private final PlaceCatalog placeCatalog;
    private final PlaceRepository placeRepository;
    private final StoreRepository storeRepository;

    public PlaceSearchResult search(PlaceSearchQuery query) {
        return placeCatalog.search(query);
    }

    @Transactional
    public Long register(PlaceSource source, String sourceId) {
        return placeRepository.findBySourceAndSourceId(source, sourceId)
                .orElseGet(() -> saveFromSource(source, sourceId))
                .getId();
    }

    private Place saveFromSource(PlaceSource source, String sourceId) {
        Place place = findFromSource(source, sourceId)
                .orElseThrow(() -> new BusinessException(PlaceErrorCode.PLACE_NOT_FOUND));
        placeRepository.saveIfAbsent(place);
        return placeRepository.findLatestBySourceAndSourceId(source, sourceId).orElseThrow();
    }

    private Optional<Place> findFromSource(PlaceSource source, String sourceId) {
        return switch (source) {
            case TOUR -> placeCatalog.find(sourceId);
            case STORE -> storeRepository.findById(sourceId).map(Store::toPlace);
            // 직접 추가한 장소는 원본 ID가 없어 registerCustom으로만 저장한다.
            case CUSTOM -> throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        };
    }

    @Transactional
    public Long registerCustom(String name, Coordinate coordinate) {
        return placeRepository.save(Place.custom(PlaceName.from(name), coordinate)).getId();
    }
}
