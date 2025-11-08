package com.xsy.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xsy.model.dto.MessageQueue.MessageQueueLow;
import com.xsy.model.dto.MessageQueue.MessageQueueRetry;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MessageQueueRetryMapper extends BaseMapper<MessageQueueRetry> {
}
