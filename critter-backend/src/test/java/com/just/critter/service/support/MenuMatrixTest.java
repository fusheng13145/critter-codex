package com.just.critter.service.support;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 角色-菜单矩阵（《功能分析说明书》§2、成员任务 §1.5）：
 * 学生看不到后台与统计；认养与志愿菜单常驻，但写操作按叠加身份门控。
 */
class MenuMatrixTest {

    @Test
    @DisplayName("学生可见志愿菜单但无报名权，与认养专区同样按页面内身份门控")
    void student_menus() {
        Set<String> menus = MenuMatrix.menusFor(Set.of("STUDENT"));
        Set<String> apis = MenuMatrix.apisFor(Set.of("STUDENT"));

        assertThat(menus).containsExactly("home", "archive", "adopt", "report", "fund",
                "volunteer", "notice", "content", "me");
        assertThat(menus).doesNotContain("admin", "stats", "medical");
        assertThat(apis).doesNotContain("task:join", "adoption:apply");
    }

    @Test
    @DisplayName("系统管理员有后台，但接口权限里没有 adoption:audit / expense:review")
    void system_admin_has_no_business_audit() {
        Set<String> menus = MenuMatrix.menusFor(Set.of("SYSTEM_ADMIN"));
        Set<String> apis = MenuMatrix.apisFor(Set.of("SYSTEM_ADMIN"));

        assertThat(menus).contains("admin", "stats");
        assertThat(menus).doesNotContain("archive", "fund", "content");
        assertThat(apis).contains("dict:write", "log:read", "user:manage");
        assertThat(apis).doesNotContain("adoption:audit", "expense:review", "expense:write");
    }

    @Test
    @DisplayName("认养申请只按 ADOPTER 身份开放：STUDENT/VOLUNTEER 无 adoption:apply，仅 ADOPTER 有")
    void adoption_apply_requires_identity() {
        assertThat(MenuMatrix.apisFor(Set.of("STUDENT"))).doesNotContain("adoption:apply");
        assertThat(MenuMatrix.apisFor(Set.of("ADOPTER"))).contains("adoption:apply");
        assertThat(MenuMatrix.apisFor(Set.of("VOLUNTEER"))).doesNotContain("adoption:apply");
        assertThat(MenuMatrix.apisFor(Set.of("STUDENT", "VOLUNTEER"))).doesNotContain("adoption:apply");
        assertThat(MenuMatrix.apisFor(Set.of("STUDENT", "ADOPTER", "VOLUNTEER"))).contains("adoption:apply");
    }

    @Test
    @DisplayName("校园公告是公开内容：五类角色都有，消息中心仍只按自己的菜单码下发")
    void notice_is_public_content_for_all_roles() {
        for (String role : new String[]{"STUDENT", "ADOPTER", "VOLUNTEER", "ANIMAL_ADMIN", "SYSTEM_ADMIN", "SYS_ADMIN"}) {
            assertThat(MenuMatrix.menusOf(role))
                    .as("角色 %s 的校园公告菜单", role)
                    .contains("notice");
        }
        assertThat(MenuMatrix.menusOf("SYSTEM_ADMIN")).doesNotContain("content");
        assertThat(MenuMatrix.menusOf("STUDENT")).contains("content");
    }

    @Test
    @DisplayName("动物管理员有业务审核权，没有后台权限")
    void animal_admin_has_business_audit() {
        Set<String> menus = MenuMatrix.menusFor(Set.of("ANIMAL_ADMIN"));
        Set<String> apis = MenuMatrix.apisFor(Set.of("ANIMAL_ADMIN"));

        assertThat(menus).contains("medical", "stats").doesNotContain("admin");
        assertThat(apis).contains("adoption:audit", "expense:review", "report:accept")
                .doesNotContain("dict:write", "user:manage");
    }

    @Test
    @DisplayName("叠加身份取并集：学生 + 志愿者多出任务大厅")
    void roles_are_additive() {
        Set<String> menus = MenuMatrix.menusFor(Set.of("STUDENT", "VOLUNTEER"));
        Set<String> apis = MenuMatrix.apisFor(Set.of("STUDENT", "VOLUNTEER"));

        assertThat(menus).contains("volunteer", "home");
        assertThat(apis).contains("task:join", "report:write");
    }

    @Test
    @DisplayName("系统管理员两个码等价：SYS_ADMIN（文档）与 SYSTEM_ADMIN（历史种子）")
    void system_admin_alias() {
        Set<String> legacy = MenuMatrix.menusFor(Set.of("SYSTEM_ADMIN"));
        Set<String> documented = MenuMatrix.menusFor(Set.of("SYS_ADMIN"));

        assertThat(documented).isEqualTo(legacy).contains("admin");
        assertThat(MenuMatrix.roleLabel("SYS_ADMIN")).isEqualTo("系统管理员");
        assertThat(MenuMatrix.roleLabel("SYSTEM_ADMIN")).isEqualTo("系统管理员");
    }

    @Test
    @DisplayName("菜单顺序与原型侧栏一致，前端不再排序")
    void menu_order_matches_prototype() {
        Set<String> menus = MenuMatrix.menusFor(Set.of("ANIMAL_ADMIN"));

        assertThat(menus).containsExactly("home", "archive", "adopt", "report", "fund",
                "medical", "volunteer", "notice", "content", "stats", "me");
    }
}
