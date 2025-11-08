package com.xsy.model.dto;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
/*
   渠道限额表
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("source_quota")
public class SourceQuota {


    // 主键id
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    // 渠道id
    private Long sourceId;
    // 限额
    private int num;
    // 限频单位，单位毫秒
    private int unit;
    // 推送渠道，1：邮件，2:短信
    private int channel;
}
