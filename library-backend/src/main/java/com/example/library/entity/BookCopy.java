package com.example.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("book_copy")
public class BookCopy {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String copyNo;
    private Long bookId;
    private Integer status;
    private String shelfCode;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

