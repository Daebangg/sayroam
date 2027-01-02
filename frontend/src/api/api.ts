import {
    validateRecruitment,
    validateRecruitments,
    validateRecruitmentChat,
    validateRecruitmentApplication,
    validateRecruitmentApplications,
    validateRecruitmentProfiles,
    validateRecruitmentMembers,
    validateRecruitmentTrip,
} from "./recruitment/recruitmentResponse.ts";
import {
    validateAuthorization,
    validateProviders,
    validateSocialExchange,
} from "./auth/socialResponse.ts";
import { refreshAccessToken } from "./auth/refreshSession.ts";
import {
    validateChatMessage,
    validateChatMessages,
    validateChatMessageSummary,
    validateRoomMembers,
    validateRoomList,
} from "./chat/chatResponse.ts";
import { validateToken } from "./auth/tokenResponse.ts";
import type { AccessTokenSnapshot } from "./auth/tokenStore.ts";
import { apiRoutes } from "./generated/schema.ts";
import { createApiRouter } from "./router.ts";
import {
    validateNotificationList,
    validateNotificationSummary,
} from "./notifications/notificationResponse.ts";
import {
    validateAddedPlace,
    validateCreatedTrip,
    validateCurrentInvitation,
    validateIssuedInvitation,
    validateJoinedTrip,
    validatePlaceSearch,
    validateTrip,
    validateTripList,
    validateTripPlaces,
    validateUpdatedTrip,
} from "./trips/tripResponse.ts";
import { validateCurrentUser, validateLoginMethods } from "./users/userResponse.ts";
import {
    validateIssued,
    validateResetProof,
    validateSignup,
    validateSignupProof,
    validateAccountIssued,
    validateAccountProof,
} from "./auth/emailResponse.ts";

function recoverSession(revision: number): Promise<AccessTokenSnapshot> {
    return refreshAccessToken(() => api.call("refresh"), revision);
}

export const api = createApiRouter(apiRoutes, {
    recover: recoverSession,
    extensions: {
        // 공개 상세에서도 로그인한 회원의 참여 상태와 대화방을 받는다.
        getRecruitment: { optionalAuth: true, parseResponse: validateRecruitment },
        createRecruitment: { parseResponse: validateRecruitment },
        updateRecruitment: { parseResponse: validateRecruitment },
        listRecruitments: { parseResponse: validateRecruitments },
        listRecommendedRecruitments: { parseResponse: validateRecruitments },
        listMyRecruitments: { parseResponse: validateRecruitments },
        listJoinedRecruitments: { parseResponse: validateRecruitments },
        openRecruitmentChat: { parseResponse: validateRecruitmentChat },
        getRecruitmentChat: { parseResponse: validateRecruitmentChat },
        applyForRecruitment: { parseResponse: validateRecruitmentApplication },
        withdrawRecruitmentApplication: { parseResponse: validateRecruitmentApplication },
        respondToRecruitmentApplication: { parseResponse: validateRecruitmentApplication },
        getRecruitmentApplication: { parseResponse: validateRecruitmentApplication },
        listMyRecruitmentApplications: { parseResponse: validateRecruitmentApplications },
        listReceivedRecruitmentApplications: { parseResponse: validateRecruitmentApplications },
        listRecruitmentMemberProfiles: { parseResponse: validateRecruitmentProfiles },
        listRecruitmentMembers: { parseResponse: validateRecruitmentMembers },
        confirmRecruitment: { parseResponse: validateRecruitmentTrip },
        listMyNotifications: { parseResponse: validateNotificationList },
        getMyNotificationSummary: { parseResponse: validateNotificationSummary },
        listMyTrips: { parseResponse: validateTripList },
        createTrip: { parseResponse: validateCreatedTrip },
        getTrip: { parseResponse: validateTrip },
        updateTrip: { parseResponse: validateUpdatedTrip },
        listTripPlaces: { parseResponse: validateTripPlaces },
        addTripPlace: { parseResponse: validateAddedPlace },
        addTripCustomPlace: { parseResponse: validateAddedPlace },
        searchPlaces: { parseResponse: validatePlaceSearch },
        getTripInvitation: { parseResponse: validateCurrentInvitation },
        issueTripInvitation: { parseResponse: validateIssuedInvitation },
        joinTrip: { parseResponse: validateJoinedTrip },
        listMyRooms: { parseResponse: validateRoomList },
        findMembers: { parseResponse: validateRoomMembers },
        findAfter: { parseResponse: validateChatMessages },
        sendChatMessage: { parseResponse: validateChatMessage },
        getChatMessageSummary: { parseResponse: validateChatMessageSummary },
        listSocialProviders: { parseResponse: validateProviders },
        startSocialLogin: { cookieAction: "oauth", parseResponse: validateAuthorization },
        exchangeSocialLoginResult: {
            cookieAction: "social",
            parseResponse: validateSocialExchange,
        },
        completeSocialSignup: { cookieAction: "login", parseResponse: validateToken },
        login: { cookieAction: "login", parseResponse: validateToken },
        refresh: { cookieAction: "refresh", parseResponse: validateToken },
        logout: { cookieAction: "logout" },
        me: { parseResponse: validateCurrentUser },
        loginMethods: { parseResponse: validateLoginMethods },
        updateProfile: { parseResponse: validateCurrentUser },
        uploadProfileImage: { parseResponse: validateCurrentUser },
        request: { parseResponse: validateIssued },
        requestPasswordReset: { parseResponse: validateIssued },
        confirm: { parseResponse: validateSignupProof },
        confirmPasswordReset: { parseResponse: validateResetProof },
        signup: { parseResponse: validateSignup },
        resetPassword: { cookieAction: "logout" },
        request_1: { parseResponse: validateAccountIssued },
        confirm_1: { parseResponse: validateAccountProof },
        change: { cookieAction: "account" },
        delete: { cookieAction: "account" },
    },
});
