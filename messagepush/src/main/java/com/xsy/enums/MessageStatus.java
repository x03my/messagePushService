package com.xsy.enums;

public enum MessageStatus {
    Pending(1),  // 等待
    Processiong(2), // 处理中
    Succeed(3),  // 成功
    Failed(4); //  失败

    private MessageStatus(int status) {
        this.status = status;
    }
    private int status;

    public int getStatus() {
        return this.status;
    }

}
