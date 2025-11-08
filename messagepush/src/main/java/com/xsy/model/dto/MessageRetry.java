package com.xsy.model.dto;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/*
    消息重试表

 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("message_retry")
public class MessageRetry {
    // 主键id
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    // 消息id
    private String msgId;
    // 消息接收者
    @TableField("`to`")
    private String to;
    // 消息主题
    private String subject;
    // 优先级
    private int priority;
    // 推送渠道，1：邮件，2:短信
    private int channel;
    // 模板id
    private String templateId;
    // 模板传入参数
    private String templateData;
    // 状态
    private int status;
}
