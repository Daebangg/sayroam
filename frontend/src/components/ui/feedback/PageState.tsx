import { useId, type ReactNode } from "react";
import { LivingCoast } from "../brand/LivingCoast";
import { Spinner } from "./Spinner";
import { httpStates } from "./httpStates";

export type PageStateKind = (typeof httpStates)[number]["kind"] | "error" | "loading";
type PageStateProps = {
    kind: PageStateKind;
    title: string;
    description: string | null;
    headingAs?: "h1" | "h3";
    actions?: ReactNode;
};

export function PageState({
    kind,
    title,
    description,
    headingAs: Heading = "h1",
    actions,
}: PageStateProps) {
    const id = useId();
    const httpState = httpStates.find((state) => state.kind === kind);
    if (httpState) {
        return (
            <section className="ui-http-state" aria-labelledby={id}>
                <LivingCoast className="ui-http-state__coast" />
                <Heading id={id}>
                    <span className="ui-http-state__code">{httpState.code}</span>
                    {title}
                </Heading>
                {description && <p>{description}</p>}
                {actions && <div className="ui-page-state__actions">{actions}</div>}
            </section>
        );
    }
    return (
        <section className={`ui-page-state ui-page-state--${kind}`} aria-labelledby={id}>
            {kind === "loading" ? (
                <Spinner label={title} labelHidden />
            ) : (
                <div className="ui-page-state__visual" aria-hidden="true">
                    <span>{"!"}</span>
                </div>
            )}
            <Heading id={id}>{title}</Heading>
            <p>{description}</p>
            {actions && <div className="ui-page-state__actions">{actions}</div>}
        </section>
    );
}
