package com.example.library.vo;

import lombok.Data;

@Data
public class BookCopyOptionVO {
    private Long id;
    private String copyNo;
    private String isbn;
    private String bookTitle;
    private String shelfCode;
}

