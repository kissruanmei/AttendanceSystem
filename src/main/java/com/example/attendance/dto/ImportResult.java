package com.example.attendance.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Excel 导入结果 DTO
 * 记录成功和失败的条数
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImportResult {
    private int successCount; // 成功导入条数
    private int failCount;    // 导入失败条数

    public void incrementSuccess() {
        this.successCount++;
    }

    public void incrementFail() {
        this.failCount++;
    }
}
