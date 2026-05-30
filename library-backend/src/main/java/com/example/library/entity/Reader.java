package com.example.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("reader")
public class Reader {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String readerNo;
    private String name;
    private Integer gender;
    private String phone;
    private String department;
    private Integer status;
    private Integer maxBorrowCount;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

