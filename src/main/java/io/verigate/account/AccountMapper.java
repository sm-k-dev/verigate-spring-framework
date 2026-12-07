package io.verigate.account;

import io.verigate.common.security.VerigateUser;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AccountMapper {

    @Select("""
            SELECT a.id AS accountId, a.email, a.password_hash AS passwordHash, a.display_name AS displayName,
                   a.title, a.role, a.tenant_id AS tenantId, t.org_name AS orgName, t.plan,
                   (a.enabled AND t.status = 'ACTIVE') AS enabled
              FROM account a JOIN tenant t ON t.id = a.tenant_id
             WHERE a.email = #{email}
            """)
    VerigateUser findLoginByEmail(String email);

    @Select("SELECT COUNT(*) > 0 FROM account WHERE email = #{email}")
    boolean existsByEmail(String email);

    @Select("SELECT COUNT(*) > 0 FROM tenant WHERE org_name = #{orgName}")
    boolean existsTenantByOrgName(String orgName);

    @Insert("INSERT INTO tenant (id, org_name, plan) VALUES (#{id}, #{orgName}, #{plan})")
    void insertTenant(String id, String orgName, String plan);

    @Insert("""
            INSERT INTO account (tenant_id, email, password_hash, display_name, title, role)
            VALUES (#{tenantId}, #{email}, #{passwordHash}, #{displayName}, #{title}, #{role})
            """)
    void insertAccount(String tenantId, String email, String passwordHash, String displayName, String title, String role);
}
