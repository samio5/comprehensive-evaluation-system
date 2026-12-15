package com.sam.evaluation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * A class of students inside a major. Named Clazz because "class" is a Java keyword. Maps to table {@code clazz}.
 */
@Data
@TableName("clazz")
public class Clazz {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private Long majorId;

    /** Enrolment year, e.g. 2024. */
    private Integer gradeYear;

    private LocalDateTime createdAt;
}
