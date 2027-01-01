import { useTranslation } from "react-i18next";

export function useAgeCondition(min: number | null, max: number | null) {
    const { t } = useTranslation();
    if (min === null && max === null) return t("matchingFlow.anyAge");
    if (min === null) return t("recruit.maxAge", { age: max });
    if (max === null) return t("recruit.minAge", { age: min });
    if (min === max) return t("matchingFlow.ageValue", { count: min });
    return t("recruit.ageRange", { min, max });
}
