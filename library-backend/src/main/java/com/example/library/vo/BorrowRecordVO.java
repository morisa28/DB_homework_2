package com.example.library.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class BorrowRecordVO {
    private Long id;
    private String borrowNo;
    private String readerNo;
    private String readerName;
    private String copyNo;
    private String bookTitle;
    private String operatorName;
    private LocalDateTime borrowTime;
    private LocalDateTime dueTime;
    private LocalDateTime returnTime;
    private Integer status;
}

