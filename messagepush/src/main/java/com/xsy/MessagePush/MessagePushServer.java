package com.xsy.MessagePush;

import com.xsy.MessagePush.base.PushMessageModel;

public interface MessagePushServer {

    void pushMessage(PushMessageModel message);
}
