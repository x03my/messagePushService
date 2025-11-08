package com.xsy.MessagePush.Impl;

import com.xsy.Config.Parameter.ParameterConfig;

import com.xsy.MessagePush.MessagePushServer;
import com.xsy.MessagePush.base.PushMessageModel;
import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;


import java.util.Properties;


/*
 *  使用邮件发送消息
 */
@Service
@Slf4j
public class EmailMessagePushServerImpl implements MessagePushServer{

    /*
     *  注入参数配置
     */
    @Autowired
    ParameterConfig parameterConfig;




    // 发送短信
    @Override
    public void pushMessage(PushMessageModel pushMessageModel){
        log.info( "消息id:{} - 模板id:{} - 接收者:{} - 发送邮件消息内容 : {}" ,
                pushMessageModel.getId(),
                pushMessageModel.getTemplateId(),
                pushMessageModel.getTo(),
                pushMessageModel.getContent());

        // 获取配置的服务host
        String host = parameterConfig.getEmailHost();
        // 获取端口号
        String port = parameterConfig.getEmailPort();
        // 发件账户
        String account = parameterConfig.getEmailAccount();
        // 发件校验码
        String password = parameterConfig.getEmailAuthCode();

        // 收件人
        String to = pushMessageModel.getTo();

        // 邮件主题
        String subject = pushMessageModel.getSubject();
        // 邮件内容
        String content = pushMessageModel.getContent();


        // 设置邮件服务器

        Properties properties = new Properties();
        properties.put("mail.smtp.host", host); // SMTP服务器地址
        properties.put("mail.smtp.port", port); // SMTP服务器端口号
        properties.put("mail.smtp.auth", "true"); // 需要验证用户名和密码
        properties.put("mail.smtp.starttls.enable", "true"); // 使用SSL加密连接
        properties.put("mail.smtp.ssl.trust", host); // 信任所有主机
        properties.put("mail.smtp.ssl.enable", "false"); // 关闭SSL加密连接  587不适用ssl

        // 构建会话对象
        Session session = Session.getInstance(properties, new Authenticator() {
            // 设置账号与校验码
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(account, password);
            }
        });

        try{
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(account)); // 设置发件人
            message.setRecipients(Message.RecipientType.TO , InternetAddress.parse(to)); // 设置收件人
            message.setSubject(subject); // 设置邮件主题
            message.setText(content); // 设置邮件内容

            // 发送邮件
            Transport.send(message);
            log.info( "消息id:{} 发送成功" , pushMessageModel.getId());
            // 修改状态




        }catch (MessagingException e){
            e.printStackTrace();
            log.error( "消息id:{} 发送失败" , pushMessageModel.getId());
        }

    }
}
