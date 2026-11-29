package com.just.critter.service.user;

import com.just.critter.domain.model.SysUserRole;
import com.just.critter.mapper.SysLogMapper;
import com.just.critter.mapper.SysUserMapper;
import com.just.critter.mapper.SysUserRoleMapper;
import com.just.critter.service.auth.AuthService;
import com.just.critter.support.cache.KeyValueStore;
import com.just.critter.support.log.AuditLogService;
import com.just.critter.support.security.AesCipher;
import com.just.critter.support.security.AuthContext;
import com.just.critter.support.security.CurrentUser;
import com.just.critter.support.security.PasswordHasher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 身份审批：临时授权通过时写入 24 小时过期时间；长期授权不留 expire_at。
 */
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private SysUserMapper userMapper;
    @Mock
    private SysUserRoleMapper userRoleMapper;
    @Mock
    private SysLogMapper logMapper;
    @Mock
    private PasswordHasher passwordHasher;
    @Mock
    private AesCipher aesCipher;
    @Mock
    private AuthService authService;
    @Mock
    private AuditLogService auditLog;
    @Mock
    private KeyValueStore store;

    private UserService service;

    @BeforeEach
    void setUp() {
        service = new UserService(userMapper, userRoleMapper, logMapper, passwordHasher, aesCipher,
                authService, auditLog, store);
        AuthContext.set(new CurrentUser(99L, "2023010102", "沈听澜", "SYSTEM_ADMIN",
                Set.of("SYSTEM_ADMIN"), "信息学院", "jwt-test", Instant.now().plusSeconds(3600)));
    }

    @AfterEach
    void tearDown() {
        AuthContext.clear();
    }

    private SysUserRole pendingRow() {
        SysUserRole row = new SysUserRole();
        row.setId(7L);
        row.setRoleCode("VOLUNTEER");
        row.setStatus("PENDING");
        row.setApplyReason("希望参与校园巡逻");
        row.setCreatedAt(LocalDateTime.now().minusHours(1));
        return row;
    }

    @Test
    @DisplayName("临时授权通过：写入约 24 小时后的 expireAt 并随视图回传")
    void approveTemporaryGrantsExpiry() {
        SysUserRole row = pendingRow();
        SysUserRole granted = pendingRow();
        LocalDateTime expireAt = LocalDateTime.now().plusHours(24);
        granted.setStatus("GRANTED");
        granted.setExpireAt(expireAt);
        when(userRoleMapper.selectById(7L)).thenReturn(row, granted);
        when(userRoleMapper.updateById(any(SysUserRole.class))).thenReturn(1);

        var view = service.reviewApplication(7L, true, null, true);

        ArgumentCaptor<SysUserRole> patch = ArgumentCaptor.forClass(SysUserRole.class);
        verify(userRoleMapper).updateById(patch.capture());
        assertThat(patch.getValue().getStatus()).isEqualTo("GRANTED");
        assertThat(patch.getValue().getExpireAt()).isNotNull();
        assertThat(patch.getValue().getExpireAt()).isBetween(
                LocalDateTime.now().plusHours(23).minusMinutes(1),
                LocalDateTime.now().plusHours(24).plusMinutes(5));
        assertThat(view.expireAt()).isEqualTo(expireAt);
    }

    @Test
    @DisplayName("长期授权通过：不写 expireAt")
    void approvePermanentKeepsExpiryNull() {
        SysUserRole row = pendingRow();
        SysUserRole granted = pendingRow();
        granted.setStatus("GRANTED");
        when(userRoleMapper.selectById(7L)).thenReturn(row, granted);
        when(userRoleMapper.updateById(any(SysUserRole.class))).thenReturn(1);

        var view = service.reviewApplication(7L, true, null, false);

        ArgumentCaptor<SysUserRole> patch = ArgumentCaptor.forClass(SysUserRole.class);
        verify(userRoleMapper).updateById(patch.capture());
        assertThat(patch.getValue().getExpireAt()).isNull();
        assertThat(view.expireAt()).isNull();
    }
}
