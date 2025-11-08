package com.xsy.model.dto.MessageQueue;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.xsy.model.HasStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
/*

    消息队列表  优先级 高
 */

@Data
@AllArgsConstructor
@NoArgsConstructor

@TableName("message_queue_timer")
public class MessageTimeQueue implements HasStatus {
    private Long id;

    @TableField("msg_id")
    private Long msgId;

    private String req;

    private Long sendTimestamp;

    private int status;


    @Override
    public int getStatus() {
        return status;
    }

    @Override
    public Long getMsgId() {
        return msgId;
    }
}
