package com.zhoumz.rocketmq.consumer.listener;

import com.alibaba.fastjson2.JSON;
import com.zhoumz.rocketmq.common.constant.RocketMqConstant;
import com.zhoumz.rocketmq.common.model.OrderTxMessage;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.MessageModel;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

/**
 * 订单事务消息消费者（下游权益服务）。
 *
 * 电商场景：只有订单本地事务提交后，消息才对消费者可见，
 * 因此这里收到的每一笔消息都对应一个「真实创建成功」的订单，
 * 可以放心执行发放积分、优惠券、通知物流等后续动作。
 */
@Slf4j
@Component
@RocketMQMessageListener(
        topic = RocketMqConstant.ORDER_TX_TOPIC,
        consumerGroup = RocketMqConstant.ORDER_TX_CONSUMER_GROUP,
        messageModel = MessageModel.CLUSTERING
)
public class OrderTxMessageListener implements RocketMQListener<String> {

    @Override
    public void onMessage(String message) {
        OrderTxMessage order = JSON.parseObject(message, OrderTxMessage.class);
        log.info("【下游权益服务】收到订单事务消息: orderId={}, userId={}, goodsId={}, amount={}",
                order.getOrderId(), order.getUserId(), order.getGoodsId(), order.getAmount());

        // 模拟下游业务动作（真实场景为积分/优惠券/物流服务的独立事务）
        grantPoints(order);
        issueCoupon(order);
    }

    /** 模拟：为用户发放购物积分 */
    private void grantPoints(OrderTxMessage order) {
        log.info("【积分服务】为用户 {} 发放订单 {} 的积分（金额 {} 元）",
                order.getUserId(), order.getOrderId(), order.getAmount());
    }

    /** 模拟：为用户发放满减优惠券 */
    private void issueCoupon(OrderTxMessage order) {
        log.info("【优惠券服务】为用户 {} 发放满减优惠券（关联订单 {}）",
                order.getUserId(), order.getOrderId());
    }
}
