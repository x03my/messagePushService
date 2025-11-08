package com.xsy.Server.Impl;

import cn.hutool.core.lang.Snowflake;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xsy.Config.Parameter.ParameterConfig;
import com.xsy.Constants.Constants;
import com.xsy.Exception.MessageException;
import com.xsy.Mapper.TemplateMapper;
import com.xsy.Server.TemplateServer;
import com.xsy.enums.ExceptionEnums;
import com.xsy.enums.TemplateStatus;
import com.xsy.model.Result.ResponseResult;
import com.xsy.model.dto.Template;
import com.xsy.tools.JsonUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.stereotype.Service;


import javax.annotation.Resource;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.TimeUnit;

import static com.xsy.Constants.Constants.SUCCESS_CODE;
import static com.xsy.enums.ExceptionEnums.PARAMS_ERROR;


@Service
public class TemplateServerImpl extends ServiceImpl<TemplateMapper , Template> implements TemplateServer {
    @Autowired
    private TemplateMapper templateMapper;
    @Autowired
    private ParameterConfig parameterConfig;


    @Resource
    private RedisTemplate<String , String> redisTemplate;

    /*
        注入雪花算法
     */
    @Autowired
    private Snowflake snowflake;

    @Override
    public ResponseResult queryTemplate(String templateId) {
        Template template = templateMapper.selectById(templateId);
        return ResponseResult.success(SUCCESS_CODE,template);
    }

    @Override
    public ResponseResult updateTemplate(Template template) {
        int i = templateMapper.updateById(template);
        return ResponseResult.success(SUCCESS_CODE , i);
    }

    @Override
    public ResponseResult deleteTemplate(Template templateId) {
        Template template = templateMapper.selectById(templateId.getId());
        if (template == null) {
            return ResponseResult.error(SUCCESS_CODE , "删除失败、模板不存在");
        }
        int i = templateMapper.deleteById(templateId);
        return i > 0?ResponseResult.success(SUCCESS_CODE , i):ResponseResult.error(SUCCESS_CODE , "删除失败");
    }

    @Override
    public ResponseResult createTemplate(Template template) {
        // 校验参数
        if ( template == null) {
            throw new MessageException(ExceptionEnums.PARAMS_ERROR , "参数不能为空");
        }
        // 校验推送方式
        if ( template.getChannel() < 1 && template.getChannel() > 2) {
            throw new MessageException(ExceptionEnums.PARAMS_ERROR , "推送方式参数不合法");
        }
        // 校验模板名字
        if (template.getName() == null || template.getName().equals("")) {
            throw new MessageException(ExceptionEnums.PARAMS_ERROR , "模板名字不能为空");
        }
       /* // 校验模板签名
        if (template.getSignName() == null || template.getSignName().equals("")) {
            throw new MessageException(ExceptionEnums.PARAMS_ERROR , "模板签名不能为空");
        }*/
        // 校验消息主题
        if (template.getSubject() == null || template.getSubject().equals("")) {
            throw new MessageException(ExceptionEnums.PARAMS_ERROR , "消息主题不能为空");
        }
        // 校验消息文本模板
        if (template.getContent() == null || template.getContent().equals("")) {
            throw new MessageException(ExceptionEnums.PARAMS_ERROR , "消息文本模板不能为空");
        }
        // 添加模板id
        template.setTemplateId(snowflake.nextId());
        template.setRelTemplateId(snowflake.nextId());

        if ( template.getSourceId() == null){
            template.setSourceId(snowflake.nextId());
        }




        // 添加模板状态
        template.setStatus(TemplateStatus.TEMPLATE_STATUS_PENDING.getStatus());
        int insert = templateMapper.insert(template);
        return insert > 0? ResponseResult.success(SUCCESS_CODE , insert):ResponseResult.error(SUCCESS_CODE , "创建失败");
    }

    @Override
    public Template getTemplateWithCache(Long templateId) {
        Template tp = null;
        String templateKey;
        // 是否开启缓存
        if (parameterConfig.isOpenCache()) {
            templateKey = Constants.REDIS_KEY_TEMPLATE + templateId;
            String cacheTp = redisTemplate.opsForValue().get(templateKey);
            if (!StringUtils.isEmpty(cacheTp)) {
                tp = JsonUtils.parseObject(cacheTp, Template.class);
                if (tp != null) {
                    return tp;
                }
            }

        }
        // 没有开启缓存查询数据库或缓存没有数据
        LambdaQueryWrapper<Template> lqw = new LambdaQueryWrapper<>();
        lqw.eq(Template::getTemplateId , templateId);
        tp = templateMapper.selectOne(lqw);

        // 开启缓存向缓存存数据
        if (parameterConfig.isOpenCache()) {
            templateKey = Constants.REDIS_KEY_TEMPLATE + templateId;
            redisTemplate.opsForValue().set(templateKey , JsonUtils.toJsonString(tp) , Duration.of(30L, ChronoUnit.MINUTES));
        }
        // 返回数据
        return tp;
    }
}
