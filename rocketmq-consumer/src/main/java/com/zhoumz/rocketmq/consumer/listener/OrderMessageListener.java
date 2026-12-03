package com.zhoumz.rocketmq.consumer.listener;

import com.alibaba.fastjson2.JSON;
import com.zhoumz.rocketmq.common.constant.RocketMqConstant;
import com.zhoumz.rocketmq.common.model.DemoMessage;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

/**
 * 顺序消息监听器：consumeMode = ORDERLY 保证同一队列内顺序消费
 */
@Slf4j
@Component
@RocketMQMessageListener(
        topic = RocketMqConstant.ORDER_TOPIC,
        consumerGroup = "order-consumer-group",
        consumeMode = ConsumeMode.ORDERLY
)
public class OrderMessageListener implements RocketMQListener<String> {

    @Override
    public void onMessage(String message) {
        DemoMessage demoMessage = JSON.parseObject(message, DemoMessage.class);
        log.info("顺序消费: {}", demoMessage.getContent());
    }
}
