package com.xsy.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xsy.model.dto.GlobalQuota;
import com.xsy.model.dto.SourceQuota;
import org.apache.ibatis.annotations.Mapper;


/*
   全局限额表
 */
@Mapper
public interface GlobalQuotaMapper extends BaseMapper<GlobalQuota> {
}
