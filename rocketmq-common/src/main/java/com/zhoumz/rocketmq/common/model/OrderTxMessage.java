package com.zhoumz.rocketmq.common.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 订单事务消息体（电商场景：订单创建成功后通知下游发放权益）
 *
 * 所有业务标识均使用字符串模拟，不依赖真实数据库。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderTxMessage implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 订单号，如 "ORDER-20261203-0001" */
    private String orderId;

    /** 用户 ID，如 "USER-10001" */
    private String userId;

    /** 商品 ID，如 "GOODS-5001" */
    private String goodsId;

    /** 订单金额（字符串表示，避免精度问题），如 "99.00" */
    private String amount;

    /** 下单时间（字符串），如 "2026-12-03 11:30:00" */
    private String createTime;
}
