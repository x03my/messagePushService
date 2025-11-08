package com.xsy.Controller;


import com.xsy.Server.SendMessageServer;
import com.xsy.model.Message.SendMessage;
import com.xsy.model.Result.ResponseResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/sendMessage")
public class SendMessageController {


    @Autowired
    private SendMessageServer sendMessageServer;



    @PostMapping("/send")
    public ResponseResult sendMessage(@RequestBody SendMessage sendMessage){
        Long l = sendMessageServer.sendMessage(sendMessage);
        return ResponseResult.success(l);
    }


    @PostMapping("/query")
    public ResponseResult getMessage(@RequestBody SendMessage sendMessage){

        SendMessage sendMsg = sendMessageServer.queryMessage(sendMessage);
        return ResponseResult.success(sendMsg);
    }


}
