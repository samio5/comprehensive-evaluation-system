package com.sam.evaluation.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * Assignment of a class to an advisor (many-to-many join table). Maps to table {@code advisor_class}.
 */
@Data
@TableName("advisor_class")
public class AdvisorClass {

    private Long advisorId;

    private Long classId;
}
