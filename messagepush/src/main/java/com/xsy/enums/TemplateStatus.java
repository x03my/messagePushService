package com.xsy.enums;

/*
  模板状态
 */
public enum TemplateStatus {


    TEMPLATE_STATUS_PENDING(1),  // 待审核
    TEMPLATE_STATUS_NORMAL(2);  // 正常

    private TemplateStatus(int status) {
        this.status = status;
    }
    private int status;

    public int getStatus() {
        return this.status;
    }

}
