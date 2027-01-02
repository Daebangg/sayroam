import { useEffect, useId, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { Button, Modal, ModalCloseButton } from "@/components/ui";
import { destinationPicture } from "@/components/features/travel/destinationPicture";

function expandPhoto(cover: HTMLElement, photo: HTMLImageElement) {
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;
    const from = cover.getBoundingClientRect();
    const to = photo.getBoundingClientRect();
    if (!to.width || !to.height) return;
    // 표지의 object-fit: cover와 같은 영역에서 시작해 원본 비율로 펼친다.
    const scale = Math.max(from.width / to.width, from.height / to.height);
    const x = from.left + from.width / 2 - (to.left + to.width / 2);
    const y = from.top + from.height / 2 - (to.top + to.height / 2);
    const cropX = (to.width - from.width / scale) / 2;
    const cropY = (to.height - from.height / scale) / 2;
    photo.animate(
        [
            {
                transform: `translate(${x}px, ${y}px) scale(${scale})`,
                clipPath: `inset(${cropY}px ${cropX}px)`,
            },
            { transform: "translate(0, 0) scale(1)", clipPath: "inset(0)" },
        ],
        { duration: 380, easing: "cubic-bezier(0.22, 1, 0.36, 1)" },
    );
}

export function RecruitmentCover({
    destination,
    thumbnail,
}: {
    destination: string;
    thumbnail: string | null | undefined;
}) {
    const { t } = useTranslation();
    const cover = useRef<HTMLDivElement>(null);
    const [underHeader, setUnderHeader] = useState(true);
    const [open, setOpen] = useState(false);
    const label = useId();
    const close = () => setOpen(false);
    const image = thumbnail ?? destinationPicture(destination);
    useEffect(() => {
        const element = cover.current;
        if (!element) return;
        const observer = new IntersectionObserver(
            ([entry]) => {
                if (entry) setUnderHeader(entry.isIntersecting);
            },
            { rootMargin: "-64px 0px 0px" },
        );
        observer.observe(element);
        return () => observer.disconnect();
    }, []);
    return (
        <div ref={cover} className="recruit-cover" data-under-header={underHeader || undefined}>
            <img src={image} alt="" />
            <Button
                variant="plain"
                className="recruit-view-photo"
                aria-haspopup="dialog"
                onClick={() => setOpen(true)}
            >
                {t("recruit.viewPhoto")}
            </Button>
            {open && (
                <Modal className="recruit-photo-dialog" open labelledBy={label} onClose={close}>
                    <ModalCloseButton onClose={close} />
                    <h2 id={label} className="visually-hidden">
                        {t("recruit.viewPhoto")}
                    </h2>
                    <img
                        src={image}
                        srcSet={
                            image.endsWith(".webp")
                                ? `${image} 1920w, ${image.replace(".webp", "-large.webp")} 3840w`
                                : undefined
                        }
                        sizes="(max-width: 1000px) 88vw, 880px"
                        onLoad={(event) => {
                            const photo = event.currentTarget;
                            requestAnimationFrame(() => {
                                if (cover.current && photo.isConnected)
                                    expandPhoto(cover.current, photo);
                            });
                        }}
                        alt={destination}
                    />
                </Modal>
            )}
        </div>
    );
}
