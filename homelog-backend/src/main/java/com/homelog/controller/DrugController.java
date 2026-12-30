package com.homelog.controller;

import com.homelog.dto.DrugRequest;
import com.homelog.dto.IdRequest;
import com.homelog.service.DrugService;
import com.homelog.vo.DrugVO;
import com.homelog.vo.PageResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * 药品档案控制器（强类型 CRUD）
 * 规范：只使用 GET/POST，参数通过 query 或 body 传递
 */
@RestController
@RequestMapping("/api/drug")
@RequiredArgsConstructor
@Slf4j
@Validated
public class DrugController {

    private final DrugService drugService;

    /** 列表：GET /api/drug/list?page=1&size=20&keyword=&tag=&startDate=&endDate=&creator=&privateOnly= */
    @GetMapping("/list")
    public ResponseEntity<PageResult<DrugVO>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String creator,
            @RequestParam(required = false) Boolean privateOnly) {
        return ResponseEntity.ok(drugService.list(page, size, keyword, tag, startDate, endDate, creator, privateOnly));
    }

    /** 标签聚合：GET /api/drug/tags */
    @GetMapping("/tags")
    public ResponseEntity<List<String>> tags() {
        return ResponseEntity.ok(drugService.tags());
    }

    /** 详情：GET /api/drug/detail?recordId=xxx */
    @GetMapping("/detail")
    public ResponseEntity<DrugVO> detail(@RequestParam Long recordId) {
        DrugVO vo = drugService.detail(recordId);
        if (vo == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(vo);
    }

    /** 创建：POST /api/drug/create */
    @PostMapping("/create")
    public ResponseEntity<DrugVO> create(@Valid @RequestBody DrugRequest request) {
        return ResponseEntity.ok(drugService.create(request));
    }

    /** 更新：POST /api/drug/update */
    @PostMapping("/update")
    public ResponseEntity<DrugVO> update(@Valid @RequestBody DrugRequest request) {
        return ResponseEntity.ok(drugService.update(request));
    }

    /** 删除：POST /api/drug/delete */
    @PostMapping("/delete")
    public ResponseEntity<Void> delete(@Valid @RequestBody IdRequest request) {
        drugService.delete(request.getId());
        return ResponseEntity.ok().build();
    }
}