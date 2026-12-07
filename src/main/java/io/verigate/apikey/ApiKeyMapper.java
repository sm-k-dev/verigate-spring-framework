package io.verigate.apikey;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;
import java.util.List;

/** Every tenant-facing query takes tenantId explicitly — there is no "find by id" without it. */
@Mapper
public interface ApiKeyMapper {

    String COLUMNS = "k.id, k.tenant_id, k.name, k.key_prefix, k.scopes, k.rate_per_minute, k.status, "
            + "k.expires_at, k.created_at, k.last_used_at";

    @Select("SELECT " + COLUMNS + " FROM api_key k WHERE k.tenant_id = #{tenantId} ORDER BY k.id DESC")
    List<ApiKey> findAllByTenant(String tenantId);

    @Select("SELECT " + COLUMNS + " FROM api_key k WHERE k.tenant_id = #{tenantId} AND k.id = #{id}")
    ApiKey findByTenantAndId(String tenantId, long id);

    /** Used only by the API key filter (no tenant yet — the key IS the tenant credential). */
    @Select("SELECT " + COLUMNS + ", t.status AS tenant_status FROM api_key k JOIN tenant t ON t.id = k.tenant_id"
            + " WHERE k.key_hash = #{keyHash}")
    ApiKey findByHash(String keyHash);

    @Insert("""
            INSERT INTO api_key (tenant_id, name, key_prefix, key_hash, scopes, rate_per_minute, status, expires_at)
            VALUES (#{tenantId}, #{name}, #{keyPrefix}, #{keyHash}, #{scopes}, #{ratePerMinute}, 'ACTIVE', #{expiresAt})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    void insert(NewApiKey key);

    @Update("UPDATE api_key SET status = 'REVOKED' WHERE tenant_id = #{tenantId} AND id = #{id}")
    int revoke(String tenantId, long id);

    @Update("""
            UPDATE api_key SET key_prefix = #{keyPrefix}, key_hash = #{keyHash}, expires_at = #{expiresAt}
             WHERE tenant_id = #{tenantId} AND id = #{id} AND status = 'ACTIVE'
            """)
    int rotate(String tenantId, long id, String keyPrefix, String keyHash, LocalDate expiresAt);

    @Update("UPDATE api_key SET last_used_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    void touch(long id);

    @Select("SELECT COUNT(*) FROM api_key")
    long countAll();

    /** Insert parameter object (mutable so MyBatis can write back the generated id). */
    class NewApiKey {
        public Long id;
        public String tenantId;
        public String name;
        public String keyPrefix;
        public String keyHash;
        public String scopes;
        public int ratePerMinute;
        public LocalDate expiresAt;
    }
}
