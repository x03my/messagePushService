package com.xsy.model.dto;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
/*
    消息模板表
 */


@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("template")
public class Template {
    // 主键id
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    // 模板id
    private Long templateId;
    // 关联模板id
    @TableField("rel_template_id")
    private Long relTemplateId;
    // 模板名字
    private String name;
    // 签名
    private String signName;
    // 业务id
    private Long sourceId;
    // 推送渠道，1：邮件，2:短信
    private int channel;
    // 消息主题
    private String subject;
    // 消息文本模板
    private String content;
    // 状态，未激活还是正常
    private int status;
}