import { useTranslation } from "react-i18next";
import { ButtonLink, Card, Icon, TravelArtwork } from "@/components/ui";
import { formatDateRange } from "@/i18n/locale";
import type { MyTrip } from "@/hooks/trip.types";
import { tripDetailPath } from "@/routing/paths";
import { tripScene } from "./tripScene";

type MyTripListProps = { trips: MyTrip[] };

function TripMeta({ trip }: { trip: MyTrip }) {
    const { i18n } = useTranslation();
    return (
        <span className="travel-meta">
            <span>
                <Icon name="calendar" variant="outline" />
                {formatDateRange(i18n.resolvedLanguage ?? "ko", trip.startDate, trip.endDate)}
            </span>
        </span>
    );
}

export function MyTripList({ trips }: MyTripListProps) {
    const { t } = useTranslation();
    return (
        <>
            <ul
                className="trip-grid trip-grid--desktop my-trip-list"
                aria-label={t("trips.heading")}
            >
                {trips.map((trip) => (
                    <li key={trip.tripId}>
                        <Card className="destination-card">
                            <ButtonLink
                                variant="plain"
                                to={tripDetailPath(trip.tripId)}
                                className="destination-card__cover"
                                tabIndex={-1}
                                aria-hidden="true"
                            >
                                <TravelArtwork scene={tripScene(trip.tripId)} />
                            </ButtonLink>
                            <div className="destination-card__body">
                                <h2>
                                    <ButtonLink variant="plain" to={tripDetailPath(trip.tripId)}>
                                        {trip.title ?? t("trips.untitled")}
                                    </ButtonLink>
                                </h2>
                                <TripMeta trip={trip} />
                            </div>
                        </Card>
                    </li>
                ))}
            </ul>
            <ul className="trip-mobile-list my-trip-list" aria-label={t("trips.heading")}>
                {trips.map((trip) => (
                    <li key={trip.tripId} className="travel-row">
                        <ButtonLink
                            variant="plain"
                            to={tripDetailPath(trip.tripId)}
                            className="travel-row__main"
                        >
                            <TravelArtwork scene={tripScene(trip.tripId)} />
                            <span className="travel-row__body">
                                <strong>{trip.title ?? t("trips.untitled")}</strong>
                                <TripMeta trip={trip} />
                            </span>
                        </ButtonLink>
                    </li>
                ))}
            </ul>
        </>
    );
}
