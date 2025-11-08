package com.xsy.enums;

public enum ChannelEnums {

    Channel_EMAIL(1),
    Channel_SMS(2),
    Channel_LARK(3);

    ChannelEnums(int channel) {
        this.channel = channel;
    }
    private int channel;

    public int getChannel() {
        return this.channel;
    }


}
