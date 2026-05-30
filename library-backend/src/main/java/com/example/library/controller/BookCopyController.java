package com.example.library.controller;

import com.example.library.common.Result;
import com.example.library.mapper.BookCopyMapper;
import com.example.library.vo.BookCopyOptionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/book-copies")
public class BookCopyController {
    private final BookCopyMapper bookCopyMapper;

    @GetMapping("/available")
    public Result<List<BookCopyOptionVO>> available(@RequestParam(required = false) String keyword) {
        String normalized = StringUtils.hasText(keyword) ? keyword.trim() : null;
        return Result.ok(bookCopyMapper.selectAvailableOptions(normalized));
    }
}

