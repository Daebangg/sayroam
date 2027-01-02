package com.daebangg.sayroam.recruitment.application.listener;

import com.daebangg.sayroam.recruitment.application.service.RecruitmentApplicationService;
import com.daebangg.sayroam.recruitment.domain.event.RecruitmentConfirmed;
import com.daebangg.sayroam.recruitment.domain.event.RecruitmentDeleted;
import com.daebangg.sayroam.recruitment.domain.event.RecruitmentPlanChanged;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.recruitment.enabled", havingValue = "true")
@RequiredArgsConstructor
public class RecruitmentApplicationListener {
    private final RecruitmentApplicationService recruitmentApplicationService;

    @EventListener
    public void onPlanChanged(RecruitmentPlanChanged event) {
        recruitmentApplicationService.cancelForPlanChange(event.recruitmentId(), event.title());
    }

    @EventListener
    public void onConfirmed(RecruitmentConfirmed event) {
        recruitmentApplicationService.closePending(event.recruitmentId());
    }

    @EventListener
    public void onDeleted(RecruitmentDeleted event) {
        recruitmentApplicationService.closePending(event.recruitmentId());
    }
}
