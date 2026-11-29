package com.just.critter.support.security;

import com.just.critter.domain.model.SysUser;
import com.just.critter.domain.model.SysUserRole;
import com.just.critter.mapper.SysUserMapper;
import com.just.critter.mapper.SysUserRoleMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IdentityResolverTest {

    @Mock
    private SysUserMapper userMapper;

    @Mock
    private SysUserRoleMapper userRoleMapper;

    private IdentityResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new IdentityResolver(userMapper, userRoleMapper);
    }

    @Test
    @DisplayName("角色以数据库当前授权为准：旧令牌里的 STUDENT 不覆盖已授予的 VOLUNTEER")
    void resolvesCurrentGrantedRolesFromDatabase() {
        SysUser user = new SysUser();
        user.setId(7L);
        user.setPrimaryRole("STUDENT");
        when(userMapper.selectById(7L)).thenReturn(user);

        SysUserRole volunteer = new SysUserRole();
        volunteer.setRoleCode("VOLUNTEER");
        volunteer.setStatus("GRANTED");
        volunteer.setGrantedAt(LocalDateTime.now().minusDays(1));
        when(userRoleMapper.selectList(any())).thenReturn(List.of(volunteer));

        Optional<IdentityResolver.ResolvedIdentity> identity = resolver.resolve(7L);

        assertThat(identity).isPresent();
        assertThat(identity.orElseThrow().primaryRole()).isEqualTo("STUDENT");
        assertThat(identity.orElseThrow().roles()).containsExactly("STUDENT", "VOLUNTEER");
    }

    @Test
    @DisplayName("账号不存在时返回空，由调用方决定是否回退")
    void returnsEmptyWhenUserMissing() {
        when(userMapper.selectById(404L)).thenReturn(null);

        assertThat(resolver.resolve(404L)).isEmpty();
    }
}
