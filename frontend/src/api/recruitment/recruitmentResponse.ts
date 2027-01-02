import { ApiError } from "../apiError.ts";
import type { components } from "../generated/schema.ts";

type Schemas = components["schemas"];
type Detail = Schemas["RecruitmentDetailResponse"];
type Chat = Schemas["RecruitmentChatResponse"];
type Application = Schemas["RecruitmentApplicationResponse"];
type Profile = Schemas["RecruitmentProfileResponse"];
type Summary = Schemas["RecruitmentSummaryResponse"];

function record(value: unknown): value is Record<string, unknown> {
    return typeof value === "object" && value !== null && !Array.isArray(value);
}
function integer(value: unknown, min = 1): value is number {
    return typeof value === "number" && Number.isSafeInteger(value) && value >= min;
}
function optionalId(value: unknown) {
    return value === null || integer(value);
}
function profile(value: unknown): value is Profile {
    return (
        record(value) &&
        integer(value.userId) &&
        typeof value.nickname === "string" &&
        (value.ageDecade === null || (integer(value.ageDecade, 0) && value.ageDecade % 10 === 0)) &&
        (value.gender === null || value.gender === "MALE" || value.gender === "FEMALE") &&
        (value.profileImageUrl === null || typeof value.profileImageUrl === "string")
    );
}
function styles(value: unknown) {
    return (
        record(value) &&
        ["planning", "daily-pace", "time-together", "spending"].every((key) => {
            const score = value[key];
            return integer(score) && score <= 5;
        })
    );
}
function summary(value: unknown): value is Summary {
    return (
        record(value) &&
        integer(value.recruitmentId) &&
        typeof value.title === "string" &&
        typeof value.descriptionPreview === "string" &&
        integer(value.destinationId) &&
        typeof value.destinationName === "string" &&
        typeof value.startDate === "string" &&
        typeof value.endDate === "string" &&
        value.startDate <= value.endDate &&
        integer(value.capacity, 2) &&
        integer(value.memberCount) &&
        value.memberCount <= value.capacity &&
        (value.preferredGender === null ||
            value.preferredGender === "MALE" ||
            value.preferredGender === "FEMALE") &&
        (value.preferredMinAge === null || integer(value.preferredMinAge, 0)) &&
        (value.preferredMaxAge === null || integer(value.preferredMaxAge, 0)) &&
        styles(value.travelStyle) &&
        profile(value.host) &&
        typeof value.status === "string" &&
        ["OPEN", "CLOSED", "CONFIRMED", "EXPIRED"].includes(value.status)
    );
}
function participation(value: unknown) {
    return (
        typeof value === "string" &&
        ["NONE", "HOST", "PENDING", "MEMBER", "REMOVED"].includes(value)
    );
}
function detail(value: unknown): value is Detail {
    return (
        record(value) &&
        summary(value.recruitment) &&
        typeof value.description === "string" &&
        participation(value.participation) &&
        typeof value.chatAccess === "string" &&
        [
            "CAN_OPEN",
            "EXISTING_ROOM",
            "LOGIN_REQUIRED",
            "OWN_POST",
            "AGE_MISMATCH",
            "GENDER_MISMATCH",
            "UNAVAILABLE",
        ].includes(value.chatAccess) &&
        optionalId(value.roomId) &&
        optionalId(value.tripId)
    );
}
function application(value: unknown): value is Application {
    return (
        record(value) &&
        integer(value.applicationId) &&
        optionalId(value.messageId) &&
        optionalId(value.outcomeMessageId) &&
        (value.outcomeMessageId === null || value.outcomeMessageId !== value.messageId) &&
        integer(value.recruitmentId) &&
        integer(value.roomId) &&
        profile(value.applicant) &&
        typeof value.status === "string" &&
        [
            "PENDING",
            "WITHDRAWN",
            "ACCEPTED",
            "REJECTED",
            "CONDITIONS_CHANGED",
            "CLOSED",
            "EXPIRED",
        ].includes(value.status)
    );
}
function chat(value: unknown): value is Chat {
    return (
        record(value) &&
        integer(value.roomId) &&
        summary(value.recruitment) &&
        profile(value.guest) &&
        typeof value.viewerIsHost === "boolean" &&
        participation(value.participation) &&
        (value.application === null ||
            (application(value.application) &&
                value.application.roomId === value.roomId &&
                value.application.recruitmentId === value.recruitment.recruitmentId &&
                value.application.applicant.userId === value.guest.userId))
    );
}
function validate<T>(guard: (value: unknown) => value is T) {
    return (value: unknown, status: number): T => {
        if (!guard(value)) throw new ApiError("invalid-response", { status });
        return value;
    };
}
export const validateRecruitment = validate(detail);
export const validateRecruitmentChat = validate(chat);
export const validateRecruitmentApplication = validate(application);
export const validateRecruitmentApplications = validate(
    (value): value is Application[] => Array.isArray(value) && value.every(application),
);
export const validateRecruitmentProfiles = validate(
    (value): value is Profile[] => Array.isArray(value) && value.every(profile),
);
export const validateRecruitments = validate(
    (value): value is Schemas["RecruitmentListResponse"] =>
        record(value) &&
        typeof value.hasNext === "boolean" &&
        Array.isArray(value.recruitments) &&
        value.recruitments.every(summary),
);
export const validateRecruitmentMembers = validate(
    (value): value is Schemas["RecruitmentMemberListResponse"] =>
        record(value) &&
        Array.isArray(value.members) &&
        value.members.every(
            (item) => record(item) && profile(item.member) && optionalId(item.roomId),
        ),
);
export const validateRecruitmentTrip = validate(
    (value): value is Schemas["ConfirmRecruitmentResponse"] =>
        record(value) && integer(value.tripId),
);
