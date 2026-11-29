package com.just.critter.support.security;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.just.critter.domain.model.SysUser;
import com.just.critter.domain.model.SysUserRole;
import com.just.critter.mapper.SysUserMapper;
import com.just.critter.mapper.SysUserRoleMapper;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * 请求期身份解析：角色以数据库当前授权为准，而不是登录时写进 JWT 的快照。
 *
 * <p>身份审批通过后旧访问令牌仍然有效，若鉴权只读令牌里的 roles，会出现
 * “个人中心已经显示志愿者/认养人，但业务接口仍返回 20003”的错位。这里每次
 * 认证请求按 user_id 重新读取主角色与 GRANTED 叠加角色，审批立即生效。
 */
@Component
public class IdentityResolver {

    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;

    public IdentityResolver(SysUserMapper userMapper, SysUserRoleMapper userRoleMapper) {
        this.userMapper = userMapper;
        this.userRoleMapper = userRoleMapper;
    }

    public Optional<ResolvedIdentity> resolve(long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            return Optional.empty();
        }

        Set<String> roles = new LinkedHashSet<>();
        if (user.getPrimaryRole() != null && !user.getPrimaryRole().isBlank()) {
            roles.add(user.getPrimaryRole());
        }
        LocalDateTime now = LocalDateTime.now();
        List<SysUserRole> extra = userRoleMapper.selectList(Wrappers.<SysUserRole>lambdaQuery()
                .eq(SysUserRole::getUserId, userId)
                .eq(SysUserRole::getStatus, "GRANTED")
                .isNotNull(SysUserRole::getGrantedAt)
                .and(w -> w.isNull(SysUserRole::getExpireAt).or().gt(SysUserRole::getExpireAt, now)));
        extra.forEach(item -> roles.add(item.getRoleCode()));

        return Optional.of(new ResolvedIdentity(user.getPrimaryRole(), roles));
    }

    public record ResolvedIdentity(String primaryRole, Set<String> roles) {
    }
}
