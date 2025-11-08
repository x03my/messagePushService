package com.xsy.model.dto;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/*
    消息记录表
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("message_record")
public class MessageRecord {


    // 主键id
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    // 消息id
    private Long msgId;
    // 业务id
    private Long sourceId;
    // 推送渠道，1：邮件，2:短信
    private int channel;
    // 消息主题
    private String subject;
    // 发给哪个用户
    @TableField("`to`")
    private String to;
    // 模板id
    private Long templateId;
    // 模板传入参数
    private String templateData;
    // 状态, 1: 等待中, 2: 成功, 3: 失败
    private int status;
    // 重试次数
    private int retryCount;


}
