package com.example.library.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.library.common.PageResult;
import com.example.library.common.Result;
import com.example.library.dto.PageQueryDTO;
import com.example.library.entity.Reader;
import com.example.library.mapper.ReaderMapper;
import com.example.library.security.LoginUser;
import com.example.library.security.UserContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/readers")
public class ReaderController {
    private final ReaderMapper readerMapper;

    @GetMapping
    public Result<PageResult<Reader>> list(@Valid PageQueryDTO query) {
        String keyword = StringUtils.hasText(query.getKeyword()) ? query.getKeyword().trim() : null;
        LoginUser current = UserContext.get();
        Long currentReaderId = current != null && Integer.valueOf(3).equals(current.getRole()) ? current.getReaderId() : null;
        if (currentReaderId != null) {
            Reader reader = readerMapper.selectById(currentReaderId);
            List<Reader> records = reader == null ? List.of() : List.of(reader);
            return Result.ok(new PageResult<>((long) records.size(), query.getPage(), query.getSize(), records));
        }
        Page<Reader> page = readerMapper.selectPage(
                new Page<>(query.getPage(), query.getSize()),
                new LambdaQueryWrapper<Reader>()
                        .like(keyword != null, Reader::getName, keyword)
                        .or(keyword != null, wrapper -> wrapper.like(Reader::getReaderNo, keyword))
                        .orderByAsc(Reader::getId)
        );
        return Result.ok(new PageResult<>(page.getTotal(), page.getCurrent(), page.getSize(), page.getRecords()));
    }
}
