package com.example.library.controller;

import com.example.library.common.PageResult;
import com.example.library.common.Result;
import com.example.library.dto.BorrowActionDTO;
import com.example.library.dto.BorrowCreateDTO;
import com.example.library.dto.PageQueryDTO;
import com.example.library.entity.BorrowRecord;
import com.example.library.mapper.BorrowRecordMapper;
import com.example.library.service.BorrowService;
import com.example.library.vo.BorrowRecordVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/borrow-records")
public class BorrowRecordController {
    private final BorrowRecordMapper borrowRecordMapper;
    private final BorrowService borrowService;

    @GetMapping
    public Result<PageResult<BorrowRecordVO>> list(@Valid PageQueryDTO query) {
        long page = query.getPage();
        long size = query.getSize();
        long offset = (page - 1) * size;
        String keyword = query.getKeyword() == null || query.getKeyword().isBlank() ? null : query.getKeyword().trim();
        return Result.ok(new PageResult<>(
                borrowRecordMapper.countBorrowRecords(keyword),
                page,
                size,
                borrowRecordMapper.selectBorrowRecordPage(keyword, offset, size)
        ));
    }

    @PostMapping
    public Result<BorrowRecord> borrow(@Valid @RequestBody BorrowCreateDTO dto) {
        return Result.ok(borrowService.borrow(dto));
    }

    @PostMapping("/{id}/return")
    public Result<BorrowRecord> returnBook(@PathVariable Long id, @Valid @RequestBody(required = false) BorrowActionDTO dto) {
        return Result.ok(borrowService.returnBook(id, dto));
    }

    @PostMapping("/{id}/renew")
    public Result<BorrowRecord> renew(@PathVariable Long id, @Valid @RequestBody(required = false) BorrowActionDTO dto) {
        return Result.ok(borrowService.renew(id, dto));
    }

    @PostMapping("/{id}/lost")
    public Result<BorrowRecord> markLost(@PathVariable Long id, @Valid @RequestBody(required = false) BorrowActionDTO dto) {
        return Result.ok(borrowService.markLost(id, dto));
    }
}
