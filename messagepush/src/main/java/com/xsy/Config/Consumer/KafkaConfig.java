package com.xsy.Config.Consumer;


import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.KafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;
import org.springframework.kafka.listener.ContainerProperties;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableKafka
public class KafkaConfig {


    @Resource
    private KafkaProperties properties;

    /*
       创建消费工厂
     */
    @Bean
    public ConsumerFactory<Object , Object> kafkaConsumerFactory(){
        Map<String , Object> props = properties.buildConsumerProperties();
        DefaultKafkaConsumerFactory<Object , Object> consumerFactory = new DefaultKafkaConsumerFactory<>(props);
        return consumerFactory;
    }

    /*
       创建消费工厂
       修改为手动提交
     */
    @Bean
    public ConsumerFactory<Object , Object> KafkaManualConsumerFactory(){
        Map<String , Object> props = properties.buildConsumerProperties();
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG , false);
        DefaultKafkaConsumerFactory<Object , Object> consumerFactory = new DefaultKafkaConsumerFactory<>(props);
        return consumerFactory;
    }

    /*
        手动提交
     */
    @Bean
    public KafkaListenerContainerFactory<ConcurrentMessageListenerContainer<Integer , String>> kafkaManualAckListenerContainerFactory(){
        ConcurrentKafkaListenerContainerFactory<Integer , String> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(KafkaManualConsumerFactory());
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL_IMMEDIATE);
        return factory;
    }

    /*
       监听器工厂 批量消费
     */
    @Bean
    public KafkaListenerContainerFactory<ConcurrentMessageListenerContainer<Integer , String>> batchFactory(){
        ConcurrentKafkaListenerContainerFactory<Integer , String> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(kafkaConsumerFactory());
        factory.setBatchListener(true);
        return factory;
    }
}
