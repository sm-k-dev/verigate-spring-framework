package io.verigate.common.audit;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AuditMapper {

    @Insert("INSERT INTO audit_log (tenant_id, actor, action, target) VALUES (#{tenantId}, #{actor}, #{action}, #{target})")
    void insert(String tenantId, String actor, String action, String target);
}
