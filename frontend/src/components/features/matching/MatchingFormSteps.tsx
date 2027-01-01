import { useEffect, useRef, useState, type ComponentProps } from "react";
import { useTranslation } from "react-i18next";
import {
    Button,
    DateRangeCalendar,
    Icon,
    IconChoiceGroup,
    Tooltip,
    type IconName,
} from "@/components/ui";

type MatchingProgressProps = {
    label: string;
    stages: readonly { label: string; icon: IconName; completed?: boolean }[];
    group: number;
    onSelectCompleted?: ((index: number) => void) | undefined;
};

export function MatchingProgress({
    label,
    stages,
    group,
    onSelectCompleted,
}: MatchingProgressProps) {
    const { t } = useTranslation();
    return (
        <ol className="matching-progress" aria-label={label}>
            {stages.map(({ label, icon, completed: done }, index) => {
                const completed = done ?? index < group;
                const content = (
                    <>
                        <span>
                            <Icon name={icon} />
                        </span>
                        <strong>{label}</strong>
                        <Icon name="check" variant="outline" className="matching-progress__done" />
                        {completed && (
                            <span className="visually-hidden">{t("matchingFlow.completed")}</span>
                        )}
                    </>
                );
                return (
                    <li
                        key={icon}
                        className={
                            completed
                                ? "is-complete"
                                : index === group
                                  ? "is-current"
                                  : "is-pending"
                        }
                        aria-current={index === group ? "step" : undefined}
                    >
                        {completed && onSelectCompleted ? (
                            <Button
                                variant="plain"
                                className="matching-progress__link"
                                onClick={() => onSelectCompleted(index)}
                            >
                                {content}
                            </Button>
                        ) : (
                            content
                        )}
                    </li>
                );
            })}
        </ol>
    );
}

type MatchingStepNavProps = {
    first: boolean;
    last: boolean;
    busy: boolean;
    canContinue: boolean;
    onPrevious: () => void;
};
export function MatchingStepNav({
    first,
    last,
    busy,
    canContinue,
    onPrevious,
}: MatchingStepNavProps) {
    const { t } = useTranslation();
    return (
        <>
            <Tooltip
                className="matching-step-nav matching-step-nav--previous"
                content={t("matchingFlow.previous")}
            >
                <Button
                    variant="plain"
                    className="matching-step-arrow"
                    aria-label={t("matchingFlow.previous")}
                    disabled={first || busy}
                    onClick={onPrevious}
                >
                    <Icon name="arrow" variant="brand" className="matching-back-arrow" />
                </Button>
            </Tooltip>
            {!last && (
                <Tooltip
                    className="matching-step-nav matching-step-nav--next"
                    content={t("matchingFlow.next")}
                >
                    <Button
                        type="submit"
                        variant="plain"
                        className="matching-step-arrow"
                        aria-label={t("matchingFlow.next")}
                        aria-busy={busy || undefined}
                        disabled={!canContinue || busy}
                    >
                        <Icon name="arrow" variant="brand" />
                    </Button>
                </Tooltip>
            )}
        </>
    );
}

export function MatchingGender({
    value,
    onChange,
}: {
    value: string;
    onChange: (value: "" | "MALE" | "FEMALE") => void;
}) {
    const { t } = useTranslation();
    return (
        <div className="matching-gender">
            <IconChoiceGroup
                showLabels
                label={t("matchingFlow.gender")}
                value={value === "MALE" || value === "FEMALE" ? value : ""}
                onChange={onChange}
                options={[
                    { value: "", label: t("matchingFlow.any"), icon: "gender-unset" },
                    { value: "MALE", label: t("matchingFlow.male"), icon: "gender-male" },
                    { value: "FEMALE", label: t("matchingFlow.female"), icon: "gender-female" },
                ]}
            />
        </div>
    );
}

export function MatchingCalendar(
    props: Omit<ComponentProps<typeof DateRangeCalendar>, "monthCount">,
) {
    const container = useRef<HTMLDivElement>(null);
    const [compact, setCompact] = useState(false);
    useEffect(() => {
        const content = container.current;
        if (!content) return;
        const observer = new ResizeObserver(([entry]) => {
            if (entry) setCompact(entry.contentRect.width < 560);
        });
        observer.observe(content);
        return () => observer.disconnect();
    }, []);
    return (
        <div ref={container}>
            <DateRangeCalendar {...props} monthCount={compact ? 1 : 2} />
        </div>
    );
}
