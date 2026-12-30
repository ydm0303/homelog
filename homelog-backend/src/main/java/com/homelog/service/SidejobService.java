package com.homelog.service;

import com.homelog.dto.SidejobRequest;
import com.homelog.entity.Sidejob;
import com.homelog.mapper.SidejobMapper;
import com.homelog.mapper.SpaceMemberMapper;
import com.homelog.mapper.UserMapper;
import com.homelog.security.CurrentUserService;
import com.homelog.vo.SidejobVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;

/**
 * 副业服务（强类型 CRUD）
 */
@Service
@Slf4j
public class SidejobService extends BaseModuleService<Sidejob, SidejobVO> {

    public static final String MODULE_KEY = "sidejob";
    public static final String MODULE_NAME = "副业";

    public SidejobService(SidejobMapper mapper,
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
    protected SidejobVO toVO(Sidejob record, String creatorName, Integer viewerRole) {
        SidejobVO vo = new SidejobVO();
        vo.fillCommon(record, MODULE_KEY, MODULE_NAME, creatorName);
        vo.setCategory(record.getCategory());
        vo.setStatus(record.getStatus());
        vo.setStartDate(record.getStartDate());
        vo.setIncome(record.getIncome());
        vo.setCost(record.getCost());
        vo.setSettleCycle(record.getSettleCycle());
        vo.setClient(record.getClient());
        vo.setOwnerId(record.getOwnerId());
        vo.setRemark(record.getRemark());
        vo.setImages(record.getImages() != null ? record.getImages() : new ArrayList<>());
        return vo;
    }

    @Override
    public String keywordText(Sidejob record) {
        return DrugService.joinText(record.getClient(), record.getRemark());
    }

    @Transactional
    public SidejobVO create(SidejobRequest request) {
        Long spaceId = currentUserService.requireCurrentSpaceId();
        Long currentUserId = currentUserService.getCurrentUserId();
        requireWrite("创建记录");

        Sidejob record = new Sidejob();
        record.setSpaceId(spaceId);
        record.setCreatorId(currentUserId);
        applyRequest(record, request);
        record.setImages(request.getImages() != null ? request.getImages() : new ArrayList<>());
        mapper.insert(record);
        log.info("副业创建成功：记录ID={}，名称={}", record.getId(), record.getTitle());
        return toVO(record, resolveCreatorName(spaceId, currentUserId), currentUserService.getCurrentRole());
    }

    @Transactional
    public SidejobVO update(SidejobRequest request) {
        Long spaceId = currentUserService.requireCurrentSpaceId();
        requireWrite("修改记录");
        if (request.getId() == null) {
            throw new RuntimeException("记录ID不能为空");
        }

        Sidejob record = requireEditable(request.getId(), spaceId);
        applyRequest(record, request);
        if (request.getImages() != null) {
            record.setImages(request.getImages());
        }
        mapper.updateById(record);
        log.info("副业更新成功：记录ID={}", record.getId());
        return toVO(record, resolveCreatorName(spaceId, record.getCreatorId()), currentUserService.getCurrentRole());
    }

    @Transactional
    public void delete(Long recordId) {
        Long spaceId = currentUserService.requireCurrentSpaceId();
        requireDeletable(recordId, spaceId);
        mapper.deleteById(recordId);
        log.info("副业删除成功：记录ID={}", recordId);
    }

    private void applyRequest(Sidejob record, SidejobRequest request) {
        record.setTitle(request.getTitle());
        record.setCategory(request.getCategory());
        record.setStatus(request.getStatus());
        record.setStartDate(request.getStartDate());
        record.setIncome(request.getIncome());
        record.setCost(request.getCost());
        record.setSettleCycle(request.getSettleCycle());
        record.setClient(request.getClient());
        record.setOwnerId(request.getOwnerId());
        record.setRemark(request.getRemark());
        record.setTags(request.getTags());
        record.setIsPrivate(request.getIsPrivate() != null && request.getIsPrivate() == 1 ? 1 : 0);
        record.setRemindDate(request.getRemindDate());
    }
}
