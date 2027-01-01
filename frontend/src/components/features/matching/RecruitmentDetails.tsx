import { useTranslation } from "react-i18next";
import { Icon, Tag } from "@/components/ui";
import type { Candidate, CompanionRequest, MatchingRegistration } from "@/hooks/matching.types";
import { RecruitmentStyleDetails } from "./RecruitmentStyleDetails";

type DetailCandidate = NonNullable<CompanionRequest["candidate"]> &
    Pick<Candidate, "searchId"> &
    Partial<Pick<Candidate, "updatedAt" | "overlapStartDate" | "overlapEndDate" | "overlapDays">>;

export type RecruitmentDetailsProps = {
    destination: string;
} & (
    | { registration: MatchingRegistration; candidate?: never }
    | { candidate: DetailCandidate; registration?: never }
);

export function RecruitmentDetails({
    registration,
    candidate,
    destination,
    date,
}: RecruitmentDetailsProps & { date: (value: string) => string }) {
    const { t } = useTranslation();
    const post = registration ?? candidate;
    return (
        <>
            <dl className="matching-details-panel__meta">
                <div>
                    <dt>
                        <Icon name="pin" />
                        {t("matchingFlow.destination")}
                    </dt>
                    <dd>{destination}</dd>
                </div>
                <div>
                    <dt>
                        <Icon name="calendar" />
                        {t("matchingFlow.period")}
                    </dt>
                    <dd className="matching-details-panel__dates">
                        <span>
                            {t("matchingFlow.dateRangeStart", {
                                start: date(post.startDate),
                            })}
                        </span>
                        <span>{date(post.endDate)}</span>
                    </dd>
                </div>
            </dl>
            <dl className="matching-details-panel__privacy">
                <div>
                    <dt>
                        <Icon name="gender-unset" />
                        {t(candidate ? "settings.gender" : "matchingFlow.genderVisibilityLabel")}
                    </dt>
                    <dd>
                        <Tag
                            label={
                                candidate
                                    ? candidate.gender
                                        ? t(`settings.genderValues.${candidate.gender}`)
                                        : t("matchingFlow.private")
                                    : t(
                                          registration.showGender
                                              ? "matchingFlow.public"
                                              : "matchingFlow.private",
                                      )
                            }
                        />
                    </dd>
                </div>
                <div>
                    <dt>
                        <Icon name="journey-age" />
                        {t(candidate ? "matchingFlow.myAge" : "matchingFlow.ageVisibilityLabel")}
                    </dt>
                    <dd>
                        <Tag
                            label={
                                candidate
                                    ? candidate.age !== null
                                        ? t("matchingFlow.ageValue", { count: candidate.age })
                                        : t("matchingFlow.private")
                                    : t(
                                          registration.showAge
                                              ? "matchingFlow.public"
                                              : "matchingFlow.private",
                                      )
                            }
                        />
                    </dd>
                </div>
            </dl>
            <dl
                className={
                    candidate
                        ? "matching-conditions-summary matching-details-overlap"
                        : "matching-conditions-summary"
                }
            >
                {candidate ? (
                    candidate.overlapStartDate &&
                    candidate.overlapEndDate &&
                    candidate.overlapDays !== undefined && (
                        <div>
                            <dt>
                                <Icon name="calendar" />
                                {t("matchingFlow.overlap", { count: candidate.overlapDays })}
                            </dt>
                            <dd>
                                {t("matchingFlow.dateRange", {
                                    start: date(candidate.overlapStartDate),
                                    end: date(candidate.overlapEndDate),
                                })}
                            </dd>
                        </div>
                    )
                ) : (
                    <>
                        <div>
                            <dt>
                                <Icon
                                    name={
                                        registration.preferredGender === "MALE"
                                            ? "gender-male"
                                            : registration.preferredGender === "FEMALE"
                                              ? "gender-female"
                                              : "gender-unset"
                                    }
                                />
                                {t("matchingFlow.genderSummary")}
                            </dt>
                            <dd>
                                {t(
                                    registration.preferredGender === "MALE"
                                        ? "matchingFlow.male"
                                        : registration.preferredGender === "FEMALE"
                                          ? "matchingFlow.female"
                                          : "matchingFlow.any",
                                )}
                            </dd>
                        </div>
                        <div>
                            <dt>
                                <Icon name="profile" />
                                {t("matchingFlow.ageSummary")}
                            </dt>
                            <dd>
                                {registration.preferredMinAge === null &&
                                registration.preferredMaxAge === null
                                    ? t("matchingFlow.anyAge")
                                    : `${registration.preferredMinAge === null ? t("matchingFlow.any") : t("matchingFlow.ageValue", { count: registration.preferredMinAge })} ~ ${registration.preferredMaxAge === null ? t("matchingFlow.any") : t("matchingFlow.ageValue", { count: registration.preferredMaxAge })}`}
                            </dd>
                        </div>
                    </>
                )}
            </dl>
            <RecruitmentStyleDetails
                travelStyle={registration?.travelStyle}
                match={candidate?.travelStyleMatch}
                showTitle={!!candidate}
            />
        </>
    );
}
