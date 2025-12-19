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

```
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

假设你正在开发一个HTTP客户端，需要处理：
- 日志记录（记录请求和响应）
- 认证（添加认证信息）
- 数据转换（转换请求和响应格式）
- 核心业务（发送实际的HTTP请求）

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

TinyOnion 是一个通用的洋葱模型实现库，提供了多种版本的洋葱模型实现，以适应不同的使用场景和Java版本需求。

### 3.1 设计理念

TinyOnion 的设计理念是：
- **简单易用**：拦截器编写简单，不需要处理复杂的异步逻辑
- **高性能**：核心业务处理支持异步，提高系统吞吐量
- **灵活执行**：支持同步和异步两种执行方式
- **易于扩展**：可以轻松添加新的拦截器
- **多版本兼容**：支持Java 7+，提供不同版本的实现

### 3.2 核心组件

TinyOnion 包含以下核心组件：

| 组件 | 说明 |
|------|------|
| **Interceptor** | 拦截器，负责处理请求和响应 |
| **Processor** | 处理器，负责处理最终的核心业务逻辑 |
| **Context** | 上下文，用于在拦截器之间传递数据 |
| **ExceptionHandler** | 异常处理器，用于统一处理执行过程中的异常 |
| **Chain** | 责任链，用于在拦截器之间传递请求和上下文 |

## 4. TinyOnion 系列类介绍

TinyOnion 库提供了4种不同的洋葱模型实现，以适应不同的使用场景和Java版本需求：

| 类名 | Java版本 | 执行方式 | 异步实现 | 特点 |
|------|----------|----------|----------|------|
| TinyOnion | Java 7+ | 同步 | 不支持 | 简单易用，性能高 |
| TinyOnionCommon | Java 7+ | 异步 | 回调 | 兼容性好，支持同步和异步拦截器 |
| TinyOnionAsync7 | Java 7+ | 异步 | Future | Java 7兼容，支持Future异步 |
| TinyOnionAsync8 | Java 8+ | 异步 | CompletableFuture | Java 8+，支持CompletableFuture异步 |

### 4.1 TinyOnion - 同步洋葱模型

#### 4.1.1 基本概念

TinyOnion 是一个简化的同步洋葱模型实现，只支持同步拦截器和同步处理器。它的设计目标是简单易用，性能高效。

#### 4.1.2 核心特点

- **同步执行**：所有拦截器和处理器都是同步执行的
- **高性能**：复用Chain实例，减少对象创建开销
- **支持Context**：支持在拦截器之间传递数据
- **统一异常处理**：提供统一的异常处理机制
- **简单易用**：API设计简单，易于理解和使用

#### 4.1.3 适用场景

- 简单的同步执行场景
- 对性能要求较高的场景
- 不需要异步执行的场景

#### 4.1.4 使用方式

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
SyncOnionBase.Interceptor<Request, Response> loggingInterceptor = chain -> {
    Request request = chain.request();
    System.out.println("Logging request: " + request.getUrl());
    
    // 调用下一个拦截器
    Response response = chain.proceed(request);
    
    System.out.println("Logging response: " + response.getBody());
    return response;
};

// 3. 创建处理器
SyncOnionBase.Processor<Request, Response> processor = request -> {
    // 执行核心业务逻辑
    Response response = new Response();
    response.setCode(200);
    response.setBody("Hello, World!");
    return response;
};

// 4. 构建并执行
TinyOnion<Request, Response> onion = new TinyOnion.Builder<Request, Response>()
        .addInterceptor(loggingInterceptor)
        .processor(processor)
        .build();

Request request = new Request();
request.setUrl("http://example.com");
Response response = onion.execute(request);
```

### 4.2 TinyOnionCommon - 统一洋葱模型

#### 4.2.1 基本概念

TinyOnionCommon 是一个统一的洋葱模型实现，支持同步和异步执行，使用回调方式返回结果。它的设计目标是兼容性好，支持各种复杂的执行场景。

#### 4.2.2 核心特点

- **异步执行**：使用回调方式返回结果
- **支持同步和异步拦截器**：可以同时使用同步和异步拦截器
- **统一的Processor接口**：使用统一的Processor接口，通过Next回调返回结果
- **支持Context**：支持在拦截器之间传递数据
- **统一异常处理**：提供统一的异常处理机制

#### 4.2.3 适用场景

- 需要同时支持同步和异步拦截器的场景
- 对兼容性要求较高的场景
- 需要使用回调方式处理结果的场景

#### 4.2.4 使用方式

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
TinyOnionCommon.Interceptor<Request, Response> loggingInterceptor = (chain, next) -> {
    Request request = chain.request();
    System.out.println("Logging request: " + request.getUrl());
    
    // 调用下一个拦截器
    chain.proceed(request, new TinyOnionCommon.Next<Response>() {
        @Override
        public void onSuccess(Response response) {
            System.out.println("Logging response: " + response.getBody());
            next.onSuccess(response);
        }
        
        @Override
        public void onFailure(Exception e) {
            next.onFailure(e);
        }
    });
};

// 3. 创建处理器
TinyOnionCommon.Processor<Request, Response> processor = (request, next) -> {
    // 执行核心业务逻辑
    Response response = new Response();
    response.setCode(200);
    response.setBody("Hello, World!");
    next.onSuccess(response);
};

// 4. 构建并执行
TinyOnionCommon<Request, Response> onion = new TinyOnionCommon.Builder<Request, Response>()
        .addInterceptor(loggingInterceptor)
        .processor(processor)
        .build();

Request request = new Request();
request.setUrl("http://example.com");
onion.execute(request, new TinyOnionCommon.Next<Response>() {
    @Override
    public void onSuccess(Response response) {
        System.out.println("Final response: " + response.getBody());
    }
    
    @Override
    public void onFailure(Exception e) {
        e.printStackTrace();
    }
});
```

### 4.3 TinyOnionAsync7 - Java 7异步洋葱模型

#### 4.3.1 基本概念

TinyOnionAsync7 是一个Java 7兼容的异步洋葱模型实现，使用Future实现异步执行。它的设计目标是在Java 7环境下提供良好的异步支持。

#### 4.3.2 核心特点

- **Java 7兼容**：支持Java 7+环境
- **异步执行**：使用Future实现异步
- **支持同步和异步拦截器**：可以同时使用同步和异步拦截器
- **高性能**：复用Chain实例，减少对象创建开销
- **支持Context**：支持在拦截器之间传递数据
- **统一异常处理**：提供统一的异常处理机制

#### 4.3.3 适用场景

- Java 7环境下的异步执行场景
- 需要使用Future进行异步编程的场景
- 对性能要求较高的异步场景

#### 4.3.4 使用方式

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

// 2. 创建同步拦截器
TinyOnionAsync7.SyncInterceptor<Request, Response> loggingInterceptor = chain -> {
    Request request = chain.request();
    System.out.println("Logging request: " + request.getUrl());
    
    // 调用下一个拦截器
    Response response = chain.proceed(request).get();
    
    System.out.println("Logging response: " + response.getBody());
    return response;
};

// 3. 创建异步处理器
TinyOnionAsync7.AsyncProcessor<Request, Response> processor = request -> {
    // 执行核心业务逻辑
    return new CompletableFuture<Response>() {
        {
            completeAsync(() -> {
                Response response = new Response();
                response.setCode(200);
                response.setBody("Hello, World!");
                return response;
            });
        }
    };
};

// 4. 构建并执行
TinyOnionAsync7<Request, Response> onion = new TinyOnionAsync7.Builder<Request, Response>()
        .addSyncInterceptor(loggingInterceptor)
        .processor(processor)
        .build();

Request request = new Request();
request.setUrl("http://example.com");
Future<Response> future = onion.execute(request);

// 处理异步结果
Response response = future.get();
System.out.println("Final response: " + response.getBody());
```

### 4.4 TinyOnionAsync8 - Java 8异步洋葱模型

#### 4.4.1 基本概念

TinyOnionAsync8 是一个Java 8+的异步洋葱模型实现，使用CompletableFuture实现异步执行。它的设计目标是充分利用Java 8的新特性，提供更加灵活和强大的异步支持。

#### 4.4.2 核心特点

- **Java 8+**：支持Java 8+环境，充分利用Java 8的新特性
- **异步执行**：使用CompletableFuture实现异步，支持链式调用
- **支持同步和异步拦截器**：可以同时使用同步和异步拦截器
- **高性能**：复用Chain实例，减少对象创建开销
- **支持Context**：支持在拦截器之间传递数据
- **统一异常处理**：提供统一的异常处理机制
- **灵活的异步编程模型**：支持CompletableFuture的各种异步编程模式

#### 4.4.3 适用场景

- Java 8+环境下的异步执行场景
- 需要使用CompletableFuture进行异步编程的场景
- 复杂的异步执行流程
- 对异步编程灵活性要求较高的场景

#### 4.4.4 使用方式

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

// 2. 创建同步拦截器
TinyOnionAsync8.SyncInterceptor<Request, Response> loggingInterceptor = chain -> {
    Request request = chain.request();
    System.out.println("Logging request: " + request.getUrl());
    
    // 调用下一个拦截器
    Response response = chain.proceed(request).join();
    
    System.out.println("Logging response: " + response.getBody());
    return response;
};

// 3. 创建异步处理器
TinyOnionAsync8.AsyncProcessor<Request, Response> processor = request -> {
    // 执行核心业务逻辑
    return CompletableFuture.supplyAsync(() -> {
        Response response = new Response();
        response.setCode(200);
        response.setBody("Hello, World!");
        return response;
    });
};

// 4. 构建并执行
TinyOnionAsync8<Request, Response> onion = new TinyOnionAsync8.Builder<Request, Response>()
        .addSyncInterceptor(loggingInterceptor)
        .processor(processor)
        .build();

Request request = new Request();
request.setUrl("http://example.com");
CompletableFuture<Response> future = onion.execute(request);

// 处理异步结果 - 方式1：阻塞获取
Response response1 = future.join();
System.out.println("Final response (join): " + response1.getBody());

// 处理异步结果 - 方式2：非阻塞回调
future.thenAccept(response -> {
    System.out.println("Final response (thenAccept): " + response.getBody());
});

// 处理异步结果 - 方式3：链式调用
future
    .thenApply(response -> {
        // 转换响应
        response.setBody(response.getBody() + " (processed)");
        return response;
    })
    .thenAccept(response -> {
        System.out.println("Final response (chained): " + response.getBody());
    });
```

## 5. 执行流程

### 5.1 同步执行流程

以 TinyOnion 为例，同步执行流程如下：

1. 客户端调用 `execute()` 方法，传入请求对象
2. 框架创建 Context 和 RealInterceptorChain 实例
3. 执行第一个拦截器
4. 第一个拦截器调用 `chain.proceed()`，执行第二个拦截器
5. 依次执行所有拦截器，直到最后一个
6. 最后一个拦截器调用 `chain.proceed()`，执行核心处理器
7. 核心处理器处理请求，返回响应
8. 响应依次返回给每个拦截器，每个拦截器可以修改响应
9. 最终响应返回给客户端

### 5.2 异步执行流程

以 TinyOnionAsync8 为例，异步执行流程如下：

1. 客户端调用 `execute()` 方法，传入请求对象
2. 框架创建 Context 和 RealInterceptorChain 实例
3. 执行第一个拦截器
4. 第一个拦截器调用 `chain.proceed()`，返回 CompletableFuture 对象
5. 依次执行所有拦截器，每个拦截器返回 CompletableFuture 对象
6. 最后一个拦截器调用 `chain.proceed()`，执行核心处理器，返回 CompletableFuture 对象
7. 核心处理器异步处理请求，完成后将结果写入 CompletableFuture
8. 响应通过 CompletableFuture 的回调机制依次返回给每个拦截器
9. 最终响应通过 CompletableFuture 返回给客户端

## 6. 适用场景

洋葱模型适用于以下场景：

### 6.1 HTTP客户端

最典型的应用是HTTP客户端，例如OkHttp。它使用洋葱模型处理：
- 日志记录
- 认证
- 连接管理
- 重试机制
- 核心HTTP请求

### 6.2 Web框架

许多Web框架也使用洋葱模型处理请求，例如Spring MVC的拦截器链。

### 6.3 API网关

API网关使用洋葱模型处理：
- 请求路由
- 认证授权
- 限流熔断
- 日志监控

### 6.4 业务流程处理

任何需要多层处理请求和响应的业务流程都可以使用洋葱模型，例如：
- 订单处理流程
- 数据处理流程
- 工作流引擎

## 7. 最佳实践

### 7.1 拦截器设计原则

1. **单一职责**：每个拦截器只负责一个功能
2. **无状态**：拦截器应该是无状态的，不要在拦截器中保存状态
3. **幂等性**：拦截器应该是幂等的，多次调用应该产生相同的结果
4. **顺序敏感**：注意拦截器的执行顺序，顺序不同可能导致不同的结果

### 7.2 性能优化

1. **减少拦截器数量**：拦截器数量越多，性能开销越大
2. **轻量级拦截器**：拦截器的逻辑应该尽量简单，避免复杂计算
3. **合理使用异步**：核心处理器应该是异步的，处理耗时操作
4. **避免阻塞**：在异步执行时，避免在拦截器中阻塞线程

### 7.3 错误处理

1. **统一错误处理**：可以在最外层拦截器中添加统一的错误处理
2. **异常传递**：拦截器应该将异常传递给上层，不要吞掉异常
3. **错误响应**：对于预期的错误，应该返回标准的错误响应，而不是抛出异常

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

## 9. 总结

TinyOnion 是一个功能强大、设计灵活的洋葱模型实现库，提供了多种版本的实现，以适应不同的使用场景和Java版本需求。

### 9.1 选择建议

| 场景 | 推荐使用的类 |
|------|--------------|
| 简单同步场景 | TinyOnion |
| Java 7环境异步 | TinyOnionAsync7 |
| Java 8+环境异步 | TinyOnionAsync8 |
| 需要回调异步 | TinyOnionCommon |

### 9.2 学习建议

1. **理解核心概念**：先理解洋葱模型的基本概念和执行流程
2. **查看示例代码**：阅读测试目录下的示例代码，了解实际使用方式
3. **动手实践**：尝试创建自己的拦截器和处理器
4. **深入源码**：阅读核心类的源码，了解内部实现

洋葱模型是一种强大的设计模式，它可以帮助你构建更清晰、更可扩展、更易维护的系统。希望这份教程能帮助你理解和使用 TinyOnion 库！

## 10. 资源链接

- [项目源码](https://github.com/xesam/tiny-onion)
- [测试示例](src/test/java/io/github/xesam/onion/) - 包含各种使用示例
- [TinyOnion.java](src/main/java/io/github/xesam/onion/TinyOnion.java) - 核心实现
- [TinyOnionCommon.java](src/main/java/io/github/xesam/onion/TinyOnionCommon.java) - 统一实现
- [TinyOnionAsync7.java](src/main/java/io/github/xesam/onion/TinyOnionAsync7.java) - Java 7异步实现
- [TinyOnionAsync8.java](src/main/java/io/github/xesam/onion/TinyOnionAsync8.java) - Java 8异步实现
