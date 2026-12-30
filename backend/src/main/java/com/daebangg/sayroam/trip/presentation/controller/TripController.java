package com.daebangg.sayroam.trip.presentation.controller;

import com.daebangg.sayroam.auth.domain.AuthenticatedAccount;
import com.daebangg.sayroam.trip.application.dto.CreateTripCommand;
import com.daebangg.sayroam.trip.application.dto.TripPlaceResult;
import com.daebangg.sayroam.trip.application.dto.TripSummaryResult;
import com.daebangg.sayroam.trip.application.dto.TripTitleResult;
import com.daebangg.sayroam.trip.application.service.TripService;
import com.daebangg.sayroam.trip.presentation.api.TripApi;
import com.daebangg.sayroam.trip.presentation.dto.AddTripCustomPlaceRequest;
import com.daebangg.sayroam.trip.presentation.dto.AddTripPlaceRequest;
import com.daebangg.sayroam.trip.presentation.dto.AddTripPlaceResponse;
import com.daebangg.sayroam.trip.presentation.dto.CreateTripRequest;
import com.daebangg.sayroam.trip.presentation.dto.CreateTripResponse;
import com.daebangg.sayroam.trip.presentation.dto.CurrentTripInvitationResponse;
import com.daebangg.sayroam.trip.presentation.dto.JoinTripRequest;
import com.daebangg.sayroam.trip.presentation.dto.JoinTripResponse;
import com.daebangg.sayroam.trip.presentation.dto.MoveTripPlaceRequest;
import com.daebangg.sayroam.trip.presentation.dto.TripInvitationResponse;
import com.daebangg.sayroam.trip.presentation.dto.TripListResponse;
import com.daebangg.sayroam.trip.presentation.dto.TripPlaceListResponse;
import com.daebangg.sayroam.trip.presentation.dto.TripSummaryResponse;
import com.daebangg.sayroam.trip.presentation.dto.UpdateTripRequest;
import com.daebangg.sayroam.trip.presentation.dto.UpdateTripResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class TripController implements TripApi {
    private final TripService tripService;

    @Override
    @PostMapping(value = "/api/trips", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CreateTripResponse> create(@AuthenticationPrincipal AuthenticatedAccount account,
                                                     @Valid @RequestBody CreateTripRequest request) {
        Long tripId = tripService.create(account.userId(), new CreateTripCommand(
                request.destinationId(), request.startDate(), request.endDate(), request.title()));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new CreateTripResponse(tripId));
    }

    @Override
    @PatchMapping(value = "/api/trips/{tripId}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<UpdateTripResponse> update(@AuthenticationPrincipal AuthenticatedAccount account,
                                                     @PathVariable Long tripId,
                                                     @RequestBody UpdateTripRequest request) {
        TripTitleResult result = tripService.rename(account.userId(), tripId, request.title());
        return ResponseEntity.ok(UpdateTripResponse.from(result));
    }

    @Override
    @PostMapping(value = "/api/trip-members", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<JoinTripResponse> join(@AuthenticationPrincipal AuthenticatedAccount account,
                                                 @Valid @RequestBody JoinTripRequest request) {
        Long tripId = tripService.join(account.userId(), request.invitationCode());
        return ResponseEntity.ok(new JoinTripResponse(tripId));
    }

    @Override
    @GetMapping(value = "/api/trips/{tripId}/invitation", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CurrentTripInvitationResponse> findInvitation(@AuthenticationPrincipal AuthenticatedAccount account,
                                                                        @PathVariable Long tripId) {
        String code = tripService.findInvitation(account.userId(), tripId).orElse(null);
        return ResponseEntity.ok(new CurrentTripInvitationResponse(code));
    }

    @Override
    @PostMapping(value = "/api/trips/{tripId}/invitation", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TripInvitationResponse> issueInvitation(@AuthenticationPrincipal AuthenticatedAccount account,
                                                                  @PathVariable Long tripId) {
        String code = tripService.issueInvitation(account.userId(), tripId);
        return ResponseEntity.ok(new TripInvitationResponse(code));
    }

    @Override
    @PostMapping(value = "/api/trips/{tripId}/places", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AddTripPlaceResponse> addPlace(@AuthenticationPrincipal AuthenticatedAccount account,
                                                         @PathVariable Long tripId,
                                                         @Valid @RequestBody AddTripPlaceRequest request) {
        Long tripPlaceId = tripService.addPlace(account.userId(), tripId, request.toCommand());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new AddTripPlaceResponse(tripPlaceId));
    }

    @Override
    @PostMapping(value = "/api/trips/{tripId}/custom-places", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AddTripPlaceResponse> addCustomPlace(@AuthenticationPrincipal AuthenticatedAccount account,
                                                               @PathVariable Long tripId,
                                                               @Valid @RequestBody AddTripCustomPlaceRequest request) {
        Long tripPlaceId = tripService.addCustomPlace(account.userId(), tripId, request.toCommand());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new AddTripPlaceResponse(tripPlaceId));
    }

    @Override
    @PatchMapping(value = "/api/trip-places/{tripPlaceId}/position", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> movePlace(@AuthenticationPrincipal AuthenticatedAccount account,
                                          @PathVariable Long tripPlaceId,
                                          @Valid @RequestBody MoveTripPlaceRequest request) {
        tripService.movePlace(account.userId(), tripPlaceId, request.day(), request.order());
        return ResponseEntity.noContent().build();
    }

    @Override
    @DeleteMapping("/api/trip-places/{tripPlaceId}")
    public ResponseEntity<Void> deletePlace(@AuthenticationPrincipal AuthenticatedAccount account,
                                            @PathVariable Long tripPlaceId) {
        tripService.deletePlace(account.userId(), tripPlaceId);
        return ResponseEntity.noContent().build();
    }

    @Override
    @GetMapping(value = "/api/trips", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TripListResponse> findMine(@AuthenticationPrincipal AuthenticatedAccount account) {
        List<TripSummaryResult> results = tripService.findMine(account.userId());
        return ResponseEntity.ok(TripListResponse.from(results));
    }

    @Override
    @GetMapping(value = "/api/trips/{tripId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TripSummaryResponse> find(@AuthenticationPrincipal AuthenticatedAccount account,
                                                    @PathVariable Long tripId) {
        TripSummaryResult result = tripService.find(account.userId(), tripId);
        return ResponseEntity.ok(TripSummaryResponse.from(result));
    }

    @Override
    @GetMapping(value = "/api/trips/{tripId}/places", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TripPlaceListResponse> findPlaces(@AuthenticationPrincipal AuthenticatedAccount account,
                                                            @PathVariable Long tripId) {
        List<TripPlaceResult> results = tripService.findPlaces(account.userId(), tripId);
        return ResponseEntity.ok(TripPlaceListResponse.from(results));
    }
}
