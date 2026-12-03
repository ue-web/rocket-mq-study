# rocketmq-learning

Spring Boot 3.3 + RocketMQ 5.3.0 微服务架构学习项目（Maven 多模块，JDK 17）。

## 项目结构

```
rocketmq-learning          父工程（pom），统一在 dependencyManagement 中管理所有依赖版本
├── rocketmq-common        公共模块：Topic/消费组常量、消息体模型，无业务依赖
├── rocketmq-producer      生产者服务（端口 8081）：提供 REST 接口触发各类消息发送
└── rocketmq-consumer      消费者服务（端口 8082）：监听并消费普通/顺序/延迟消息
```

子模块按需引用依赖，**不写版本号**，版本全部由父工程 `pom.xml` 的 `properties` 统一控制。

## 技术栈

| 组件 | 版本 |
| --- | --- |
| JDK | 17 |
| Spring Boot | 3.3.5 |
| RocketMQ Client | 5.3.0 |
| rocketmq-spring-boot-starter | 2.3.2 |
| Maven | 3.8+ |

## 启动前准备

本地需先启动 RocketMQ 5.3.0 服务端（NameServer + Broker），默认地址 `127.0.0.1:9876`：

```bash
# 1. 启动 NameServer
mqnamesrv

# 2. 启动 Broker
mqbroker -n 127.0.0.1:9876
```

## 运行

```bash
# 在父工程根目录全量构建
mvn clean install -DskipTests

# 启动生产者（8081）
mvn spring-boot:run -pl rocketmq-producer

# 启动消费者（8082）
mvn spring-boot:run -pl rocketmq-consumer
```

也可以直接在 IDEA 中打开父工程 `pom.xml`，分别运行
`ProducerApplication` 和 `ConsumerApplication` 的 main 方法。

## 验证消息收发

启动生产者和消费者后，调用以下接口：

| 接口 | 说明 |
| --- | --- |
| `GET http://localhost:8081/msg/sync?content=hello` | 同步发送 |
| `GET http://localhost:8081/msg/async?content=hello` | 异步发送（回调收结果） |
| `GET http://localhost:8081/msg/oneway?content=hello` | 单向发送 |
| `GET http://localhost:8081/msg/delay?content=hello` | 延迟消息（10 秒后投递） |
| `GET http://localhost:8081/msg/orderly?content=hello` | 顺序消息（5 条，同一 shardingKey） |
| `GET http://localhost:8081/order/tx?scenario=success` | 事务消息：本地事务成功 → 消息提交 |
| `GET http://localhost:8081/order/tx?scenario=fail` | 事务消息：本地事务失败 → 消息回滚 |
| `GET http://localhost:8081/order/tx?scenario=unknown` | 事务消息：结果未知 → Broker 事务回查 |

观察 consumer 服务控制台日志即可看到消费记录。

## 电商事务消息案例说明

**业务场景**：用户下单 → 订单服务在本地事务中创建订单 → 通过事务消息通知下游
积分/优惠券服务发放权益，保证「订单创建成功」与「权益消息送达」最终一致。

**两段式提交流程**：

```
Producer（订单服务）              Broker                 Consumer（权益服务）
      |                           |                          |
      |-- 1. 发送 Half 半消息 ---->|  （消息暂不可消费）       |
      |<-- 2. 半消息 ACK ---------|                          |
      |                           |                          |
   3. 执行本地事务（创建订单）     |                          |
      |                           |                          |
      |-- 4. COMMIT / ROLLBACK -->|                          |
      |                           |-- 5. COMMIT 后投递 ------>|
      |                           |     （ROLLBACK 则丢弃）   |
      |<-- 6. 若超时未收到结果，    |                          |
      |    Broker 发起事务回查     |                          |
```

**代码位置**：

| 类 | 作用 |
| --- | --- |
| `producer/service/OrderService` | 模拟订单本地事务（内存 Map 代替订单库） |
| `producer/listener/OrderTxProducerListener` | `@RocketMQTransactionListener`，执行本地事务 + 事务回查 |
| `producer/controller/OrderTxController` | `sendMessageInTransaction` 发送事务消息 |
| `consumer/listener/OrderTxMessageListener` | 下游权益服务，消费已提交的事务消息 |

`scenario=unknown` 时 producer 返回 `UNKNOWN`，约 1 分钟后观察日志可看到
Broker 回调 `checkLocalTransaction` 进行回查。
