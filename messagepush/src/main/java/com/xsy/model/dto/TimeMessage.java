package com.xsy.model.dto;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


/*
    定时消息表
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("time_message")
public class TimeMessage {
    // 主键id
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    // 消息id
    private Long msgId;
    // 消息内容
    private String req;
    // 定时发送时间
    private Long sendTimestamp;
    // 状态
    private int status;


}
