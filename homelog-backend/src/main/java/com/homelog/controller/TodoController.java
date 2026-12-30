package com.homelog.controller;

import com.homelog.dto.IdRequest;
import com.homelog.dto.TodoRequest;
import com.homelog.service.TodoService;
import com.homelog.vo.PageResult;
import com.homelog.vo.TodoVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * 家庭待办控制器（强类型 CRUD）
 */
@RestController
@RequestMapping("/api/todo")
@RequiredArgsConstructor
@Slf4j
@Validated
public class TodoController {

    private final TodoService todoService;

    @GetMapping("/list")
    public ResponseEntity<PageResult<TodoVO>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String creator,
            @RequestParam(required = false) Boolean privateOnly) {
        return ResponseEntity.ok(todoService.list(page, size, keyword, tag, startDate, endDate, creator, privateOnly));
    }

    @GetMapping("/tags")
    public ResponseEntity<List<String>> tags() {
        return ResponseEntity.ok(todoService.tags());
    }

    @GetMapping("/detail")
    public ResponseEntity<TodoVO> detail(@RequestParam Long recordId) {
        TodoVO vo = todoService.detail(recordId);
        if (vo == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(vo);
    }

    @PostMapping("/create")
    public ResponseEntity<TodoVO> create(@Valid @RequestBody TodoRequest request) {
        return ResponseEntity.ok(todoService.create(request));
    }

    @PostMapping("/update")
    public ResponseEntity<TodoVO> update(@Valid @RequestBody TodoRequest request) {
        return ResponseEntity.ok(todoService.update(request));
    }

    @PostMapping("/delete")
    public ResponseEntity<Void> delete(@Valid @RequestBody IdRequest request) {
        todoService.delete(request.getId());
        return ResponseEntity.ok().build();
    }
}