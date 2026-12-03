package com.zhoumz.rocketmq.producer.controller;

import com.alibaba.fastjson2.JSON;
import com.zhoumz.rocketmq.common.constant.RocketMqConstant;
import com.zhoumz.rocketmq.common.model.OrderTxMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.TransactionSendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 电商下单事务消息演示接口。
 *
 * 场景：用户下单 → 订单服务本地事务创建订单 → 事务消息通知下游
 * （积分/优惠券/物流服务）发放权益，保证「订单创建」与「消息送达」最终一致。
 *
 * GET http://localhost:8081/order/tx?scenario=success   本地事务成功，消息提交，下游可消费
 * GET http://localhost:8081/order/tx?scenario=fail      本地事务失败，消息回滚，下游收不到
 * GET http://localhost:8081/order/tx?scenario=unknown   结果未知，Broker 发起事务回查后决定
 */
@Slf4j
@RestController
@RequestMapping("/order")
@RequiredArgsConstructor
public class OrderTxController {

    private final RocketMQTemplate rocketMQTemplate;

    /** 模拟自增订单号 */
    private int orderSeq = 1;

    @GetMapping("/tx")
    public String createOrder(@RequestParam(defaultValue = "success") String scenario) {
        // 模拟构建一笔订单（真实数据全部用字符串标识）
        OrderTxMessage orderMessage = OrderTxMessage.builder()
                .orderId(String.format("ORDER-20261203-%04d", orderSeq++))
                .userId("USER-10001")
                .goodsId("GOODS-5001")
                .amount("99.00")
                .createTime(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")))
                .build();

        Message<String> message = MessageBuilder
                .withPayload(JSON.toJSONString(orderMessage))
                // 设置事务消息的业务主键，便于回查时定位
                .setHeader("orderId", orderMessage.getOrderId())
                .build();

        // 发送事务消息：先发半消息 → 执行本地事务 → 提交/回滚
        // 第三个参数会透传给 executeLocalTransaction 的 arg
        TransactionSendResult sendResult = rocketMQTemplate.sendMessageInTransaction(
                RocketMqConstant.ORDER_TX_TOPIC, message, scenario);

        log.info("【事务消息】发送完成, orderId={}, scenario={}, 发送状态={}, 本地事务状态={}",
                orderMessage.getOrderId(), scenario,
                sendResult.getSendStatus(), sendResult.getLocalTransactionState());

        return String.format("订单号=%s, 场景=%s, 本地事务状态=%s",
                orderMessage.getOrderId(), scenario, sendResult.getLocalTransactionState());
    }
}
