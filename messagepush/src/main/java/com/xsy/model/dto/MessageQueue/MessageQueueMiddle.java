package com.xsy.model.dto.MessageQueue;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.xsy.model.HasStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
/*

    消息队列表 优先级  中
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("message_queue_middle")
public class MessageQueueMiddle implements HasStatus {
    // 主键id  使用mybatis自动生成雪花算法
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    // 消息id
    @TableField("msg_id")
    private Long msgId;
    // 接收者
    @TableField("`to`")
    private String to;
    // 消息主题
    private String subject;
    // 优先级
    private int priority;
    // 推送渠道，1：邮件，2:短信
    private int channel;
    // 模板id
    private String templateId;
    // 模板传入参数
    private String templateData;
    // 状态
    private int status;


    @Override
    public int getStatus() {
        return status;
    }

    @Override
    public Long getMsgId() {
        return msgId;
    }
}
