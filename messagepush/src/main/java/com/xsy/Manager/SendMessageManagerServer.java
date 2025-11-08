package com.xsy.Manager;

import com.xsy.model.Message.SendMessage;


/*

    消息管理者服务
 */
public interface SendMessageManagerServer {

    // 发消息到mysql
    Long sendMessageToMysql(SendMessage message);
    // 发消息到mq
    Long sendMessageToMq(SendMessage message);
    // 定时消息
    Long sendTimeMessage(SendMessage message);

}
