package com.example.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.library.entity.BorrowRecord;
import com.example.library.vo.BorrowRecordVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface BorrowRecordMapper extends BaseMapper<BorrowRecord> {
    @Select("""
            SELECT br.id,
                   br.borrow_no AS borrowNo,
                   r.reader_no AS readerNo,
                   r.name AS readerName,
                   bc.copy_no AS copyNo,
                   b.title AS bookTitle,
                   ua.real_name AS operatorName,
                   br.borrow_time AS borrowTime,
                   br.due_time AS dueTime,
                   br.return_time AS returnTime,
                   br.status
            FROM borrow_record br
            INNER JOIN reader r ON br.reader_id = r.id
            INNER JOIN book_copy bc ON br.copy_id = bc.id
            INNER JOIN book b ON bc.book_id = b.id
            INNER JOIN user_account ua ON br.operator_id = ua.id
            WHERE (#{readerId} IS NULL OR br.reader_id = #{readerId})
              AND (#{keyword} IS NULL
               OR #{keyword} = ''
               OR r.name LIKE CONCAT('%', #{keyword}, '%')
               OR r.reader_no LIKE CONCAT('%', #{keyword}, '%')
               OR b.title LIKE CONCAT('%', #{keyword}, '%')
               OR br.borrow_no LIKE CONCAT('%', #{keyword}, '%'))
            ORDER BY br.borrow_time DESC
            LIMIT #{size} OFFSET #{offset}
            """)
    List<BorrowRecordVO> selectBorrowRecordPage(@Param("keyword") String keyword,
                                                @Param("readerId") Long readerId,
                                                @Param("offset") long offset,
                                                @Param("size") long size);

    @Select("""
            SELECT COUNT(*)
            FROM borrow_record br
            INNER JOIN reader r ON br.reader_id = r.id
            INNER JOIN book_copy bc ON br.copy_id = bc.id
            INNER JOIN book b ON bc.book_id = b.id
            WHERE (#{readerId} IS NULL OR br.reader_id = #{readerId})
              AND (#{keyword} IS NULL
               OR #{keyword} = ''
               OR r.name LIKE CONCAT('%', #{keyword}, '%')
               OR r.reader_no LIKE CONCAT('%', #{keyword}, '%')
               OR b.title LIKE CONCAT('%', #{keyword}, '%')
               OR br.borrow_no LIKE CONCAT('%', #{keyword}, '%'))
            """)
    Long countBorrowRecords(@Param("keyword") String keyword, @Param("readerId") Long readerId);
}
