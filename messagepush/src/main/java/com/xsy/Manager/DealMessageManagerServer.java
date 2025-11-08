package com.xsy.Manager;


import com.xsy.model.Message.SendMessage;

/*
 *  向用户推送消息
 */
public interface DealMessageManagerServer {
    void DealOneMsg(SendMessage message);
}
