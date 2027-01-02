import { PreviousPage } from "@/components/layout/PreviousPage";
import { mockupUrl } from "@/routing/mockups";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useLocation, useNavigate, useOutletContext, useSearchParams } from "react-router";
import { Avatar, Badge, Button, ButtonLink, Card, Icon } from "@/components/ui";
import { RecruitmentMemberMenu } from "@/components/features/recruitment/RecruitmentMemberMenu";
import { RecruitmentMenu } from "@/components/features/recruitment/RecruitmentMenu";
import {
    ConfirmAction,
    ConfirmActionDialog,
} from "@/components/features/recruitment/ConfirmAction";

import type { Detail, Post, Profile } from "@/hooks/recruitment.types";
import {
    recruitmentRoom,
    useReceivedApplications,
    usePeople,
    usePost,
    useRecruitmentActions,
    useStyle,
} from "@/hooks/api/recruitment/useRecruitment";
import { formatDateRange } from "@/i18n/locale";
import { useRecruitmentLinks } from "./useRecruitmentLinks";
import type { PageContext } from "@/routing/context";
import { RecruitmentEditor } from "./RecruitmentEditor";
import { RecruitmentCover } from "./RecruitmentCover";
import { ActionHint, ProfileDetails, ApplicationButton, QueryState } from "./shared";
import { useAgeCondition } from "./useAgeCondition";
import { RecruitmentStyleDetails } from "@/components/features/matching/RecruitmentStyleDetails";
import { compareTravelStyles } from "@/data/profileStyle";
import { pagePaths } from "@/routing/paths";

function genderIcon(gender: Post["preferredGender"]) {
    if (gender === "MALE") return "gender-male";
    if (gender === "FEMALE") return "gender-female";
    return "gender-unset";
}

function Person({ person }: { person: Profile }) {
    return (
        <span className="recruit-row">
            <Avatar src={person.profileImageUrl} size="small" />
            <span className="recruit-person">
                {person.nickname}
                <ProfileDetails profile={person} />
            </span>
        </span>
    );
}

function ReceivedApplications({ id }: { id: number }) {
    const { t } = useTranslation();
    const links = useRecruitmentLinks();
    const result = useReceivedApplications(id);
    const requests = result.data?.filter((item) => item.status === "PENDING");
    if (requests?.length === 0) return null;
    return (
        <section className="recruit-received">
            <h2>{t("recruit.receivedApplications")}</h2>
            {!requests ? (
                <QueryState {...result} />
            ) : (
                <ul className="recruit-member-list">
                    {requests.map(({ applicationId, applicant, roomId }) => (
                        <li key={applicationId} className="recruit-head">
                            <Person person={applicant} />
                            <Button
                                variant="brand"
                                onClick={() => links.open(recruitmentRoom(roomId, applicant))}
                            >
                                {t("recruit.reviewApplication")}
                            </Button>
                        </li>
                    ))}
                </ul>
            )}
        </section>
    );
}

export function RecruitmentDetail({ id, list, edit }: { id: number; list: string; edit: boolean }) {
    const links = useRecruitmentLinks();
    const result = usePost(id);
    if (!result.data) return <QueryState {...result} />;
    const detail = result.data;
    if (
        edit &&
        detail.participation === "HOST" &&
        ["OPEN", "CLOSED"].includes(detail.recruitment.status)
    ) {
        return <RecruitmentEditor detail={detail} back={links.link("post", id)} />;
    }
    return <Content detail={detail} list={list} />;
}
function Content({ detail, list }: { detail: Detail; list: string }) {
    const { t, i18n } = useTranslation();
    const { onOpenAuth, onSuccess, member: viewer } = useOutletContext<PageContext>();
    const links = useRecruitmentLinks();
    const navigate = useNavigate();
    const [params] = useSearchParams();
    const location = useLocation();
    const { recruitment: post, participation, chatAccess } = detail;
    const id = post.recruitmentId;
    const ageCondition = useAgeCondition(post.preferredMinAge, post.preferredMaxAge);
    const anyAge = post.preferredMinAge === null && post.preferredMaxAge === null;
    const host = participation === "HOST";
    const member = participation === "MEMBER";
    const mutable = post.status === "OPEN" || post.status === "CLOSED";
    const allowed = chatAccess === "CAN_OPEN" || chatAccess === "EXISTING_ROOM";
    const issue =
        !host && !member && post.status === "OPEN" && participation !== "REMOVED"
            ? links.preview?.recruitment.issue(post)
            : null;
    const profile = useStyle(!!viewer || !!links.preview);
    const match = compareTravelStyles(profile.data, post.travelStyle);
    const people = usePeople(id, participation, post.host.userId);
    const actions = useRecruitmentActions();
    const blockedReason =
        participation === "REMOVED"
            ? "REMOVED"
            : chatAccess === "AGE_MISMATCH" || chatAccess === "GENDER_MISMATCH"
              ? "conditionMismatch"
              : "unavailable";
    function applicationHint() {
        if (participation === "PENDING") return t("recruit.alreadyApplied");
        if (chatAccess === "LOGIN_REQUIRED") return t("recruit.loginToApply");
        if (post.status !== "OPEN") return t(`recruit.status.${post.status}`);
        if (issue) return t(`recruit.eligibility.${issue}`);
        if (!allowed)
            return t(
                blockedReason === "unavailable"
                    ? "recruit.cannotApply"
                    : `recruit.${blockedReason}`,
            );
        return actions.busy ? t("recruit.processing") : null;
    }
    const chatButton = (
        <Button
            variant="brand"
            disabled={!allowed || actions.busy}
            onClick={() => void actions.open(id, (room) => links.open(room))}
        >
            <Icon name="conversation" />
            {t("recruit.chat")}
        </Button>
    );
    const memberList = (
        <>
            <h2>{t("recruit.members")}</h2>
            {!people.data ? (
                <QueryState {...people} />
            ) : people.data.length === 0 ? (
                <small>{t("recruit.noMembers")}</small>
            ) : (
                <ul className="recruit-member-list">
                    {people.data.map(({ member: person, roomId }) => (
                        <li key={person.userId} className="recruit-head">
                            <Person person={person} />
                            {host && (
                                <RecruitmentMemberMenu
                                    nickname={person.nickname}
                                    busy={actions.busy}
                                    onChat={
                                        roomId
                                            ? () => links.open(recruitmentRoom(roomId, person))
                                            : null
                                    }
                                    onRemove={
                                        mutable
                                            ? () => void actions.remove(id, person.userId)
                                            : null
                                    }
                                />
                            )}
                        </li>
                    ))}
                </ul>
            )}
        </>
    );
    const [deleting, setDeleting] = useState(false);
    const canDelete =
        host &&
        post.status !== "CONFIRMED" &&
        (post.memberCount === 1 || post.status === "EXPIRED");
    const editParams = new URLSearchParams(params);
    editParams.set("post", String(id));
    editParams.set("edit", "1");
    editParams.delete("application");
    const days = 1 + (Date.parse(post.endDate) - Date.parse(post.startDate)) / 86400000;
    return (
        <article className="recruit-article">
            {deleting && canDelete && (
                <ConfirmActionDialog
                    action="delete"
                    subject={post.title}
                    disabled={actions.busy}
                    onClose={() => setDeleting(false)}
                    onConfirm={() =>
                        void actions.deletePost(id, () => {
                            onSuccess(t("recruit.postDeleted"));
                            if (location.state?.fromRecruitmentList) void navigate(-1);
                            else void navigate(list, { replace: true });
                        })
                    }
                />
            )}
            <RecruitmentCover
                destination={post.destinationName}
                thumbnail={links.preview?.recruitment.thumbnail(id)}
            />
            <div className="recruit-story">
                <PreviousPage className="recruit-previous" fallback={list} />
                <header className="recruit-intro">
                    <div className="recruit-row">
                        <h1>{post.title}</h1>
                        {post.status !== "OPEN" && (
                            <Badge
                                tone={post.status === "CONFIRMED" ? "brand" : "neutral"}
                                label={t(`recruit.status.${post.status}`)}
                            />
                        )}
                        {host && post.status !== "CONFIRMED" && (
                            <RecruitmentMenu
                                items={[
                                    {
                                        icon: "trash",
                                        label: t("recruit.deleteAction"),
                                        danger: true,
                                        disabled: actions.busy,
                                        hint: canDelete ? "" : t("recruit.deleteLocked"),
                                        onSelect: () => setDeleting(true),
                                    },
                                    {
                                        icon: "edit",
                                        label: t("recruit.editAction"),
                                        disabled: !mutable || actions.busy,
                                        onSelect: () =>
                                            void navigate("?" + editParams.toString(), {
                                                state: { openedRecruitmentEditor: true },
                                            }),
                                    },
                                ]}
                            />
                        )}
                    </div>
                    <p className="recruit-description">{detail.description}</p>
                </header>
                <aside className="recruit-sidebar">
                    <section className="recruit-host" aria-label={t("recruit.hostInfo")}>
                        <Avatar src={post.host.profileImageUrl} size="large" />
                        <div>
                            <div className="recruit-row">
                                <strong>{post.host.nickname}</strong>
                                <small>{t("matchingFlow.organizer")}</small>
                            </div>
                            <ProfileDetails profile={post.host} />
                        </div>
                    </section>
                    <Card className="recruit-summary" aria-label={t("recruit.info")}>
                        <h2>{t("recruit.info")}</h2>
                        <dl>
                            <div>
                                <dt>
                                    <Icon name="pin" />
                                    {t("recruit.destination")}
                                </dt>
                                <dd>{post.destinationName}</dd>
                            </div>
                            <div>
                                <dt>
                                    <Icon name="calendar" />
                                    {t("recruit.schedule")}
                                </dt>
                                <dd>
                                    {formatDateRange(
                                        i18n.resolvedLanguage ?? "ko",
                                        post.startDate,
                                        post.endDate,
                                    )}
                                    <Badge
                                        tone="brand"
                                        label={t("recruit.days", { count: days })}
                                    />
                                </dd>
                            </div>
                            <div>
                                <dt>
                                    <Icon name="journey-people" />
                                    {t("recruit.participants")}
                                </dt>
                                <dd>
                                    {t("recruit.count", {
                                        count: post.memberCount,
                                        total: post.capacity,
                                    })}
                                </dd>
                            </div>
                        </dl>
                        <div
                            className="recruit-actions"
                            role="group"
                            aria-label={t(
                                host
                                    ? "recruit.manage"
                                    : member
                                      ? "recruit.member"
                                      : "recruit.contact",
                            )}
                        >
                            {detail.tripId && (
                                <ButtonLink to={links.trip(detail.tripId)}>
                                    {t("recruit.trip")}
                                </ButtonLink>
                            )}
                            {host ? (
                                mutable && (
                                    <ActionHint
                                        message={
                                            post.memberCount < 2 ? t("recruit.requireMember") : null
                                        }
                                    >
                                        <ConfirmAction
                                            action="confirm"
                                            disabled={actions.busy || post.memberCount < 2}
                                            subject={post.title}
                                            onConfirm={() =>
                                                void actions.confirm(
                                                    id,
                                                    (trip) => void navigate(links.trip(trip)),
                                                )
                                            }
                                        />
                                    </ActionHint>
                                )
                            ) : (
                                <>
                                    {chatAccess === "LOGIN_REQUIRED" ? (
                                        <Button variant="brand" onClick={onOpenAuth}>
                                            {t("recruit.loginChat")}
                                        </Button>
                                    ) : (
                                        <ActionHint
                                            message={
                                                allowed
                                                    ? null
                                                    : issue
                                                      ? t(`recruit.eligibility.${issue}`)
                                                      : t(`recruit.${blockedReason}`)
                                            }
                                        >
                                            {chatButton}
                                        </ActionHint>
                                    )}
                                    {!member && (
                                        <ApplicationButton
                                            variant="primary"
                                            reason={applicationHint()}
                                            onClick={() =>
                                                void actions.apply(id, (roomId) =>
                                                    links.open(recruitmentRoom(roomId, post.host)),
                                                )
                                            }
                                        >
                                            <Icon name="journey-people" />
                                            {t("recruit.applyFromPost")}
                                        </ApplicationButton>
                                    )}
                                    {member && mutable && (
                                        <ConfirmAction
                                            action="leave"
                                            subject={post.title}
                                            disabled={actions.busy}
                                            onConfirm={() => void actions.leavePost(id)}
                                        />
                                    )}
                                </>
                            )}
                            {issue && (
                                <p role="status">
                                    {t(`recruit.eligibility.${issue}`)}{" "}
                                    {chatAccess === "EXISTING_ROOM" &&
                                        t("recruit.eligibility.existing")}
                                </p>
                            )}
                            {issue?.startsWith("missing") && (
                                <ButtonLink
                                    variant="plain"
                                    to={mockupUrl("profile-setup") + "&returnPost=" + id}
                                >
                                    {t("recruit.eligibility.complete")}
                                </ButtonLink>
                            )}
                            {actions.error && <p role="alert">{t(`recruit.${actions.error}`)}</p>}
                        </div>
                    </Card>
                    {(host || member) && (
                        <Card className="recruit-members" aria-label={t("recruit.members")}>
                            {memberList}
                        </Card>
                    )}
                </aside>
                <div className="recruit-content">
                    <section className="recruit-conditions">
                        <div className="recruit-row recruit-audience">
                            <h2>{t("recruit.conditions")}</h2>
                            <div
                                className="recruit-row"
                                role="group"
                                aria-label={t("recruit.audience")}
                            >
                                <Badge
                                    icon={genderIcon(post.preferredGender)}
                                    tone={post.preferredGender ? "brand" : "neutral"}
                                    label={t(`recruit.gender.${post.preferredGender ?? "all"}`)}
                                />
                                <Badge
                                    icon="journey-age"
                                    tone={anyAge ? "neutral" : "brand"}
                                    label={ageCondition}
                                />
                            </div>
                        </div>
                        <RecruitmentStyleDetails travelStyle={post.travelStyle} match={match} />
                        {profile.error ? (
                            <Button variant="plain" onClick={profile.retry}>
                                {t("recruit.retryStyle")}
                            </Button>
                        ) : profile.data && !match && !links.preview ? (
                            <ButtonLink variant="plain" to={pagePaths.profile}>
                                {t("recruit.setupStyle")}
                            </ButtonLink>
                        ) : null}
                    </section>
                    {host && <ReceivedApplications id={id} />}
                </div>
            </div>
        </article>
    );
}
