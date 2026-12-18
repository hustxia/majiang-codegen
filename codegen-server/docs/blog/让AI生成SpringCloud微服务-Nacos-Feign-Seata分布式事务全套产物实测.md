# 让 AI 生成 Spring Cloud 微服务：Nacos/Feign/Seata 分布式事务全套产物实测

> **代码仓库**：Gitee https://gitee.com/hustxiayuhong/CodeGen ｜ GitHub https://github.com/hustxia/majiang-codegen （觉得有用请点个 Star ⭐）
> **在线演示**：https://hustxia.github.io/majiang-codegen/ （浏览器直接看真实生成效果，无需安装任何东西）

"帮我生成一个订单系统，微服务架构，下单要扣库存，必须保证事务一致"——这句话两年前是给架构师的需求文档，现在我对开源代码生成器说完，它输出的是一套**可编译、可运行的 Spring Cloud 工程**：Nacos 注册配置中心、Gateway 网关、OpenFeign 服务调用、Seata 分布式事务，一个不缺。

AI 生成 CRUD 代码已经不新鲜了，真正难的是**微服务拆分和分布式事务**——这恰恰是 AI 最容易"看着像、跑不通"的部分。这篇文章把生成产物逐个拆开验证，讲清楚每个组件是怎么生成的、事务策略怎么选、以及哪些坑是 AI 一不小心就会踩的。

---

## 一、从单体到微服务，只差两个开关

在系统管理页把工程结构切成 `micro`，再打开 `cloudEnabled` 和 `txEnabled` 两个开关：

![系统管理与微服务开关](images/05-project.png)

生成器立刻改变产物形态：

| 关闭（单体） | 开启（微服务） |
|---|---|
| 单个 Spring Boot 工程 | parent + gateway + order + stock 多模块 |
| 本地事务注解 | Seata 全套 + 幂等守卫 + 本地消息表 |
| 直连数据库 | Nacos 注册/配置 + OpenFeign 调用 + Resilience4j 熔断 |
| 单体日志 | Micrometer Tracing 全链路 W3C traceparent |

## 二、全家桶产物逐个看

### 1. Gateway 网关与鉴权透传

生成器产出的网关过滤器把用户身份放进请求头，下游服务无需重复解析 token：

```java
@Component
public class GatewayAuthFilter implements GlobalFilter, Ordered {
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String token = exchange.getRequest().getHeaders().getFirst("Authorization");
        if (isWhiteListed(exchange.getRequest().getPath().value())) {
            return chain.filter(exchange);
        }
        Claims claims = jwtUtil.parse(token);
        // 身份注入请求头，下游通过 X-User-Id 拿到当前用户
        ServerHttpRequest mutated = exchange.getRequest().mutate()
                .header("X-User-Id", String.valueOf(claims.get("userId")))
                .build();
        return chain.filter(exchange.mutate().request(mutated).build());
    }
}
```

**这里有个真实的坑**：下游的 `UserContext` 原本返回 `Long getUserId()`，网关链路里身份是 String——两个版本签名冲突，AI 并行生成时各自造了一个类。最终产物落成独立的 `GatewayUserContext`，单体内用原版、链路上用网关版，互不干扰。

### 2. Feign 调用与降级

```java
@FeignClient(name = "stock-service", fallback = StockClientFallback.class,
             configuration = FeignTimeoutConfig.class)
public interface StockClient {
    @PostMapping("/stock/deduct")
    Boolean deduct(@RequestBody DeductRequest req);
}

@Component
public class StockClientFallback implements StockClient {
    @Override
    public Boolean deduct(DeductRequest req) {
        // 触发降级时记录补偿上下文，交给事务层处理
        CompensationContext.record(req);
        return false;
    }
}
```

降级不是简单返回 false 就完事——生成器把降级上下文交给事务层，配合 Resilience4j 的超时熔断配置（`feignTimeoutConfigJava` + `resilienceYml`），避免调用方无限等待。

### 3. 全链路追踪

每个服务生成同一套 Tracing 配置：W3C `traceparent` 头、Feign 拦截器透传、异步线程池用 `taskDecorator` 保住链路上下文。没有这个装饰器，一进 `@Async` 链路就断——这是 tracing 落地最高频的翻车点。

## 三、分布式事务：不是"上 Seata"，是"按场景选"

生成器内置四种策略，按业务场景选型而不是无脑 AT：

| 策略 | 适用场景 | 生成产物 |
|---|---|---|
| **AT** | 大多数跨服务写库，能接受短时中间态 | `@GlobalTransactional` + undo_log 表 + Seata 配置 |
| **TCC** | 资金类强一致，需要悬挂防护 | Try/Confirm/Cancel 三方法骨架 + 幂等守卫 |
| **本地消息表** | 可异步最终一致（通知、积分） | 消息表 DDL + 扫描投递 + 重试退避 |
| **SAGA** | 长流程多服务编排 | 状态机 + 正向/补偿服务注册 |

以 TCC 为例，生成器产出的骨架自带**三防**：

```java
public class TccOrderService {
    public boolean prepare(TxId txId, OrderRequest req) {
        // 一防：幂等——同一 txId 重复 prepare 直接返回上次结果
        if (txRegistry.exists(txId, "prepare")) return txRegistry.get(txId, "prepare");
        // 二防：空回滚——Try 没到过，Cancel 先到，登记空标记
        txRegistry.markTried(txId);
        // 业务冻结资源……
        return true;
    }

    public boolean cancel(TxId txId) {
        // 三防：悬挂——Cancel 处理过或 Try 未发生，拒绝迟到的 Try
        if (txRegistry.cancelled(txId)) return true;
        // 释放冻结资源……
        return true;
    }
}
```

**幂等、空回滚、悬挂**是 TCC 落地的三座大山，网上 90% 的文章只讲 Try/Confirm/Cancel 三方法，不讲这三防——而生产事故几乎全部出在这里。生成的 `txIdContextJava` 用 Feign 拦截器把事务 ID 透传到每个下游服务，保证全链路同一个 txId。

## 四、编排验证：产物不是"看着像"

生成完成后自检链路会做三件事：

1. **结构校验**：parent pom 的模块清单、每个服务的依赖树、`bootstrap.yml` 的 Nacos 地址逐项核对；
2. **契约测试**：路由 Path 与 Feign 接口一一对应，`cloudEnabled=false` 时产物与单体版**逐字节一致**（零 diff 契约）；
3. **编译验证**：产物直接 `mvn compile`，不过不许落盘。

## 五、踩坑实录（AI 生成微服务最容易错的四件事）

| 坑 | 修法（已固化进生成规则） |
|---|---|
| Feign 接口与 Controller 路径不一致，运行时 404 | 接口定义由同一份路由表派生，不允许手写路径 |
| 网关鉴权白名单硬编码 | 白名单进 Nacos 配置，产物只留占位符 |
| `@Async` 丢 traceparent | 强制生成 TaskDecorator，进异步先包装上下文 |
| 事务策略默认全选 AT，大并发下锁冲突 | 生成器先问业务场景（资金/通知/编排），再定策略 |

## 六、怎么跑起来

```bash
git clone https://gitee.com/hustxiayuhong/CodeGen.git
# Docker 一键试用（推荐）
docker compose up -d
# 浏览器打开 http://localhost:9530，账号 admin / admin123
```

选一套行业模板 → 系统管理开 `micro` + 事务开关 → 一键生成。产物清单（Gateway/Feign/Tx/Tracing 全套）在生成台账里逐文件可见。

分布式事务的产物骨架是从真实生产项目里提炼的，不是模板拼凑——这也是这套生成器和"填表生成 CRUD 片段"的玩具之间的区别。

---

## 如果这个项目帮到了你

- **点个 Star** ⭐：Gitee https://gitee.com/hustxiayuhong/CodeGen （无需登录代理，顺手一点）｜ GitHub https://github.com/hustxia/majiang-codegen —— 让更多开发者少写一天 CRUD
- **国内克隆**：直接用 Gitee 镜像：`git clone https://gitee.com/hustxiayuhong/CodeGen.git`
- **先看效果再决定**：[在线演示](https://hustxia.github.io/majiang-codegen/) 展示真实生成系统的首页与数据看板
- **遇到问题**：提 [Discussions](https://github.com/hustxia/majiang-codegen/discussions) 或 Issue，我会回复
