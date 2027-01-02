import type { ReactNode } from "react";
import { Button, Icon, type IconName } from "@/components/ui";

type Props<T extends string> = {
    label: string;
    options: readonly { value: T; icon: IconName; label: string }[];
    value: T;
    onChange: (value: T) => void;
    children: ReactNode;
};

export function DiscoveryFilters<T extends string>({
    label,
    options,
    value,
    onChange,
    children,
}: Props<T>) {
    return (
        <div className="roam-match-filters">
            <div className="ui-filter-chips roam-status-filters" role="group" aria-label={label}>
                {options.map((option) => (
                    <Button
                        key={option.value}
                        variant="plain"
                        className="ui-filter-chip roam-status-chip"
                        data-request-status={option.value === "SENT" ? "PENDING" : option.value}
                        data-request-action={option.value === "RECEIVED" ? "respond" : undefined}
                        aria-pressed={value === option.value}
                        onClick={() => {
                            if (option.value !== value) onChange(option.value);
                        }}
                    >
                        <Icon name={option.icon} />
                        {option.label}
                    </Button>
                ))}
            </div>
            <div className="matching-recruitments__filters roam-candidate-filters">{children}</div>
        </div>
    );
}
