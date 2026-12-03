package com.zhoumz.rocketmq.producer.listener;

import com.alibaba.fastjson2.JSON;
import com.zhoumz.rocketmq.common.model.OrderTxMessage;
import com.zhoumz.rocketmq.producer.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQTransactionListener;
import org.apache.rocketmq.spring.core.RocketMQLocalTransactionListener;
import org.apache.rocketmq.spring.core.RocketMQLocalTransactionState;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;

/**
 * 订单事务消息监听器（生产者侧）。
 *
 * RocketMQ 事务消息两段式提交流程：
 * 1. 生产者先发 Half（半）消息到 Broker，此时消息对消费者不可见；
 * 2. Broker 收到半消息后回调 {@link #executeLocalTransaction} 执行本地事务，
 *    根据其返回值决定提交（消息变为可消费）或回滚（消息被丢弃）；
 * 3. 如果第 2 步返回 UNKNOWN 或 Broker 未收到结果，
 *    Broker 会定时回调 {@link #checkLocalTransaction} 进行事务回查。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQTransactionListener
public class OrderTxProducerListener implements RocketMQLocalTransactionListener {

    private final OrderService orderService;

    /**
     * 半消息发送成功后，执行本地事务。
     * arg 为 sendMessageInTransaction 时透传的参数（本案例为演示场景标识）。
     */
    @Override
    public RocketMQLocalTransactionState executeLocalTransaction(Message msg, Object arg) {
        OrderTxMessage orderMessage = JSON.parseObject(
                new String((byte[]) msg.getPayload()), OrderTxMessage.class);
        String scenario = arg == null ? "success" : String.valueOf(arg);
        try {
            boolean success = orderService.createOrderInLocalTx(orderMessage, scenario);
            if ("unknown".equals(scenario)) {
                // 返回 UNKNOWN：Broker 稍后会发起事务回查
                return RocketMQLocalTransactionState.UNKNOWN;
            }
            return success
                    ? RocketMQLocalTransactionState.COMMIT
                    : RocketMQLocalTransactionState.ROLLBACK;
        } catch (Exception e) {
            log.error("【事务消息】本地事务执行异常, orderId={}", orderMessage.getOrderId(), e);
            return RocketMQLocalTransactionState.ROLLBACK;
        }
    }

    /**
     * Broker 事务回查：根据订单号查询本地事务最终状态。
     * 真实场景即查订单库；本案例查内存模拟表。
     */
    @Override
    public RocketMQLocalTransactionState checkLocalTransaction(Message msg) {
        OrderTxMessage orderMessage = JSON.parseObject(
                new String((byte[]) msg.getPayload()), OrderTxMessage.class);
        String status = orderService.queryLocalTxStatus(orderMessage.getOrderId());
        log.info("【事务回查】orderId={}, 本地事务状态={}", orderMessage.getOrderId(), status);
        return switch (status) {
            case "SUCCESS" -> RocketMQLocalTransactionState.COMMIT;
            case "FAIL" -> RocketMQLocalTransactionState.ROLLBACK;
            default -> {
                // 查不到记录：演示中视为订单未创建成功，回滚消息，避免下游发放权益出错
                log.warn("【事务回查】未找到订单记录，回滚消息, orderId={}", orderMessage.getOrderId());
                yield RocketMQLocalTransactionState.ROLLBACK;
            }
        };
    }
}
