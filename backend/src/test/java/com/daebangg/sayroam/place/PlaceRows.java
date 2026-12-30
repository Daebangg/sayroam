package com.daebangg.sayroam.place;

import com.daebangg.sayroam.place.domain.PlaceCategory;
import org.springframework.jdbc.core.JdbcTemplate;

/** 검색용 place 행을 넣는다. searchable·search_text·popularity는 적재할 때만 채우는 값이라 SQL로 넣는다. 만든 장소의 source_id를 준다. */
public final class PlaceRows {
    private final JdbcTemplate jdbc;
    private int sequence;

    public PlaceRows(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public String store(String name, PlaceCategory category, String address, double latitude, double longitude) {
        return insert("STORE", name, category, address, latitude, longitude, name, true, 0);
    }

    public String storeWithText(String name, String searchText, double latitude, double longitude) {
        return insert("STORE", name, PlaceCategory.RESTAURANT, null, latitude, longitude, searchText, true, 0);
    }

    public String tour(String name, PlaceCategory category, String address, double latitude, double longitude,
                       int popularity) {
        return insert("TOUR", name, category, address, latitude, longitude, name, true, popularity);
    }

    public String hidden(String source, String name, double latitude, double longitude) {
        return insert(source, name, PlaceCategory.ATTRACTION, null, latitude, longitude, name, false, 0);
    }

    private String insert(String source, String name, PlaceCategory category, String address, double latitude,
                          double longitude, String searchText, boolean searchable, int popularity) {
        String sourceId = "P" + ++sequence;
        jdbc.update("""
                INSERT INTO place (source, source_id, name, category, source_category_code, address, latitude, longitude,
                                   searchable, search_text, popularity, thumbnail_url, created_at, updated_at)
                VALUES (?, ?, ?, ?, 'I2', ?, ?, ?, ?, ?, ?, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
                """, source, sourceId, name, category.name(), address, latitude, longitude, searchable, searchText,
                popularity, "https://example.com/" + sourceId + ".jpg");
        return sourceId;
    }
}
