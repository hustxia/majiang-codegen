package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/** 团队协作评审评论（行级引用 + @人 + 回发 Agent，V9.35） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_review_comment")
public class GenReviewComment extends BaseEntity {

    public static final String ROLE_OWNER = "OWNER";
    public static final String ROLE_REVIEWER = "REVIEWER";
    public static final String ROLE_DEV = "DEV";
    public static final String ROLE_AGENT = "AGENT";

    public static final String C_OPEN = "OPEN";
    public static final String C_SENT = "SENT";
    public static final String C_RESOLVED = "RESOLVED";

    private Long runId;
    private String moduleName;
    private String authorName;
    private String authorRole;
    private String quoteFile;
    private String quoteSnippet;
    private String content;
    private String mentions;
    private String status;
    private String agentReply;
    private LocalDateTime sentAt;
}
