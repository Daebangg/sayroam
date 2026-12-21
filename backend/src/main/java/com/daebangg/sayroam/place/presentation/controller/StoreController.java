package com.daebangg.sayroam.place.presentation.controller;

import com.daebangg.sayroam.place.application.service.StoreService;
import com.daebangg.sayroam.place.presentation.api.StoreApi;
import com.daebangg.sayroam.place.presentation.dto.StoreSearchRequest;
import com.daebangg.sayroam.place.presentation.dto.StoreSearchResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class StoreController implements StoreApi {
    private final StoreService storeService;

    @Override
    @GetMapping(value = "/api/stores", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<StoreSearchResponse> search(@Valid @ModelAttribute StoreSearchRequest request) {
        return ResponseEntity.ok(StoreSearchResponse.from(
                storeService.search(request.query(), request.destinationId())));
    }
}
