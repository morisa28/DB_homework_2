package com.example.library.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.example.library.dto.BorrowActionDTO;
import com.example.library.dto.BorrowCreateDTO;
import com.example.library.entity.BookCopy;
import com.example.library.entity.BorrowRecord;
import com.example.library.entity.OperationLog;
import com.example.library.entity.Reader;
import com.example.library.exception.BusinessException;
import com.example.library.mapper.BookCopyMapper;
import com.example.library.mapper.BorrowRecordMapper;
import com.example.library.mapper.OperationLogMapper;
import com.example.library.mapper.ReaderMapper;
import com.example.library.security.LoginUser;
import com.example.library.security.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BorrowServiceTest {
    @Mock
    private BorrowRecordMapper borrowRecordMapper;
    @Mock
    private ReaderMapper readerMapper;
    @Mock
    private BookCopyMapper bookCopyMapper;
    @Mock
    private OperationLogMapper operationLogMapper;

    private BorrowService borrowService;

    @BeforeEach
    void setUp() {
        borrowService = new BorrowService(borrowRecordMapper, readerMapper, bookCopyMapper, operationLogMapper);
        UserContext.set(new LoginUser(2L, "librarian", "值班馆员", 2, null, 0));
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void borrowAvailableCopyCreatesRecordAndMarksCopyBorrowed() {
        Reader reader = new Reader();
        reader.setId(1L);
        reader.setStatus(1);
        reader.setMaxBorrowCount(5);
        BookCopy copy = new BookCopy();
        copy.setId(10L);
        copy.setStatus(1);
        when(readerMapper.selectById(1L)).thenReturn(reader);
        when(bookCopyMapper.selectById(10L)).thenReturn(copy);
        when(borrowRecordMapper.selectCount(any(Wrapper.class))).thenReturn(0L);

        BorrowCreateDTO dto = new BorrowCreateDTO();
        dto.setReaderId(1L);
        dto.setCopyId(10L);
        dto.setDays(20);
        dto.setRemark("课程借阅");

        BorrowRecord created = borrowService.borrow(dto);

        assertThat(created.getStatus()).isEqualTo(0);
        assertThat(created.getReaderId()).isEqualTo(1L);
        assertThat(created.getCopyId()).isEqualTo(10L);
        assertThat(created.getOperatorId()).isEqualTo(2L);
        assertThat(created.getBorrowNo()).startsWith("B");
        assertThat(created.getDueTime()).isAfter(created.getBorrowTime());
        assertThat(copy.getStatus()).isEqualTo(2);
        verify(borrowRecordMapper).insert(created);
        verify(bookCopyMapper).updateById(copy);

        ArgumentCaptor<OperationLog> logCaptor = ArgumentCaptor.forClass(OperationLog.class);
        verify(operationLogMapper).insert(logCaptor.capture());
        assertThat(logCaptor.getValue().getAction()).isEqualTo("BORROW");
    }

    @Test
    void returnOpenRecordClosesRecordAndReleasesCopy() {
        BorrowRecord record = new BorrowRecord();
        record.setId(7L);
        record.setCopyId(10L);
        record.setStatus(0);
        BookCopy copy = new BookCopy();
        copy.setId(10L);
        copy.setStatus(2);
        when(borrowRecordMapper.selectById(7L)).thenReturn(record);
        when(bookCopyMapper.selectById(10L)).thenReturn(copy);

        BorrowActionDTO dto = new BorrowActionDTO();
        dto.setRemark("正常归还");

        BorrowRecord returned = borrowService.returnBook(7L, dto);

        assertThat(returned.getStatus()).isEqualTo(1);
        assertThat(returned.getReturnTime()).isNotNull();
        assertThat(copy.getStatus()).isEqualTo(1);
        verify(borrowRecordMapper).updateById(record);
        verify(bookCopyMapper).updateById(copy);
    }

    @Test
    void borrowUnavailableCopyThrowsBusinessException() {
        Reader reader = new Reader();
        reader.setId(1L);
        reader.setStatus(1);
        reader.setMaxBorrowCount(5);
        BookCopy copy = new BookCopy();
        copy.setId(10L);
        copy.setStatus(2);
        when(readerMapper.selectById(1L)).thenReturn(reader);
        when(bookCopyMapper.selectById(10L)).thenReturn(copy);

        BorrowCreateDTO dto = new BorrowCreateDTO();
        dto.setReaderId(1L);
        dto.setCopyId(10L);

        assertThatThrownBy(() -> borrowService.borrow(dto))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("副本不可借");
    }

    @Test
    void renewOpenRecordExtendsDueTime() {
        BorrowRecord record = new BorrowRecord();
        record.setId(8L);
        record.setBorrowNo("B202605300008");
        record.setStatus(0);
        record.setDueTime(LocalDateTime.now().plusDays(5));
        when(borrowRecordMapper.selectById(8L)).thenReturn(record);

        BorrowActionDTO dto = new BorrowActionDTO();
        dto.setDays(15);
        dto.setRemark("续借");
        LocalDateTime before = record.getDueTime();

        BorrowRecord renewed = borrowService.renew(8L, dto);

        assertThat(renewed.getDueTime()).isAfter(before);
        assertThat(renewed.getRemark()).isEqualTo("续借");
        verify(borrowRecordMapper).updateById(record);
    }

    @Test
    void markLostClosesRecordAndMarksCopyLost() {
        BorrowRecord record = new BorrowRecord();
        record.setId(9L);
        record.setBorrowNo("B202605300009");
        record.setCopyId(10L);
        record.setStatus(0);
        BookCopy copy = new BookCopy();
        copy.setId(10L);
        copy.setStatus(2);
        when(borrowRecordMapper.selectById(9L)).thenReturn(record);
        when(bookCopyMapper.selectById(10L)).thenReturn(copy);

        BorrowActionDTO dto = new BorrowActionDTO();
        dto.setRemark("读者确认遗失");

        BorrowRecord lost = borrowService.markLost(9L, dto);

        assertThat(lost.getStatus()).isEqualTo(3);
        assertThat(copy.getStatus()).isEqualTo(3);
        verify(borrowRecordMapper).updateById(record);
        verify(bookCopyMapper).updateById(copy);
    }
}
