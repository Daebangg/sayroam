package com.daebangg.sayroam.travelstyle.application.service;

import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import com.daebangg.sayroam.travelstyle.application.dto.TravelStyleItemResult;
import com.daebangg.sayroam.travelstyle.application.dto.UpdateTravelStyleCommand;
import com.daebangg.sayroam.travelstyle.domain.TravelStyleItem;
import com.daebangg.sayroam.travelstyle.domain.TravelStyleItemRepository;
import com.daebangg.sayroam.travelstyle.domain.UserTravelStyle;
import com.daebangg.sayroam.travelstyle.domain.UserTravelStyleRepository;
import com.daebangg.sayroam.user.application.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TravelStyleService {
    private final UserService userService;
    private final TravelStyleItemRepository travelStyleItemRepository;
    private final UserTravelStyleRepository userTravelStyleRepository;

    @Transactional(readOnly = true)
    public List<TravelStyleItemResult> findMine(long userId, long authVersion) {
        userService.ensureCurrentUser(userId, authVersion);
        return toResults(travelStyleItemRepository.findAllByActiveTrueOrderBySortOrderAscIdAsc(), findAnswers(userId));
    }

    @Transactional
    public List<TravelStyleItemResult> updateMine(long userId, long authVersion, UpdateTravelStyleCommand command) {
        // 최초 저장·수정과 회원 탈퇴가 같은 회원 행을 잠가 순서대로 처리된다.
        userService.lockCurrentUser(userId, authVersion);
        if (command.answers().size() != TravelStyleItem.MATCHING_CODES.size()) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        List<TravelStyleItem> activeItems = travelStyleItemRepository.findAllByActiveTrueOrderBySortOrderAscIdAsc();
        Map<String, TravelStyleItem> itemsByCode = activeItems.stream()
                .collect(Collectors.toMap(TravelStyleItem::getCode, Function.identity()));
        Map<Long, UserTravelStyle> answersByItemId = findAnswers(userId);
        Set<String> updatedCodes = new HashSet<>();

        for (UpdateTravelStyleCommand.Answer update : command.answers()) {
            TravelStyleItem item = itemsByCode.get(update.code());
            if (item == null || !TravelStyleItem.MATCHING_CODES.contains(update.code()) || !updatedCodes.add(update.code())) {
                throw new BusinessException(CommonErrorCode.INVALID_INPUT);
            }
            applyAnswer(userId, item, update, answersByItemId);
        }
        return toResults(activeItems, answersByItemId);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void deleteForUser(long userId) {
        userTravelStyleRepository.deleteByUserId(userId);
    }

    private void applyAnswer(long userId, TravelStyleItem item, UpdateTravelStyleCommand.Answer update,
                             Map<Long, UserTravelStyle> answersByItemId) {
        Long itemId = item.getId();
        UserTravelStyle existing = answersByItemId.get(itemId);
        int score = update.score();
        if (existing == null) {
            answersByItemId.put(itemId, userTravelStyleRepository.save(new UserTravelStyle(userId, item, score)));
        } else {
            existing.changeScore(score);
        }
    }

    private Map<Long, UserTravelStyle> findAnswers(long userId) {
        return userTravelStyleRepository.findByUserId(userId).stream()
                .collect(Collectors.toMap(UserTravelStyle::getItemId, Function.identity()));
    }

    private static List<TravelStyleItemResult> toResults(List<TravelStyleItem> activeItems,
                                                        Map<Long, UserTravelStyle> answersByItemId) {
        return activeItems.stream()
                .map(item -> TravelStyleItemResult.from(item, answersByItemId.get(item.getId())))
                .toList();
    }
}
