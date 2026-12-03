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

观察 consumer 服务控制台日志即可看到消费记录。
