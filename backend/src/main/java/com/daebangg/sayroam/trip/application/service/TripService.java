package com.daebangg.sayroam.trip.application.service;

import com.daebangg.sayroam.common.domain.TravelPeriod;
import com.daebangg.sayroam.destination.application.service.DestinationService;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.place.application.service.PlaceService;
import com.daebangg.sayroam.place.domain.Coordinate;
import com.daebangg.sayroam.room.application.service.RoomService;
import com.daebangg.sayroam.trip.application.dto.AddTripCustomPlaceCommand;
import com.daebangg.sayroam.trip.application.dto.AddTripPlaceCommand;
import com.daebangg.sayroam.trip.application.dto.CreateTripCommand;
import com.daebangg.sayroam.trip.application.dto.TripPlaceResult;
import com.daebangg.sayroam.trip.application.dto.TripSummaryResult;
import com.daebangg.sayroam.trip.application.dto.TripTitleResult;
import com.daebangg.sayroam.trip.application.port.out.TripQueryRepository;
import com.daebangg.sayroam.trip.domain.Itinerary;
import com.daebangg.sayroam.trip.domain.Trip;
import com.daebangg.sayroam.trip.domain.TripPlace;
import com.daebangg.sayroam.trip.domain.TripPlaceRepository;
import com.daebangg.sayroam.trip.domain.TripRepository;
import com.daebangg.sayroam.trip.domain.error.TripErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class TripService {
    private final TripRepository tripRepository;
    private final TripQueryRepository tripQueryRepository;
    private final TripPlaceRepository tripPlaceRepository;
    private final PlaceService placeService;
    private final RoomService roomService;
    private final DestinationService destinationService;

    @Transactional
    public Long create(Long userId, CreateTripCommand command) {
        return create(userId, command, List.of());
    }

    @Transactional
    public Long create(Long userId, CreateTripCommand command, List<Long> memberIds) {
        TravelPeriod period = new TravelPeriod(command.startDate(), command.endDate());
        Trip trip = new Trip(userId, command.destinationId(), period, command.title());
        requireActiveDestination(command.destinationId());
        Long roomId = roomService.createForTrip();
        roomService.join(roomId, userId);
        for (Long memberId : memberIds) {
            roomService.join(roomId, memberId);
        }
        trip.linkRoom(roomId);
        return tripRepository.save(trip).getId();
    }

    private void requireActiveDestination(Long destinationId) {
        if (!destinationService.isAvailable(destinationId)) {
            throw new BusinessException(TripErrorCode.TRIP_DESTINATION_UNAVAILABLE);
        }
    }

    @Transactional
    public TripTitleResult rename(Long userId, Long tripId, String title) {
        // 잠금 없이 읽으면 동시에 커밋된 방 연결을 이전 값으로 덮어쓴다
        Trip trip = tripRepository.findAccessibleForUpdate(userId, tripId)
                .orElseThrow(() -> new BusinessException(TripErrorCode.TRIP_NOT_FOUND));

        if (title != null) {
            trip.rename(title);
        }
        return TripTitleResult.from(trip);
    }

    @Transactional
    public String issueInvitation(Long userId, Long tripId) {
        Trip trip = tripRepository.findAccessibleForUpdate(userId, tripId)
                .orElseThrow(() -> new BusinessException(TripErrorCode.TRIP_NOT_FOUND));
        return trip.issueInvitation(LocalDateTime.now(ZoneOffset.UTC));
    }

    @Transactional
    public Long join(Long userId, String invitationCode) {
        Trip trip = tripRepository.findByInvitationCode(invitationCode)
                .orElseThrow(() -> new BusinessException(TripErrorCode.TRIP_INVITATION_NOT_FOUND));
        trip.ensureInvitationValid(LocalDateTime.now(ZoneOffset.UTC));
        roomService.join(trip.getRoomId(), userId);
        return trip.getId();
    }

    public Optional<String> findInvitation(Long userId, Long tripId) {
        Trip trip = tripRepository.findAccessible(userId, tripId)
                .orElseThrow(() -> new BusinessException(TripErrorCode.TRIP_NOT_FOUND));
        return trip.findValidInvitationCode(LocalDateTime.now(ZoneOffset.UTC));
    }

    @Transactional
    public Long addPlace(Long userId, Long tripId, AddTripPlaceCommand command) {
        Trip trip = findPlaceAddableTrip(userId, tripId, command.day());
        Long placeId = placeService.register(command.source(), command.sourceId());
        TripPlace tripPlace = new TripPlace(trip, placeId, userId, command.day(), command.memo());
        return tripPlaceRepository.save(tripPlace).getId();
    }

    // 거부될 요청이 장소를 저장하지 않게 먼저 확인하고, 이동·삭제와 교착하지 않게 여행부터 잠근다.
    private Trip findPlaceAddableTrip(Long userId, Long tripId, Integer day) {
        Trip trip = tripRepository.findAccessibleForUpdate(userId, tripId)
                .orElseThrow(() -> new BusinessException(TripErrorCode.TRIP_NOT_FOUND));
        trip.ensurePlaceAddable(day);
        return trip;
    }

    @Transactional
    public Long addCustomPlace(Long userId, Long tripId, AddTripCustomPlaceCommand command) {
        Trip trip = findPlaceAddableTrip(userId, tripId, command.day());
        Long placeId = placeService.registerCustom(command.name(),
                new Coordinate(command.latitude(), command.longitude()));
        TripPlace tripPlace = new TripPlace(trip, placeId, userId, command.day(), command.memo());
        return tripPlaceRepository.save(tripPlace).getId();
    }

    @Transactional
    public void movePlace(Long userId, Long tripPlaceId, Integer day, int order) {
        findItineraryForUpdate(userId, tripPlaceId).move(tripPlaceId, day, order);
    }

    @Transactional
    public void deletePlace(Long userId, Long tripPlaceId) {
        TripPlace tripPlace = findItineraryForUpdate(userId, tripPlaceId).find(tripPlaceId);
        tripPlaceRepository.delete(tripPlace);
    }

    // 여행을 먼저 잠가 이동과 삭제를 차례대로 처리하고, 기다리는 동안 바뀐 장소는 잠금 조회로 최신 값을 읽는다
    private Itinerary findItineraryForUpdate(Long userId, Long tripPlaceId) {
        Trip trip = tripRepository.findAccessibleByTripPlaceIdForUpdate(userId, tripPlaceId)
                .orElseThrow(() -> new BusinessException(TripErrorCode.TRIP_PLACE_NOT_FOUND));
        return new Itinerary(trip, tripPlaceRepository.findAllByTripIdForUpdate(trip.getId()));
    }

    public List<TripSummaryResult> findMine(Long userId) {
        return tripQueryRepository.findAllReadable(userId);
    }

    public TripSummaryResult find(Long userId, Long tripId) {
        return tripQueryRepository.findReadable(userId, tripId)
                .orElseThrow(() -> new BusinessException(TripErrorCode.TRIP_NOT_FOUND));
    }

    public List<TripPlaceResult> findPlaces(Long userId, Long tripId) {
        tripQueryRepository.findReadable(userId, tripId)
                .orElseThrow(() -> new BusinessException(TripErrorCode.TRIP_NOT_FOUND));
        return tripQueryRepository.findPlaces(tripId);
    }
}
