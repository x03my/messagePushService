package com.xsy.enums;


/*
    优先级
 */
public enum PriorityEnums {

    // 优先级
    PRIORITY_LOW(1), // 低
    PRIORITY_MIDDLE(2), // 中
    PRIORITY_HIGH(3), // 高
    PRIORITY_RETRY(4),// 重试
    ;

    private PriorityEnums(int priority) {
        this.priority = priority;
    }
    private int priority;
    public int getPriority() {
        return priority;
    }

    public static String getPriorityStr(int priority) {
        if (priority == PRIORITY_LOW.getPriority()) {
            return "Low";
        }
        if (priority == PRIORITY_MIDDLE.getPriority()) {
            return "Middle";
        }
        if (priority == PRIORITY_HIGH.getPriority()) {
            return "High";
        }
        if (priority == PRIORITY_RETRY.getPriority()) {
            return "Retry";
        }
        return "low";
    }



}
