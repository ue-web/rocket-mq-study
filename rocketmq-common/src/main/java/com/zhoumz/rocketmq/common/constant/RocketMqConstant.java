package com.zhoumz.rocketmq.common.constant;

/**
 * RocketMQ 主题与消费组常量
 */
public class RocketMqConstant {

    /** 普通消息 Topic */
    public static final String DEMO_TOPIC = "demo-topic";

    /** 顺序消息 Topic */
    public static final String ORDER_TOPIC = "order-topic";

    /** 延迟消息 Topic */
    public static final String DELAY_TOPIC = "delay-topic";

    /** 普通消息消费组 */
    public static final String DEMO_CONSUMER_GROUP = "demo-consumer-group";

    private RocketMqConstant() {
    }
}
