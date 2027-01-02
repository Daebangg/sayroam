import { useState } from "react";
import { useSearchParams } from "react-router";
import { useTranslation } from "react-i18next";
import { Button, DateRangeCalendar, DropdownMenu, Icon, TextField } from "@/components/ui";
import { formatMonthDay } from "@/i18n/locale";
import { MatchingFilterPopover } from "./MatchingFilterPopover";

type DiscoveryFilterFieldsProps = {
    placeholder: string;
    queryKey?: "keyword" | "q";
    retryCatalog?: (() => void) | undefined;
    places: ReadonlyMap<string, string>;
    change: (updates: Record<string, string>) => void;
};

export function DiscoveryFilterFields({
    places,
    change,
    retryCatalog,
    placeholder,
    queryKey = "keyword",
}: DiscoveryFilterFieldsProps) {
    const { t, i18n } = useTranslation();
    const [params] = useSearchParams();
    const [keyword, setKeyword] = useState(params.get(queryKey) ?? "");
    const [start, setStart] = useState(params.get("start") ?? "");
    const [end, setEnd] = useState(params.get("end") ?? "");
    const destination = params.get("destination") ?? "";
    const date = (day: string) => formatMonthDay(i18n.resolvedLanguage ?? "ko", day);
    const destinationLabel = t("recruit.destination");
    const options = [
        { value: "", label: destinationLabel },
        ...Array.from(places, ([id, label]) => ({ value: id, label })),
    ];
    return (
        <>
            <form
                className="matching-filter-search"
                role="search"
                onSubmit={(e) => {
                    e.preventDefault();
                    change({ [queryKey]: keyword.trim() });
                }}
            >
                <Icon name="search" />
                <TextField
                    type="search"
                    label={t("recruit.keyword")}
                    placeholder={placeholder}
                    value={keyword}
                    onChange={(e) => {
                        setKeyword(e.target.value);
                        if (!e.target.value && params.has(queryKey)) change({ [queryKey]: "" });
                    }}
                />
            </form>
            <DropdownMenu
                icon="pin"
                label={(destination && params.get("name")) || destinationLabel}
                value={destination}
                options={options}
                fallbackAction={
                    retryCatalog
                        ? {
                              icon: "refresh",
                              label: t("recruit.retryCatalog"),
                              onClick: retryCatalog,
                          }
                        : undefined
                }
                onChange={(id) => change({ destination: id, name: places.get(id) ?? "" })}
            />
            <MatchingFilterPopover
                className="matching-filter-date-trigger"
                icon="calendar"
                label={
                    start ? date(start) + " ~ " + (end ? date(end) : "…") : t("matchingFlow.period")
                }
            >
                {(close) => (
                    <DateRangeCalendar
                        label={t("matchingFlow.period")}
                        startDate={start}
                        endDate={end}
                        onChange={(a, b) => {
                            setStart(a);
                            setEnd(b);
                            if (a && b) {
                                close();
                                change({ start: a, end: b });
                            }
                        }}
                    />
                )}
            </MatchingFilterPopover>
            <Button
                variant="plain"
                className="matching-text-action"
                onClick={() => {
                    setKeyword("");
                    setStart("");
                    setEnd("");
                    change({ [queryKey]: "", start: "", end: "", destination: "", name: "" });
                }}
            >
                {t("matchingFlow.resetFilters")}
            </Button>
        </>
    );
}
