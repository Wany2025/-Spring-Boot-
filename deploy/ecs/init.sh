#!/bin/bash
# ECS 一键初始化脚本：装 Docker（如未装）→ 调内核参数 → 启动 ES+MinIO → 装 IK 分词器 → 验证
# 前置：把 docker-compose.yml 和本脚本都放到 /opt/kb 目录下
# 执行：cd /opt/kb && bash init.sh
set -e

WORKDIR=/opt/kb
cd "$WORKDIR"

echo "=== [1/6] 检查 Docker ==="
if ! command -v docker &>/dev/null; then
  echo "Docker 未安装，开始安装（阿里云镜像）..."
  curl -fsSL https://get.docker.com | bash -s docker --mirror Aliyun
  systemctl enable docker
  systemctl start docker
fi
docker --version
docker compose version

echo "=== [2/6] 配置 Docker 镜像加速（如未配置）==="
DAEMON=/etc/docker/daemon.json
mkdir -p /etc/docker
if [ ! -f "$DAEMON" ]; then
  cat > "$DAEMON" <<'EOF'
{
  "registry-mirrors": [
    "https://docker.1ms.run",
    "https://hub-mirror.c.163.com"
  ]
}
EOF
  systemctl restart docker
  echo "已写入镜像加速并重启 Docker"
else
  echo "daemon.json 已存在，跳过（如需加速请自行追加 registry-mirrors）"
fi

echo "=== [3/6] 设置 ES 所需内核参数 vm.max_map_count=262144 ==="
if grep -q "vm.max_map_count" /etc/sysctl.conf; then
  sed -i 's/^vm.max_map_count.*/vm.max_map_count=262144/' /etc/sysctl.conf
else
  echo "vm.max_map_count=262144" >> /etc/sysctl.conf
fi
sysctl -p | grep max_map_count || true

echo "=== [4/6] 启动 ES + MinIO 容器 ==="
docker compose up -d
echo "等待 ES 启动（最多 60s）..."
for i in $(seq 1 30); do
  if curl -s http://localhost:9200 >/dev/null 2>&1; then
    echo "ES 已就绪"
    break
  fi
  sleep 2
done
curl -s http://localhost:9200 | head -c 300; echo

echo "=== [5/6] 安装 IK 中文分词器（8.17.0）==="
if docker exec kb-es ls /usr/share/elasticsearch/plugins/ 2>/dev/null | grep -q ik; then
  echo "IK 插件已存在，跳过安装"
else
  docker exec kb-es bin/elasticsearch-plugin install -b https://release.infinilabs.com/analysis-ik/stable/elasticsearch-analysis-ik-8.17.0.zip
  echo "重启 ES 使 IK 生效..."
  docker restart kb-es
  echo "等待 ES 重启..."
  for i in $(seq 1 30); do
    if curl -s http://localhost:9200 >/dev/null 2>&1; then break; fi
    sleep 2
  done
fi

echo "=== [6/6] 验证 IK 分词 ==="
curl -s -X POST http://localhost:9200/_analyze -H 'Content-Type: application/json' -d '{"analyzer":"ik_max_word","text":"企业知识库年假报销流程"}' | head -c 400
echo
echo "=== 完成。接下来在本地改 application.yml 指向本 ECS 公网 IP ==="
echo "MinIO 控制台: http://<ECS公网IP>:9001  (minioadmin / minioadmin)，请手动创建 bucket: knowledge-docs"
