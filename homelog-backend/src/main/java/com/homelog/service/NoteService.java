package com.homelog.service;

import com.homelog.dto.NoteRequest;
import com.homelog.entity.Note;
import com.homelog.mapper.NoteMapper;
import com.homelog.mapper.SpaceMemberMapper;
import com.homelog.mapper.UserMapper;
import com.homelog.security.CurrentUserService;
import com.homelog.vo.NoteVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;

/**
 * 生活记事相册服务（强类型 CRUD）
 */
@Service
@Slf4j
public class NoteService extends BaseModuleService<Note, NoteVO> {

    public static final String MODULE_KEY = "note";
    public static final String MODULE_NAME = "生活记事相册";

    public NoteService(NoteMapper mapper,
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
    protected NoteVO toVO(Note record, String creatorName, Integer viewerRole) {
        NoteVO vo = new NoteVO();
        vo.fillCommon(record, MODULE_KEY, MODULE_NAME, creatorName);
        vo.setContent(record.getContent());
        vo.setImages(record.getImages() != null ? record.getImages() : new ArrayList<>());
        vo.setShootDate(record.getShootDate());
        vo.setLocation(record.getLocation());
        return vo;
    }

    @Override
    public String keywordText(Note record) {
        return DrugService.joinText(record.getContent(), record.getLocation());
    }

    @Transactional
    public NoteVO create(NoteRequest request) {
        Long spaceId = currentUserService.requireCurrentSpaceId();
        Long currentUserId = currentUserService.getCurrentUserId();
        requireWrite("创建记录");

        Note record = new Note();
        record.setSpaceId(spaceId);
        record.setCreatorId(currentUserId);
        applyRequest(record, request);
        record.setImages(request.getImages() != null ? request.getImages() : new ArrayList<>());
        mapper.insert(record);
        log.info("记事创建成功：记录ID={}，标题={}", record.getId(), record.getTitle());
        return toVO(record, resolveCreatorName(spaceId, currentUserId), currentUserService.getCurrentRole());
    }

    @Transactional
    public NoteVO update(NoteRequest request) {
        Long spaceId = currentUserService.requireCurrentSpaceId();
        requireWrite("修改记录");
        if (request.getId() == null) {
            throw new RuntimeException("记录ID不能为空");
        }

        Note record = requireEditable(request.getId(), spaceId);
        applyRequest(record, request);
        // 仅在请求显式携带图片列表时才更新（与 EAV 版语义一致）
        if (request.getImages() != null) {
            record.setImages(request.getImages());
        }
        mapper.updateById(record);
        log.info("记事更新成功：记录ID={}", record.getId());
        return toVO(record, resolveCreatorName(spaceId, record.getCreatorId()), currentUserService.getCurrentRole());
    }

    @Transactional
    public void delete(Long recordId) {
        Long spaceId = currentUserService.requireCurrentSpaceId();
        requireDeletable(recordId, spaceId);
        mapper.deleteById(recordId);
        log.info("记事删除成功：记录ID={}", recordId);
    }

    private void applyRequest(Note record, NoteRequest request) {
        record.setTitle(request.getTitle());
        record.setContent(request.getContent());
        record.setShootDate(request.getShootDate());
        record.setLocation(request.getLocation());
        record.setTags(request.getTags());
        record.setIsPrivate(request.getIsPrivate() != null && request.getIsPrivate() == 1 ? 1 : 0);
        record.setRemindDate(request.getRemindDate());
    }
}
