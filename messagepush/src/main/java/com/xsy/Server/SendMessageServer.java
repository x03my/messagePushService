package com.xsy.Server;

import com.xsy.model.Message.SendMessage;

public interface SendMessageServer {


    // 发送消息
    Long sendMessage(SendMessage message);

    // 查询消息
    SendMessage queryMessage(SendMessage message);


}
