# TinyOnion 教程

## 1. 什么是洋葱模型？

### 1.1 洋葱模型的概念

想象一下，你有一个洋葱，它由一层一层的鳞片组成。当你用刀切洋葱时：

- 刀从**最外层**开始，穿过每一层鳞片
- 到达洋葱的**中心**
- 然后从中心返回，再次穿过每一层鳞片，回到**最外层**

在软件设计中，**洋葱模型**就是这样一种设计模式：

- **请求**就像切洋葱的刀，从最外层的拦截器开始，依次穿过每一层拦截器，到达中心的核心处理器
- **响应**则相反，从核心处理器开始，依次穿过每一层拦截器，回到最外层

### 1.2 洋葱模型的可视化

```text
┌───────────────────────────────────────────────────┐
│                   外层拦截器1                     │
│  ┌─────────────────────────────────────────────┐  │
│  │                   外层拦截器2               │  │
│  │  ┌───────────────────────────────────────┐  │  │
│  │  │                   内层拦截器          │  │  │
│  │  │  ┌─────────────────────────────────┐  │  │  │
│  │  │  │         核心处理器              │  │  │  │
│  │  │  │  ─────────────────────────────  │  │  │  │
│  │  │  │  ↑ 请求  → → → → → → → → →  ↑    │  │  │  │
│  │  │  │  ↓ 响应  ← ← ← ← ← ← ← ← ←  ↓    │  │  │  │
│  │  │  └─────────────────────────────────┘  │  │  │
│  │  └───────────────────────────────────────┘  │  │
│  └─────────────────────────────────────────────┘  │
└───────────────────────────────────────────────────┘
```

## 2. 为什么需要洋葱模型？

### 2.1 传统设计的问题

假设你正在开发一个 HTTP 客户端，需要处理：

- 日志记录（记录请求和响应）
- 认证（添加认证信息）
- 数据转换（转换请求和响应格式）
- 核心业务（发送实际的 HTTP 请求）

如果没有洋葱模型，你可能需要把所有这些逻辑写在一起，导致：

- 代码**混乱**，难以理解
- 功能**耦合**，难以维护
- 扩展**困难**，添加新功能需要修改现有代码

### 2.2 洋葱模型的优势

洋葱模型通过**分层设计**解决了这些问题：

| 优势 | 说明 |
|------|------|
| **关注点分离** | 每个拦截器只负责一个特定的功能，代码清晰易懂 |
| **高度可扩展** | 可以轻松添加或移除拦截器，无需修改现有代码 |
| **灵活的执行顺序** | 可以控制拦截器的执行顺序，适应不同需求 |
| **双向处理** | 拦截器可以同时处理请求和响应 |
| **易于测试** | 每个拦截器可以独立测试，降低测试复杂度 |

## 3. TinyOnion 简介

TinyOnion 是一个轻量级、通用的洋葱模型实现库，适用于 Java 8+。

### 3.1 设计理念

TinyOnion 的设计理念是：

- **两种心智、各得其所**：提供同步（`SyncOnion`）与异步（`AsyncOnion`）两个门面，分别匹配阻塞与全异步的心智模型
- **简单易用**：拦截器编写简单，语法干净
- **线程安全**：门面实例不可变、无共享可变状态，可被多线程安全复用
- **请求隔离**：每次执行创建全新的上下文，请求之间互不干扰

### 3.2 核心组件

TinyOnion 包含以下核心组件：

| 组件 | 说明 |
|------|------|
| **Interceptor** | 拦截器，负责处理请求和响应 |
| **Processor** | 处理器，负责处理最终的核心业务逻辑 |
| **Context** | 上下文，用于在拦截器之间传递数据 |
| **ExceptionHandler** | 异常处理器，用于统一处理执行过程中的异常 |
| **Chain** | 责任链，用于在拦截器之间传递请求和上下文 |

## 4. 两个门面类

| 类名 | 返回类型 | 适用场景 |
|------|----------|----------|
| `SyncOnion<T, R>` | `R` | 同步心智：拦截器与处理器直接返回结果 |
| `AsyncOnion<T, R>` | `CompletableFuture<R>` | 异步心智：全链路异步，支持真异步组合与短路 |

### 4.1 SyncOnion - 同步洋葱模型

#### 4.1.1 基本概念

`SyncOnion` 提供同步执行的心智模型：拦截器与核心处理器都直接返回响应对象（`R`），`proceed` 在当前线程同步展开整个下游链。它简单、直观、容易调试。

#### 4.1.2 核心特点

- **同步执行**：所有拦截器和处理器都在调用线程同步执行
- **线程安全**：责任链为不可变设计，实例可被并发复用
- **支持 Context**：拦截器之间共享一份上下文
- **统一异常处理**：异常沿链向外传播，由 `ExceptionHandler` 处理
- **简单易用**：API 简洁，无需处理异步逻辑

#### 4.1.3 使用方式

```java
// 1. 定义请求和响应类型
class Request {
    private String url;
    // getter and setter
}

class Response {
    private int code;
    private String body;
    // getter and setter
}

// 2. 创建拦截器
SyncOnion.Interceptor<Request, Response> loggingInterceptor = chain -> {
    Request request = chain.request();
    System.out.println("Logging request: " + request.getUrl());

    // 调用下一个拦截器
    Response response = chain.proceed(request);

    System.out.println("Logging response: " + response.getBody());
    return response;
};

// 3. 创建处理器
SyncOnion.Processor<Request, Response> processor = request -> {
    Response response = new Response();
    response.setCode(200);
    response.setBody("Hello, World!");
    return response;
};

// 4. 构建并执行
SyncOnion<Request, Response> onion = new SyncOnion.Builder<Request, Response>()
        .addInterceptor(loggingInterceptor)
        .processor(processor)
        .build();

Request request = new Request();
request.setUrl("http://example.com");
Response response = onion.execute(request);
```

### 4.2 AsyncOnion - 异步洋葱模型

#### 4.2.1 基本概念

`AsyncOnion` 提供异步执行的心智模型：拦截器与核心处理器都返回 `CompletableFuture<R>`，拦截器可用 `thenApply` / `thenCompose` 自行组合后置逻辑。它天然支持真异步、短路与异常传播，适合现代 Java 异步编程。

#### 4.2.2 核心特点

- **全链路异步**：`execute` 不阻塞调用线程，真正异步执行
- **链式组合**：基于 `CompletableFuture`，拦截器可用 `thenApply`、`thenCompose` 等组合后置逻辑
- **短路执行**：拦截器可直接返回完成的 `CompletableFuture`，跳过下游
- **支持 Context**：拦截器之间共享一份上下文
- **统一异常处理**：异常沿 `CompletableFuture` 异常链传播，由 `ExceptionHandler` 处理

#### 4.2.3 使用方式

```java
// 1. 定义请求和响应类型
class Request {
    private String url;
    // getter and setter
}

class Response {
    private int code;
    private String body;
    // getter and setter
}

// 2. 创建拦截器
AsyncOnion.Interceptor<Request, Response> loggingInterceptor = chain -> {
    Request request = chain.request();
    System.out.println("Logging request: " + request.getUrl());

    // 调用下一个拦截器，返回 CompletableFuture
    return chain.proceed(request).thenApply(response -> {
        System.out.println("Logging response: " + response.getBody());
        return response;
    });
};

// 3. 创建异步处理器
AsyncOnion.Processor<Request, Response> processor = request ->
        CompletableFuture.supplyAsync(() -> {
            Response response = new Response();
            response.setCode(200);
            response.setBody("Hello, World!");
            return response;
        });

// 4. 构建并执行
AsyncOnion<Request, Response> onion = new AsyncOnion.Builder<Request, Response>()
        .addInterceptor(loggingInterceptor)
        .processor(processor)
        .build();

Request request = new Request();
request.setUrl("http://example.com");

// 处理异步结果 - 方式1：阻塞获取
Response response = onion.execute(request).join();

// 处理异步结果 - 方式2：非阻塞回调
onion.execute(request).thenAccept(resp -> {
    System.out.println("Final response: " + resp.getBody());
});
```

### 4.3 如何选择

| 场景 | 推荐门面 |
|------|----------|
| 简单的同步执行场景 | `SyncOnion` |
| 需要真异步、非阻塞执行的场景 | `AsyncOnion` |
| 需要短路、链式异步组合的场景 | `AsyncOnion` |
| 已有回调式异步代码，想渐进接入 | `AsyncOnion` |

## 5. 执行流程

### 5.1 同步执行流程

以 `SyncOnion` 为例：

1. 客户端调用 `execute()` 方法，传入请求对象
2. 框架创建 `Context` 和不可变的 `RealChain` 实例
3. 执行第一个拦截器
4. 第一个拦截器调用 `chain.proceed()`，创建下一个 `RealChain` 并执行第二个拦截器
5. 依次执行所有拦截器，直到最后一个
6. 最后一个拦截器调用 `chain.proceed()`，执行核心处理器
7. 核心处理器处理请求，返回响应
8. 响应依次返回给每个拦截器，每个拦截器可以修改响应
9. 最终响应返回给客户端

### 5.2 异步执行流程

以 `AsyncOnion` 为例，异步时序：

```mermaid
sequenceDiagram
    participant Caller as 调用方
    participant I1 as 拦截器 A
    participant I2 as 拦截器 B
    participant P as 核心处理器

    Caller->>I1: intercept(chain)
    I1->>I2: proceed(request)
    I2->>P: proceed(request)
    P-->>I2: CompletableFuture
    I2-->>I1: thenApply
    I1-->>Caller: thenApply
```

1. 客户端调用 `execute()`，返回 `CompletableFuture` 对象
2. 框架创建 `Context` 和不可变的 `RealChain` 实例
3. 每个拦截器返回 `CompletableFuture`，递归地串联下游，拦截器可用 `thenApply` / `thenCompose` 处理响应
4. 核心处理器异步处理请求，完成后将结果写入 `CompletableFuture`
5. 响应通过 `CompletableFuture` 的回调机制依次返回给每个拦截器
6. 最终响应通过 `CompletableFuture` 返回给客户端

## 6. 设计语义

| 语义 | 行为 |
| --- | --- |
| 短路执行 | 拦截器直接返回结果（同步）或完成的 `CompletableFuture`（异步），不调用 `proceed` |
| 修改请求 | `proceed(T request)` 允许拦截器改写请求并向下游传递 |
| 修改响应 | 拦截器对 `proceed` 的返回值做后置处理 |
| 异常传播 | 异常沿调用链向外传播，由 `ExceptionHandler` 处理（可返回降级响应或继续抛出） |
| Context 隔离 | 每次 `execute` 创建新上下文，不同请求之间互不共享 |
| 并发安全 | 门面实例无共享可变状态，可被多线程安全复用 |
| 多次 `proceed` | 不可变责任链下，多次调用 `proceed` 语义为幂等（每次返回相同结果），但不建议依赖此行为 |

## 7. 适用场景

洋葱模型适用于以下场景：

### 7.1 HTTP 客户端

最典型的应用是 HTTP 客户端，例如 OkHttp。它使用洋葱模型处理：

- 日志记录
- 认证
- 连接管理
- 重试机制
- 核心 HTTP 请求

### 7.2 Web 框架

许多 Web 框架也使用洋葱模型处理请求，例如 Spring MVC 的拦截器链、Ktor 的 Pipeline。

### 7.3 API 网关

API 网关使用洋葱模型处理：

- 请求路由
- 认证授权
- 限流熔断
- 日志监控

### 7.4 业务流程处理

任何需要多层处理请求和响应的业务流程都可以使用洋葱模型，例如：

- 订单处理流程
- 数据处理流程
- 工作流引擎

## 8. 与其他设计模式的比较

### 8.1 与责任链模式的比较

| 特性 | 洋葱模型 | 传统责任链模式 |
|------|----------|----------------|
| 处理方向 | 双向（请求和响应） | 单向（只处理请求） |
| 核心位置 | 中心 | 末尾 |
| 执行流程 | 先向外后向内，再向外 | 一直向内 |
| 灵活性 | 更高 | 较低 |

### 8.2 与装饰器模式的比较

| 特性 | 洋葱模型 | 装饰器模式 |
|------|----------|------------|
| 关注点 | 处理流程 | 功能增强 |
| 执行顺序 | 固定（请求→响应） | 灵活 |
| 核心组件 | 明确（核心处理器） | 不明确 |
| 适用场景 | 流程处理 | 功能扩展 |

> 注意：TinyOnion 实现的是 **Middleware Onion Pattern**（中间件洋葱模式），它与领域驱动设计中的 **Onion Architecture**（分层架构）是两回事，不要混淆。

## 9. 最佳实践

### 9.1 拦截器设计原则

1. **单一职责**：每个拦截器只负责一个功能
2. **无状态**：拦截器应该是无状态的，不要在拦截器中保存有状态的共享数据
3. **幂等性**：拦截器应该是幂等的，多次调用应该产生相同的结果
4. **顺序敏感**：注意拦截器的执行顺序，顺序不同可能导致不同的结果

### 9.2 性能优化

1. **减少拦截器数量**：拦截器数量越多，性能开销越大
2. **轻量级拦截器**：拦截器的逻辑应该尽量简单，避免复杂计算
3. **合理使用异步**：耗时操作放到异步处理器中，避免阻塞线程
4. **避免阻塞**：在异步场景中，避免在拦截器里调用 `.join()` 阻塞线程

### 9.3 错误处理

1. **统一错误处理**：通过 `ExceptionHandler` 统一处理异常，返回降级响应
2. **异常传递**：拦截器不要吞掉异常，让它沿链向上传播
3. **错误响应**：对于预期的错误，返回标准的错误响应，而不是抛出异常

## 10. 构建与使用

要求 **Java 8+**。

### 10.1 单元测试

```bash
mvn clean test
```

### 10.2 本地使用

如需在本地项目中引用，可先安装到本地 Maven 仓库：

```bash
mvn install
```

然后按常规方式引入依赖，或将源码直接作为项目的一部分使用。

## 11. 总结

TinyOnion 是一个功能简单、设计清晰的洋葱模型实现库：同步与异步两种心智各得其所，实例线程安全，语义明确。

### 11.1 学习建议

1. **理解核心概念**：先理解洋葱模型的基本概念和执行流程
2. **查看示例代码**：阅读测试目录下的示例代码，了解实际使用方式
3. **动手实践**：尝试创建自己的拦截器和处理器
4. **深入源码**：阅读核心类的源码，了解内部实现

洋葱模型是一种强大的设计模式，它可以帮助你构建更清晰、更可扩展、更易维护的系统。希望这份教程能帮助你理解和使用 TinyOnion 库！

## 12. 资源链接

- [项目源码](https://github.com/xesam/tiny-onion)
- [测试示例](src/test/java/io/github/xesam/onion/) - 包含各种使用示例
- [SyncOnion.java](src/main/java/io/github/xesam/onion/SyncOnion.java) - 同步实现
- [AsyncOnion.java](src/main/java/io/github/xesam/onion/AsyncOnion.java) - 异步实现
- [Context.java](src/main/java/io/github/xesam/onion/Context.java) - 共享上下文
