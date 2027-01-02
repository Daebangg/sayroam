import { useTranslation } from "react-i18next";
import { ButtonLink, Card, Icon } from "@/components/ui";
import { formatDateRange } from "@/i18n/locale";

export type TripCardData = {
    id: string;
    title: string;
    cover: string;
    destinationId: string;
    destinationName: string;
    startDate: string;
    endDate: string;
    to?: string;
    workation?: boolean;
    people?: { current: number; total: number };
};

export function MyTripList({ trips }: { trips: TripCardData[] }) {
    const { t, i18n } = useTranslation();
    return (
        <ul className="recruit-list recruit-covers" aria-label={t("trips.heading")}>
            {trips.map((trip) => (
                <li key={trip.id}>
                    <Card className="recruit-list-card trip-card">
                        <img className="trip-card__cover" src={trip.cover} alt="" loading="lazy" />
                        <div className="trip-card__body">
                            <div className="trip-card__place">
                                <Icon name="pin" />
                                {trip.destinationName}
                                {trip.workation && <span>{t("mockup.filters.workation")}</span>}
                            </div>
                            <h2>
                                {trip.to ? (
                                    <ButtonLink
                                        variant="plain"
                                        className="matching-registration__open"
                                        to={trip.to}
                                    >
                                        {trip.title}
                                    </ButtonLink>
                                ) : (
                                    trip.title
                                )}
                            </h2>
                            <div className="trip-card__meta">
                                <span>
                                    <Icon name="calendar" />
                                    {formatDateRange(
                                        i18n.resolvedLanguage ?? "ko",
                                        trip.startDate,
                                        trip.endDate,
                                    )}
                                </span>
                                {trip.people && (
                                    <span>
                                        <Icon name="journey-people" />
                                        {t("matching.people", trip.people)}
                                    </span>
                                )}
                            </div>
                        </div>
                    </Card>
                </li>
            ))}
        </ul>
    );
}
