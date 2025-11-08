package com.xsy.Controller;


import com.xsy.Server.TemplateServer;
import com.xsy.model.Result.ResponseResult;
import com.xsy.model.dto.Template;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/template")
public class TemplateController {


    @Autowired
    private TemplateServer templateServer;
    /*
      创建模板
     */
    @PostMapping("/create")
    public ResponseResult createTemplate(@RequestBody Template template){
        ResponseResult responseResult = templateServer.createTemplate(template);
        return responseResult;
    }


    /*
      删除模板
     */
    @PostMapping("/delete")
    public ResponseResult deleteTemplate(@RequestBody Template template){
        ResponseResult responseResult = templateServer.deleteTemplate(template);
        return responseResult;
    }

    /*
      更新模板
     */
    @PostMapping("/update")
    public ResponseResult updateTemplate(@RequestBody Template template){
        // 更新模板时先查看有没有

        ResponseResult responseResult = templateServer.updateTemplate(template);
        return responseResult;
    }

    /*
      查询模板
     */
    @PostMapping("/query")
    public ResponseResult queryTemplate(@RequestBody String id){
        // 没有参数查看自己所有模板
        ResponseResult responseResult = templateServer.queryTemplate(id);
        return responseResult;
    }


}
