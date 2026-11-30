package com.daebangg.sayroam.user.application.service;

import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import com.daebangg.sayroam.user.application.dto.LinkSocialAccountCommand;
import com.daebangg.sayroam.user.application.dto.RegisterSocialUserCommand;
import com.daebangg.sayroam.user.application.dto.UpdateUserProfileCommand;
import com.daebangg.sayroam.user.application.dto.UserAccountResult;
import com.daebangg.sayroam.user.application.dto.UserLoginMethodsResult;
import com.daebangg.sayroam.user.application.dto.UserProfileResult;
import com.daebangg.sayroam.user.application.port.out.UserQueryRepository;
import com.daebangg.sayroam.user.domain.User;
import com.daebangg.sayroam.user.domain.UserProfileImage;
import com.daebangg.sayroam.user.domain.UserRepository;
import com.daebangg.sayroam.user.domain.error.UserErrorCode;
import com.daebangg.sayroam.user.domain.event.LoginsInvalidated;
import com.daebangg.sayroam.user.domain.event.UserProfileChanged;
import com.daebangg.sayroam.user.domain.event.UserWithdrawn;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/** 회원 ID와 인증 버전은 요청 본문이 아닌 인증 결과에서 전달한다. */
@Service
@RequiredArgsConstructor
public class UserService {
    private static final int MAX_IMAGE_BYTES = UserProfileImage.MAX_CONTENT_BYTES;
    private static final int PROFILE_IMAGE_SIZE = 512;
    private static final Set<String> IMAGE_FORMATS = Set.of("jpeg", "jpg", "png");

    private final UserRepository userRepository;
    private final UserQueryRepository userQueryRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(propagation = Propagation.MANDATORY)
    public UserAccountResult registerEmailAccount(String email, String nickname, String passwordHash, LocalDateTime verifiedAt) {
        User user = saveNewAccount(User.verifiedEmailMember(email, nickname, verifiedAt, passwordHash));
        return new UserAccountResult(user.getId(), user.getAuthVersion());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public UserAccountResult registerSocialAccount(RegisterSocialUserCommand command) {
        User user = User.verifiedSocialMember(command.email(), command.nickname(), command.profileImageUrl(), command.verifiedAt());
        user.linkSocialAccount(command.provider(), command.providerUserId(), command.providerEmail());
        User saved = saveNewAccount(user);
        return new UserAccountResult(saved.getId(), saved.getAuthVersion());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public UserAccountResult linkSocialAccount(long userId, long expectedAuthVersion, LinkSocialAccountCommand command) {
        User user = findAccountForUpdate(userId);
        user.linkVerifiedSocialAccount(expectedAuthVersion, command.verifiedEmail(), command.provider(),
                command.providerUserId(), command.providerEmail());
        try {
            userRepository.flushSocialAccount();
        } catch (UserRepository.DuplicateSocialAccount exception) {
            throw new BusinessException(UserErrorCode.USER_SOCIAL_ACCOUNT_CONFLICT, exception);
        }
        return new UserAccountResult(user.getId(), user.getAuthVersion());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void changePassword(long userId, String verifiedEmail, long expectedAuthVersion, String passwordHash) {
        User user = findAccountForUpdate(userId);
        user.changePassword(verifiedEmail, expectedAuthVersion, passwordHash, LocalDateTime.now(ZoneOffset.UTC));
        publishInvalidation(userId);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void lockAccountForChange(long userId, String verifiedEmail, long expectedAuthVersion) {
        findAccountForUpdate(userId).requireAccountChange(verifiedEmail, expectedAuthVersion);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void withdrawAccount(long userId, String verifiedEmail, long expectedAuthVersion) {
        User user = findAccountForUpdate(userId);
        user.withdraw(verifiedEmail, expectedAuthVersion, LocalDateTime.now(ZoneOffset.UTC));
        publishInvalidation(userId);
        eventPublisher.publishEvent(new UserWithdrawn(userId));
    }

    @Transactional(readOnly = true)
    public void ensureCurrentUser(long userId, long expectedAuthVersion) {
        requireCurrentUser(userRepository.findByIdAndDeletedAtIsNull(userId), expectedAuthVersion);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void lockCurrentUser(long userId, long expectedAuthVersion) {
        requireCurrentUser(userRepository.findForUpdateByIdAndDeletedAtIsNull(userId), expectedAuthVersion);
    }

    /** 호출한 변경 작업의 트랜잭션 안에서 회원을 ID 순으로 잠근다. 탈퇴한 회원은 반환하지 않는다. */
    @Transactional(propagation = Propagation.MANDATORY)
    public Set<Long> lockActiveUsers(Collection<Long> userIds) {
        Set<Long> activeUserIds = new LinkedHashSet<>();
        userIds.stream().distinct().sorted().forEach(userId ->
                userRepository.findForUpdateByIdAndDeletedAtIsNull(userId)
                        .ifPresent(user -> activeUserIds.add(user.getId())));
        return Set.copyOf(activeUserIds);
    }

    @Transactional(readOnly = true)
    public UserLoginMethodsResult getLoginMethods(long userId, long expectedAuthVersion) {
        User user = requireCurrentUser(userRepository.findByIdAndDeletedAtIsNull(userId), expectedAuthVersion);
        return userQueryRepository.findLoginMethods(user.getId());
    }

    @Transactional(readOnly = true)
    public UserProfileResult getCurrentUser(long userId, long expectedAuthVersion) {
        User user = requireCurrentUser(userRepository.findByIdAndDeletedAtIsNull(userId),
                expectedAuthVersion);
        return UserProfileResult.from(user);
    }

    @Transactional
    public UserProfileResult updateProfile(long userId, long expectedAuthVersion,
                                          UpdateUserProfileCommand command) {
        Objects.requireNonNull(command, "command");
        User user = requireCurrentUser(userRepository.findForUpdateByIdAndDeletedAtIsNull(userId),
                expectedAuthVersion);

        if (command.profileSetupSeen()) {
            user.markProfileSetupSeen();
        }
        if (command.nickname().present()) {
            user.changeNickname(command.nickname().value());
        }
        if (command.profileImageUrl().present()) {
            user.changeProfileImageUrl(command.profileImageUrl().value());
        }
        if (command.gender().present()) {
            user.changeGender(command.gender().value());
        }
        if (command.birthYear().present()) {
            user.changeBirthYear(command.birthYear().value(), LocalDate.now());
        }
        if (command.birthDate().present()) {
            user.changeBirthDate(command.birthDate().value(), LocalDate.now());
        }

        if (command.nickname().present() || command.profileImageUrl().present()) {
            eventPublisher.publishEvent(new UserProfileChanged(userId));
        }
        return UserProfileResult.from(user);
    }

    @Transactional(readOnly = true)
    public Optional<byte[]> getProfileImage(String imageId) {
        return userRepository.findActiveProfileImageContent(imageId);
    }

    @Transactional
    public UserProfileResult uploadProfileImage(long userId, long expectedAuthVersion, String dataUrl) {
        byte[] content = processProfileImage(dataUrl);
        User user = requireCurrentUser(userRepository.findForUpdateByIdAndDeletedAtIsNull(userId), expectedAuthVersion);
        user.uploadProfileImage(content);
        eventPublisher.publishEvent(new UserProfileChanged(userId));
        return UserProfileResult.from(user);
    }

    /** JPEG·PNG의 실제 형식을 검사하고 메타데이터 없이 정사각형 JPEG로 변환한다. */
    private static byte[] processProfileImage(String dataUrl) {
        if (dataUrl == null || dataUrl.length() > 2_800_000
                || !(dataUrl.startsWith("data:image/jpeg;base64,") || dataUrl.startsWith("data:image/png;base64,"))) {
            throw invalidImage();
        }
        try {
            byte[] bytes = Base64.getDecoder().decode(dataUrl.substring(dataUrl.indexOf(',') + 1));
            if (bytes.length == 0 || bytes.length > MAX_IMAGE_BYTES) throw invalidImage();
            try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
                Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
                if (!readers.hasNext()) throw invalidImage();
                ImageReader reader = readers.next();
                try {
                    reader.setInput(input, true, true);
                    int width = reader.getWidth(0);
                    int height = reader.getHeight(0);
                    if (!IMAGE_FORMATS.contains(reader.getFormatName().toLowerCase(Locale.ROOT))
                            || width < 1 || height < 1 || width > 4096 || height > 4096) throw invalidImage();
                    BufferedImage original = reader.read(0);
                    BufferedImage resized = new BufferedImage(PROFILE_IMAGE_SIZE, PROFILE_IMAGE_SIZE, BufferedImage.TYPE_INT_RGB);
                    Graphics2D graphics = resized.createGraphics();
                    try {
                        graphics.setColor(Color.WHITE);
                        graphics.fillRect(0, 0, PROFILE_IMAGE_SIZE, PROFILE_IMAGE_SIZE);
                        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                        int side = Math.min(width, height);
                        int x = (width - side) / 2;
                        int y = (height - side) / 2;
                        graphics.drawImage(original, 0, 0, PROFILE_IMAGE_SIZE, PROFILE_IMAGE_SIZE, x, y, x + side, y + side, null);
                    } finally {
                        graphics.dispose();
                    }
                    ByteArrayOutputStream output = new ByteArrayOutputStream();
                    if (!ImageIO.write(resized, "jpeg", output)) throw invalidImage();
                    return output.toByteArray();
                } finally {
                    reader.dispose();
                }
            }
        } catch (IOException | IllegalArgumentException exception) {
            throw new BusinessException(UserErrorCode.USER_PROFILE_IMAGE_INVALID, exception);
        }
    }

    private static BusinessException invalidImage() {
        return new BusinessException(UserErrorCode.USER_PROFILE_IMAGE_INVALID);
    }

    private static User requireCurrentUser(Optional<User> result, long expectedAuthVersion) {
        User user = result.orElseThrow(() -> new BusinessException(CommonErrorCode.UNAUTHENTICATED));
        if (!user.isActiveWithAuthVersion(expectedAuthVersion)) {
            throw new BusinessException(CommonErrorCode.UNAUTHENTICATED);
        }
        return user;
    }

    private User saveNewAccount(User user) {
        try {
            return userRepository.saveNewAccount(user);
        } catch (UserRepository.DuplicateEmail exception) {
            throw new BusinessException(UserErrorCode.USER_EMAIL_ALREADY_REGISTERED, exception);
        } catch (UserRepository.DuplicateSocialAccount exception) {
            throw new BusinessException(UserErrorCode.USER_SOCIAL_ACCOUNT_CONFLICT, exception);
        }
    }

    private void publishInvalidation(long userId) {
        userRepository.flush();
        eventPublisher.publishEvent(new LoginsInvalidated(userId));
    }

    private User findAccountForUpdate(long userId) {
        return userRepository.findForUpdateByIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new BusinessException(UserErrorCode.USER_ACCOUNT_NOT_FOUND));
    }
}
