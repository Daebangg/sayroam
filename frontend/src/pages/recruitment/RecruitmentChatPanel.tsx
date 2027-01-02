import { useState, type ComponentProps, type ReactNode } from "react";
import { useTranslation } from "react-i18next";
import { useLocation, useNavigate } from "react-router";
import { isRecruitmentDetail } from "@/routing/paths";
import { Icon, Toast } from "@/components/ui";
import { ConfirmActionDialog } from "@/components/features/recruitment/ConfirmAction";
import {
    RecruitmentMenu,
    type RecruitmentMenuItem,
} from "@/components/features/recruitment/RecruitmentMenu";
import { TripChatPanel } from "@/components/features/travel/TripChatPanel";
import { applicationOutcome } from "@/i18n/recruitment";
import { formatDateRange, nicknameEnding } from "@/i18n/locale";
import { ProfileDetails, ApplicationButton } from "./shared";
import { destinationPicture } from "@/components/features/travel/destinationPicture";
import {
    useConversation,
    usePreviousApplications,
    useRecruitmentActions,
} from "@/hooks/api/recruitment/useRecruitment";
import { useRecruitmentLinks } from "./useRecruitmentLinks";

const cardIcons = {
    PENDING: "journey-people",
    ACCEPTED: "check",
    REJECTED: "request-declined",
    WITHDRAWN: "minus",
} as const;

type ApplicationCardProps = {
    thumbnail: string;
    title: string;
    schedule: string;
    notice: string;
    heading: string;
    status: keyof typeof cardIcons;
    detail?: ReactNode;
    children?: ReactNode;
};

function ApplicationCard({
    thumbnail,
    title,
    schedule,
    notice,
    heading,
    status,
    detail,
    children,
}: ApplicationCardProps) {
    return (
        <article className="recruit-chat-request">
            <img src={thumbnail} alt="" />
            <div>
                <strong>
                    <Icon name={cardIcons[status]} />
                    {heading}
                </strong>
                <b>{title}</b>
                <small>{schedule}</small>
                <span className="recruit-chat-request__notice">{notice}</span>
                {detail}
                {children && <div className="recruit-chat-request__actions">{children}</div>}
            </div>
        </article>
    );
}

type Props = ComponentProps<typeof TripChatPanel> & {
    open: boolean;
    recruitmentRoomId: number | null;
};
export function RecruitmentChatPanel({ recruitmentRoomId: roomId, open, ...panel }: Props) {
    const { t, i18n } = useTranslation();
    const links = useRecruitmentLinks();
    const navigate = useNavigate();
    const location = useLocation();
    const query = useConversation(roomId ?? 0, open, panel.messages.at(-1)?.messageId);
    const chat = query.data;
    const previous = usePreviousApplications(
        chat,
        panel.messages.some(
            (message) =>
                message.messageId < (chat?.application?.messageId ?? 0) &&
                message.senderId !== null &&
                (message.senderId === panel.myUserId) !== chat?.viewerIsHost,
        ),
        open,
    );
    const actions = useRecruitmentActions();
    const [leaving, setLeaving] = useState(false);
    if (!chat || roomId === null) {
        const retry = query.error && (
            <RecruitmentMenu
                items={[
                    { icon: "conversation", label: t("recruit.retryChat"), onSelect: query.retry },
                ]}
            />
        );
        return <TripChatPanel {...panel} headerActions={retry} />;
    }
    const { application, viewerIsHost: host, recruitment: post, participation } = chat;
    const issue = links.preview?.recruitment.issue(post, chat.guest);
    const blocked = issue ? t("recruit.eligibility.unavailable") : null;
    const items: RecruitmentMenuItem[] = [
        {
            icon: "journey-list",
            label: t("recruit.detail"),
            onSelect: () => {
                if (!isRecruitmentDetail(location, post.recruitmentId))
                    void navigate(links.link("post", post.recruitmentId));
            },
        },
    ];
    const cards = new Map<number, ReactNode>();
    const thumbnail =
        links.preview?.recruitment.thumbnail(post.recruitmentId) ??
        destinationPicture(post.destinationName);
    const card = {
        thumbnail,
        title: post.title,
        schedule: t("recruit.applicationSchedule", {
            destination: post.destinationName,
            dates: formatDateRange(i18n.resolvedLanguage ?? "ko", post.startDate, post.endDate),
        }),
    };
    for (const request of [...(previous.data ?? []), application]) {
        if (!request) continue;
        const { nickname: name } = request.applicant;
        const outcome = applicationOutcome(request, host, t);
        const changed = request.status === "CONDITIONS_CHANGED";
        const problem = changed
            ? t("recruit.eligibility.changed")
            : request.status === "PENDING" && issue
              ? host
                  ? blocked
                  : t(`recruit.eligibility.${issue}`)
              : null;
        if (request.outcomeMessageId && outcome) {
            cards.set(
                request.outcomeMessageId,
                <ApplicationCard
                    {...card}
                    status={outcome.status}
                    heading={outcome.title}
                    notice={outcome.notice}
                />,
            );
        }
        if (!request.messageId) continue;
        const message = host
            ? t(`recruit.requestReceived.${nicknameEnding(name)}`, { name })
            : t("recruit.requestSent");
        const reason =
            request !== application || request.status !== "PENDING"
                ? t(`recruit.status.${request.status}`)
                : actions.busy
                  ? t("recruit.processing")
                  : null;
        cards.set(
            request.messageId,
            <ApplicationCard
                {...card}
                status="PENDING"
                heading={t("recruit.applicationMessage")}
                notice={message}
                detail={
                    <>
                        {host && <ProfileDetails profile={request.applicant} />}
                        {problem && <small role="status">{problem}</small>}
                    </>
                }
            >
                {host ? (
                    <>
                        <ApplicationButton
                            variant="brand"
                            reason={
                                reason ??
                                blocked ??
                                (post.status !== "OPEN" ? t(`recruit.status.${post.status}`) : null)
                            }
                            onClick={() => void actions.respond(request.applicationId, "ACCEPTED")}
                        >
                            {t("recruit.accept")}
                        </ApplicationButton>
                        <ApplicationButton
                            variant="delete"
                            reason={reason}
                            onClick={() => void actions.respond(request.applicationId, "REJECTED")}
                        >
                            {t("recruit.reject")}
                        </ApplicationButton>
                    </>
                ) : (
                    <ApplicationButton
                        variant="cancel"
                        reason={reason}
                        onClick={() => void actions.withdraw(request.applicationId)}
                    >
                        {t("recruit.withdraw")}
                    </ApplicationButton>
                )}
            </ApplicationCard>,
        );
    }
    if (
        application?.status === "PENDING" &&
        !panel.messages.some((message) => message.messageId === application.messageId)
    ) {
        if (host) {
            items.push(
                {
                    icon: "check",
                    label: t("recruit.acceptApplication"),
                    disabled: post.status !== "OPEN" || !!blocked,
                    ...(blocked && { hint: blocked }),
                    onSelect: () => void actions.respond(application.applicationId, "ACCEPTED"),
                },
                {
                    icon: "request-declined",
                    label: t("recruit.rejectApplication"),
                    onSelect: () => void actions.respond(application.applicationId, "REJECTED"),
                },
            );
        } else {
            items.push({
                icon: "minus",
                label: t("recruit.withdraw"),
                onSelect: () => void actions.withdraw(application.applicationId),
            });
        }
    } else if (!host && post.status === "OPEN" && participation === "NONE") {
        items.push({
            icon: "journey-people",
            label: t("recruit.apply"),
            ...(issue && { hint: t(`recruit.eligibility.${issue}`) }),
            onSelect: () => void actions.apply(post.recruitmentId),
        });
    }
    items.push({
        icon: "arrow",
        label: t("recruit.leaveRoom"),
        danger: true,
        onSelect: () => setLeaving(true),
    });
    const headerActions = (
        <>
            <RecruitmentMenu
                items={items.map((item) => ({
                    ...item,
                    disabled: actions.busy || !!item.disabled,
                }))}
            />
            {leaving && (
                <ConfirmActionDialog
                    action="leaveRoom"
                    subject={post.title}
                    disabled={actions.busy}
                    onClose={() => setLeaving(false)}
                    onConfirm={() => void actions.leaveRoom(roomId, () => links.leave(roomId))}
                />
            )}
            {actions.error && (
                <Toast
                    tone="error"
                    message={
                        host && actions.error === "conditionMismatch"
                            ? t("recruit.eligibility.unavailable")
                            : t(`recruit.${actions.error}`)
                    }
                    onDismiss={actions.dismissError}
                />
            )}
        </>
    );
    return <TripChatPanel {...panel} headerActions={headerActions} messageCards={cards} />;
}
