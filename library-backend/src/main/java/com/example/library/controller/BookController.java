package com.example.library.controller;

import com.example.library.common.PageResult;
import com.example.library.common.Result;
import com.example.library.dto.PageQueryDTO;
import com.example.library.mapper.BookMapper;
import com.example.library.vo.BookVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/books")
public class BookController {
    private final BookMapper bookMapper;

    @GetMapping
    public Result<PageResult<BookVO>> list(@Valid PageQueryDTO query) {
        long page = query.getPage();
        long size = query.getSize();
        long offset = (page - 1) * size;
        String keyword = normalize(query.getKeyword());
        return Result.ok(new PageResult<>(
                bookMapper.countBooks(keyword),
                page,
                size,
                bookMapper.selectBookPage(keyword, offset, size)
        ));
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}

