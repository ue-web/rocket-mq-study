package com.zhoumz.rocketmq.producer.controller;

import com.alibaba.fastjson2.JSON;
import com.zhoumz.rocketmq.common.constant.RocketMqConstant;
import com.zhoumz.rocketmq.common.model.DemoMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 消息发送演示接口：
 * GET http://localhost:8081/msg/sync?content=hello     同步发送
 * GET http://localhost:8081/msg/async?content=hello    异步发送
 * GET http://localhost:8081/msg/oneway?content=hello   单向发送
 * GET http://localhost:8081/msg/delay?content=hello    延迟消息
 * GET http://localhost:8081/msg/orderly?content=hello  顺序消息
 */
@Slf4j
@RestController
@RequestMapping("/msg")
@RequiredArgsConstructor
public class MessageController {

    private final RocketMQTemplate rocketMQTemplate;

    /** 同步发送：等待 Broker 返回确认结果 */
    @GetMapping("/sync")
    public String sendSync(@RequestParam(defaultValue = "hello rocketmq") String content) {
        DemoMessage demoMessage = buildMessage(content);
        SendResult sendResult = rocketMQTemplate.syncSend(
                RocketMqConstant.DEMO_TOPIC, JSON.toJSONString(demoMessage));
        log.info("同步发送完成: {}", sendResult);
        return "同步发送成功: " + sendResult.getMsgId();
    }

    /** 异步发送：通过回调接收发送结果，不阻塞当前线程 */
    @GetMapping("/async")
    public String sendAsync(@RequestParam(defaultValue = "hello rocketmq") String content) {
        DemoMessage demoMessage = buildMessage(content);
        rocketMQTemplate.asyncSend(RocketMqConstant.DEMO_TOPIC,
                JSON.toJSONString(demoMessage), new SendCallback() {
                    @Override
                    public void onSuccess(SendResult sendResult) {
                        log.info("异步发送成功: {}", sendResult.getMsgId());
                    }

                    @Override
                    public void onException(Throwable e) {
                        log.error("异步发送失败", e);
                    }
                });
        return "异步发送已提交";
    }

    /** 单向发送：只发不收结果，吞吐量最高，适用于日志类场景 */
    @GetMapping("/oneway")
    public String sendOneWay(@RequestParam(defaultValue = "hello rocketmq") String content) {
        DemoMessage demoMessage = buildMessage(content);
        rocketMQTemplate.sendOneWay(RocketMqConstant.DEMO_TOPIC, JSON.toJSONString(demoMessage));
        return "单向发送完成";
    }

    /**
     * 延迟消息：RocketMQ 5.x 支持任意时间精度延迟，
     * delayLevel 仅在使用固定等级模式时生效，这里用 timeout + delayLevel 演示（level 3 = 10s）
     */
    @GetMapping("/delay")
    public String sendDelay(@RequestParam(defaultValue = "hello rocketmq") String content) {
        DemoMessage demoMessage = buildMessage(content);
        Message<String> message = MessageBuilder
                .withPayload(JSON.toJSONString(demoMessage))
                .build();
        // delayLevel=3 对应 10 秒延迟（1s 5s 10s 30s 1m 2m ...）
        SendResult sendResult = rocketMQTemplate.syncSend(
                RocketMqConstant.DELAY_TOPIC, message, 3000, 3);
        log.info("延迟消息发送完成: {}", sendResult.getMsgId());
        return "延迟消息发送成功（10 秒后投递）: " + sendResult.getMsgId();
    }

    /** 顺序消息：同一 shardingKey 的消息按发送顺序消费 */
    @GetMapping("/orderly")
    public String sendOrderly(@RequestParam(defaultValue = "hello rocketmq") String content) {
        String shardingKey = "order-1001";
        for (int i = 1; i <= 5; i++) {
            DemoMessage demoMessage = buildMessage(content + " - 第 " + i + " 步");
            rocketMQTemplate.syncSendOrderly(
                    RocketMqConstant.ORDER_TOPIC, JSON.toJSONString(demoMessage), shardingKey);
        }
        return "顺序消息发送成功（5 条，同一 shardingKey）";
    }

    private DemoMessage buildMessage(String content) {
        return DemoMessage.builder()
                .msgId(UUID.randomUUID().toString().replace("-", ""))
                .content(content)
                .sendTime(LocalDateTime.now())
                .build();
    }
}
