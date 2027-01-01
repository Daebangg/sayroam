const pictures: Record<string, string> = {
    제주: "destinations/cherryBlossoms-mobile.webp",
    부산: "destinations/gamcheon-mobile.webp",
    서울: "destinations/gwangjang-mobile.webp",
    강릉: "travel-coast.jpg",
    경주: "destinations/litEaves-mobile.webp",
    여수: "travel-dusk.jpg",
};

const coverPictures: Record<string, string> = {
    제주: "destinations/citrusWall.webp",
    부산: "destinations/gamcheon.webp",
    강릉: "destinations/blossomStorefront.webp",
    경주: "destinations/litEaves.webp",
    서울: "destinations/gwangjang.webp",
    여수: "travel-dusk.jpg",
    속초: "travel-highland.jpg",
    전주: "destinations/whiteLanterns.webp",
    인천: "destinations/loveLocks.webp",
    통영: "travel-coast.jpg",
    서귀포: "destinations/cherryBlossoms.webp",
    수원: "destinations/palaceGateNight.webp",
};

export function recruitmentPicture(destination: string, cover = true) {
    const name = (cover ? coverPictures : pictures)[destination] ?? "travel-horizon.jpg";
    return "/images/" + name;
}
