package com.daebangg.sayroam.place.application.service;

import com.daebangg.sayroam.place.application.dto.PlaceSearchItem;
import com.daebangg.sayroam.place.domain.StoreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StoreService {
    private final StoreRepository storeRepository;

    @Transactional(readOnly = true)
    public List<PlaceSearchItem> search(String keyword, Long destinationId) {
        return storeRepository.search(keyword, destinationId).stream()
                .map(PlaceSearchItem::from)
                .toList();
    }
}
