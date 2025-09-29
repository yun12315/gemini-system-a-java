# Gemini System A - Java

一个基于 Spring Boot 集成 Google Gemini AI API 的生成式 AI 服务，提供简洁易用的 REST API 接口进行文本生成。

## 项目简介

本项目是一个 Spring Boot 应用，集成了 Google Gemini AI SDK，提供以下功能：

- 🤖 **AI 文本生成**：支持多种 Gemini 模型进行文本生成
- 📚 **API 文档**：内置 Swagger UI 文档界面
- 🔧 **参数配置**：支持温度、最大令牌数、Top-P、Top-K 等参数调节
- 🔄 **异步处理**：支持同步和异步两种处理方式
- 📊 **健康检查**：提供服务健康状态监控
- 🚀 **重试机制**：内置重试机制确保服务稳定性

## 技术栈

- **Java 17**
- **Spring Boot 3.3.4**
- **Google GenAI Java SDK 0.3.0**
- **Maven** 构建工具
- **Lombok** 代码简化
- **SpringDoc OpenAPI** API 文档
- **Spring Retry** 重试机制
- **Spring Boot Actuator** 健康检查

## 快速开始

### 环境要求

- Java 17 或更高版本
- Maven 3.6+
- Google Gemini API Key

### 1. 克隆项目

```bash
git clone <repository-url>
cd gemini-system-a-java
```

### 2. 配置 API Key

设置环境变量（推荐方式）：

**Windows:**
```cmd
set GEMINI_API_KEY=your_actual_api_key_here
```

**Linux/Mac:**
```bash
export GEMINI_API_KEY=your_actual_api_key_here
```

或者直接在 `src/main/resources/application.yml` 中配置：

```yaml
gemini:
  apiKey: your_actual_api_key_here
```

### 3. 编译和运行

```bash
# 编译项目
mvn clean compile

# 运行项目
mvn spring-boot:run

# 或者指定端口运行
mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=8082"
```

### 4. 验证服务

服务启动后，访问以下地址验证：

- **服务状态**：http://localhost:8080/api/health
- **API 文档**：http://localhost:8080/swagger-ui/index.html
- **可用模型**：http://localhost:8080/api/models

## API 使用说明

### 1. 生成文本

**同步生成：**
```bash
curl -X POST "http://localhost:8080/api/generate" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gemini-2.5-flash",
    "prompt": "请介绍一下人工智能的发展历史",
    "temperature": 0.7,
    "maxTokens": 512
  }'
```

**异步生成：**
```bash
curl -X POST "http://localhost:8080/api/generate/async" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gemini-2.5-flash",
    "prompt": "请写一首关于春天的诗",
    "temperature": 0.9,
    "maxTokens": 256
  }'
```

### 2. 请求参数说明

| 参数 | 类型 | 必填 | 范围 | 说明 |
|------|------|------|------|------|
| `model` | String | 否 | - | 模型名称，默认 gemini-2.5-flash |
| `prompt` | String | 是 | 1-10000字符 | 输入提示文本 |
| `temperature` | Double | 否 | 0.0-2.0 | 创造性参数，越高越有创意 |
| `maxTokens` | Integer | 否 | 1-8192 | 最大输出令牌数 |
| `topP` | Double | 否 | 0.0-1.0 | 核心采样参数 |
| `topK` | Integer | 否 | ≥1 | Top-K 采样参数 |

### 3. 支持的模型

- **gemini-2.5-flash**：快速响应，适合一般任务（默认）
- **gemini-2.5-pro**：高级模型，适合复杂任务
- **gemini-2.0-flash-lite**：轻量级模型，最快响应

### 4. 响应格式

```json
{
  "text": "生成的文本内容",
  "model": "gemini-2.5-flash",
  "requestId": "unique-request-id",
  "success": true,
  "meta": {
    "duration": "1500ms",
    "responseTime": 1727599200000
  }
}
```

## 配置选项

在 `application.yml` 中可以配置以下选项：

```yaml
server:
  port: 8080

gemini:
  # API 密钥（优先使用环境变量 GEMINI_API_KEY）
  apiKey: ${GEMINI_API_KEY:}

  # 默认模型
  model:
    default: gemini-2.5-flash

  # 系统提示词
  system:
    prompt: 你是一个乐于助人的AI助手。默认使用简体中文回答。

  # 默认参数
  temperature: 0.7
  max-tokens: 512

  # 验证开关
  validation:
    enabled: true
```

## 健康检查

项目提供多级健康检查：

- **基础健康检查**：`GET /api/health`
- **详细系统信息**：`GET /actuator/health`

健康检查包含：
- 服务状态
- Gemini API 连通性
- JVM 内存使用情况
- 系统负载信息

## 开发说明

### 项目结构

```
src/main/java/com/example/gemini/
├── config/           # 配置类
├── dto/              # 数据传输对象
├── exception/        # 异常处理
├── service/          # 业务逻辑
├── util/             # 工具类
└── web/              # Web 控制器
```

### 自定义配置

如需自定义配置，可以修改：

1. **GeminiConfig.java** - Gemini 客户端配置
2. **application.yml** - 应用配置
3. **GlobalExceptionHandler.java** - 全局异常处理

### 添加新功能

1. 在 `dto` 包中定义请求/响应对象
2. 在 `service` 包中实现业务逻辑
3. 在 `web` 包中添加 REST 接口
4. 添加相应的异常处理

## 故障排除

### 常见问题

1. **API Key 未配置**
   ```
   错误：API Key状态: 未配置
   解决：设置 GEMINI_API_KEY 环境变量
   ```

2. **端口占用**
   ```
   错误：Port 8080 was already in use
   解决：指定其他端口 --server.port=8081
   ```

3. **网络连接超时**
   ```
   错误：Connect to generativelanguage.googleapis.com failed
   解决：检查网络连接和防火墙设置
   ```

### 日志级别

在 `application.yml` 中调整日志级别：

```yaml
logging:
  level:
    com.example.gemini: DEBUG
    org.springframework.retry: DEBUG
```

## 许可证

MIT License

## 贡献

欢迎提交 Issue 和 Pull Request！

## 联系方式

如有问题，请通过以下方式联系：

- 项目地址：[GitHub Repository]
- 问题报告：[Issues]
- 文档地址：[Documentation]
