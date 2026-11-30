package com.ec.workbench.module.auth.mapper;

import com.ec.workbench.module.auth.entity.RefreshToken;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface RefreshTokenMapper {
    @Select("SELECT * FROM sys_refresh_token WHERE merchant_id = 1 AND token_hash = #{tokenHash} LIMIT 1")
    RefreshToken selectByHash(@Param("tokenHash") String tokenHash);

    @Select("SELECT COUNT(1) > 0 FROM sys_refresh_token "
            + "WHERE merchant_id = 1 AND id = #{sessionId} AND user_id = #{userId} "
            + "AND revoked_at IS NULL AND expires_at > CURRENT_TIMESTAMP")
    boolean isActive(@Param("sessionId") Long sessionId, @Param("userId") Long userId);

    @Update("UPDATE sys_refresh_token SET revoked_at = CURRENT_TIMESTAMP "
            + "WHERE merchant_id = 1 AND family_id = #{familyId} AND revoked_at IS NULL")
    int revokeFamily(@Param("familyId") String familyId);

    @Insert("INSERT INTO sys_refresh_token "
            + "(merchant_id, user_id, family_id, token_hash, expires_at, replaced_by_hash) "
            + "VALUES (1, #{userId}, #{familyId}, #{tokenHash}, #{expiresAt}, #{replacedByHash})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(RefreshToken token);

    @Update("UPDATE sys_refresh_token SET revoked_at = CURRENT_TIMESTAMP, "
            + "replaced_by_hash = #{replacementHash}, last_used_at = CURRENT_TIMESTAMP "
            + "WHERE merchant_id = 1 AND id = #{id} AND revoked_at IS NULL "
            + "AND expires_at > CURRENT_TIMESTAMP")
    int revokeAndReplace(@Param("id") Long id, @Param("replacementHash") String replacementHash);

    @Update("UPDATE sys_refresh_token SET revoked_at = CURRENT_TIMESTAMP, last_used_at = CURRENT_TIMESTAMP "
            + "WHERE merchant_id = 1 AND token_hash = #{tokenHash} AND revoked_at IS NULL")
    int revokeByHash(@Param("tokenHash") String tokenHash);

    @Update("UPDATE sys_refresh_token SET revoked_at = CURRENT_TIMESTAMP, last_used_at = CURRENT_TIMESTAMP "
            + "WHERE merchant_id = 1 AND user_id = #{userId} AND revoked_at IS NULL")
    int revokeByUserId(@Param("userId") Long userId);
}
