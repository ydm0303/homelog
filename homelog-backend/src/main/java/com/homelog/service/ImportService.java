package com.homelog.service;

import com.homelog.entity.Drug;
import com.homelog.entity.SpaceMember;
import com.homelog.entity.User;
import com.homelog.mapper.DrugMapper;
import com.homelog.mapper.SpaceMemberMapper;
import com.homelog.mapper.UserMapper;
import com.homelog.security.CurrentUserService;
import com.homelog.vo.ImportErrorVO;
import com.homelog.vo.ImportResultVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 药品 CSV 导入服务
 * 固定列头模板：药品名、有效期、存放位置、用法用量、适用症状、禁忌、购买日期、剩余数量、绑定成员邮箱
 *
 * <p>去 EAV 化后直接写 {@code homelog_drug} 实体表（不再经过 module/field 元数据）。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ImportService {

    private final DrugMapper drugMapper;
    private final SpaceMemberMapper spaceMemberMapper;
    private final UserMapper userMapper;
    private final CurrentUserService currentUserService;

    @Value("${homelog.storage.local.base-path:./uploads}")
    private String basePath;

    // 药品模块固定列头（按顺序）
    private static final String[] DRUG_CSV_HEADERS = {
            "药品名", "有效期", "存放位置", "用法用量", "适用症状", "禁忌", "购买日期", "剩余数量", "绑定成员邮箱"
    };

    /**
     * 预检模式：解析 CSV，验证数据，返回错误详情（不入库）
     */
    public ImportResultVO preview(MultipartFile file) {
        return processImport(file, true);
    }

    /**
     * 正式导入：解析 CSV，验证通过的数据入库，返回统计结果
     */
    @Transactional
    public ImportResultVO importDrug(MultipartFile file) {
        return processImport(file, false);
    }

    /**
     * 核心处理逻辑
     */
    private ImportResultVO processImport(MultipartFile file, boolean previewOnly) {
        ImportResultVO result = new ImportResultVO();
        List<ImportErrorVO> errors = new ArrayList<>();
        int successCount = 0;
        int totalRows = 0;

        log.info("开始处理 CSV 导入：是否仅预检={}", previewOnly);

        Long spaceId = currentUserService.getCurrentSpaceId();
        if (spaceId == null) {
            throw new RuntimeException("当前账号未加入任何家庭空间，无法导入");
        }

        // 空间成员邮箱映射（用于绑定成员）
        List<SpaceMember> members = spaceMemberMapper.selectBySpaceId(spaceId);
        Map<String, Long> emailToUserId = new HashMap<>();
        if (members != null) {
            for (SpaceMember m : members) {
                User user = userMapper.selectById(m.getUserId());
                if (user != null && user.getEmail() != null) {
                    emailToUserId.put(user.getEmail(), m.getUserId());
                }
            }
        }

        try (CSVParser parser = CSVParser.parse(file.getInputStream(), StandardCharsets.UTF_8,
                CSVFormat.DEFAULT.withFirstRecordAsHeader().withTrim())) {

            for (CSVRecord record : parser) {
                totalRows++;
                int rowNum = (int) (record.getRecordNumber() + 1); // 含表头

                try {
                    Drug drug = parseRow(record, emailToUserId, errors, rowNum);

                    if (errors.stream().anyMatch(e -> e.getRowNum() == rowNum)) {
                        log.warn("CSV import row {} skipped due to validation errors", rowNum);
                        continue; // 该行有错误，跳过
                    }

                    if (!previewOnly) {
                        saveDrug(spaceId, drug);
                    }
                    successCount++;

                } catch (Exception e) {
                    log.warn("CSV import row {} failed: {}", rowNum, e.getMessage());
                    errors.add(new ImportErrorVO()
                            .setRowNum(rowNum)
                            .setRowData(DRUG_CSV_HEADERS)
                            .setErrorMessage(e.getMessage()));
                }
            }

        } catch (IOException e) {
            log.error("CSV parse failed", e);
            throw new RuntimeException("CSV 解析失败: " + e.getMessage());
        }

        result.setTotalRows(totalRows);
        result.setSuccessRows(successCount);
        result.setFailedRows(errors.size());
        result.setErrors(errors);

        // 预检模式：生成错误 CSV 下载
        if (previewOnly && !errors.isEmpty()) {
            String errorCsvPath = generateErrorCsv(errors);
            result.setErrorCsvPath(errorCsvPath);
        }

        return result;
    }

    /**
     * 解析单行数据为药品实体（含校验；有错误时追加到 errors 并返回 null 字段不完整的实体）
     */
    private Drug parseRow(CSVRecord record, Map<String, Long> emailToUserId,
                          List<ImportErrorVO> errors, int rowNum) {
        Drug drug = new Drug();

        // 0: 药品名（必填）
        String drugName = cell(record, 0);
        if (drugName.isEmpty()) {
            errors.add(new ImportErrorVO().setRowNum(rowNum).setErrorMessage("必填字段为空: " + DRUG_CSV_HEADERS[0]));
        } else {
            drug.setDrugName(drugName);
        }

        // 1: 有效期（必填，日期）
        String expireDate = cell(record, 1);
        if (expireDate.isEmpty()) {
            errors.add(new ImportErrorVO().setRowNum(rowNum).setErrorMessage("必填字段为空: " + DRUG_CSV_HEADERS[1]));
        } else {
            try {
                drug.setExpireDate(LocalDate.parse(expireDate, DateTimeFormatter.ISO_LOCAL_DATE));
            } catch (Exception e) {
                errors.add(new ImportErrorVO().setRowNum(rowNum)
                        .setErrorMessage(DRUG_CSV_HEADERS[1] + " 格式错误: 期望 yyyy-MM-dd"));
            }
        }

        // 2-5: 文本列
        drug.setLocation(cell(record, 2));
        drug.setUsageDosage(cell(record, 3));
        drug.setIndications(cell(record, 4));
        drug.setContraindication(cell(record, 5));

        // 6: 购买日期（日期）
        String purchaseDate = cell(record, 6);
        if (!purchaseDate.isEmpty()) {
            try {
                drug.setPurchaseDate(LocalDate.parse(purchaseDate, DateTimeFormatter.ISO_LOCAL_DATE));
            } catch (Exception e) {
                errors.add(new ImportErrorVO().setRowNum(rowNum)
                        .setErrorMessage(DRUG_CSV_HEADERS[6] + " 格式错误: 期望 yyyy-MM-dd"));
            }
        }

        // 7: 剩余数量（整数）
        String quantity = cell(record, 7);
        if (!quantity.isEmpty()) {
            try {
                drug.setQuantity(Integer.parseInt(quantity));
            } catch (Exception e) {
                errors.add(new ImportErrorVO().setRowNum(rowNum)
                        .setErrorMessage(DRUG_CSV_HEADERS[7] + " 格式错误: 期望整数"));
            }
        }

        // 8: 绑定成员邮箱
        String memberEmail = cell(record, 8);
        if (!memberEmail.isEmpty()) {
            if (!memberEmail.contains("@")) {
                errors.add(new ImportErrorVO().setRowNum(rowNum)
                        .setErrorMessage("邮箱格式不正确: " + memberEmail));
            } else if (!emailToUserId.containsKey(memberEmail)) {
                errors.add(new ImportErrorVO().setRowNum(rowNum)
                        .setErrorMessage("成员不存在: " + memberEmail));
            } else {
                drug.setMemberId(emailToUserId.get(memberEmail));
            }
        }

        return drug;
    }

    private static String cell(CSVRecord record, int index) {
        if (index >= record.size()) {
            return "";
        }
        String value = record.get(index);
        return value == null ? "" : value.trim();
    }

    /**
     * 保存药品记录（标题=药品名；提醒日期=有效期；与 EAV 版导入行为一致）
     */
    private void saveDrug(Long spaceId, Drug parsed) {
        Long currentUserId = currentUserService.getCurrentUserId();

        Drug record = new Drug();
        record.setSpaceId(spaceId);
        record.setCreatorId(currentUserId);
        record.setTitle(parsed.getDrugName());
        record.setRemindDate(parsed.getExpireDate());
        record.setIsPrivate(0);
        record.setTags(null);
        record.setDrugName(parsed.getDrugName());
        record.setExpireDate(parsed.getExpireDate());
        record.setLocation(parsed.getLocation());
        record.setUsageDosage(parsed.getUsageDosage());
        record.setIndications(parsed.getIndications());
        record.setContraindication(parsed.getContraindication());
        record.setPurchaseDate(parsed.getPurchaseDate());
        record.setQuantity(parsed.getQuantity());
        record.setMemberId(parsed.getMemberId());
        record.setCreatedAt(LocalDateTime.now());
        record.setUpdatedAt(LocalDateTime.now());

        drugMapper.insert(record);
    }

    /**
     * 生成错误 CSV 供下载
     */
    private String generateErrorCsv(List<ImportErrorVO> errors) {
        try {
            String dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
            String filename = String.format("import_errors_%s.csv", dateStr);
            String dirPath = basePath + "/import_errors";
            java.nio.file.Path dir = java.nio.file.Paths.get(dirPath);
            java.nio.file.Files.createDirectories(dir);
            java.nio.file.Path filePath = dir.resolve(filename);

            try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
                 OutputStreamWriter writer = new OutputStreamWriter(baos, StandardCharsets.UTF_8);
                 CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT
                         .withHeader("行号", "错误信息"))) {

                for (ImportErrorVO error : errors) {
                    printer.printRecord(error.getRowNum(), error.getErrorMessage());
                }
                printer.flush();

                java.nio.file.Files.write(filePath, baos.toByteArray());
            }

            return "/api/files/import_errors/" + filename;

        } catch (IOException e) {
            log.error("Generate error CSV failed", e);
            return null;
        }
    }
}