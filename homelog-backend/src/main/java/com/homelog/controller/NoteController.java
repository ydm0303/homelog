package com.homelog.controller;

import com.homelog.dto.IdRequest;
import com.homelog.dto.NoteRequest;
import com.homelog.service.NoteService;
import com.homelog.vo.NoteVO;
import com.homelog.vo.PageResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * 生活记事相册控制器（强类型 CRUD）
 */
@RestController
@RequestMapping("/api/note")
@RequiredArgsConstructor
@Slf4j
@Validated
public class NoteController {

    private final NoteService noteService;

    @GetMapping("/list")
    public ResponseEntity<PageResult<NoteVO>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String creator,
            @RequestParam(required = false) Boolean privateOnly) {
        return ResponseEntity.ok(noteService.list(page, size, keyword, tag, startDate, endDate, creator, privateOnly));
    }

    @GetMapping("/tags")
    public ResponseEntity<List<String>> tags() {
        return ResponseEntity.ok(noteService.tags());
    }

    @GetMapping("/detail")
    public ResponseEntity<NoteVO> detail(@RequestParam Long recordId) {
        NoteVO vo = noteService.detail(recordId);
        if (vo == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(vo);
    }

    @PostMapping("/create")
    public ResponseEntity<NoteVO> create(@Valid @RequestBody NoteRequest request) {
        return ResponseEntity.ok(noteService.create(request));
    }

    @PostMapping("/update")
    public ResponseEntity<NoteVO> update(@Valid @RequestBody NoteRequest request) {
        return ResponseEntity.ok(noteService.update(request));
    }

    @PostMapping("/delete")
    public ResponseEntity<Void> delete(@Valid @RequestBody IdRequest request) {
        noteService.delete(request.getId());
        return ResponseEntity.ok().build();
    }
}