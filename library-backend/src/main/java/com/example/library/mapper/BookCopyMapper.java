package com.example.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.library.entity.BookCopy;
import com.example.library.vo.BookCopyOptionVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface BookCopyMapper extends BaseMapper<BookCopy> {
    @Select("""
            SELECT bc.id,
                   bc.copy_no AS copyNo,
                   b.isbn,
                   b.title AS bookTitle,
                   bc.shelf_code AS shelfCode
            FROM book_copy bc
            INNER JOIN book b ON bc.book_id = b.id
            WHERE bc.status = 1
              AND b.status = 1
              AND (#{keyword} IS NULL
                   OR #{keyword} = ''
                   OR bc.copy_no LIKE CONCAT('%', #{keyword}, '%')
                   OR b.title LIKE CONCAT('%', #{keyword}, '%')
                   OR b.isbn LIKE CONCAT('%', #{keyword}, '%'))
            ORDER BY bc.id ASC
            LIMIT 100
            """)
    List<BookCopyOptionVO> selectAvailableOptions(@Param("keyword") String keyword);
}
