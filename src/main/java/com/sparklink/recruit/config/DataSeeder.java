package com.sparklink.recruit.config;

import com.sparklink.recruit.domain.ApplicationStatus;
import com.sparklink.recruit.domain.Club;
import com.sparklink.recruit.domain.ClubCategory;
import com.sparklink.recruit.domain.RecruitApplication;
import com.sparklink.recruit.domain.Recruitment;
import com.sparklink.recruit.domain.RecruitmentStatus;
import com.sparklink.recruit.domain.Role;
import com.sparklink.recruit.domain.User;
import com.sparklink.recruit.repository.ClubRepository;
import com.sparklink.recruit.repository.RecruitApplicationRepository;
import com.sparklink.recruit.repository.RecruitmentRepository;
import com.sparklink.recruit.repository.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(prefix = "app.seed", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final ClubRepository clubRepository;
    private final UserRepository userRepository;
    private final RecruitmentRepository recruitmentRepository;
    private final RecruitApplicationRepository applicationRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public DataSeeder(ClubRepository clubRepository, UserRepository userRepository,
                      RecruitmentRepository recruitmentRepository, RecruitApplicationRepository applicationRepository,
                      PasswordEncoder passwordEncoder, Clock clock) {
        this.clubRepository = clubRepository;
        this.userRepository = userRepository;
        this.recruitmentRepository = recruitmentRepository;
        this.applicationRepository = applicationRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0 || clubRepository.count() > 0) {
            log.info("Seed skipped: database already contains data");
            return;
        }
        LocalDate today = LocalDate.now(clock);
        Instant now = Instant.now(clock);

        Club guitar = club("拾光吉他社", ClubCategory.ART, "吉", "#FF6B3D", "把操场唱成 Livehouse",
                "从宿舍楼道里的第一把木吉他，到操场边的草坪音乐会，拾光吉他社已经陪校园走了十多年。我们每周聚一次，从和弦、节奏到乐队合奏都有人带你，也会在月末办小型路演。这里没有“必须很厉害才能上台”，只有一群愿意一起把歌唱完的人。",
                "每周三 18:30 - 21:00", "艺术楼 B103 排练室", "招新摊：艺术楼 B103 门口 / 群号 4821 0098",
                "吉他,乐队,主唱,零基础,路演", 2012, now);
        Club tech = club("代码星图工作室", ClubCategory.TECH, "码", "#2B4CFF", "用代码把脑洞部署上线",
                "代码星图是一个把“想做点东西”变成真实作品的学生工作室。我们按项目组队，方向覆盖全栈开发、产品设计与开源协作，每学期一起打磨一个能上线的校园小产品，也会组队参加黑客松。不会写代码也没关系，产品与视觉设计组同样需要你。",
                "每周四 19:00 - 21:30", "信息楼 305 创新实验室", "招新摊：信息楼一楼大厅 / 群号 6302 1177",
                "编程,全栈,开源,产品设计,黑客松", 2018, now);
        Club drama = club("野火戏剧社", ClubCategory.ART, "戏", "#F2B705", "在聚光灯下，成为另一个人",
                "野火相信戏剧不是少数人的天赋，而是所有人都可以尝试的表达。每学期我们会排一部完整话剧，从读本、围读、形体训练到合成演出，演员、编剧、舞美、灯光、音效全部由学生完成。零基础成员会先参加好玩的即兴工作坊，再选择想去的组。",
                "每周二、周五 19:00 - 21:30", "大学生活动中心 排练厅", "招新摊：活动中心门口 / 群号 5170 3321",
                "话剧,即兴,编剧,舞台,零基础", 2009, now);
        Club frisbee = club("追风飞盘社", ClubCategory.SPORTS, "盘", "#13A36E", "接住风，也接住新朋友",
                "飞盘是跑动、传接和默契的游戏，也是一群人周末一起去操场的理由。追风飞盘社每周安排一次新手体验和一次队内训练，规则十分钟就能学会，不需要运动基础。除了日常训练，我们还会参加城市交流赛，并组织草地音乐飞盘局。",
                "每周六 15:00 - 17:30", "东区操场 足球场草坪", "招新摊：东区操场入口 / 群号 7742 2086",
                "飞盘,运动,新人友好,团建,赛事", 2021, now);
        Club volunteer = club("微光支教协会", ClubCategory.PUBLIC_WELFARE, "光", "#0E8F8F", "去发光，而不是被照亮",
                "微光支教协会长期对接周边乡村小学与社区课堂。每年暑期我们组队开展两周乡村夏令营，周末则在社区为小朋友开设阅读、科学和美术课。我们也会做课程设计、调研和影像记录，让每一次出发都不只是“感动一下”，而是留下真正有用的陪伴。",
                "每周五 18:00 - 19:30", "团委楼 202 活动室", "招新摊：食堂前广场 / 群号 3029 6611",
                "支教,公益,志愿,乡村调研,暑期实践", 2015, now);
        Club debate = club("思辨社", ClubCategory.ACADEMIC, "辩", "#7A4DFF", "把问题问到不能再问",
                "思辨社由辩论队和读书会两部分组成。辩论队每周训练立论、质询与结辩，参加校际辩论赛；读书会每月共读一本书，选题从社会议题到科幻小说。我们不追求“吵赢”，而是练习把观点说清楚、把对方的道理听进去。零基础同学可以从读书会和模拟辩开始。",
                "每周三 19:00 - 21:00", "图书馆 4 楼研讨室", "招新摊：图书馆门前 / 群号 2946 7780",
                "辩论,读书会,演讲,时评,零基础", 2010, now);
        Club photo = club("显影摄影社", ClubCategory.LIFESTYLE, "影", "#D9480F", "把普通日子冲洗成底片",
                "显影摄影社关心的不是器材有多贵，而是你有没有认真看过生活。我们每月组织一次扫街、一次主题分享，也会带大家体验胶片冲洗与蓝晒。手机、相机都可以参加，社团有公共胶片机和暗房，作品还会在学期末的校园影展上展出。",
                "每周日 16:00 - 18:00", "艺术楼 暗房 A106", "招新摊：艺术楼中庭 / 群号 5581 9043",
                "摄影,胶片,扫街,人像,零基础", 2016, now);
        Club dance = club("404 街舞社", ClubCategory.LIFESTYLE, "舞", "#E64980", "先跳起来，再想名字",
                "404 街舞社是一群下了课就往排练室跑的人。社团覆盖 Hip-Hop、Jazz、Popping 等舞种，每周五晚有团训，也会组织随机舞蹈和校园快闪。我们欢迎零基础同学加入体能和基本功小组，一个学期后再一起站上迎新晚会的舞台。",
                "每周五 20:00 - 22:00", "体育馆 地下排练室", "招新摊：体育馆西门 / 群号 8163 4502",
                "街舞,随机舞蹈,齐舞,零基础,演出", 2019, now);

        Recruitment guitarBand = recruitment(guitar, "春季乐手与主唱招新",
                "招募吉他手、贝斯手、鼓手、键盘手与主唱，一起完成本学期两首乐队作品，并在月末草坪音乐会上演出。",
                "零基础友好，有乐器或声乐基础加分；愿意参加每周三晚的乐队排练与月末路演；主唱需准备 1 分钟清唱。",
                18, today.plusDays(18), RecruitmentStatus.OPEN, now);
        Recruitment guitarNewbie = recruitment(guitar, "木吉他入门班 · 新手体验营",
                "六周拆解和弦、节奏与弹唱，从完全不会到能完整弹唱一首歌，结营时一起录制小合奏。",
                "无需任何基础，只要对吉他感兴趣；自备或借用社团公用琴均可；能坚持完成 6 次入门课。",
                24, today.plusDays(9), RecruitmentStatus.OPEN, now);
        Recruitment guitarWinter = recruitment(guitar, "寒假吉他打卡营",
                "寒假线上打卡练琴，每天 20 分钟，互相监督完成一首指弹小曲。",
                "面向已报名入门班的同学；需要每天上传练习片段；愿意在群里分享进度。",
                30, today.minusDays(3), RecruitmentStatus.OPEN, now);
        Recruitment guitarClosed = recruitment(guitar, "冬日音乐会志愿者",
                "协助上学期冬日音乐会的舞台调度、灯光与检票。",
                "有责任心，能参加演出前彩排；有舞台经验者优先。",
                10, today.minusDays(12), RecruitmentStatus.CLOSED, now);

        recruitment(tech, "全栈开发组新成员",
                "参与校园工具类产品的需求拆解、接口开发与前端实现，使用 Java / JavaScript 完成一个真实上线的小项目。",
                "熟悉 Java 或 JavaScript 任一方向，或完成过完整课程设计；对 Git、接口设计有基本了解；每周可投入 4 小时以上。",
                12, today.plusDays(12), RecruitmentStatus.OPEN, now);
        recruitment(tech, "产品与视觉设计组",
                "负责校园产品的用户调研、流程设计与界面视觉，产出可交付的原型和设计规范。",
                "对校园产品、交互或视觉设计感兴趣；能使用 Figma 或同类工具，有作品集加分；无需编程基础。",
                6, today.plusDays(25), RecruitmentStatus.OPEN, now);
        recruitment(drama, "春季演员与幕后招募",
                "排练并演出校园话剧《午夜收音机》，演员组参与角色塑造，幕后组负责编剧、舞美、灯光与音效。",
                "零基础可报演员组；愿意参加每周二、周五晚排练；幕后组招募编剧、舞美与灯光助理。",
                20, today.plusDays(21), RecruitmentStatus.OPEN, now);
        recruitment(frisbee, "新手体验营与校队预备队",
                "六周飞盘入门计划，从正反手传盘到小组战术；表现积极的同学可加入校队预备队。",
                "新人友好，无运动基础也可以；能参加每周六下午训练；校队预备队需通过体能测试。",
                30, today.plusDays(6), RecruitmentStatus.OPEN, now);
        recruitment(volunteer, "暑期乡村支教队员",
                "赴周边乡村小学开展两周夏令营，完成阅读、科学、艺术等主题课程，并配合团队完成调研记录。",
                "有耐心与责任心，能完成 2 周暑期支教；有课程设计、调研或摄影特长加分；需参加线上面试。",
                15, today.plusDays(30), RecruitmentStatus.OPEN, now);
        recruitment(volunteer, "社区周末课堂志愿者",
                "每周六上午进入社区课堂，为小朋友带来阅读陪伴与手工活动，两人一组设计并执行课程。",
                "每周六上午可参与社区课堂；喜欢与小朋友相处；零经验可参加岗前培训。",
                20, today.plusDays(14), RecruitmentStatus.OPEN, now);
        recruitment(debate, "秋季辩论队与读书会",
                "辩论队备战校际联赛，读书会围绕“技术与日常”主题进行每月共读与分享。",
                "零基础可加入读书会；辩论队需参加 1 场模拟辩；对表达、逻辑或时评有兴趣即可。",
                16, today.plusDays(16), RecruitmentStatus.OPEN, now);
        recruitment(photo, "秋季捕光计划",
                "八周主题拍摄练习：街头、人像、静物与胶片，结营时在校园影展展出你的作品。",
                "零基础友好，手机或相机均可；愿意参加每月一次扫街与作品分享；胶片冲洗由社团统一安排。",
                22, today.plusDays(4), RecruitmentStatus.OPEN, now);
        recruitment(dance, "秋季招新 · 一起炸场",
                "分舞种基础训练与齐舞排练，学期末登上迎新晚会和随机舞蹈活动。",
                "不限舞种与基础，欢迎零基础；能参加周五晚团训；有齐舞或演出经验者优先。",
                25, today.plusDays(11), RecruitmentStatus.OPEN, now);

        User student = user("student", "Student@123", "林小满", "student@sparklink.local", Role.STUDENT, null, now);
        User student2 = user("student2", "Student@123", "陈屿", "student2@sparklink.local", Role.STUDENT, null, now);
        user("admin.music", "Admin@123", "周予安", "admin.music@sparklink.local", Role.CLUB_ADMIN, guitar, now);
        user("admin.tech", "Admin@123", "顾星河", "admin.tech@sparklink.local", Role.CLUB_ADMIN, tech, now);
        user("admin.drama", "Admin@123", "许嘉禾", "admin.drama@sparklink.local", Role.CLUB_ADMIN, drama, now);
        user("admin.frisbee", "Admin@123", "宋野", "admin.frisbee@sparklink.local", Role.CLUB_ADMIN, frisbee, now);
        user("admin.volunteer", "Admin@123", "叶微", "admin.volunteer@sparklink.local", Role.CLUB_ADMIN, volunteer, now);
        user("admin.debate", "Admin@123", "沈言", "admin.debate@sparklink.local", Role.CLUB_ADMIN, debate, now);
        user("admin.photo", "Admin@123", "何未", "admin.photo@sparklink.local", Role.CLUB_ADMIN, photo, now);
        user("admin.dance", "Admin@123", "夏一", "admin.dance@sparklink.local", Role.CLUB_ADMIN, dance, now);

        application(guitarBand, student, "13800001111", "高中组过一支校园乐队，喜欢 Britpop 和城市民谣，希望能在这里把唱歌这件事认真坚持下去。",
                "担任过班级晚会吉他弹唱，自学吉他三年。", ApplicationStatus.PENDING, null, now.minusSeconds(7_200));
        application(recruitmentRepository.findByClubIdOrderByDeadlineAsc(tech.getId()).get(0), student, "13800001111",
                "做过一个课程设计的小程序，想把前后端完整走一遍，也愿意承担接口文档和测试的工作。",
                "Java 课程设计二等奖；熟悉 Git 基本协作。", ApplicationStatus.INTERVIEW,
                "项目经历很扎实，周六下午来信息楼 305 聊聊吧。", now.minusSeconds(90_000));
        application(recruitmentRepository.findByClubIdOrderByDeadlineAsc(photo.getId()).get(0), student, "13800001111",
                "平时喜欢用手机记录校园里的光影，想系统学习构图和胶片冲洗，也希望认识一起扫街的朋友。",
                "运营过班级摄影角，拍过运动会照片。", ApplicationStatus.ACCEPTED,
                "欢迎加入捕光计划，第一次扫街安排在周日下午。", now.minusSeconds(260_000));
        application(guitarBand, student2, "13900002222", "会一点木吉他，想试试做主唱或者节奏吉他，之前看过你们在操场的路演，氛围特别好。",
                "校园歌手大赛十强；会基础和弦。", ApplicationStatus.PENDING, null, now.minusSeconds(3_600));
        application(guitarNewbie, student2, "13900002222", "完全零基础，但很想在这个学期学会弹唱一首完整的歌，希望能从入门班开始。",
                "", ApplicationStatus.PENDING, null, now.minusSeconds(1_800));
        application(recruitmentRepository.findByClubIdOrderByDeadlineAsc(drama.getId()).get(0), student2, "13900002222",
                "很享受站在舞台上的感觉，也愿意尝试幕后编剧，想和一群认真玩戏剧的人一起排一部戏。",
                "参加过校园心理剧演出。", ApplicationStatus.INTERVIEW,
                "即兴考核表现不错，周五晚来排练厅复试。", now.minusSeconds(120_000));

        log.info("Seed completed: {} clubs, {} recruitments, {} users, {} applications",
                clubRepository.count(), recruitmentRepository.count(), userRepository.count(), applicationRepository.count());
    }

    private Club club(String name, ClubCategory category, String badge, String accent, String tagline, String description,
                      String meetingTime, String location, String contact, String tags, int foundedYear, Instant now) {
        return clubRepository.save(new Club(name, category, badge, accent, tagline, description, meetingTime, location,
                contact, tags, foundedYear, now));
    }

    private User user(String username, String rawPassword, String displayName, String email, Role role, Club club, Instant now) {
        return userRepository.save(new User(username, passwordEncoder.encode(rawPassword), displayName, email, role, club, now));
    }

    private Recruitment recruitment(Club club, String title, String description, String requirements, int quota,
                                    LocalDate deadline, RecruitmentStatus status, Instant now) {
        return recruitmentRepository.save(new Recruitment(club, title, description, requirements, quota, deadline, status, now));
    }

    private void application(Recruitment recruitment, User applicant, String phone, String motivation, String experience,
                             ApplicationStatus status, String note, Instant createdAt) {
        applicationRepository.save(new RecruitApplication(recruitment, applicant, phone, motivation, experience, status, note, createdAt));
    }
}
