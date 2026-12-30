package com.homelog.service;

import com.homelog.dto.IdocRequest;
import com.homelog.entity.Idoc;
import com.homelog.mapper.IdocMapper;
import com.homelog.mapper.SpaceMemberMapper;
import com.homelog.mapper.UserMapper;
import com.homelog.security.CurrentUserService;
import com.homelog.security.Role;
import com.homelog.vo.IdocVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;

/**
 * 证件档案服务（强类型 CRUD）
 *
 * <p>证件号（docNumber）为字段级私密：非管理员视角的 VO 中剔除（与原 EAV 版
 * removePrivateFieldsForViewer 行为一致）。
 */
@Service
@Slf4j
public class IdocService extends BaseModuleService<Idoc, IdocVO> {

    public static final String MODULE_KEY = "idoc";
    public static final String MODULE_NAME = "证件档案";

    public IdocService(IdocMapper mapper,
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
    protected IdocVO toVO(Idoc record, String creatorName, Integer viewerRole) {
        IdocVO vo = new IdocVO();
        vo.fillCommon(record, MODULE_KEY, MODULE_NAME, creatorName);
        vo.setDocType(record.getDocType());
        // 私密字段：非管理员不返回证件号
        vo.setDocNumber(Role.canSeePrivate(viewerRole) ? record.getDocNumber() : null);
        vo.setHolderId(record.getHolderId());
        vo.setIssueDate(record.getIssueDate());
        vo.setExpireDate(record.getExpireDate());
        vo.setIssueAuthority(record.getIssueAuthority());
        vo.setRemark(record.getRemark());
        vo.setImages(record.getImages() != null ? record.getImages() : new ArrayList<>());
        return vo;
    }

    @Override
    public String keywordText(Idoc record) {
        return DrugService.joinText(record.getDocNumber(), record.getIssueAuthority(), record.getRemark());
    }

    @Transactional
    public IdocVO create(IdocRequest request) {
        Long spaceId = currentUserService.requireCurrentSpaceId();
        Long currentUserId = currentUserService.getCurrentUserId();
        requireWrite("创建记录");

        Idoc record = new Idoc();
        record.setSpaceId(spaceId);
        record.setCreatorId(currentUserId);
        applyRequest(record, request);
        record.setImages(request.getImages() != null ? request.getImages() : new ArrayList<>());
        mapper.insert(record);
        log.info("证件创建成功：记录ID={}，证件类型={}", record.getId(), record.getDocType());
        return toVO(record, resolveCreatorName(spaceId, currentUserId), currentUserService.getCurrentRole());
    }

    @Transactional
    public IdocVO update(IdocRequest request) {
        Long spaceId = currentUserService.requireCurrentSpaceId();
        requireWrite("修改记录");
        if (request.getId() == null) {
            throw new RuntimeException("记录ID不能为空");
        }

        Idoc record = requireEditable(request.getId(), spaceId);
        applyRequest(record, request);
        if (request.getImages() != null) {
            record.setImages(request.getImages());
        }
        mapper.updateById(record);
        log.info("证件更新成功：记录ID={}", record.getId());
        return toVO(record, resolveCreatorName(spaceId, record.getCreatorId()), currentUserService.getCurrentRole());
    }

    @Transactional
    public void delete(Long recordId) {
        Long spaceId = currentUserService.requireCurrentSpaceId();
        requireDeletable(recordId, spaceId);
        mapper.deleteById(recordId);
        log.info("证件删除成功：记录ID={}", recordId);
    }

    private void applyRequest(Idoc record, IdocRequest request) {
        record.setTitle(request.getTitle());
        record.setDocType(request.getDocType());
        record.setDocNumber(request.getDocNumber());
        record.setHolderId(request.getHolderId());
        record.setIssueDate(request.getIssueDate());
        record.setExpireDate(request.getExpireDate());
        record.setIssueAuthority(request.getIssueAuthority());
        record.setRemark(request.getRemark());
        record.setTags(request.getTags());
        record.setIsPrivate(request.getIsPrivate() != null && request.getIsPrivate() == 1 ? 1 : 0);
        record.setRemindDate(request.getRemindDate());
    }
}
