package com.sam.evaluation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * A supporting file of an application, stored on local disk. Maps to table {@code attachment}.
 */
@Data
@TableName("attachment")
public class Attachment {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long applicationId;

    private String originalName;

    /** Path relative to the uploads folder. */
    private String storedPath;

    private Long fileSize;

    private String contentType;

    private LocalDateTime createdAt;
}
