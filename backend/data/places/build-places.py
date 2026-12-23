"""관광공사 전국 장소와 store 테이블의 가게를 합쳐 place에 넣을 CSV를 만든다. 실행 방법은 README.md를 따른다.

사용법: python3 build-places.py <store를 내보낸 TSV> <만들 CSV>
환경변수 APP_PLACE_TOUR_API_SERVICE_KEY에 TourAPI 일반 인증키(Decoding)가 필요하다.
"""
import collections
import csv
import json
import math
import os
import re
import sys
import urllib.parse
import urllib.request

TOUR_API = "https://apis.data.go.kr/B551011/KorService2/areaBasedSyncList2"
PAGE_SIZE = 10_000
# 축제공연행사(15)와 여행코스(25)는 장소로 다루지 않는다.
CATEGORIES = {"12": "ATTRACTION", "14": "CULTURE", "28": "ACTIVITY",
              "32": "LODGING", "38": "SHOPPING", "39": "RESTAURANT"}
NEAR_METERS = 50
SAME_ADDRESS_METERS = 200
# duplicate_of는 겹쳐서 숨긴 가게를 사람이 확인하는 용도이며 DB에 넣지 않는다.
COLUMNS = ["source", "source_id", "name", "category", "source_category_code", "address",
           "latitude", "longitude", "searchable", "search_text",
           "image_url", "thumbnail_url", "image_license", "duplicate_of"]


def fetch_page(service_key, page):
    query = urllib.parse.urlencode({
        "serviceKey": service_key, "MobileOS": "ETC", "MobileApp": "sayroam", "_type": "json",
        "showflag": 1, "arrange": "D", "numOfRows": PAGE_SIZE, "pageNo": page})
    try:
        with urllib.request.urlopen(f"{TOUR_API}?{query}", timeout=60) as response:
            body = json.load(response)["response"]["body"]
        items = body["items"]["item"] if body["items"] else []
        return body["totalCount"], items
    except Exception as e:
        # 요청 URL에 서비스 키가 있어 오류 종류만 알린다.
        raise SystemExit(f"TourAPI 조회 실패: {page}쪽, {type(e).__name__}") from None


def fetch_tour_items(service_key):
    total, items = fetch_page(service_key, 1)
    for page in range(2, math.ceil(total / PAGE_SIZE) + 1):
        items += fetch_page(service_key, page)[1]
    if len({item["contentid"] for item in items}) != total:
        raise SystemExit(f"받은 장소가 전체 개수와 다릅니다: 전체 {total}, 받음 {len(items)}. 다시 실행하세요.")
    return items


def https(url):
    return re.sub(r"^http://", "https://", url or "")


def tour_place(item):
    """place에 넣을 수 없는 장소면 None을 준다."""
    latitude, longitude = float(item["mapy"] or 0), float(item["mapx"] or 0)
    in_korea = 32 <= latitude <= 39.5 and 124 <= longitude <= 132.5
    if item["contenttypeid"] not in CATEGORIES or not item["contentid"] or not in_korea:
        return None
    name = item["title"].strip()
    address = " ".join(part.strip() for part in (item["addr1"], item["addr2"]) if part and part.strip())
    image = https(item["firstimage"])
    return {
        "source": "TOUR", "source_id": item["contentid"], "name": name,
        "category": CATEGORIES[item["contenttypeid"]], "source_category_code": item["contenttypeid"],
        "address": address, "latitude": f"{latitude:.7f}", "longitude": f"{longitude:.7f}",
        "searchable": 1, "search_text": f"{name} {address}".strip(),
        "image_url": image, "thumbnail_url": https(item["firstimage2"]),
        "image_license": item["cpyrhtDivCd"] if image else "", "duplicate_of": ""}


def store_places(path):
    with open(path, encoding="utf-8", newline="") as file:
        for row in csv.DictReader(file, delimiter="\t", quoting=csv.QUOTE_NONE):
            yield {
                "source": "STORE", "source_id": row["id"], "name": row["name"],
                "category": row["category"], "source_category_code": row["industry_code"],
                "address": row["address"], "latitude": row["latitude"], "longitude": row["longitude"],
                "searchable": 1, "search_text": row["search_text"],
                "image_url": "", "thumbnail_url": "", "image_license": "", "duplicate_of": ""}


def name_key(name):
    """괄호 안의 글자, 띄어쓰기, 특수문자를 빼고 비교한다."""
    return re.sub(r"[^0-9a-z가-힣]", "", re.sub(r"\(.*?\)|\[.*?\]", "", name.lower()))


def road_address(address):
    """도로명과 건물 번호. 도로명주소가 아니면 None을 준다."""
    words = re.sub(r"[(),]", " ", address).split()
    found = None
    for road, number in zip(words, words[1:]):
        if re.search(r"(로|길)$", road) and re.fullmatch(r"\d+(-\d+)?", number):
            found = (road, number)
    return found


def distance_meters(a, b):
    lat_a, lon_a, lat_b, lon_b = (math.radians(float(value)) for value in
                                  (a["latitude"], a["longitude"], b["latitude"], b["longitude"]))
    return 6_371_000 * math.hypot(lat_b - lat_a, (lon_b - lon_a) * math.cos((lat_a + lat_b) / 2))


def is_same_place(tour, store, distance):
    if distance <= NEAR_METERS:
        return True
    road = road_address(store["address"])
    return distance <= SAME_ADDRESS_METERS and road is not None and road == road_address(tour["address"])


def hide_duplicates(tours, stores):
    """양쪽에 있는 장소는 사진이 있는 관광공사 쪽을 남기고, 가게의 동 이름과 업종은 검색 문장에 옮긴다."""
    tours_by_name = collections.defaultdict(list)
    for tour in tours:
        if name_key(tour["name"]):
            tours_by_name[name_key(tour["name"])].append(tour)

    nearest = {}
    for store in stores:
        distances = [(distance_meters(tour, store), tour) for tour in tours_by_name.get(name_key(store["name"]), [])]
        same = [pair for pair in distances if is_same_place(pair[1], store, pair[0])]
        if not same:
            continue
        distance, tour = min(same, key=lambda pair: pair[0])
        store["searchable"] = 0
        store["duplicate_of"] = f"TOUR:{tour['source_id']}"
        if tour["source_id"] not in nearest or distance < nearest[tour["source_id"]][0]:
            nearest[tour["source_id"]] = (distance, tour, store)

    for _, tour, store in nearest.values():
        words = tour["search_text"].split()
        added = [word for word in dict.fromkeys(store["search_text"].split()) if word not in words]
        tour["search_text"] = " ".join([tour["search_text"], *added])


def main():
    if len(sys.argv) != 3:
        raise SystemExit(__doc__)
    service_key = os.environ.get("APP_PLACE_TOUR_API_SERVICE_KEY")
    if not service_key:
        raise SystemExit("APP_PLACE_TOUR_API_SERVICE_KEY 환경변수를 설정하세요.")

    tours = [place for place in map(tour_place, fetch_tour_items(service_key)) if place]
    stores = list(store_places(sys.argv[1]))
    hide_duplicates(tours, stores)
    # 엑셀에서 한글이 깨지지 않게 BOM을 붙인다.
    with open(sys.argv[2], "w", encoding="utf-8-sig", newline="") as file:
        writer = csv.DictWriter(file, COLUMNS)
        writer.writeheader()
        writer.writerows(tours)
        writer.writerows(stores)
    hidden = sum(not store["searchable"] for store in stores)
    print(f"관광공사 {len(tours)}개, 가게 {len(stores)}개(겹쳐서 숨긴 가게 {hidden}개)")


if __name__ == "__main__":
    main()
