package com.homelog.controller;

import com.homelog.dto.IdocRequest;
import com.homelog.dto.IdRequest;
import com.homelog.service.IdocService;
import com.homelog.vo.IdocVO;
import com.homelog.vo.PageResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * 证件档案控制器（强类型 CRUD）
 */
@RestController
@RequestMapping("/api/idoc")
@RequiredArgsConstructor
@Slf4j
@Validated
public class IdocController {

    private final IdocService idocService;

    @GetMapping("/list")
    public ResponseEntity<PageResult<IdocVO>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String creator,
            @RequestParam(required = false) Boolean privateOnly) {
        return ResponseEntity.ok(idocService.list(page, size, keyword, tag, startDate, endDate, creator, privateOnly));
    }

    @GetMapping("/tags")
    public ResponseEntity<List<String>> tags() {
        return ResponseEntity.ok(idocService.tags());
    }

    @GetMapping("/detail")
    public ResponseEntity<IdocVO> detail(@RequestParam Long recordId) {
        IdocVO vo = idocService.detail(recordId);
        if (vo == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(vo);
    }

    @PostMapping("/create")
    public ResponseEntity<IdocVO> create(@Valid @RequestBody IdocRequest request) {
        return ResponseEntity.ok(idocService.create(request));
    }

    @PostMapping("/update")
    public ResponseEntity<IdocVO> update(@Valid @RequestBody IdocRequest request) {
        return ResponseEntity.ok(idocService.update(request));
    }

    @PostMapping("/delete")
    public ResponseEntity<Void> delete(@Valid @RequestBody IdRequest request) {
        idocService.delete(request.getId());
        return ResponseEntity.ok().build();
    }
}