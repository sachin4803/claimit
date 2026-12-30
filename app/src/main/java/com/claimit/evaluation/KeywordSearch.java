package com.claimit.evaluation;

import com.claimit.evaluation.Scoring.Suggestion;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Method 1: the ordinary keyword search built into MySQL. */
@Component
@Profile("evaluate")
class KeywordSearch {

    private final JdbcTemplate jdbc;

    KeywordSearch(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Fills a temporary search table with the given items, replacing what was there. */
    void load(Map<String, String> textById) {
        remove();
        jdbc.execute("CREATE TABLE evaluation_items (item_id VARCHAR(20) PRIMARY KEY, words TEXT NOT NULL, "
                + "FULLTEXT (words)) ENGINE=InnoDB");
        textById.forEach((id, text) -> jdbc.update("INSERT INTO evaluation_items VALUES (?, ?)", id, text));
    }

    List<Suggestion> search(String text) {
        return jdbc.query("SELECT item_id, MATCH (words) AGAINST (?) AS score FROM evaluation_items "
                        + "WHERE MATCH (words) AGAINST (?) ORDER BY score DESC, item_id LIMIT " + Scoring.TOP,
                (row, number) -> new Suggestion(row.getString("item_id"), row.getDouble("score")), text, text);
    }

    void remove() {
        jdbc.execute("DROP TABLE IF EXISTS evaluation_items");
    }
}
