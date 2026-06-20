# ResumeMaker 部署文档

## 快速部署（TL;DR）

```bash
# 4. 构建应用
mvn clean package -DskipTests
docker build -t resumemaker:latest .

# 5. 启动应用
docker run -d \
  --name resumemaker \
  --restart unless-stopped \
  -p 8102:8102 \
  -e QDRANT_URL=http://qdrant:6333 \
  -e REDIS_HOST=redis-bcm \
  resumemaker:latest

# 6. 查看日志
docker logs -f resumemaker


# 2. 启动带密码的 Redis 并加入网络
docker run --name redis-bcm \
  -p 6379:6379 \
  -v /var/lib/redis-docker:/data \
  -d --restart always \
  redis redis-server --appendonly yes --requirepass 'xxx'
```

---

## 环境要求

- Docker 20.10+
- 服务器内存：至少 2GB（推荐 4GB）
- 开放端口：8102（应用）、6333（Qdrant）

## 一、创建 Docker 网络

首先创建一个共享网络，让应用和 Qdrant 容器能够互相通信：

```bash
docker network create resumemaker-net
```

## 二、启动 Qdrant 向量数据库

### 2.1 创建数据持久化目录

```bash
mkdir -p /data/qdrant/storage
```

### 2.2 启动 Qdrant 容器

```bash
docker run -d \
  --name qdrant \
  --network resumemaker-net \
  --restart unless-stopped \
  -p 6333:6333 \
  -p 6334:6334 \
  -v /data/qdrant/storage:/qdrant/storage \
  qdrant/qdrant:latest
```

参数说明：
| 参数 | 说明 |
|------|------|
| `--name qdrant` | 容器名称，应用通过此名称访问 |
| `--network resumemaker-net` | 加入共享网络 |
| `--restart unless-stopped` | 自动重启策略 |
| `-p 6333:6333` | REST API 端口 |
| `-p 6334:6334` | gRPC 端口 |
| `-v /data/qdrant/storage:/qdrant/storage` | 数据持久化 |

### 2.3 验证 Qdrant 启动成功

```bash
# 检查容器状态
docker ps | grep qdrant

# 测试 API
curl http://localhost:6333/collections
```

正常返回：
```json
{"result":{"collections":[]},"status":"ok","time":0.000xxx}
```

## 三、构建 ResumeMaker 应用镜像

### 3.1 打包应用

```bash
# 在项目根目录执行
mvn clean package -DskipTests
```

### 3.2 构建 Docker 镜像

```bash
docker build -t resumemaker:latest .
```

## 四、启动 ResumeMaker 应用

### 4.1 基础启动命令

```bash
docker run -d \
  --name resumemaker \
  --network resumemaker-net \
  --restart unless-stopped \
  -p 8102:8102 \
  -e QDRANT_URL=http://qdrant:6333 \
  -e REDIS_HOST=redis-resumemaker \
  resumemaker:latest
```

**关键点**：`QDRANT_URL=http://qdrant:6333` 中的 `qdrant` 是容器名称，在同一 Docker 网络中可以直接解析。

### 4.2 完整启动命令（带所有环境变量）

```bash
docker run -d \
  --name resumemaker \
  --network resumemaker-net \
  --restart unless-stopped \
  -p 8102:8102 \
  -e QDRANT_URL=http://qdrant:6333 \
  -e DASHSCOPE_API_KEY=xxx \
  resumemaker:latest
```

### 4.3 验证应用启动成功

```bash
# 查看日志
docker logs -f resumemaker

# 等待看到类似输出：
# Started MainApplication in XX.XXX seconds
```

### 4.4 测试应用

```bash
curl http://localhost:8102/api/health
```

## 五、常用运维命令

### 5.1 查看容器状态

```bash
# 查看所有相关容器
docker ps | grep -E "resumemaker|qdrant"

# 查看容器资源使用
docker stats resumemaker qdrant
```

### 5.2 查看日志

```bash
# 实时查看应用日志
docker logs -f resumemaker

# 查看最近 100 行日志
docker logs --tail 100 resumemaker

# 查看 Qdrant 日志
docker logs -f qdrant
```

### 5.3 重启服务

```bash
# 重启应用
docker restart resumemaker

# 重启 Qdrant
docker restart qdrant
```

### 5.4 更新应用

```bash
# 1. 停止并删除旧容器
docker stop resumemaker && docker rm resumemaker

# 2. 重新构建镜像
mvn clean package -DskipTests
docker build -t resumemaker:latest .

# 3. 启动新容器
docker run -d \
  --name resumemaker \
  --network resumemaker-net \
  --restart unless-stopped \
  -p 8102:8102 \
  -e QDRANT_URL=http://qdrant:6333 \
  resumemaker:latest
```

### 5.5 完全清理

```bash
# 停止并删除所有容器
docker stop resumemaker qdrant
docker rm resumemaker qdrant

# 删除网络
docker network rm resumemaker-net

# 删除镜像（可选）
docker rmi resumemaker:latest qdrant/qdrant:latest
```

## 六、使用 Docker Compose（推荐）

创建 `docker-compose.yml` 文件，一键管理所有服务：

```yaml
version: '3.8'

services:
  qdrant:
    image: qdrant/qdrant:latest
    container_name: qdrant
    restart: unless-stopped
    ports:
      - "6333:6333"
      - "6334:6334"
    volumes:
      - /data/qdrant/storage:/qdrant/storage
    networks:
      - resumemaker-net

  resumemaker:
    image: resumemaker:latest
    build: .
    container_name: resumemaker
    restart: unless-stopped
    ports:
      - "8102:8102"
    environment:
      - QDRANT_URL=http://qdrant:6333
      - DASHSCOPE_API_KEY=${DASHSCOPE_API_KEY:-}
    depends_on:
      - qdrant
    networks:
      - resumemaker-net

networks:
  resumemaker-net:
    driver: bridge
```

### Docker Compose 常用命令

```bash
# 启动所有服务
docker-compose up -d

# 查看服务状态
docker-compose ps

# 查看日志
docker-compose logs -f

# 重新构建并启动
docker-compose up -d --build

# 停止所有服务
docker-compose down

# 停止并删除数据卷
docker-compose down -v
```

## 七、故障排查

### 7.1 应用连接不上 Qdrant

```bash
# 1. 检查两个容器是否在同一网络
docker network inspect resumemaker-net

# 2. 从应用容器内测试连接
docker exec resumemaker wget -qO- http://qdrant:6333/collections

# 3. 检查 Qdrant 是否正常运行
docker logs qdrant
```

### 7.2 应用启动失败

```bash
# 查看详细日志
docker logs resumemaker 2>&1 | tail -50

# 检查内存使用
free -h
docker stats --no-stream
```

### 7.3 内存不足

如果服务器内存较小（< 2GB），可以限制 JVM 内存：

```bash
docker run -d \
  --name resumemaker \
  --network resumemaker-net \
  -p 8102:8102 \
  -e QDRANT_URL=http://qdrant:6333 \
  -e JAVA_OPTS="-Xmx512m -Xms256m" \
  resumemaker:latest
```

## 八、端口说明

| 服务 | 端口 | 用途 |
|------|------|------|
| ResumeMaker | 8102 | HTTP API |
| Qdrant | 6333 | REST API |
| Qdrant | 6334 | gRPC API |

## 九、数据备份

### 9.1 备份 Qdrant 数据

```bash
# 停止 Qdrant（确保数据一致性）
docker stop qdrant

# 备份数据目录
tar -czvf qdrant-backup-$(date +%Y%m%d).tar.gz /data/qdrant/storage

# 重启 Qdrant
docker start qdrant
```

### 9.2 恢复 Qdrant 数据

```bash
# 停止 Qdrant
docker stop qdrant

# 恢复数据
tar -xzvf qdrant-backup-20231201.tar.gz -C /

# 启动 Qdrant
docker start qdrant
```
