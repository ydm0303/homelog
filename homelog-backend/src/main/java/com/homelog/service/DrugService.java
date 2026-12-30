package com.homelog.service;

import com.homelog.dto.DrugRequest;
import com.homelog.entity.Drug;
import com.homelog.mapper.DrugMapper;
import com.homelog.mapper.SpaceMemberMapper;
import com.homelog.mapper.UserMapper;
import com.homelog.security.CurrentUserService;
import com.homelog.vo.DrugVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 药品档案服务（强类型 CRUD）
 */
@Service
@Slf4j
public class DrugService extends BaseModuleService<Drug, DrugVO> {

    public static final String MODULE_KEY = "drug";
    public static final String MODULE_NAME = "药品档案";

    public DrugService(DrugMapper mapper,
                       SpaceMemberMapper spaceMemberMapper,
                       UserMapper userMapper,
                       CurrentUserService currentUserService) {
        super(mapper, spaceMemberMapper, userMapper, currentUserService);
    }

    @Override
    public String moduleKey() {
        return MODULE_KEY;
    }

    @Override
    public String moduleName() {
        return MODULE_NAME;
    }

    @Override
    protected DrugVO toVO(Drug record, String creatorName, Integer viewerRole) {
        DrugVO vo = new DrugVO();
        vo.fillCommon(record, MODULE_KEY, MODULE_NAME, creatorName);
        vo.setDrugName(record.getDrugName());
        vo.setExpireDate(record.getExpireDate());
        vo.setLocation(record.getLocation());
        vo.setUsageDosage(record.getUsageDosage());
        vo.setIndications(record.getIndications());
        vo.setContraindication(record.getContraindication());
        vo.setPurchaseDate(record.getPurchaseDate());
        vo.setQuantity(record.getQuantity());
        vo.setUnit(record.getUnit());
        vo.setMinStock(record.getMinStock());
        vo.setMemberId(record.getMemberId());
        return vo;
    }

    @Override
    public String keywordText(Drug record) {
        return joinText(record.getDrugName(), record.getLocation(), record.getIndications(), record.getUsageDosage());
    }

    @Transactional
    public DrugVO create(DrugRequest request) {
        Long spaceId = currentUserService.requireCurrentSpaceId();
        Long currentUserId = currentUserService.getCurrentUserId();
        requireWrite("创建记录");

        Drug record = new Drug();
        record.setSpaceId(spaceId);
        record.setCreatorId(currentUserId);
        applyRequest(record, request);
        // 标题默认=药品名；提醒日期未显式传时回退到有效期（与 EAV 版行为一致）
        record.setTitle(request.getDrugName());
        record.setRemindDate(request.getRemindDate() != null ? request.getRemindDate() : request.getExpireDate());
        mapper.insert(record);
        log.info("药品创建成功：记录ID={}，药品名={}", record.getId(), record.getDrugName());
        return toVO(record, resolveCreatorName(spaceId, currentUserId), currentUserService.getCurrentRole());
    }

    @Transactional
    public DrugVO update(DrugRequest request) {
        Long spaceId = currentUserService.requireCurrentSpaceId();
        requireWrite("修改记录");
        if (request.getId() == null) {
            throw new RuntimeException("记录ID不能为空");
        }

        Drug record = requireEditable(request.getId(), spaceId);
        applyRequest(record, request);
        record.setTitle(request.getDrugName());
        record.setRemindDate(request.getRemindDate() != null ? request.getRemindDate() : record.getExpireDate());
        mapper.updateById(record);
        log.info("药品更新成功：记录ID={}", record.getId());
        return toVO(record, resolveCreatorName(spaceId, record.getCreatorId()), currentUserService.getCurrentRole());
    }

    @Transactional
    public void delete(Long recordId) {
        Long spaceId = currentUserService.requireCurrentSpaceId();
        requireDeletable(recordId, spaceId);
        mapper.deleteById(recordId);
        log.info("药品删除成功：记录ID={}", recordId);
    }

    private void applyRequest(Drug record, DrugRequest request) {
        record.setDrugName(request.getDrugName());
        record.setExpireDate(request.getExpireDate());
        record.setLocation(request.getLocation());
        record.setUsageDosage(request.getUsageDosage());
        record.setIndications(request.getIndications());
        record.setContraindication(request.getContraindication());
        record.setPurchaseDate(request.getPurchaseDate());
        record.setQuantity(request.getQuantity());
        record.setUnit(request.getUnit());
        record.setMinStock(request.getMinStock());
        record.setMemberId(request.getMemberId());
        record.setTags(request.getTags());
        record.setIsPrivate(request.getIsPrivate() != null && request.getIsPrivate() == 1 ? 1 : 0);
    }

    static String joinText(String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part != null && !part.trim().isEmpty()) {
                if (sb.length() > 0) sb.append(' ');
                sb.append(part);
            }
        }
        return sb.toString();
    }
}
