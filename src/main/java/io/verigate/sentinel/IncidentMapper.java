package io.verigate.sentinel;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 조직 단위 조회에는 tenantId가 필수.
 * tenantId 없이 사건을 찾는 메서드는 만들지 않는다.
 */
@Mapper
public interface IncidentMapper {

    /**
     * 규칙이 이미 있으면 아무것도 하지 않는다 (서버를 다시 시작해도 안전).
     */
    @Insert("""
            INSERT INTO detection_rule (id, name, description)
            SELECT #{id}, #{name}, #{description}
            WHERE NOT EXISTS (SELECT 1 FROM detection_rule WHERE id = #{id})
            """)
    int insertRuleIfAbsent(String id, String name, String description);

    @Insert("""
            INSERT INTO incident (incident_no, tenant_id, rule_id, severity, title)
            VALUES (#{incidentNo}, #{tenantId}, #{ruleId}, #{severity}, #{title})
            """)
    void insert(String incidentNo, String tenantId, String ruleId, String severity, String title);

    @Select("""
            SELECT id, incident_no, tenant_id, rule_id, severity, title, status, created_at, resolved_at
            FROM incident WHERE tenant_id = #{tenantId} ORDER BY id DESC LIMIT #{limit}
            """)
    List<Incident> findRecentByTenant(String tenantId, int limit);

    /**
     * 규칙이 켜져 있으면 true, 꺼져 있으면 false. 규칙 행이 없으면 null.
     */
    @Select("SELECT enabled FROM detection_rule WHERE id = #{ruleId}")
    Boolean isRuleEnabled(String ruleId);
}
