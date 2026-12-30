package com.daebangg.sayroam.recruitment.infrastructure.persistence;

import com.daebangg.sayroam.recruitment.domain.RecruitmentChat;
import com.daebangg.sayroam.recruitment.domain.RecruitmentChatRepository;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecruitmentChatJpaRepository extends RecruitmentChatRepository, JpaRepository<RecruitmentChat, Long> {
}
