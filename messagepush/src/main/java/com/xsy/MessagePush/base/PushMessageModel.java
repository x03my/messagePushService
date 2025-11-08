package com.xsy.MessagePush.base;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PushMessageModel {

    private Long id;
    // 接收者
    private String to;
    // 消息主题
    private String subject;
    // 消息内容
    private String content;
    // 消息优先级
    private int priority;
    // 消息模板id
    private Long templateId;
    // 模板数据
    private Map<String,String> templateData;
    // 消息类型
    private String notifyURL;

}
