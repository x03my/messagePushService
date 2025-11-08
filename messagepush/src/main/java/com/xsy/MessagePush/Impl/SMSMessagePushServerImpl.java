package com.xsy.MessagePush.Impl;

import com.xsy.MessagePush.MessagePushServer;
import com.xsy.MessagePush.base.PushMessageModel;
import org.springframework.stereotype.Service;


/*
    发送短信消息
 */
@Service
public class SMSMessagePushServerImpl implements MessagePushServer {
    @Override
    public void pushMessage(PushMessageModel message) {

    }
}
