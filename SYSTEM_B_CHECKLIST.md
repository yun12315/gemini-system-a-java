# System B（Claude Code + Gemini API）优化验证清单

> 目标：在 Claude Code 中对 System A 项目进行生产级优化、调试、测试和验证。

## 1) 代码质量与静态检查
- [ ] 启用 `mvn -DskipTests=false -U -q verify`
- [ ] 添加 Spotless 或 Checkstyle 统一格式
- [ ] 添加 OWASP Dependency Check

## 2) 异常处理与重试
- [ ] 为 `GeminiService` 增加超时、重试（指数退避），对 429/5xx 做重试
- [ ] 对 AI 返回的安全拦截做兜底提示

## 3) 观测性
- [ ] 开启 `management.endpoints.web.exposure.include=health,info,metrics,prometheus`
- [ ] 将调用耗时、RPS、错误率打点（Micrometer）

## 4) 限流与熔断
- [ ] 接入 Bucket4j（或网关层 Nginx/Envoy）对 /api/generate 限流
- [ ] 加入 Resilience4j 熔断器

## 5) 安全
- [ ] 引入简单的 API Key 鉴权（请求头 X-Api-Key）
- [ ] 审计日志：记录调用方、模型、字数、耗时（不记录机密内容）

## 6) Token 成本与配额
- [ ] 使用 `CountTokens`/`ComputeTokens` 在调用前评估成本
- [ ] 结合日配额做保护（例如 10万 tokens/day）

## 7) 测试
- [ ] 单测：GeminiService mock + 控制器集成测试（使用 WebTestClient/RestAssured）
- [ ] 冒烟：启动本地，使用固定 prompt 验证返回
- [ ] 压测：wrk/k6 对 /api/generate 进行并发测试（注意限速）

## 8) 部署
- [ ] Docker 镜像构建，最小 JRE 基础镜像
- [ ] K8s Deployment & HPA（按 CPU/QPS 自动扩缩）
- [ ] 配置中心注入 GOOGLE_API_KEY

## 9) 数据库落库（可选）
- [ ] MySQL/Oracle 建表记录请求元数据
- [ ] 清理策略 & 脱敏策略
