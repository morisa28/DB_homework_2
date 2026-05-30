package com.example.library.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class BookVO {
    private Long id;
    private String isbn;
    private String title;
    private String author;
    private String publisher;
    private Integer publishYear;
    private String categoryName;
    private BigDecimal price;
    private String location;
    private Integer totalCopies;
    private Integer availableCopies;
}

