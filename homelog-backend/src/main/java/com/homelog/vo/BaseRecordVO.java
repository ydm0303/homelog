package com.homelog.vo;

import com.homelog.entity.BaseRecord;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 模块记录 VO 基类（公共字段，JSON 驼峰输出）。
 *
 * <p>5 个模块 VO 继承本类并追加各自的模块字段（扁平结构，不再有 dataJson）。
 */
@Data
public class BaseRecordVO {

    private Long id;
    private Long spaceId;
    private String moduleKey;
    private String moduleName;
    private String title;
    private Long creatorId;
    private String creatorName;
    private Integer isPrivate;
    private String tags;
    private LocalDate remindDate;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 从实体填充公共字段（moduleKey/moduleName/creatorName 由子类服务传入）。
     *  public：供不同包的模块服务（toVO）调用。 */
    public void fillCommon(BaseRecord record, String moduleKey, String moduleName, String creatorName) {
        this.id = record.getId();
        this.spaceId = record.getSpaceId();
        this.moduleKey = moduleKey;
        this.moduleName = moduleName;
        this.title = record.getTitle();
        this.creatorId = record.getCreatorId();
        this.creatorName = creatorName;
        this.isPrivate = record.getIsPrivate();
        this.tags = record.getTags();
        this.remindDate = record.getRemindDate();
        this.createdAt = record.getCreatedAt();
        this.updatedAt = record.getUpdatedAt();
    }
}
