package com.zhoumz.rocketmq.producer.service;

import com.zhoumz.rocketmq.common.model.OrderTxMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 模拟订单本地事务服务。
 *
 * 真实电商场景中，这里对应「订单库 INSERT 订单记录」的本地数据库事务；
 * 本案例不连接真实数据库，用内存 Map 模拟订单的落库结果：
 * SUCCESS - 本地事务已提交；FAIL - 本地事务已回滚。
 */
@Slf4j
@Service
public class OrderService {

    /** 模拟订单表：key=orderId, value=本地事务最终状态 */
    private final Map<String, String> orderStore = new ConcurrentHashMap<>();

    /**
     * 执行本地事务（模拟订单落库）。
     *
     * @param message  订单消息
     * @param scenario 演示场景：success-成功 / fail-失败 / unknown-状态未知（触发回查）
     * @return true=本地事务成功
     */
    public boolean createOrderInLocalTx(OrderTxMessage message, String scenario) {
        log.info("【本地事务】开始创建订单, orderId={}, scenario={}", message.getOrderId(), scenario);
        boolean success;
        switch (scenario) {
            case "fail" -> {
                // 模拟：库存不足/参数校验失败等导致订单落库失败，本地事务回滚
                success = false;
                orderStore.put(message.getOrderId(), "FAIL");
                log.warn("【本地事务】订单创建失败，事务回滚, orderId={}", message.getOrderId());
            }
            case "unknown" -> {
                // 模拟：本地事务执行结果未知（如网络抖动未及时响应 Broker），
                // 不入库结果，等待 Broker 回查时再从订单表确认真实状态
                success = false;
                log.warn("【本地事务】执行结果未知，等待回查, orderId={}", message.getOrderId());
            }
            default -> {
                // 模拟：订单 INSERT 成功，本地事务提交
                success = true;
                orderStore.put(message.getOrderId(), "SUCCESS");
                log.info("【本地事务】订单创建成功，事务提交, orderId={}", message.getOrderId());
            }
        }
        return success;
    }

    /**
     * 供事务回查使用：查询本地事务（订单）的最终状态。
     * 真实场景对应：SELECT 订单表确认该订单是否存在/有效。
     */
    public String queryLocalTxStatus(String orderId) {
        return orderStore.getOrDefault(orderId, "NOT_FOUND");
    }
}
