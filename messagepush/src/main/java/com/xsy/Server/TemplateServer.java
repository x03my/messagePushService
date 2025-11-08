package com.xsy.Server;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xsy.model.Result.ResponseResult;
import com.xsy.model.dto.Template;
import org.springframework.stereotype.Service;

public interface TemplateServer extends IService<Template> {
    // 查询模板
    ResponseResult queryTemplate(String templateId);
    // 更新模板
    ResponseResult updateTemplate(Template template);
    // 删除模板
    ResponseResult deleteTemplate(Template templateId);
    // 创建模板
    ResponseResult createTemplate(Template template);


    // 获取带缓存的模板
    Template getTemplateWithCache(Long templateId);

}
