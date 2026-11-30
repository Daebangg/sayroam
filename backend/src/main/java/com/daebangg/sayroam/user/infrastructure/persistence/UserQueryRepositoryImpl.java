package com.daebangg.sayroam.user.infrastructure.persistence;

import com.daebangg.sayroam.user.application.dto.UserLoginMethodsResult;
import com.daebangg.sayroam.user.application.port.out.UserQueryRepository;
import com.daebangg.sayroam.user.domain.SocialProvider;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;

@Repository
@RequiredArgsConstructor
public class UserQueryRepositoryImpl implements UserQueryRepository {
    private final EntityManager entityManager;

    @Override
    public UserLoginMethodsResult findLoginMethods(long userId) {
        List<Tuple> rows = entityManager.createQuery("""
                select (c.id is not null) as hasPassword, s.provider as provider
                from User u left join u.credential c left join u.socialAccounts s
                where u.id = :userId
                order by s.provider
                """, Tuple.class).setParameter("userId", userId).getResultList();
        boolean hasPassword = rows.stream().anyMatch(row -> row.get("hasPassword", Boolean.class));
        List<SocialProvider> providers = rows.stream().map(row -> row.get("provider", SocialProvider.class))
                .filter(Objects::nonNull).toList();
        return new UserLoginMethodsResult(hasPassword, providers);
    }
}
