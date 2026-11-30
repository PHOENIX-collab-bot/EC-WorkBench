package com.ec.workbench.module.rbac.mapper;

import com.ec.workbench.module.rbac.entity.SysRole;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysRoleMapper {

    @Select("SELECT r.role_code FROM sys_role r JOIN sys_user_role ur ON ur.role_id = r.id " +
            "WHERE ur.user_id = #{userId} AND ur.merchant_id = 1 AND r.merchant_id = 1 " +
            "AND r.status = 1 AND r.is_deleted = 0")
    List<String> selectRoleCodesByUserId(@Param("userId") Long userId);

    @Select("SELECT COUNT(1) FROM sys_role target "
            + "WHERE target.merchant_id = 1 AND target.id = #{roleId} "
            + "AND target.status = 1 AND target.is_deleted = 0 "
            + "AND NOT EXISTS (SELECT 1 FROM sys_role_menu target_rm "
            + "JOIN sys_menu target_menu ON target_menu.id = target_rm.menu_id "
            + "WHERE target_rm.merchant_id = 1 AND target_rm.role_id = target.id "
            + "AND target_menu.merchant_id = 1 AND target_menu.status = 1 "
            + "AND target_menu.is_deleted = 0 AND target_menu.perms IS NOT NULL "
            + "AND target_menu.perms <> '' AND NOT EXISTS (SELECT 1 FROM sys_user_role actor_ur "
            + "JOIN sys_role_menu actor_rm ON actor_rm.role_id = actor_ur.role_id "
            + "JOIN sys_role actor_role ON actor_role.id = actor_ur.role_id "
            + "JOIN sys_menu actor_menu ON actor_menu.id = actor_rm.menu_id "
            + "WHERE actor_ur.merchant_id = 1 AND actor_ur.user_id = #{operatorId} "
            + "AND actor_rm.merchant_id = 1 AND actor_role.merchant_id = 1 "
            + "AND actor_role.status = 1 AND actor_role.is_deleted = 0 "
            + "AND actor_menu.merchant_id = 1 AND actor_menu.status = 1 "
            + "AND actor_menu.is_deleted = 0 AND actor_menu.perms = target_menu.perms))")
    long countAssignableRole(@Param("roleId") Long roleId, @Param("operatorId") Long operatorId);

    @Select("SELECT * FROM sys_role WHERE merchant_id = 1 AND is_deleted = 0 ORDER BY id DESC")
    List<SysRole> selectAll();

    @Delete("DELETE FROM sys_user_role WHERE merchant_id = 1 AND user_id = #{userId}")
    int deleteUserRoles(@Param("userId") Long userId);

    @Insert("INSERT INTO sys_user_role (merchant_id, user_id, role_id, created_by) VALUES (1, #{userId}, #{roleId}, #{createdBy})")
    int insertUserRole(@Param("userId") Long userId, @Param("roleId") Long roleId, @Param("createdBy") Long createdBy);
}
