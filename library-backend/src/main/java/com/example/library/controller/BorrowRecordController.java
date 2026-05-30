package com.example.library.controller;

import com.example.library.common.PageResult;
import com.example.library.common.Result;
import com.example.library.dto.PageQueryDTO;
import com.example.library.mapper.BorrowRecordMapper;
import com.example.library.vo.BorrowRecordVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/borrow-records")
public class BorrowRecordController {
    private final BorrowRecordMapper borrowRecordMapper;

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
}

