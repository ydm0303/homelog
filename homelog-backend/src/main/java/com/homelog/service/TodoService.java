package com.homelog.service;

import com.homelog.dto.TodoRequest;
import com.homelog.entity.Todo;
import com.homelog.mapper.SpaceMemberMapper;
import com.homelog.mapper.TodoMapper;
import com.homelog.mapper.UserMapper;
import com.homelog.security.CurrentUserService;
import com.homelog.vo.TodoVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 家庭待办服务（强类型 CRUD）
 */
@Service
@Slf4j
public class TodoService extends BaseModuleService<Todo, TodoVO> {

    public static final String MODULE_KEY = "todo";
    public static final String MODULE_NAME = "家庭待办";

    public TodoService(TodoMapper mapper,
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
    protected TodoVO toVO(Todo record, String creatorName, Integer viewerRole) {
        TodoVO vo = new TodoVO();
        vo.fillCommon(record, MODULE_KEY, MODULE_NAME, creatorName);
        vo.setDueDate(record.getDueDate());
        vo.setAssigneeId(record.getAssigneeId());
        vo.setPriority(record.getPriority());
        vo.setRepeatRule(record.getRepeatRule());
        vo.setRemark(record.getRemark());
        vo.setChecked(record.getChecked() != null && record.getChecked() == 1);
        return vo;
    }

    @Override
    public String keywordText(Todo record) {
        return DrugService.joinText(record.getRemark());
    }

    @Transactional
    public TodoVO create(TodoRequest request) {
        Long spaceId = currentUserService.requireCurrentSpaceId();
        Long currentUserId = currentUserService.getCurrentUserId();
        requireWrite("创建记录");

        Todo record = new Todo();
        record.setSpaceId(spaceId);
        record.setCreatorId(currentUserId);
        applyRequest(record, request);
        mapper.insert(record);
        log.info("待办创建成功：记录ID={}，标题={}", record.getId(), record.getTitle());
        return toVO(record, resolveCreatorName(spaceId, currentUserId), currentUserService.getCurrentRole());
    }

    @Transactional
    public TodoVO update(TodoRequest request) {
        Long spaceId = currentUserService.requireCurrentSpaceId();
        requireWrite("修改记录");
        if (request.getId() == null) {
            throw new RuntimeException("记录ID不能为空");
        }

        Todo record = requireEditable(request.getId(), spaceId);
        applyRequest(record, request);
        mapper.updateById(record);
        log.info("待办更新成功：记录ID={}", record.getId());
        return toVO(record, resolveCreatorName(spaceId, record.getCreatorId()), currentUserService.getCurrentRole());
    }

    @Transactional
    public void delete(Long recordId) {
        Long spaceId = currentUserService.requireCurrentSpaceId();
        requireDeletable(recordId, spaceId);
        mapper.deleteById(recordId);
        log.info("待办删除成功：记录ID={}", recordId);
    }

    private void applyRequest(Todo record, TodoRequest request) {
        record.setTitle(request.getTitle());
        record.setDueDate(request.getDueDate());
        record.setAssigneeId(request.getAssigneeId());
        record.setPriority(request.getPriority());
        record.setRepeatRule(request.getRepeatRule());
        record.setRemark(request.getRemark());
        record.setChecked(Boolean.TRUE.equals(request.getChecked()) ? 1 : 0);
        record.setTags(request.getTags());
        record.setIsPrivate(request.getIsPrivate() != null && request.getIsPrivate() == 1 ? 1 : 0);
        record.setRemindDate(request.getRemindDate());
    }
}
