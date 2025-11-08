package com.xsy.model.dto.MessageQueue;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.xsy.model.HasStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MessageQueueModel implements HasStatus {
    private Long id;
    // 消息id
    private Long msgId;
    // 接收者
    private String to;
    // 消息主题
    private String subject;
    // 优先级
    private int priority;
    // 推送渠道，1：邮件，2:短信
    private int channel;
    // 模板id
    private Long templateId;
    // 模板传入参数
    private String templateData;
    // 状态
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
