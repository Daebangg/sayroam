import { useTranslation } from "react-i18next";
import { Badge } from "@/components/ui";
import { profileStyleCodes, profileStyleQuestions } from "@/data/profileStyle";
import type { Candidate } from "@/hooks/matching.types";

type TravelStyleMatchBadgeProps = {
    match: Candidate["travelStyleMatch"];
};

export function TravelStyleMatchBadge({ match: style }: TravelStyleMatchBadgeProps) {
    const { t } = useTranslation();
    const similar = style?.category === "SIMILAR";

    const firstDifference = profileStyleQuestions.find((key) =>
        style?.items.some(
            (item) =>
                item.code === profileStyleCodes[key] &&
                (item.similarity === "DIFFERENT" || item.similarity === "SOMEWHAT_DIFFERENT"),
        ),
    );
    const styleLabel = !style
        ? t("matchingFlow.styleNoData")
        : similar
          ? t("roamMatePreview.found.similar")
          : firstDifference
            ? t(`matchingFlow.styleDifference.${firstDifference}`)
            : t("roamMatePreview.found.discussion");

    return <Badge label={styleLabel} tone={!style ? "neutral" : similar ? "success" : "warm"} />;
}
