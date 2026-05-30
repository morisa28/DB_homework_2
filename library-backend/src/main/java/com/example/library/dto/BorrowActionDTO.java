package com.example.library.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class BorrowActionDTO {
    @Min(value = 1, message = "续借天数必须大于等于1")
    @Max(value = 180, message = "续借天数不能超过180")
    private Integer days = 30;

    @Size(max = 255, message = "备注不能超过255个字符")
    private String remark;
}

