package com.homelog.controller;

import com.homelog.dto.IdRequest;
import com.homelog.dto.SidejobRequest;
import com.homelog.service.SidejobService;
import com.homelog.vo.PageResult;
import com.homelog.vo.SidejobVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * 副业控制器（强类型 CRUD）
 */
@RestController
@RequestMapping("/api/sidejob")
@RequiredArgsConstructor
@Slf4j
@Validated
public class SidejobController {

    private final SidejobService sidejobService;

    @GetMapping("/list")
    public ResponseEntity<PageResult<SidejobVO>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String creator,
            @RequestParam(required = false) Boolean privateOnly) {
        return ResponseEntity.ok(sidejobService.list(page, size, keyword, tag, startDate, endDate, creator, privateOnly));
    }

    @GetMapping("/tags")
    public ResponseEntity<List<String>> tags() {
        return ResponseEntity.ok(sidejobService.tags());
    }

    @GetMapping("/detail")
    public ResponseEntity<SidejobVO> detail(@RequestParam Long recordId) {
        SidejobVO vo = sidejobService.detail(recordId);
        if (vo == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(vo);
    }

    @PostMapping("/create")
    public ResponseEntity<SidejobVO> create(@Valid @RequestBody SidejobRequest request) {
        return ResponseEntity.ok(sidejobService.create(request));
    }

    @PostMapping("/update")
    public ResponseEntity<SidejobVO> update(@Valid @RequestBody SidejobRequest request) {
        return ResponseEntity.ok(sidejobService.update(request));
    }

    @PostMapping("/delete")
    public ResponseEntity<Void> delete(@Valid @RequestBody IdRequest request) {
        sidejobService.delete(request.getId());
        return ResponseEntity.ok().build();
    }
}