package com.homelog.task;

import com.homelog.entity.BaseRecord;
import com.homelog.entity.Message;
import com.homelog.entity.Space;
import com.homelog.entity.SpaceMember;
import com.homelog.entity.User;
import com.homelog.mapper.MessageMapper;
import com.homelog.mapper.SpaceMapper;
import com.homelog.mapper.SpaceMemberMapper;
import com.homelog.mapper.UserMapper;
import com.homelog.security.Role;
import com.homelog.security.SpaceMembershipReader;
import com.homelog.service.MailService;
import com.homelog.service.MessageType;
import com.homelog.service.ModuleRegistry;
import com.homelog.service.ModuleServiceView;
import com.homelog.service.PushService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 定时提醒任务
 * 每天 08:00 扫描即将到期的记录，写入消息中心并发送邮件。
 *
 * <p>去 EAV 化后逐张实体表（homelog_drug/todo/note/idoc/sidejob）扫描 remind_date；
 * 消息落库时携带 module_key，前端跳转不再需要反查模块。
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RemindTask {

    private final ModuleRegistry moduleRegistry;
    private final SpaceMapper spaceMapper;
    private final SpaceMemberMapper spaceMemberMapper;
    private final UserMapper userMapper;
    private final MessageMapper messageMapper;
    private final MailService mailService;
    private final PushService pushService;

    @Value("${homelog.remind.lead-days:7,1,0}")
    private String leadDaysStr;

    @Value("${homelog.frontend.base-url:http://localhost:5173}")
    private String frontendBaseUrl;

    /**
     * 每天 08:00 执行到期扫描
     *
     * <p>步 3 起支持多空间，故这里<b>遍历所有正常状态的空间</b>逐个处理。
     */
    @Scheduled(cron = "0 0 8 * * ?")
    @Transactional
    public void scanDueRecords() {
        log.info("开始扫描到期记录...");

        List<Space> spaces = spaceMapper.selectAllActive();
        if (spaces == null || spaces.isEmpty()) {
            log.info("无可处理的家庭空间，跳过到期扫描");
            return;
        }

        String[] leadDaysArray = leadDaysStr.split(",");
        for (String dayStr : leadDaysArray) {
            int leadDays;
            try {
                leadDays = Integer.parseInt(dayStr.trim());
            } catch (NumberFormatException e) {
                // 配置写错（如 "7,1,0," 尾随逗号）只跳过该档，不能让它拖垮整个提醒任务
                log.error("homelog.remind.lead-days 配置项非法，已跳过：{}", dayStr);
                continue;
            }
            LocalDate targetDate = LocalDate.now().plusDays(leadDays);

            for (Space space : spaces) {
                try {
                    processSpace(space.getId(), leadDays, targetDate);
                } catch (Exception e) {
                    // 单个家庭失败不得影响其它家庭：此处吞掉异常后继续下一个空间。
                    // 注意：外层 @Transactional 仍在，失败空间已写入的消息会随其它空间一起提交，
                    // 而不是整批回滚 —— 对每日提醒而言「少发/多发几条」优于「全员静默不发」。
                    log.error("处理家庭空间到期提醒失败，跳过该空间：spaceId={}", space.getId(), e);
                }
            }
        }

        log.info("到期记录扫描完成。空间数={}", spaces.size());
    }

    /**
     * 手动触发的到期扫描（测试接口专用）。
     *
     * @return 含空间数、命中记录数、发送邮件数、跳过数、异常摘要的报告
     */
    public Map<String, Object> triggerScanForTest() {
        Map<String, Object> report = new LinkedHashMap<>();
        List<String> errors = new ArrayList<>();
        int[] counters = new int[3]; // [0]=命中记录数 [1]=成功发送数 [2]=跳过/失败数

        List<Space> spaces = spaceMapper.selectAllActive();
        report.put("spaceCount", spaces == null ? 0 : spaces.size());
        if (spaces == null || spaces.isEmpty()) {
            report.put("matchedRecords", 0);
            report.put("emailsSent", 0);
            report.put("skipped", 0);
            report.put("errors", errors);
            report.put("message", "无可用家庭空间");
            return report;
        }

        for (String dayStr : leadDaysStr.split(",")) {
            int leadDays;
            try {
                leadDays = Integer.parseInt(dayStr.trim());
            } catch (NumberFormatException e) {
                errors.add("lead-days 配置非法：" + dayStr);
                continue;
            }
            LocalDate targetDate = LocalDate.now().plusDays(leadDays);
            for (Space space : spaces) {
                try {
                    scanSpaceForTest(space.getId(), leadDays, targetDate, counters, errors);
                } catch (Exception e) {
                    errors.add(String.format("space=%d lead=%d 异常：%s",
                            space.getId(), leadDays, e.getMessage()));
                }
            }
        }

        report.put("matchedRecords", counters[0]);
        report.put("emailsSent", counters[1]);
        report.put("skipped", counters[2]);
        report.put("errors", errors);
        return report;
    }

    private void scanSpaceForTest(Long spaceId, int leadDays, LocalDate targetDate,
                                  int[] counters, List<String> errors) {
        List<SpaceMember> members = spaceMemberMapper.selectBySpaceId(spaceId);
        List<SpaceMember> mailMembers = members.stream()
                .filter(SpaceMembershipReader::isActive)
                .filter(m -> m.getReceiveMail() != null && m.getReceiveMail() == 1)
                .collect(Collectors.toList());

        Map<Long, User> userMap = mailMembers.stream()
                .map(m -> userMapper.selectById(m.getUserId()))
                .filter(u -> u != null && u.getEmail() != null && !u.getEmail().isEmpty())
                .collect(Collectors.toMap(User::getId, u -> u));

        int noEmailCount = 0;
        for (ModuleServiceView view : moduleRegistry.all()) {
            List<BaseRecord> dueRecords = view.dueEntities(spaceId, targetDate);
            if (dueRecords.isEmpty()) {
                continue;
            }
            counters[0] += dueRecords.size();

            String typeLabel = view.moduleName();
            String moduleKey = view.moduleKey();

            for (BaseRecord record : dueRecords) {
                String title = record.getTitle() != null ? record.getTitle() : "未命名记录";
                String emailJumpUrl = toAbsoluteUrl(buildRecordPath(moduleKey, record.getId()));
                String content = buildContent(typeLabel, title, leadDays, targetDate);

                boolean isPrivate = record.getIsPrivate() != null && record.getIsPrivate() == 1;
                for (SpaceMember member : mailMembers) {
                    if (isPrivate && !Role.canSeePrivate(member.getRole())) {
                        counters[2]++;
                        continue;
                    }
                    User user = userMap.get(member.getUserId());
                    if (user == null) {
                        // 开启了邮件提醒但没有有效邮箱 —— 这是最常见的"配置了却收不到"原因
                        counters[2]++;
                        noEmailCount++;
                        continue;
                    }
                    try {
                        sendRemindEmail(user, title, leadDays, targetDate, content, typeLabel, emailJumpUrl);
                        counters[1]++;
                    } catch (Exception e) {
                        counters[2]++;
                        errors.add(String.format("发送给 %s 失败：%s", user.getEmail(), e.getMessage()));
                    }
                }
            }
        }
        if (noEmailCount > 0) {
            errors.add(String.format("space=%d 有 %d 人次开启了邮件提醒但用户表无有效邮箱，已跳过", spaceId, noEmailCount));
        }
    }

    /**
     * 处理单个家庭空间的到期记录。
     */
    private void processSpace(Long spaceId, int leadDays, LocalDate targetDate) {
        // 获取该空间内开启邮件提醒的在籍成员
        List<SpaceMember> members = spaceMemberMapper.selectBySpaceId(spaceId);
        List<SpaceMember> mailMembers = members.stream()
                .filter(SpaceMembershipReader::isActive)
                .filter(m -> m.getReceiveMail() != null && m.getReceiveMail() == 1)
                .collect(Collectors.toList());

        // 用户邮箱映射
        Map<Long, User> userMap = mailMembers.stream()
                .map(m -> userMapper.selectById(m.getUserId()))
                .filter(u -> u != null && u.getEmail() != null && !u.getEmail().isEmpty())
                .collect(Collectors.toMap(User::getId, u -> u));

        // 逐模块表扫描到期记录
        for (ModuleServiceView view : moduleRegistry.all()) {
            List<BaseRecord> dueRecords = view.dueEntities(spaceId, targetDate);
            if (dueRecords.isEmpty()) {
                continue;
            }
            log.info("发现到期记录：spaceId={}, 模块={}, 数量={}, 提前天数={}, 日期={}",
                    spaceId, view.moduleKey(), dueRecords.size(), leadDays, targetDate);
            for (BaseRecord record : dueRecords) {
                processRecord(spaceId, view, record, leadDays, targetDate, members, mailMembers, userMap);
            }
        }
    }

    /**
     * 处理单条到期记录
     */
    private void processRecord(Long spaceId, ModuleServiceView view, BaseRecord record,
                               int leadDays, LocalDate targetDate,
                               List<SpaceMember> members, List<SpaceMember> mailMembers, Map<Long, User> userMap) {
        String typeLabel = view.moduleName();
        String moduleKey = view.moduleKey();
        String title = record.getTitle() != null ? record.getTitle() : "未命名记录";
        log.info("正在处理到期记录：模块={}，记录ID={}，标题={}，提前天数={}", moduleKey, record.getId(), title, leadDays);

        String recordPath = buildRecordPath(moduleKey, record.getId());
        String emailJumpUrl = toAbsoluteUrl(recordPath);

        String content = buildContent(typeLabel, title, leadDays, targetDate);

        // 为每个开启邮件提醒的成员创建消息
        // 私密记录仅管理档（owner/admin）可见（与 BaseModuleService.canView 一致），避免标题/内容泄露给非管理档
        boolean isPrivate = record.getIsPrivate() != null && record.getIsPrivate() == 1;
        for (SpaceMember member : mailMembers) {
            if (isPrivate && !Role.canSeePrivate(member.getRole())) {
                continue;
            }

            // 写入消息中心（module_key 落库，前端跳转不再反查）
            Message message = new Message()
                    .setSpaceId(spaceId)
                    .setUserId(member.getUserId())
                    .setRecordId(record.getId())
                    .setModuleKey(moduleKey)
                    .setType(MessageType.REMIND)
                    .setContent(content)
                    .setIsRead(0)
                    .setCreatedAt(LocalDateTime.now());
            messageMapper.insert(message);

            // 发送邮件（异步非阻塞）
            User user = userMap.get(member.getUserId());
            if (user != null) {
                sendRemindEmail(user, title, leadDays, targetDate, content, typeLabel, emailJumpUrl);
            }
        }

        // Web Push 推送：独立通道，不依赖邮件开关（用户是否订阅即其自身开关）。
        // 载荷里给<b>站内路径</b>而非绝对 URL：SW 有已打开窗口时走 postMessage → router.push(url)。
        for (SpaceMember member : members) {
            if (!SpaceMembershipReader.isActive(member)) {
                continue;
            }
            if (isPrivate && !Role.canSeePrivate(member.getRole())) {
                continue;
            }
            try {
                pushService.pushToUser(member.getUserId(), "家记提醒", content, recordPath);
            } catch (Exception e) {
                log.warn("到期提醒 Web Push 发送失败（不影响邮件主流程）：userId={}, recordId={}",
                        member.getUserId(), record.getId(), e);
            }
        }
    }

    private String buildContent(String typeLabel, String title, int leadDays, LocalDate targetDate) {
        if (leadDays == 0) {
            return String.format("【%s】%s 今天到期！", typeLabel, title);
        }
        if (leadDays == 1) {
            return String.format("【%s】%s 明天到期，请注意！", typeLabel, title);
        }
        return String.format("【%s】%s 将在 %d 天后到期（%s）", typeLabel, title, leadDays, targetDate);
    }

    /**
     * 发送提醒邮件。
     *
     * <p>typeLabel 与 jumpUrl 由调用方算好传入 —— 本方法会被每个收件人各调一次，
     * 内部再查库就是 成员数×记录数 次重复查询。
     */
    private void sendRemindEmail(User user, String title, int leadDays, LocalDate targetDate,
                                 String content, String typeLabel, String jumpUrl) {
        String subject = String.format("【家记提醒】%s", content);
        String htmlBody = "<!DOCTYPE html>\n" +
                "<html>\n" +
                "<head>\n" +
                "    <meta charset=\"UTF-8\">\n" +
                "    <style>\n" +
                "        body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; line-height: 1.6; color: #333; max-width: 600px; margin: 0 auto; padding: 20px; }\n" +
                "        .container { background: #fafafa; border-radius: 8px; padding: 24px; }\n" +
                "        .header { color: #e6a23c; font-size: 18px; font-weight: 600; margin-bottom: 16px; }\n" +
                "        .content { background: white; padding: 16px; border-radius: 6px; margin-bottom: 16px; border-left: 4px solid #e6a23c; }\n" +
                "        .detail { margin: 8px 0; }\n" +
                "        .label { color: #999; font-size: 14px; }\n" +
                "        .value { color: #333; font-weight: 500; }\n" +
                "        .btn { display: inline-block; background: #409eff; color: white; padding: 12px 24px; border-radius: 6px; text-decoration: none; margin-top: 16px; }\n" +
                "        .footer { color: #999; font-size: 12px; margin-top: 24px; text-align: center; }\n" +
                "    </style>\n" +
                "</head>\n" +
                "<body>\n" +
                "    <div class=\"container\">\n" +
                "        <div class=\"header\">📅 家记到期提醒</div>\n" +
                "        <div class=\"content\">\n" +
                "            <div class=\"detail\"><span class=\"label\">类型：</span><span class=\"value\">" + typeLabel + "</span></div>\n" +
                "            <div class=\"detail\"><span class=\"label\">标题：</span><span class=\"value\">" + title + "</span></div>\n" +
                "            <div class=\"detail\"><span class=\"label\">提醒时间：</span><span class=\"value\">" +
                (leadDays == 0 ? "今天" : (leadDays == 1 ? "明天" : leadDays + "天后")) + " " +
                targetDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) + "</span></div>\n" +
                "        </div>\n" +
                "        <a href=\"" + jumpUrl + "\" class=\"btn\">查看详情</a>\n" +
                "        <div class=\"footer\">\n" +
                "            这是由家记自动发送的提醒邮件，请勿直接回复。<br>\n" +
                "            如不想接收提醒，请在设置中关闭邮件通知。\n" +
                "        </div>\n" +
                "    </div>\n" +
                "</body>\n" +
                "</html>";

        mailService.sendEmail(user.getEmail(), subject, htmlBody);
    }

    /**
     * 记录详情页在 SPA 内的<b>路径</b>，形如 {@code /module/drug/12}。
     *
     * <p><b>不能再拼 hash</b>：前端路由是 history 模式（{@code createWebHistory} +
     * nginx {@code try_files $uri $uri/ /index.html} 回退）。
     */
    private String buildRecordPath(String moduleKey, Long recordId) {
        return String.format("/module/%s/%d", moduleKey, recordId);
    }

    /**
     * 站内路径 → 绝对 URL，仅邮件等<b>站外入口</b>需要（Web Push 用路径，见 {@link #buildRecordPath}）。
     * <p>容忍 {@code homelog.frontend.base-url} 末尾多余的 {@code /}，避免出现双斜杠。
     */
    private String toAbsoluteUrl(String path) {
        String base = frontendBaseUrl == null ? "" : frontendBaseUrl.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + path;
    }
}