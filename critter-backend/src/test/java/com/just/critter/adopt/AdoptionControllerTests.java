package com.just.critter.adopt;

import com.just.critter.adopt.domain.AdoptionPeriod;
import com.just.critter.adopt.domain.AdoptionStatus;
import com.just.critter.adopt.service.AdoptionApplicationService;
import com.just.critter.adopt.service.CreatedAdoption;
import com.just.critter.support.security.JwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AdoptionControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private AdoptionApplicationService adoptionApplicationService;

    @Test
    @DisplayName("登录用户提交申请：从鉴权上下文取用户并返回待审核单")
    void createUsesAuthenticatedUserAndReturnsPendingAdoption() throws Exception {
        when(adoptionApplicationService.create(any(), eq(1001L)))
                .thenReturn(new CreatedAdoption(
                        "AD20261121003", AdoptionStatus.PENDING_AUDIT, 3000, AdoptionPeriod.MONTH));

        mockMvc.perform(post("/api/v1/adoptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "animalCode": "CAT-2026-031",
                                  "planId": 2,
                                  "promiseAccepted": true,
                                  "contact": "13800000000",
                                  "remark": "希望定期看照片"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.adoptionNo").value("AD20261121003"))
                .andExpect(jsonPath("$.data.status").value("PENDING_AUDIT"))
                .andExpect(jsonPath("$.data.amount").value(3000))
                .andExpect(jsonPath("$.data.period").value("MONTH"));

        verify(adoptionApplicationService).create(any(), eq(1001L));
    }

    @Test
    @DisplayName("仅 STUDENT 身份直调认养接口：403/20003，且不进入服务层")
    void studentWithoutAdopterOrVolunteerRoleIsRejected() throws Exception {
        String studentToken = jwtService.issueAccess(
                2001L, "2023019002", "STUDENT", Set.of("STUDENT"), "测试环境").token();

        mockMvc.perform(post("/api/v1/adoptions")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "animalCode": "CAT-2026-031",
                                  "planId": 2,
                                  "promiseAccepted": true,
                                  "contact": "13800000000",
                                  "remark": "越权测试"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(20003));

        verifyNoInteractions(adoptionApplicationService);
    }

    @Test
    @DisplayName("仅 VOLUNTEER 身份直调认养接口：403/20003，必须先获批 ADOPTER")
    void volunteerWithoutAdopterRoleIsRejected() throws Exception {
        String volunteerToken = jwtService.issueAccess(
                2003L, "2023019003", "STUDENT", Set.of("STUDENT", "VOLUNTEER"), "测试环境").token();

        mockMvc.perform(post("/api/v1/adoptions")
                        .header("Authorization", "Bearer " + volunteerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "animalCode": "CAT-2026-031",
                                  "planId": 2,
                                  "promiseAccepted": true,
                                  "contact": "13800000000",
                                  "remark": "志愿者越权测试"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(20003));

        verifyNoInteractions(adoptionApplicationService);
    }
}
