import { useTranslation } from "react-i18next";
import {
    Checkbox,
    DateRangeCalendar,
    DropdownMenu,
    IconChoiceGroup,
    RangeSelector,
} from "@/components/ui";
import type { CompanionFilterValues } from "@/hooks/recruitmentResults";
import { formatMonthDay } from "@/i18n/locale";
import { MatchingFilterPopover } from "./MatchingFilterPopover";

const filterOptions = [
    ["ALL", "matchingFlow.style"],
    ["SIMILAR", "roamMatePreview.found.filterSimilar"],
    ["NEEDS_DISCUSSION", "roamMatePreview.found.filterDiscussion"],
] as const;

type CompanionFiltersProps = {
    showStyle?: boolean;
    value: CompanionFilterValues;
    onChange: (patch: Partial<CompanionFilterValues>) => void;
};

export function CompanionFilters({ value, onChange, showStyle }: CompanionFiltersProps) {
    const { t, i18n } = useTranslation();
    const { startDate, endDate, anyAge, ages, gender } = value;
    const date = (value: string) => formatMonthDay(i18n.resolvedLanguage ?? "ko", value);
    return (
        <>
            <MatchingFilterPopover
                className="matching-filter-date-trigger"
                icon="calendar"
                label={
                    startDate
                        ? `${date(startDate)} ~ ${endDate ? date(endDate) : "…"}`
                        : t("matchingFlow.period")
                }
            >
                <DateRangeCalendar
                    label={t("matchingFlow.period")}
                    startDate={startDate}
                    endDate={endDate}
                    onChange={(start, end) => {
                        onChange({ startDate: start, endDate: end });
                    }}
                />
            </MatchingFilterPopover>
            {showStyle && (
                <DropdownMenu
                    icon="filter"
                    label={t("roamMatePreview.found.filterLabel")}
                    value={value.style}
                    options={filterOptions.map(([value, label]) => ({ value, label: t(label) }))}
                    onChange={(style) => {
                        if (value.style !== style) onChange({ style });
                    }}
                />
            )}
            <MatchingFilterPopover
                icon="journey-age"
                label={anyAge ? t("matchingFlow.ageFilter") : `${ages[0]} ~ ${ages[1]}`}
            >
                <Checkbox
                    label={t("matchingFlow.anyAge")}
                    checked={anyAge}
                    onChange={(event) => onChange({ anyAge: event.target.checked })}
                />
                <RangeSelector
                    label={t("matchingFlow.ageFilter")}
                    lowerLabel={t("matchingFlow.minAge")}
                    upperLabel={t("matchingFlow.maxAge")}
                    lowerValueLabel={String(ages[0])}
                    upperValueLabel={String(ages[1])}
                    min={19}
                    max={100}
                    value={ages}
                    ticks={[19, 30, 40, 50, 60, 70, 80, 90, 100]}
                    disabled={anyAge}
                    onChange={(ages) => onChange({ ages })}
                />
            </MatchingFilterPopover>
            <IconChoiceGroup
                label={t("matchingFlow.gender")}
                value={gender}
                options={[
                    {
                        value: "",
                        label: t("matchingFlow.any"),
                        icon: "gender-unset",
                    },
                    {
                        value: "MALE",
                        label: t("matchingFlow.male"),
                        icon: "gender-male",
                    },
                    {
                        value: "FEMALE",
                        label: t("matchingFlow.female"),
                        icon: "gender-female",
                    },
                ]}
                onChange={(gender) => onChange({ gender })}
            />
        </>
    );
}
