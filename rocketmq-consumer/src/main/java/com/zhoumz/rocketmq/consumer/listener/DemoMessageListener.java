package com.zhoumz.rocketmq.consumer.listener;

import com.alibaba.fastjson2.JSON;
import com.zhoumz.rocketmq.common.constant.RocketMqConstant;
import com.zhoumz.rocketmq.common.model.DemoMessage;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

/**
 * 普通消息（含异步、单向）监听器
 */
@Slf4j
@Component
@RocketMQMessageListener(
        topic = RocketMqConstant.DEMO_TOPIC,
        consumerGroup = RocketMqConstant.DEMO_CONSUMER_GROUP
)
public class DemoMessageListener implements RocketMQListener<String> {

    @Override
    public void onMessage(String message) {
        DemoMessage demoMessage = JSON.parseObject(message, DemoMessage.class);
        log.info("收到普通消息: msgId={}, content={}, sendTime={}",
                demoMessage.getMsgId(), demoMessage.getContent(), demoMessage.getSendTime());
    }
}
