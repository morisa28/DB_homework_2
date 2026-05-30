package com.example.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.library.entity.Book;
import com.example.library.vo.BookVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface BookMapper extends BaseMapper<Book> {
    @Select("""
            SELECT b.id,
                   b.isbn,
                   b.title,
                   b.author,
                   b.publisher,
                   b.publish_year AS publishYear,
                   c.name AS categoryName,
                   b.price,
                   b.location,
                   COUNT(bc.id) AS totalCopies,
                   COALESCE(SUM(CASE WHEN bc.status = 1 THEN 1 ELSE 0 END), 0) AS availableCopies
            FROM book b
            INNER JOIN book_category c ON b.category_id = c.id
            LEFT JOIN book_copy bc ON b.id = bc.book_id
            WHERE b.status = 1
              AND (#{keyword} IS NULL
                   OR #{keyword} = ''
                   OR b.title LIKE CONCAT('%', #{keyword}, '%')
                   OR b.author LIKE CONCAT('%', #{keyword}, '%')
                   OR b.isbn LIKE CONCAT('%', #{keyword}, '%'))
            GROUP BY b.id, b.isbn, b.title, b.author, b.publisher, b.publish_year, c.name, b.price, b.location
            ORDER BY b.id ASC
            LIMIT #{size} OFFSET #{offset}
            """)
    List<BookVO> selectBookPage(@Param("keyword") String keyword,
                                @Param("offset") long offset,
                                @Param("size") long size);

    @Select("""
            SELECT COUNT(*)
            FROM book b
            WHERE b.status = 1
              AND (#{keyword} IS NULL
                   OR #{keyword} = ''
                   OR b.title LIKE CONCAT('%', #{keyword}, '%')
                   OR b.author LIKE CONCAT('%', #{keyword}, '%')
                   OR b.isbn LIKE CONCAT('%', #{keyword}, '%'))
            """)
    Long countBooks(@Param("keyword") String keyword);
}

