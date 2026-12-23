package com.sam.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sam.evaluation.dto.ScoreEntryView.Deduction;
import com.sam.evaluation.entity.DeductionRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * Data access for {@code deduction_record}. Basic CRUD comes from {@link BaseMapper}.
 */
@Mapper
public interface DeductionRecordMapper extends BaseMapper<DeductionRecord> {

    @Select("""
            SELECT d.id, student.username AS student_number, student.real_name AS student_name,
                   category.name AS category_name, d.points, d.reason, d.entered_by,
                   actor.real_name AS entered_by_name, d.created_at
            FROM deduction_record d
            JOIN sys_user student ON student.id = d.student_id
            JOIN sys_user actor ON actor.id = d.entered_by
            JOIN eval_category category ON category.id = d.category_id
            WHERE student.class_id = #{classId} AND d.period_id = #{periodId}
            ORDER BY d.created_at DESC, d.id DESC
            """)
    List<Deduction> selectForClass(Long classId, Long periodId);
}
