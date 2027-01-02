import { LivingCoast } from "@/components/ui";

export function RoamDiscoveryLandscape() {
    return (
        <div className="roam-landscape" aria-hidden="true">
            <LivingCoast initialIntensity={1.15} animated={false} />
        </div>
    );
}
