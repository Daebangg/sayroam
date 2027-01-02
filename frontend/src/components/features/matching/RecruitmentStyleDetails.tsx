import { useTranslation } from "react-i18next";
import { Icon, Tag } from "@/components/ui";
import { profileStyleCodes, type StyleComparison } from "@/data/profileStyle";

type RecruitmentStyleDetailsProps = {
    travelStyle: Record<string, number>;
    match?: StyleComparison | null | undefined;
};

export function RecruitmentStyleDetails({ travelStyle, match }: RecruitmentStyleDetailsProps) {
    const { t, i18n } = useTranslation();
    return (
        <>
            <p className="matching-details-style-summary">
                <strong>{t("profileSetup.styleTitle")}</strong>
                {match && (
                    <span title={t("matchingFlow.styleMatchLabel")}>
                        <Tag
                            tone="primary"
                            label={t("matchingFlow.styleMatchScore", {
                                score: new Intl.NumberFormat(i18n.resolvedLanguage, {
                                    style: "percent",
                                    maximumFractionDigits: 2,
                                }).format(match.score / 100),
                            })}
                        />
                    </span>
                )}
            </p>
            <dl className="matching-conditions-summary matching-details-panel__styles">
                {(
                    [
                        ["planning", "journey-plan"],
                        ["pace", "journey-pace"],
                        ["together", "journey-together"],
                        ["spending", "journey-budget"],
                    ] as const
                ).map(([name, icon]) => {
                    const code = profileStyleCodes[name];
                    const item = match?.items.find((entry) => entry.code === code);
                    const score = travelStyle[code];
                    const level = ([1, 2, 3, 4, 5] as const).find((value) => value === score);
                    const myLevel = ([1, 2, 3, 4, 5] as const).find(
                        (value) => value === item?.myScore,
                    );
                    const discuss =
                        item?.similarity === "SOMEWHAT_DIFFERENT" ||
                        item?.similarity === "DIFFERENT";
                    return (
                        <div
                            key={code}
                            className={discuss ? "matching-style-needs-discussion" : undefined}
                        >
                            <dt>
                                <Icon name={icon} />
                                {t(`matchingFlow.styleLabels.${name}`)}
                            </dt>
                            <dd>
                                <div className="matching-details-style-value">
                                    <span>
                                        {level
                                            ? t(`matchingFlow.styleDegrees.${name}.${level}`)
                                            : t("matchingFlow.profileMissing")}
                                    </span>
                                    {item && (
                                        <small>
                                            {t(`matchingFlow.styleSimilarity.${item.similarity}`)}
                                        </small>
                                    )}
                                </div>
                                {item && myLevel && (
                                    <small className="matching-details-comparison">
                                        {t("matchingFlow.styleMine", {
                                            value: t(
                                                `matchingFlow.styleDegrees.${name}.${myLevel}`,
                                            ),
                                        })}
                                    </small>
                                )}
                            </dd>
                        </div>
                    );
                })}
            </dl>
        </>
    );
}
