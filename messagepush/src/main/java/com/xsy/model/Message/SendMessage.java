package com.xsy.model.Message;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SendMessage {
    // 消息接收者
    private String to;
    // 消息主题
    private String subject;
    // 优先级
    private int priority;
    // 消息模板id
    private Long templateId;
    // 消息内容
    private Map<String,String> templateData;
    // 发送消息时间
    private Long sendTimestamp;
    // 消息id
    private Long messageId;

}
