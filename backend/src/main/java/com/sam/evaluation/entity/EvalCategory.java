package com.sam.evaluation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.sam.evaluation.common.CategoryType;
import lombok.Data;

import java.math.BigDecimal;

/**
 * An evaluation category such as "Volunteer Service". Maps to table {@code eval_category}.
 */
@Data
@TableName("eval_category")
public class EvalCategory {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private CategoryType type;

    /** Used only in WEIGHTED score mode. */
    private BigDecimal weight;

    /** Cap per student per period. */
    private BigDecimal maxPoints;

    private Integer sortOrder;

    private Integer enabled;
}
