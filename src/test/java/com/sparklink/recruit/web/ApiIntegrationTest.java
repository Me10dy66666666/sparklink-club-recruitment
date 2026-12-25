package com.sparklink.recruit.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void publicCatalogAndHealthWork() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Trace-Id"))
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("sparklink"))
                .andExpect(jsonPath("$.checks.database").value("UP"))
                .andExpect(jsonPath("$.checks.ai").value("FALLBACK_ONLY"));

        JsonNode meta = getJson("/api/meta");
        assertThat(meta.at("/stats/clubs").asLong()).isEqualTo(8);
        assertThat(meta.at("/stats/openRecruitments").asLong()).isEqualTo(11);
        assertThat(meta.at("/stats/students").asLong()).isEqualTo(2);
        assertThat(meta.at("/ai/mode").asText()).isEqualTo("FALLBACK_ONLY");

        JsonNode artClubs = getJson("/api/clubs", "category", "ART");
        assertThat(artClubs).hasSize(2);
        assertThat(artClubs.get(0).get("name").asText()).isEqualTo("拾光吉他社");
        assertThat(artClubs.get(1).get("name").asText()).isEqualTo("野火戏剧社");

        JsonNode guitarClubs = getJson("/api/clubs", "q", "吉他");
        assertThat(guitarClubs).hasSize(1);
        assertThat(guitarClubs.get(0).get("openRecruitmentCount").asLong()).isEqualTo(2);

        JsonNode techRecruitments = getJson("/api/recruitments", "category", "TECH", "q", "全栈");
        assertThat(techRecruitments).hasSize(1);
        assertThat(techRecruitments.get(0).get("title").asText()).isEqualTo("全栈开发组新成员");

        JsonNode openRecruitments = getJson("/api/recruitments");
        long accepting = 0;
        for (JsonNode recruitment : openRecruitments) {
            if (recruitment.get("accepting").asBoolean()) {
                accepting++;
            }
        }
        assertThat(openRecruitments).hasSize(12);
        assertThat(accepting).isEqualTo(11);

        JsonNode closedRecruitments = getJson("/api/recruitments", "status", "CLOSED");
        assertThat(closedRecruitments).hasSize(1);
        assertThat(closedRecruitments.get(0).get("title").asText()).isEqualTo("冬日音乐会志愿者");
        assertThat(closedRecruitments.get(0).get("accepting").asBoolean()).isFalse();

        mockMvc.perform(get("/api/clubs/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CLUB_NOT_FOUND"));
        mockMvc.perform(get("/api/clubs").param("category", "NOPE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void registerLoginAndLogoutFlow() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        Csrf csrf = fetchCsrf();
        String weakBody = objectMapper.writeValueAsString(Map.of(
                "username", "newbie01", "password", "abc", "displayName", "新同学", "email", "not-an-email"));
        mockMvc.perform(withCsrf(post("/api/auth/register"), csrf).contentType(MediaType.APPLICATION_JSON).content(weakBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists());

        String registerBody = objectMapper.writeValueAsString(Map.of(
                "username", "NewBie01", "password", "Passw0rd!", "displayName", "新同学", "email", "newbie01@example.com"));
        MvcResult registerResult = mockMvc.perform(withCsrf(post("/api/auth/register"), csrf)
                        .contentType(MediaType.APPLICATION_JSON).content(registerBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("newbie01"))
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andReturn();
        assertThat(registerResult.getResponse().getContentAsString(StandardCharsets.UTF_8)).doesNotContain("password");

        mockMvc.perform(withCsrf(post("/api/auth/register"), csrf)
                        .contentType(MediaType.APPLICATION_JSON).content(registerBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_USERNAME"));

        mockMvc.perform(withCsrf(post("/api/auth/login"), csrf)
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", "newbie01").param("password", "WrongPass1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("BAD_CREDENTIALS"));

        MvcResult loginResult = mockMvc.perform(withCsrf(post("/api/auth/login"), csrf)
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", "newbie01").param("password", "Passw0rd!"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("新同学"))
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertThat(session).isNotNull();

        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("newbie01"));

        mockMvc.perform(withCsrf(post("/api/auth/logout").session(session), csrf))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("已退出登录"));

        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void studentApplicationLifecycleWorks() throws Exception {
        Session student = loginAs("student", "Student@123");
        long newbieRecruitmentId = recruitmentIdByTitle("木吉他入门班 · 新手体验营");
        String validBody = applicationBody(newbieRecruitmentId, "13812345678",
                "我很喜欢民谣，希望从零开始学会弹唱，并参加结营的小合奏。", "暂无基础，但每天能练习半小时。");

        mockMvc.perform(post("/api/applications").session(student.session())
                        .contentType(MediaType.APPLICATION_JSON).content(validBody))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_INVALID"));

        String badPhoneBody = applicationBody(newbieRecruitmentId, "12345",
                "我很喜欢民谣，希望从零开始学会弹唱，并参加结营的小合奏。", "");
        mockMvc.perform(withCsrf(post("/api/applications"), student.csrf()).session(student.session())
                        .contentType(MediaType.APPLICATION_JSON).content(badPhoneBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.phone").exists());

        MvcResult createdResult = mockMvc.perform(withCsrf(post("/api/applications"), student.csrf()).session(student.session())
                        .contentType(MediaType.APPLICATION_JSON).content(validBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.recruitmentTitle").value("木吉他入门班 · 新手体验营"))
                .andReturn();
        long applicationId = objectMapper.readTree(createdResult.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .get("id").asLong();

        mockMvc.perform(withCsrf(post("/api/applications"), student.csrf()).session(student.session())
                        .contentType(MediaType.APPLICATION_JSON).content(validBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_APPLIED"));

        JsonNode mine = getJsonAs("/api/applications/mine", student.session());
        assertThat(mine).hasSize(4);
        assertThat(findById(mine, applicationId).get("status").asText()).isEqualTo("PENDING");

        mockMvc.perform(withCsrf(post("/api/applications/" + applicationId + "/withdraw"), student.csrf()).session(student.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("WITHDRAWN"));

        mockMvc.perform(withCsrf(post("/api/applications/" + applicationId + "/withdraw"), student.csrf()).session(student.session()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));

        String resubmitBody = applicationBody(newbieRecruitmentId, "13812345678",
                "我已经借好琴了，想重新提交报名，这学期一定坚持完成六次入门课。", "每天练习半小时。");
        mockMvc.perform(withCsrf(post("/api/applications"), student.csrf()).session(student.session())
                        .contentType(MediaType.APPLICATION_JSON).content(resubmitBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(applicationId))
                .andExpect(jsonPath("$.status").value("PENDING"));

        long expiredRecruitmentId = recruitmentIdByTitle("寒假吉他打卡营");
        String expiredBody = applicationBody(expiredRecruitmentId, "13812345678",
                "这个岗位已经过了截止日期，我想提交报名看看系统是否会正确拦截。", "");
        mockMvc.perform(withCsrf(post("/api/applications"), student.csrf()).session(student.session())
                        .contentType(MediaType.APPLICATION_JSON).content(expiredBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RECRUITMENT_CLOSED"));

        String missingBody = applicationBody(999999L, "13812345678",
                "这个岗位在数据库里并不存在，用来验证接口会返回正确的 404 错误信息。", "");
        mockMvc.perform(withCsrf(post("/api/applications"), student.csrf()).session(student.session())
                        .contentType(MediaType.APPLICATION_JSON).content(missingBody))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RECRUITMENT_NOT_FOUND"));
    }

    @Test
    void adminCanReviewApplicationsAndQuotaIsEnforced() throws Exception {
        Session musicAdmin = loginAs("admin.music", "Admin@123");
        Session student = loginAs("student", "Student@123");
        Session student2 = loginAs("student2", "Student@123");

        JsonNode adminRecruitments = getJsonAs("/api/admin/recruitments", musicAdmin.session());
        assertThat(adminRecruitments).hasSize(4);
        assertThat(adminRecruitments.findValuesAsText("title")).doesNotContain("全栈开发组新成员");
        JsonNode bandRecruitment = findByTitle(adminRecruitments, "春季乐手与主唱招新");
        assertThat(bandRecruitment.get("applicationCount").asLong()).isEqualTo(2);
        assertThat(bandRecruitment.get("pendingCount").asLong()).isEqualTo(2);

        JsonNode musicApplications = getJsonAs("/api/admin/applications", musicAdmin.session());
        assertThat(musicApplications).hasSize(3);
        assertThat(musicApplications.findValuesAsText("recruitmentTitle")).doesNotContain("全栈开发组新成员");

        String createBody = recruitmentBody("测试招新 · 限额一人", "这是一个用于验证名额控制与审核流程的测试岗位。",
                "对社团活动有热情，能按时参加每周例会。", 1, LocalDate.now().plusDays(10));
        MvcResult createResult = mockMvc.perform(withCsrf(post("/api/admin/recruitments"), musicAdmin.csrf())
                        .session(musicAdmin.session()).contentType(MediaType.APPLICATION_JSON).content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.accepting").value(true))
                .andReturn();
        long recruitmentId = objectMapper.readTree(createResult.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .get("id").asLong();

        long firstApplicationId = createApplication(student, recruitmentId, "13800001111");
        long secondApplicationId = createApplication(student2, recruitmentId, "13900002222");

        mockMvc.perform(withCsrf(patch("/api/admin/applications/" + firstApplicationId + "/status"), musicAdmin.csrf())
                        .session(musicAdmin.session()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACCEPTED\",\"note\":\"欢迎加入，记得来第一次排练\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.reviewNote").value("欢迎加入，记得来第一次排练"));

        mockMvc.perform(withCsrf(patch("/api/admin/applications/" + secondApplicationId + "/status"), musicAdmin.csrf())
                        .session(musicAdmin.session()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACCEPTED\",\"note\":\"也想录取\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("QUOTA_FULL"));

        mockMvc.perform(withCsrf(patch("/api/admin/applications/" + secondApplicationId + "/status"), musicAdmin.csrf())
                        .session(musicAdmin.session()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INTERVIEW\",\"note\":\"周六下午来聊聊\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INTERVIEW"));
        mockMvc.perform(withCsrf(patch("/api/admin/applications/" + secondApplicationId + "/status"), musicAdmin.csrf())
                        .session(musicAdmin.session()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REJECTED\",\"note\":\"本期名额有限，欢迎关注下次招新\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));
        mockMvc.perform(withCsrf(patch("/api/admin/applications/" + secondApplicationId + "/status"), musicAdmin.csrf())
                        .session(musicAdmin.session()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACCEPTED\",\"note\":\"尝试复活\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));
        mockMvc.perform(withCsrf(patch("/api/admin/applications/" + secondApplicationId + "/status"), musicAdmin.csrf())
                        .session(musicAdmin.session()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PENDING\",\"note\":\"非法回退\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REVIEW_STATUS"));

        JsonNode mine = getJsonAs("/api/applications/mine", student.session());
        JsonNode reviewed = findById(mine, firstApplicationId);
        assertThat(reviewed.get("status").asText()).isEqualTo("ACCEPTED");
        assertThat(reviewed.get("reviewNote").asText()).contains("欢迎加入");

        mockMvc.perform(withCsrf(patch("/api/admin/recruitments/" + recruitmentId + "/status"), musicAdmin.csrf())
                        .session(musicAdmin.session()).contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CLOSED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"))
                .andExpect(jsonPath("$.accepting").value(false));

        mockMvc.perform(withCsrf(delete("/api/admin/recruitments/" + recruitmentId), musicAdmin.csrf()).session(musicAdmin.session()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RECRUITMENT_HAS_APPLICATIONS"));

        MvcResult emptyResult = mockMvc.perform(withCsrf(post("/api/admin/recruitments"), musicAdmin.csrf())
                        .session(musicAdmin.session()).contentType(MediaType.APPLICATION_JSON)
                        .content(recruitmentBody("临时测试岗位", "这个岗位用来验证删除与更新接口是否正常工作。",
                                "无特殊要求，欢迎所有同学报名。", 5, LocalDate.now().plusDays(8))))
                .andExpect(status().isCreated())
                .andReturn();
        long emptyId = objectMapper.readTree(emptyResult.getResponse().getContentAsString(StandardCharsets.UTF_8)).get("id").asLong();
        mockMvc.perform(withCsrf(put("/api/admin/recruitments/" + emptyId), musicAdmin.csrf()).session(musicAdmin.session())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recruitmentBody("临时测试岗位（已更新）", "这个岗位用来验证删除与更新接口是否正常工作。",
                                "无特殊要求，欢迎所有同学报名。", 8, LocalDate.now().plusDays(9))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("临时测试岗位（已更新）"))
                .andExpect(jsonPath("$.quota").value(8));
        mockMvc.perform(withCsrf(delete("/api/admin/recruitments/" + emptyId), musicAdmin.csrf()).session(musicAdmin.session()))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/recruitments/" + emptyId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RECRUITMENT_NOT_FOUND"));
    }

    @Test
    void quotaCannotBeLowerThanAcceptedCount() throws Exception {
        Session musicAdmin = loginAs("admin.music", "Admin@123");
        Session student = loginAs("student", "Student@123");
        Session student2 = loginAs("student2", "Student@123");
        MvcResult createResult = mockMvc.perform(withCsrf(post("/api/admin/recruitments"), musicAdmin.csrf())
                        .session(musicAdmin.session()).contentType(MediaType.APPLICATION_JSON)
                        .content(recruitmentBody("双人名额测试岗位", "这个岗位用来验证名额不能低于已录取人数的规则。",
                                "欢迎认真负责的同学报名参加。", 2, LocalDate.now().plusDays(12))))
                .andExpect(status().isCreated())
                .andReturn();
        long recruitmentId = objectMapper.readTree(createResult.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .get("id").asLong();
        long firstId = createApplication(student, recruitmentId, "13800001111");
        long secondId = createApplication(student2, recruitmentId, "13900002222");
        for (long applicationId : List.of(firstId, secondId)) {
            mockMvc.perform(withCsrf(patch("/api/admin/applications/" + applicationId + "/status"), musicAdmin.csrf())
                            .session(musicAdmin.session()).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"ACCEPTED\",\"note\":\"录取\"}"))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(withCsrf(put("/api/admin/recruitments/" + recruitmentId), musicAdmin.csrf()).session(musicAdmin.session())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recruitmentBody("双人名额测试岗位", "这个岗位用来验证名额不能低于已录取人数的规则。",
                                "欢迎认真负责的同学报名参加。", 1, LocalDate.now().plusDays(12))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("QUOTA_BELOW_ACCEPTED"));
    }

    @Test
    void roleChecksAndClubIsolationAreEnforced() throws Exception {
        Session musicAdmin = loginAs("admin.music", "Admin@123");
        Session techAdmin = loginAs("admin.tech", "Admin@123");
        Session student = loginAs("student", "Student@123");
        Session student2 = loginAs("student2", "Student@123");
        long techRecruitmentId = recruitmentIdByTitle("全栈开发组新成员");
        String updateBody = recruitmentBody("越权修改的岗位名称", "这是一个试图越权修改其他社团岗位的请求内容。",
                "这个请求应该被权限校验直接拒绝。", 5, LocalDate.now().plusDays(5));

        mockMvc.perform(withCsrf(put("/api/admin/recruitments/" + techRecruitmentId), musicAdmin.csrf())
                        .session(musicAdmin.session()).contentType(MediaType.APPLICATION_JSON).content(updateBody))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mockMvc.perform(withCsrf(patch("/api/admin/recruitments/" + techRecruitmentId + "/status"), musicAdmin.csrf())
                        .session(musicAdmin.session()).contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CLOSED\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(withCsrf(delete("/api/admin/recruitments/" + techRecruitmentId), musicAdmin.csrf())
                        .session(musicAdmin.session()))
                .andExpect(status().isForbidden());

        JsonNode techApplications = getJsonAs("/api/admin/applications", techAdmin.session());
        assertThat(techApplications).hasSize(1);
        long techApplicationId = techApplications.get(0).get("id").asLong();
        mockMvc.perform(withCsrf(patch("/api/admin/applications/" + techApplicationId + "/status"), musicAdmin.csrf())
                        .session(musicAdmin.session()).contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACCEPTED\"}"))
                .andExpect(status().isForbidden());

        JsonNode crossClubFilter = getJsonAs("/api/admin/applications", musicAdmin.session(),
                "recruitmentId", String.valueOf(techRecruitmentId));
        assertThat(crossClubFilter).isEmpty();

        long newbieRecruitmentId = recruitmentIdByTitle("木吉他入门班 · 新手体验营");
        mockMvc.perform(withCsrf(post("/api/applications"), musicAdmin.csrf()).session(musicAdmin.session())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationBody(newbieRecruitmentId, "13812345678", "社团管理员账号不能提交学生报名。", "")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(get("/api/admin/recruitments").session(student.session()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        JsonNode mine = getJsonAs("/api/applications/mine", student.session());
        JsonNode pending = findByField(mine, "recruitmentTitle", "春季乐手与主唱招新");
        long studentApplicationId = pending.get("id").asLong();
        mockMvc.perform(withCsrf(post("/api/applications/" + studentApplicationId + "/withdraw"), student2.csrf())
                        .session(student2.session()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(get("/api/admin/recruitments"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        mockMvc.perform(withCsrf(post("/api/applications"), fetchCsrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(applicationBody(newbieRecruitmentId, "13812345678", "未登录用户不应该能够提交报名。", "")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void errorResponsesAnd404PagesAreUnified() throws Exception {
        mockMvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());

        mockMvc.perform(get("/not-a-page").accept(MediaType.TEXT_HTML))
                .andExpect(status().isNotFound())
                .andExpect(header().exists("X-Trace-Id"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("这条招新路线走丢了")))
                .andExpect(content().string(containsString("追踪编号")));

        Csrf csrf = fetchCsrf();
        mockMvc.perform(withCsrf(post("/api/auth/register"), csrf).contentType(MediaType.APPLICATION_JSON).content("{bad json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
        mockMvc.perform(withCsrf(post("/api/meta"), csrf))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }

    private Session loginAs(String username, String password) throws Exception {
        Csrf csrf = fetchCsrf();
        MvcResult result = mockMvc.perform(withCsrf(post("/api/auth/login"), csrf)
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", username).param("password", password))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertThat(session).isNotNull();
        return new Session(session, csrf);
    }

    private Csrf fetchCsrf() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
        String token = body.get("token").asText();
        return new Csrf(token, new Cookie("XSRF-TOKEN", token));
    }

    private MockHttpServletRequestBuilder withCsrf(MockHttpServletRequestBuilder builder, Csrf csrf) {
        return builder.cookie(csrf.cookie()).header("X-XSRF-TOKEN", csrf.token());
    }

    private JsonNode getJson(String path, String... params) throws Exception {
        MockHttpServletRequestBuilder builder = get(path);
        for (int i = 0; i + 1 < params.length; i += 2) {
            builder.param(params[i], params[i + 1]);
        }
        MvcResult result = mockMvc.perform(builder).andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private JsonNode getJsonAs(String path, MockHttpSession session, String... params) throws Exception {
        MockHttpServletRequestBuilder builder = get(path).session(session);
        for (int i = 0; i + 1 < params.length; i += 2) {
            builder.param(params[i], params[i + 1]);
        }
        MvcResult result = mockMvc.perform(builder).andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private long recruitmentIdByTitle(String title) throws Exception {
        return findByTitle(getJson("/api/recruitments"), title).get("id").asLong();
    }

    private JsonNode findByField(JsonNode array, String field, String value) {
        List<String> values = new ArrayList<>();
        for (JsonNode item : array) {
            values.add(item.get(field).asText());
            if (value.equals(item.get(field).asText())) {
                return item;
            }
        }
        throw new AssertionError("未找到 " + field + "=" + value + " 的记录，现有：" + values);
    }

    private JsonNode findByTitle(JsonNode array, String title) {
        return findByField(array, "title", title);
    }

    private JsonNode findById(JsonNode array, long id) {
        for (JsonNode item : array) {
            if (item.get("id").asLong() == id) {
                return item;
            }
        }
        throw new AssertionError("未找到 id=" + id + " 的记录");
    }

    private String applicationBody(long recruitmentId, String phone, String motivation, String experience) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("recruitmentId", recruitmentId);
        body.put("phone", phone);
        body.put("motivation", motivation);
        body.put("experience", experience);
        return objectMapper.writeValueAsString(body);
    }

    private String recruitmentBody(String title, String description, String requirements, int quota, LocalDate deadline)
            throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("title", title);
        body.put("description", description);
        body.put("requirements", requirements);
        body.put("quota", quota);
        body.put("deadline", deadline.toString());
        return objectMapper.writeValueAsString(body);
    }

    private long createApplication(Session student, long recruitmentId, String phone) throws Exception {
        MvcResult result = mockMvc.perform(withCsrf(post("/api/applications"), student.csrf()).session(student.session())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationBody(recruitmentId, phone, "我认真阅读了岗位要求，希望加入社团一起学习和成长。",
                                "有相关课程经历。")))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8)).get("id").asLong();
    }

    private record Csrf(String token, Cookie cookie) {
    }

    private record Session(MockHttpSession session, Csrf csrf) {
    }
}
