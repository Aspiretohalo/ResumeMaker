package com.busymango.resumemaker.core.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
@AllArgsConstructor
public class PageVO<T> implements Serializable {
    private List<T> records;   // 当前页数据
    private long total;        // 总条数
    private int current;       // 当前页码
    private int size;          // 每页条数
}
