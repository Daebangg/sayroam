"""place의 주소와 좌표(TSV)로 지역 표를 만든다. 사용법: python3 build-regions.py <주소·위도·경도 TSV> <만들 TSV>"""
import re
import statistics
import sys

# 이보다 장소가 적은 지역은 표에 넣지 않는다.
MIN_PLACES = 100
SHORT_PROVINCES = {"충청북도": "충북", "충청남도": "충남", "전북특별자치도": "전북", "경상북도": "경북", "경상남도": "경남"}
OTHER_NAMES = {
    "강원": ["강원도"], "충북": ["충청북도"], "충남": ["충청남도"], "전북": ["전라북도"], "전남": ["전라남도"],
    "경북": ["경상북도"], "경남": ["경상남도"], "제주": ["제주도"], "경기": ["경기도"], "세종": ["세종시"]}
ISLAND_NAMES = {"거제시": "거제도", "남해군": "남해도", "울릉군": "울릉도", "강화군": "강화도"}
METROPOLITAN_CITIES = ["서울", "부산", "대구", "인천", "광주", "대전", "울산"]
GWANGJU_DISTRICTS = ["동구", "서구", "남구", "북구", "광산구"]


def region_path(address):
    """RegionPath.from과 같은 규칙으로 읽는다. 한쪽을 바꾸면 다른 쪽도 바꾼다."""
    words = re.sub(r"^세종특별자치시 (?!세종)", "세종특별자치시 세종특별자치시 ", address).split()[:3]
    if not words:
        return []
    merged_gwangju = words[0].startswith("전남광주") and words[1:2] and words[1] in GWANGJU_DISTRICTS
    path = ["광주" if merged_gwangju else SHORT_PROVINCES.get(words[0], words[0][:2])]
    if len(words) > 1 and re.fullmatch(r"[가-힣]*[시군구]", words[1]):
        path.append(words[1])
    if len(words) > 2 and re.fullmatch(r"[가-힣]*[구읍]", words[2]):
        path.append(words[2])
    return path


def names(path):
    name = path[-1]
    if len(path) > 1:
        found = {name, name[:-1], *([ISLAND_NAMES[name]] if name in ISLAND_NAMES else [])}
    elif name in METROPOLITAN_CITIES:
        found = {name, f"{name}시", f"{name}광역시", *(["서울특별시"] if name == "서울" else [])}
    else:
        found = {name, *OTHER_NAMES.get(name, [])}
    return sorted(word for word in found if len(word) > 1)


def main():
    if len(sys.argv) != 3:
        raise SystemExit(__doc__)
    places = {}
    with open(sys.argv[1], encoding="utf-8") as file:
        for line in file:
            address, latitude, longitude = line.rstrip("\n").split("\t")
            path = region_path(address)
            for depth in range(1, len(path) + 1):
                places.setdefault(tuple(path[:depth]), []).append((float(latitude), float(longitude)))
    regions = {path: found for path, found in sorted(places.items()) if len(found) >= MIN_PLACES}
    with open(sys.argv[2], "w", encoding="utf-8") as file:
        for path, found in regions.items():
            latitude = statistics.median(place[0] for place in found)
            longitude = statistics.median(place[1] for place in found)
            file.write(f"{','.join(names(path))}\t{' '.join(path)}\t{latitude:.5f}\t{longitude:.5f}\t{len(found)}\n")
    print(f"지역 {len(regions)}개")


if __name__ == "__main__":
    main()
