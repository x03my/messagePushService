package com.xsy.model.dto;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/*
    全局限额
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("global_quota")
public class GlobalQuota  {
    // 主键id

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    /*// 渠道id
    private String sourceId;*/
    // 限额
    private int num;
    // 限频单位，单位毫秒
    private int unit;
    // 推送渠道，1：邮件，2:短信
    private int channel;

}
