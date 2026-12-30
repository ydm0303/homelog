package com.homelog.service;

import com.homelog.dto.ExportRequest;
import com.homelog.entity.Drug;
import com.homelog.entity.Idoc;
import com.homelog.entity.Note;
import com.homelog.entity.Sidejob;
import com.homelog.entity.SpaceMember;
import com.homelog.entity.Todo;
import com.homelog.entity.User;
import com.homelog.mapper.SpaceMemberMapper;
import com.homelog.mapper.UserMapper;
import com.homelog.security.CurrentUserService;
import com.homelog.vo.ExportResultVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 数据导出服务
 * 支持单模块 Excel 导出、全空间 ZIP 打包导出。
 *
 * <p>去 EAV 化后列头按模块硬编码（不再读 field 元数据）；
 * ExportRequest 以 moduleKey 定位模块。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ExportService {

    private final DrugService drugService;
    private final TodoService todoService;
    private final NoteService noteService;
    private final IdocService idocService;
    private final SidejobService sidejobService;
    private final SpaceMemberMapper spaceMemberMapper;
    private final UserMapper userMapper;
    private final CurrentUserService currentUserService;

    @Value("${homelog.storage.local.base-path:./uploads}")
    private String basePath;

    @Value("${homelog.storage.local.base-url:/api/files}")
    private String baseUrl;

    /** 导出模块固定顺序（与 ModuleRegistry 一致） */
    private static final String[] MODULE_KEYS = {"drug", "todo", "note", "idoc", "sidejob"};

    private static final Map<String, String> PRIORITY_LABELS = mapOf(
            "high", "高", "medium", "中", "low", "低");
    private static final Map<String, String> DOC_TYPE_LABELS = mapOf(
            "id_card", "身份证", "passport", "护照", "driver_license", "驾驶证",
            "medical_insurance", "医保卡", "policy", "保单", "other", "其他");
    private static final Map<String, String> SIDEJOB_CATEGORY_LABELS = mapOf(
            "writing", "写作", "design", "设计", "ecommerce", "电商", "media", "自媒体",
            "translation", "翻译", "coding", "编程", "live", "直播", "other", "其他");
    private static final Map<String, String> SIDEJOB_STATUS_LABELS = mapOf(
            "active", "进行中", "paused", "暂停", "done", "已完成");
    private static final Map<String, String> SETTLE_CYCLE_LABELS = mapOf(
            "one_time", "单次", "daily", "日结", "weekly", "周结", "monthly", "月结");

    /**
     * 导出数据
     */
    @Transactional(readOnly = true)
    public ExportResultVO export(ExportRequest request) {
        Long spaceId = currentUserService.getCurrentSpaceId();
        if (spaceId == null) {
            throw new RuntimeException("当前账号未加入任何家庭空间");
        }

        if ("module".equals(request.getScope())) {
            return exportSingleModule(spaceId, request.getModuleKey());
        } else if ("all".equals(request.getScope())) {
            return exportAllSpace(spaceId);
        } else {
            throw new RuntimeException("不支持的导出范围: " + request.getScope());
        }
    }

    /**
     * 单模块导出 Excel
     */
    private ExportResultVO exportSingleModule(Long spaceId, String moduleKey) {
        ModuleExport export = buildModuleExport(spaceId, moduleKey);
        if (export == null) {
            throw new RuntimeException("模块不存在: " + moduleKey);
        }

        String filename = String.format("%s_%s.xlsx", moduleKey,
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")));
        String filePath = basePath + "/exports/" + filename;

        try {
            generateExcel(filePath, export);

            File file = new File(filePath);
            ExportResultVO result = new ExportResultVO()
                    .setDownloadUrl(baseUrl + "/exports/" + filename)
                    .setFilename(filename)
                    .setFileSize(file.length())
                    .setRecordCount(export.rowCount);

            log.info("模块数据导出完成：模块={}，记录数={}，文件大小={}", moduleKey, export.rowCount, file.length());
            return result;

        } catch (IOException e) {
            log.error("Excel generation failed", e);
            throw new RuntimeException("Excel 生成失败: " + e.getMessage());
        }
    }

    /**
     * 全空间导出 ZIP（每模块一个 Excel + uploads 图片）
     */
    private ExportResultVO exportAllSpace(Long spaceId) {
        Map<Long, String> userIdToName = loadUserIdToName(spaceId);

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String zipFilename = String.format("homelog_full_export_%s.zip", timestamp);
        String zipPath = basePath + "/exports/" + zipFilename;

        int totalRecords = 0;
        int moduleCount = 0;

        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipPath))) {
            for (String moduleKey : MODULE_KEYS) {
                ModuleExport export = buildModuleExport(spaceId, moduleKey);
                if (export == null) {
                    continue;
                }
                totalRecords += export.rowCount;
                moduleCount++;

                String excelFilename = moduleKey + ".xlsx";
                String tempExcelPath = basePath + "/exports/temp_" + excelFilename;
                generateExcel(tempExcelPath, export);
                addFileToZipCorrect(zos, tempExcelPath, "data/" + excelFilename);
                Files.deleteIfExists(Paths.get(tempExcelPath));
            }

            // 打包所有图片
            packImagesToZip(zos, spaceId);

            File zipFile = new File(zipPath);
            ExportResultVO result = new ExportResultVO()
                    .setDownloadUrl(baseUrl + "/exports/" + zipFilename)
                    .setFilename(zipFilename)
                    .setFileSize(zipFile.length())
                    .setRecordCount(totalRecords);

            log.info("全空间数据导出完成：模块数={}，记录数={}，文件大小={}", moduleCount, totalRecords, zipFile.length());
            return result;

        } catch (IOException e) {
            log.error("ZIP generation failed", e);
            throw new RuntimeException("ZIP 生成失败: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // 模块导出定义（表头 + 数据行，按模块硬编码）
    // ------------------------------------------------------------------

    /** 单模块导出内容：sheet 名 + 表头 + 数据行 */
    private static class ModuleExport {
        final String sheetName;
        final String[] headers;
        final List<Object[]> rows;
        final int rowCount;

        ModuleExport(String sheetName, String[] headers, List<Object[]> rows) {
            this.sheetName = sheetName;
            this.headers = headers;
            this.rows = rows;
            this.rowCount = rows.size();
        }
    }

    private ModuleExport buildModuleExport(Long spaceId, String moduleKey) {
        Map<Long, String> userIdToName = loadUserIdToName(spaceId);
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        DateTimeFormatter df = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        switch (moduleKey == null ? "" : moduleKey) {
            case "drug": {
                List<Object[]> rows = new ArrayList<>();
                for (Drug d : drugService.selectAllBySpace(spaceId)) {
                    rows.add(new Object[]{
                            d.getDrugName(), fmt(d.getExpireDate(), df), d.getLocation(), d.getUsageDosage(),
                            d.getIndications(), d.getContraindication(), fmt(d.getPurchaseDate(), df),
                            d.getQuantity(), d.getUnit(), d.getMinStock(),
                            userIdToName.getOrDefault(d.getMemberId(), ""),
                            creatorName(userIdToName, d), d.getTags(), yesNo(d), fmt(d.getCreatedAt(), dtf)
                    });
                }
                return new ModuleExport("药品档案", new String[]{
                        "药品名", "有效期", "存放位置", "用法用量", "适用症状", "禁忌", "购买日期",
                        "剩余数量", "单位", "最低库存", "绑定成员", "创建人", "标签", "是否私密", "创建时间"
                }, rows);
            }
            case "todo": {
                List<Object[]> rows = new ArrayList<>();
                for (Todo t : todoService.selectAllBySpace(spaceId)) {
                    rows.add(new Object[]{
                            t.getTitle(), fmt(t.getDueDate(), df), userIdToName.getOrDefault(t.getAssigneeId(), ""),
                            label(PRIORITY_LABELS, t.getPriority()), t.getRepeatRule(), t.getRemark(),
                            yesNo(t.getChecked() != null && t.getChecked() == 1), t.getTags(),
                            yesNo(t), fmt(t.getCreatedAt(), dtf)
                    });
                }
                return new ModuleExport("家庭待办", new String[]{
                        "标题", "截止日期", "分配给", "优先级", "循环规则", "备注", "已完成",
                        "标签", "是否私密", "创建时间"
                }, rows);
            }
            case "note": {
                List<Object[]> rows = new ArrayList<>();
                for (Note n : noteService.selectAllBySpace(spaceId)) {
                    rows.add(new Object[]{
                            n.getTitle(), n.getContent(), fmt(n.getShootDate(), df), n.getLocation(),
                            n.getImages() != null ? n.getImages().size() : 0, n.getTags(),
                            yesNo(n), fmt(n.getCreatedAt(), dtf)
                    });
                }
                return new ModuleExport("生活记事相册", new String[]{
                        "标题", "内容", "拍摄日期", "地点", "图片数", "标签", "是否私密", "创建时间"
                }, rows);
            }
            case "idoc": {
                List<Object[]> rows = new ArrayList<>();
                for (Idoc i : idocService.selectAllBySpace(spaceId)) {
                    rows.add(new Object[]{
                            label(DOC_TYPE_LABELS, i.getDocType()), i.getDocNumber(),
                            userIdToName.getOrDefault(i.getHolderId(), ""),
                            fmt(i.getIssueDate(), df), fmt(i.getExpireDate(), df),
                            i.getIssueAuthority(), i.getRemark(),
                            i.getImages() != null ? i.getImages().size() : 0, i.getTags(),
                            yesNo(i), fmt(i.getCreatedAt(), dtf)
                    });
                }
                return new ModuleExport("证件档案", new String[]{
                        "证件类型", "证件号", "持有人", "签发日期", "有效期", "发证机关", "备注",
                        "扫描件数", "标签", "是否私密", "创建时间"
                }, rows);
            }
            case "sidejob": {
                List<Object[]> rows = new ArrayList<>();
                for (Sidejob s : sidejobService.selectAllBySpace(spaceId)) {
                    rows.add(new Object[]{
                            s.getTitle(), label(SIDEJOB_CATEGORY_LABELS, s.getCategory()),
                            label(SIDEJOB_STATUS_LABELS, s.getStatus()), fmt(s.getStartDate(), df),
                            s.getIncome(), s.getCost(), label(SETTLE_CYCLE_LABELS, s.getSettleCycle()),
                            s.getClient(), userIdToName.getOrDefault(s.getOwnerId(), ""), s.getRemark(),
                            s.getImages() != null ? s.getImages().size() : 0, s.getTags(),
                            yesNo(s), fmt(s.getCreatedAt(), dtf)
                    });
                }
                return new ModuleExport("副业", new String[]{
                        "副业名称", "副业类型", "状态", "开始日期", "收入(元)", "支出(元)", "结算周期",
                        "客户/平台", "负责人", "备注", "凭证截图数", "标签", "是否私密", "创建时间"
                }, rows);
            }
            default:
                return null;
        }
    }

    // ------------------------------------------------------------------
    // Excel / ZIP 工具
    // ------------------------------------------------------------------

    /**
     * 生成单模块 Excel（使用 SXSSFWorkbook 流式写入，支持大数据量）
     */
    private void generateExcel(String filePath, ModuleExport export) throws IOException {
        Files.createDirectories(Paths.get(filePath).getParent());

        try (SXSSFWorkbook workbook = new SXSSFWorkbook(100)) {
            Sheet sheet = workbook.createSheet(export.sheetName);

            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);

            CellStyle dataStyle = workbook.createCellStyle();
            dataStyle.setBorderBottom(BorderStyle.THIN);
            dataStyle.setBorderTop(BorderStyle.THIN);
            dataStyle.setBorderLeft(BorderStyle.THIN);
            dataStyle.setBorderRight(BorderStyle.THIN);
            dataStyle.setWrapText(true);

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < export.headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(export.headers[i]);
                cell.setCellStyle(headerStyle);
            }

            for (int r = 0; r < export.rows.size(); r++) {
                Object[] values = export.rows.get(r);
                Row row = sheet.createRow(r + 1);
                for (int c = 0; c < values.length; c++) {
                    Cell cell = row.createCell(c);
                    cell.setCellStyle(dataStyle);
                    Object value = values[c];
                    if (value == null) {
                        cell.setCellValue("");
                    } else if (value instanceof Number) {
                        cell.setCellValue(((Number) value).doubleValue());
                    } else if (value instanceof Boolean) {
                        cell.setCellValue((Boolean) value);
                    } else {
                        cell.setCellValue(value.toString());
                    }
                }
            }

            for (int i = 0; i < export.headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            try (FileOutputStream fos = new FileOutputStream(filePath)) {
                workbook.write(fos);
            }
            workbook.dispose();
        }
    }

    /**
     * 打包图片到 ZIP（uploads 目录下全部图片，与 EAV 版行为一致）
     */
    private void packImagesToZip(ZipOutputStream zos, Long spaceId) throws IOException {
        Path uploadsDir = Paths.get(basePath);
        if (!Files.exists(uploadsDir)) {
            return;
        }

        Files.walk(uploadsDir)
                .filter(Files::isRegularFile)
                .filter(p -> {
                    String name = p.toString();
                    String ext = name.substring(name.lastIndexOf(".") + 1).toLowerCase();
                    return ext.equals("jpg") || ext.equals("jpeg") || ext.equals("png") || ext.equals("gif") || ext.equals("webp");
                })
                .forEach(p -> {
                    try {
                        String relativePath = uploadsDir.relativize(p).toString().replace("\\", "/");
                        addFileToZipCorrect(zos, p.toString(), "images/" + relativePath);
                    } catch (IOException e) {
                        log.warn("Failed to add image to zip: {}", p, e);
                    }
                });
    }

    private void addFileToZipCorrect(ZipOutputStream zos, String filePath, String entryName) throws IOException {
        try (java.io.FileInputStream fis = new java.io.FileInputStream(filePath)) {
            ZipEntry entry = new ZipEntry(entryName);
            zos.putNextEntry(entry);
            byte[] buffer = new byte[1024];
            int len;
            while ((len = fis.read(buffer)) > 0) {
                zos.write(buffer, 0, len);
            }
            zos.closeEntry();
        }
    }

    // ------------------------------------------------------------------
    // 小工具
    // ------------------------------------------------------------------

    private Map<Long, String> loadUserIdToName(Long spaceId) {
        Map<Long, String> userIdToName = new HashMap<>();
        List<SpaceMember> members = spaceMemberMapper.selectBySpaceId(spaceId);
        if (members == null) {
            return userIdToName;
        }
        for (SpaceMember m : members) {
            User user = userMapper.selectById(m.getUserId());
            if (user != null) {
                userIdToName.put(m.getUserId(),
                        user.getNickName() != null && !user.getNickName().trim().isEmpty()
                                ? user.getNickName() : user.getUsername());
            }
        }
        return userIdToName;
    }

    private static String creatorName(Map<Long, String> userIdToName, Object record) {
        // 创建人不单独成列逻辑：drug/todo/note/idoc/sidejob 的创建人列统一按 creatorId 解析
        if (record instanceof com.homelog.entity.BaseRecord) {
            return userIdToName.getOrDefault(((com.homelog.entity.BaseRecord) record).getCreatorId(), "未知");
        }
        return "";
    }

    private static String yesNo(Object record) {
        if (record instanceof com.homelog.entity.BaseRecord) {
            Integer isPrivate = ((com.homelog.entity.BaseRecord) record).getIsPrivate();
            return isPrivate != null && isPrivate == 1 ? "是" : "否";
        }
        return "否";
    }

    private static String yesNo(Boolean value) {
        return Boolean.TRUE.equals(value) ? "是" : "否";
    }

    private static String fmt(java.time.temporal.TemporalAccessor value, DateTimeFormatter formatter) {
        return value == null ? "" : formatter.format(value);
    }

    private static String label(Map<String, String> labels, String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        return labels.getOrDefault(value, value);
    }

    private static Map<String, String> mapOf(String... kv) {
        Map<String, String> map = new HashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            map.put(kv[i], kv[i + 1]);
        }
        return map;
    }
}