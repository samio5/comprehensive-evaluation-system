package com.sam.evaluation.mapper;

import com.sam.evaluation.entity.ReviewRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/** Append and read the application audit trail. */
@Mapper
public interface ReviewRecordMapper {

    @Insert("""
            INSERT INTO review_record
                (application_id, reviewer_id, reviewer_name, tier, action, from_status, to_status, comment)
            VALUES (#{applicationId}, #{reviewerId}, #{reviewerName}, #{tier}, #{action},
                    #{fromStatus}, #{toStatus}, #{comment})
            """)
    void append(ReviewRecord record);

    @Select("""
            SELECT id, application_id, reviewer_id, reviewer_name, tier, action,
                   from_status, to_status, comment, created_at
            FROM review_record
            WHERE application_id = #{applicationId}
            ORDER BY created_at, id
            """)
    List<ReviewRecord> listChronological(@Param("applicationId") Long applicationId);
}
