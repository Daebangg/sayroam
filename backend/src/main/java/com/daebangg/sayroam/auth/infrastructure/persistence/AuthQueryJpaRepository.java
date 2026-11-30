package com.daebangg.sayroam.auth.infrastructure.persistence;

import com.daebangg.sayroam.auth.application.dto.AccountCredentialsResult;
import com.daebangg.sayroam.auth.application.dto.SocialAccountResult;
import com.daebangg.sayroam.auth.application.dto.VerifiedAccountResult;
import com.daebangg.sayroam.auth.domain.AuthenticatedAccount;
import com.daebangg.sayroam.user.domain.SocialProvider;
import com.daebangg.sayroam.user.domain.User;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AuthQueryJpaRepository extends Repository<User, Long> {
    boolean existsByEmail(String email);

    @Query("""
            select new com.daebangg.sayroam.auth.application.dto.AccountCredentialsResult(
                u.id, c.passwordHash, u.authVersion)
            from UserCredential c join c.user u
            where u.email = :email and u.deletedAt is null and u.emailVerifiedAt is not null
            """)
    Optional<AccountCredentialsResult> findActiveCredentials(@Param("email") String email);

    @Query("""
            select new com.daebangg.sayroam.auth.domain.AuthenticatedAccount(
                u.id, u.email, u.nickname, u.profileImageUrl, u.role, u.authVersion)
            from User u where u.id = :userId and u.deletedAt is null
            """)
    Optional<AuthenticatedAccount> findActiveAccount(@Param("userId") long userId);

    @Query("""
            select new com.daebangg.sayroam.auth.application.dto.VerifiedAccountResult(
                u.email, u.authVersion)
            from User u where u.id = :userId and u.deletedAt is null
                and u.emailVerifiedAt is not null and u.email is not null
            """)
    Optional<VerifiedAccountResult> findActiveVerifiedAccount(@Param("userId") long userId);

    @Query("""
            select new com.daebangg.sayroam.auth.application.dto.SocialAccountResult(u.id, u.authVersion)
            from UserSocialAccount s join s.user u
            where s.provider = :provider and s.providerUserId = :subject
                and u.deletedAt is null and u.emailVerifiedAt is not null
            """)
    Optional<SocialAccountResult> findActiveSocialAccount(@Param("provider") SocialProvider provider,
                                                         @Param("subject") String providerUserId);

    @Query("""
            select new com.daebangg.sayroam.auth.application.dto.SocialAccountResult(u.id, u.authVersion)
            from User u where u.email = :email and u.deletedAt is null and u.emailVerifiedAt is not null
            """)
    Optional<SocialAccountResult> findActiveSocialAccountByEmail(@Param("email") String email);
}
