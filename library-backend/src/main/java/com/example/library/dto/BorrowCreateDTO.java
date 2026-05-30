package com.example.library.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class BorrowCreateDTO {
    @NotNull(message = "读者不能为空")
    private Long readerId;

    @NotNull(message = "馆藏副本不能为空")
    private Long copyId;

    @Min(value = 1, message = "借阅天数必须大于等于1")
    @Max(value = 180, message = "借阅天数不能超过180")
    private Integer days = 30;

    @Size(max = 255, message = "备注不能超过255个字符")
    private String remark;
}

