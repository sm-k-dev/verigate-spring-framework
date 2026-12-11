package io.verigate.common.audit;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface AuditMapper {

    @Insert("""
            INSERT INTO audit_log (tenant_id, actor, action, result, target, request_id, ip)
            VALUES (#{tenantId}, #{actor}, #{action}, #{result}, #{target}, #{requestId}, #{ip})
            """)
    void insert(String tenantId, String actor, String action, String result, String target,
                String requestId, String ip);

    /** 조직 단위 조회. 다른 조직의 기록이 섞이지 않도록 tenantId는 필수다. */
    @Select("""
            SELECT id, tenant_id, actor, action, result, target, request_id, ip, created_at
            FROM audit_log WHERE tenant_id = #{tenantId} ORDER BY id DESC LIMIT #{limit}
            """)
    List<AuditEntry> findRecentByTenant(String tenantId, int limit);
}
