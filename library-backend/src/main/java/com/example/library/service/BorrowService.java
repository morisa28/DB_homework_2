package com.example.library.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class BorrowService {
    private static final int BORROWING = 0;
    private static final int RETURNED = 1;
    private static final int OVERDUE = 2;
    private static final int LOST = 3;
    private static final int COPY_AVAILABLE = 1;
    private static final int COPY_BORROWED = 2;
    private static final int COPY_LOST = 3;
    private static final DateTimeFormatter BORROW_NO_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private final BorrowRecordMapper borrowRecordMapper;
    private final ReaderMapper readerMapper;
    private final BookCopyMapper bookCopyMapper;
    private final OperationLogMapper operationLogMapper;

    @Transactional
    public BorrowRecord borrow(BorrowCreateDTO dto) {
        Reader reader = readerMapper.selectById(dto.getReaderId());
        if (reader == null || !Integer.valueOf(1).equals(reader.getStatus())) {
            throw new BusinessException("读者不存在或已停用");
        }
        BookCopy copy = bookCopyMapper.selectById(dto.getCopyId());
        if (copy == null || !Integer.valueOf(COPY_AVAILABLE).equals(copy.getStatus())) {
            throw new BusinessException("馆藏副本不可借");
        }

        Long currentCount = borrowRecordMapper.selectCount(new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getReaderId, reader.getId())
                .in(BorrowRecord::getStatus, List.of(BORROWING, OVERDUE)));
        int maxBorrowCount = reader.getMaxBorrowCount() == null ? 0 : reader.getMaxBorrowCount();
        if (currentCount != null && currentCount >= maxBorrowCount) {
            throw new BusinessException("读者已达到最大可借册数");
        }

        LocalDateTime now = LocalDateTime.now();
        BorrowRecord record = new BorrowRecord();
        record.setBorrowNo(nextBorrowNo(now));
        record.setReaderId(reader.getId());
        record.setCopyId(copy.getId());
        record.setOperatorId(UserContext.userId());
        record.setBorrowTime(now);
        record.setDueTime(now.plusDays(normalizeDays(dto.getDays())));
        record.setStatus(BORROWING);
        record.setRemark(trimToNull(dto.getRemark()));
        borrowRecordMapper.insert(record);

        copy.setStatus(COPY_BORROWED);
        bookCopyMapper.updateById(copy);
        log("BORROW", record.getId(), record.getBorrowNo(), record.getRemark());
        return record;
    }

    @Transactional
    public BorrowRecord returnBook(Long id, BorrowActionDTO dto) {
        BorrowRecord record = requireOpenRecord(id, "当前借阅记录不可归还");
        record.setStatus(RETURNED);
        record.setReturnTime(LocalDateTime.now());
        mergeRemark(record, dto == null ? null : dto.getRemark());
        borrowRecordMapper.updateById(record);

        BookCopy copy = bookCopyMapper.selectById(record.getCopyId());
        if (copy != null) {
            copy.setStatus(COPY_AVAILABLE);
            bookCopyMapper.updateById(copy);
        }
        log("RETURN", record.getId(), record.getBorrowNo(), record.getRemark());
        return record;
    }

    @Transactional
    public BorrowRecord renew(Long id, BorrowActionDTO dto) {
        BorrowRecord record = borrowRecordMapper.selectById(id);
        if (record == null || !Integer.valueOf(BORROWING).equals(record.getStatus())) {
            throw new BusinessException("只有借阅中的记录可以续借");
        }
        LocalDateTime base = record.getDueTime() == null || record.getDueTime().isBefore(LocalDateTime.now())
                ? LocalDateTime.now()
                : record.getDueTime();
        record.setDueTime(base.plusDays(normalizeDays(dto == null ? null : dto.getDays())));
        mergeRemark(record, dto == null ? null : dto.getRemark());
        borrowRecordMapper.updateById(record);
        log("RENEW", record.getId(), record.getBorrowNo(), record.getRemark());
        return record;
    }

    @Transactional
    public BorrowRecord markLost(Long id, BorrowActionDTO dto) {
        BorrowRecord record = requireOpenRecord(id, "当前借阅记录不可标记遗失");
        record.setStatus(LOST);
        mergeRemark(record, dto == null ? null : dto.getRemark());
        borrowRecordMapper.updateById(record);

        BookCopy copy = bookCopyMapper.selectById(record.getCopyId());
        if (copy != null) {
            copy.setStatus(COPY_LOST);
            bookCopyMapper.updateById(copy);
        }
        log("LOST", record.getId(), record.getBorrowNo(), record.getRemark());
        return record;
    }

    private BorrowRecord requireOpenRecord(Long id, String message) {
        BorrowRecord record = borrowRecordMapper.selectById(id);
        if (record == null || !(Integer.valueOf(BORROWING).equals(record.getStatus())
                || Integer.valueOf(OVERDUE).equals(record.getStatus()))) {
            throw new BusinessException(message);
        }
        return record;
    }

    private int normalizeDays(Integer days) {
        return days == null ? 30 : days;
    }

    private String nextBorrowNo(LocalDateTime now) {
        return "B" + now.format(BORROW_NO_FORMATTER) + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }

    private void mergeRemark(BorrowRecord record, String remark) {
        String trimmed = trimToNull(remark);
        if (trimmed != null) {
            record.setRemark(trimmed);
        }
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private void log(String action, Long targetId, String targetName, String remark) {
        LoginUser current = UserContext.get();
        OperationLog log = new OperationLog();
        log.setOperatorId(current.getId());
        log.setOperatorUsername(current.getUsername());
        log.setModule("BORROW");
        log.setAction(action);
        log.setTargetId(targetId);
        log.setTargetName(targetName);
        log.setRemark(remark);
        operationLogMapper.insert(log);
    }
}

