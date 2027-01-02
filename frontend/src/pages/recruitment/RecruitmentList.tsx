import { useTranslation } from "react-i18next";
import { DelayedLoading } from "@/components/layout/DelayedLoading";
import { Avatar, Badge, ButtonLink, Card, Icon } from "@/components/ui";
import type { Post } from "@/hooks/recruitment.types";
import { formatDateRange } from "@/i18n/locale";
import { destinationPicture } from "@/components/features/travel/destinationPicture";
import { ProfileDetails } from "./shared";
import { useRecruitmentLinks } from "./useRecruitmentLinks";

type RecruitmentListProps = {
    posts: Post[];
    loading: boolean;
    showCover?: boolean;
    listParams?: URLSearchParams;
    placeholderCount?: number;
};

export function RecruitmentList({
    posts,
    loading,
    showCover = true,
    listParams,
    placeholderCount = posts.length ? 4 : 12,
}: RecruitmentListProps) {
    return (
        <ul
            aria-busy={loading}
            className={showCover ? "recruit-list recruit-covers" : "recruit-list"}
        >
            {posts.map((post) => (
                <PostRow
                    post={post}
                    key={post.recruitmentId}
                    showCover={showCover}
                    listParams={listParams}
                />
            ))}
            {loading && (
                <DelayedLoading immediate={posts.length > 0}>
                    {Array.from({ length: placeholderCount }, (_, index) => (
                        <li
                            key={"loading-" + index}
                            aria-hidden="true"
                            className="recruit-placeholder"
                        >
                            <Card className="recruit-list-card">
                                <div className="recruit-image" />
                                <div className="recruit-blank">
                                    <span />
                                    <span />
                                    <span />
                                </div>
                            </Card>
                        </li>
                    ))}
                </DelayedLoading>
            )}
        </ul>
    );
}

function PostRow({
    post,
    showCover,
    listParams,
}: {
    post: Post;
    showCover: boolean;
    listParams: URLSearchParams | undefined;
}) {
    const { t, i18n } = useTranslation();
    const links = useRecruitmentLinks();
    const target = new URL(links.link("post", post.recruitmentId), window.location.origin);
    listParams?.forEach((value, key) => target.searchParams.set(key, value));
    return (
        <li>
            <Card className="recruit-list-card">
                <ButtonLink
                    className="matching-registration__open recruit-item"
                    variant="plain"
                    state={{ fromRecruitmentList: true }}
                    to={target.pathname + target.search}
                >
                    <img
                        className="recruit-image"
                        loading="lazy"
                        src={
                            links.preview?.recruitment.thumbnail(post.recruitmentId) ??
                            destinationPicture(post.destinationName, showCover)
                        }
                        alt=""
                    />
                    <span className="recruit-item-body">
                        <span className="recruit-row">
                            <strong title={post.title}>{post.title}</strong>
                            {(!showCover || post.status !== "OPEN") && (
                                <Badge
                                    tone={
                                        post.status === "OPEN"
                                            ? "success"
                                            : post.status === "CONFIRMED"
                                              ? "brand"
                                              : "neutral"
                                    }
                                    label={t(`recruit.status.${post.status}`)}
                                />
                            )}
                        </span>
                        <span className="recruit-excerpt">{post.descriptionPreview}</span>
                        <span className="recruit-facts">
                            <span className="recruit-author">
                                <Avatar size="small" src={post.host.profileImageUrl} />
                                <span>{post.host.nickname}</span>
                                <ProfileDetails profile={post.host} />
                            </span>
                            <span className="recruit-location">
                                <Icon name="pin" />
                                {post.destinationName}
                            </span>
                            <span className="recruit-dates">
                                <Icon name="calendar" />
                                {formatDateRange(
                                    i18n.resolvedLanguage ?? "ko",
                                    post.startDate,
                                    post.endDate,
                                )}
                            </span>
                            <span className="recruit-count">
                                <Icon name="journey-together" />
                                {t("recruit.count", {
                                    count: post.memberCount,
                                    total: post.capacity,
                                })}
                            </span>
                        </span>
                    </span>
                </ButtonLink>
            </Card>
        </li>
    );
}
