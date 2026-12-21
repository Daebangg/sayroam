package com.daebangg.sayroam.place.domain;

import java.util.List;
import java.util.Optional;

public interface StoreRepository {
    Optional<Store> findById(String id);

    List<Store> search(String keyword, Long destinationId);
}
