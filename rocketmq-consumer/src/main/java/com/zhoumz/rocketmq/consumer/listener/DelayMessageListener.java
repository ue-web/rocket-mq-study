package com.zhoumz.rocketmq.consumer.listener;

import com.alibaba.fastjson2.JSON;
import com.zhoumz.rocketmq.common.constant.RocketMqConstant;
import com.zhoumz.rocketmq.common.model.DemoMessage;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

/**
 * 延迟消息监听器
 */
@Slf4j
@Component
@RocketMQMessageListener(
        topic = RocketMqConstant.DELAY_TOPIC,
        consumerGroup = "delay-consumer-group"
)
public class DelayMessageListener implements RocketMQListener<String> {

    @Override
    public void onMessage(String message) {
        DemoMessage demoMessage = JSON.parseObject(message, DemoMessage.class);
        log.info("收到延迟消息: content={}, 发送时间={}, 当前消费时间={}",
                demoMessage.getContent(), demoMessage.getSendTime(),
                java.time.LocalDateTime.now());
    }
}
