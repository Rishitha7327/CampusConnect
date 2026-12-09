package com.campusconnect.workspace.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Objects;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class OpportunitySkillsRepository {

    private final JdbcTemplate jdbc;

    public OpportunitySkillsRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc must not be null");
    }

    public Map<Long, List<String>> findByOpportunityIds(List<Long> opportunityIds) {
        if (opportunityIds.isEmpty()) {
            return Map.of();
        }
        String placeholders = String.join(", ", java.util.Collections.nCopies(
                opportunityIds.size(), "?"));
        String sql = """
                select opportunity_id, skill_name
                from opportunity_skills
                where opportunity_id in (%s)
                order by skill_name
                """.formatted(placeholders);
        Map<Long, List<String>> skills = jdbc.query(
                sql,
                resultSet -> {
                    Map<Long, List<String>> values = new HashMap<>();
                    while (resultSet.next()) {
                        values.computeIfAbsent(
                                        resultSet.getLong("opportunity_id"),
                                        ignored -> new ArrayList<>())
                                .add(resultSet.getString("skill_name"));
                    }
                    return values;
                },
                opportunityIds.toArray());
        skills.replaceAll((id, names) -> List.copyOf(names));
        return Map.copyOf(skills);
    }

    public void replaceForOpportunity(Long opportunityId, List<String> skills) {
        jdbc.update("delete from opportunity_skills where opportunity_id = ?", opportunityId);
        for (String skill : skills) {
            jdbc.update(
                    "insert into opportunity_skills (opportunity_id, skill_name) values (?, ?)",
                    opportunityId,
                    skill);
        }
    }
}
