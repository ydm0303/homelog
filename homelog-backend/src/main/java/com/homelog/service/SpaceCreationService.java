package com.homelog.service;

import com.homelog.entity.Space;
import com.homelog.entity.SpaceMember;
import com.homelog.mapper.SpaceMemberMapper;
import com.homelog.mapper.SpaceMapper;
import com.homelog.security.Role;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 空间创建服务（设计文档 v1.2 §6.1 / 落地路线步 3）。
 *
 * <p>把「建一个可用的家」收敛成一步：插入 {@code homelog_space} → 以 owner 身份插入
 * 唯一成员关系。二者同事务，任一失败整体回滚。
 *
 * <p><b>去 EAV 化说明</b>：旧版此处还按 homelog_module_template/homelog_field_template
 * 实例化模块与字段行；5 个内置模块（drug/todo/note/idoc/sidejob）现为代码内固定集合
 * （见 {@link ModuleRegistry}），不再有 per-space 模块数据行，故种子逻辑整体移除。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SpaceCreationService {

    /** 空间默认名 */
    private static final String DEFAULT_SPACE_NAME = "我的家庭";

    /** 空间状态：正常 */
    private static final int SPACE_STATUS_ACTIVE = 1;

    /** 成员状态：在籍 */
    private static final int MEMBER_STATUS_ACTIVE = 1;

    private final SpaceMapper spaceMapper;
    private final SpaceMemberMapper spaceMemberMapper;

    /**
     * 为指定用户创建一个私有家庭空间。
     *
     * @param ownerId   空间所有者用户 ID
     * @param spaceName 空间名称，为空时用默认名
     * @return 新建空间 ID
     */
    @Transactional
    public Long createFamilySpaceWithPresets(Long ownerId, String spaceName) {
        if (ownerId == null) {
            throw new IllegalArgumentException("创建空间需要有效的所有者 ID");
        }

        // 1. 建空间，owner 固定为创建者（不支持转让）
        Space space = new Space()
                .setName(spaceName == null || spaceName.trim().isEmpty() ? DEFAULT_SPACE_NAME : spaceName.trim())
                .setOwnerId(ownerId)
                .setStatus(SPACE_STATUS_ACTIVE);
        spaceMapper.insert(space);
        Long spaceId = space.getId();

        // 2. owner 成员关系（角色 1，在籍）
        SpaceMember owner = new SpaceMember()
                .setSpaceId(spaceId)
                .setUserId(ownerId)
                .setRole(Role.OWNER)
                .setStatus(MEMBER_STATUS_ACTIVE)
                .setReceiveMail(1);
        spaceMemberMapper.insert(owner);

        log.info("家庭空间创建成功：spaceId={}, ownerId={}", spaceId, ownerId);
        return spaceId;
    }
}