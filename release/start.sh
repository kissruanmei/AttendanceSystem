#!/bin/bash
# ============================================================
# 考勤系统 — 云服务器启动脚本
# ============================================================
# 使用方法：
#   1. 修改下面的 PUBLIC_IP 为你的云服务器公网 IP
#   2. chmod +x start.sh
#   3. ./start.sh
# ============================================================

# ---------- 必改项 ----------
# 云服务器公网 IP（如果已有域名，改成域名也可以）
PUBLIC_IP="你的公网IP"
# 端口（默认 8080，如果云服务商限制端口就改这里）
PORT=8080

# ---------- 以下一般不需要改 ----------
JAR_FILE="attendance-0.0.1-SNAPSHOT.jar"
LOG_FILE="attendance.log"

# 检查 JAR 是否存在
if [ ! -f "$JAR_FILE" ]; then
    echo "❌ 找不到 $JAR_FILE，请先将 JAR 包上传到当前目录"
    exit 1
fi

# 检查是否已经在运行
PID=$(ps -ef | grep "$JAR_FILE" | grep -v grep | awk '{print $2}')
if [ -n "$PID" ]; then
    echo "⚠️  服务已在运行 (PID: $PID)，先停止旧进程..."
    kill $PID
    sleep 2
fi

# 创建上传目录
mkdir -p /tmp/uploads/

# 启动服务
echo "🚀 启动考勤系统..."
echo "   公网地址: http://${PUBLIC_IP}:${PORT}"
echo "   日志文件: $LOG_FILE"
echo ""

nohup java -Dfile.encoding=UTF-8 -jar "$JAR_FILE" \
    --server.port=$PORT \
    --spring.profiles.active=cloud \
    --app.base-url="http://${PUBLIC_IP}:${PORT}" \
    > "$LOG_FILE" 2>&1 &

NEW_PID=$!

# 等待并检测启动（Spring Boot 启动需要 10~30 秒，每 2 秒检查一次）
echo "⏳ 等待应用启动..."
MAX_WAIT=60
WAITED=0
STARTED=false

while [ $WAITED -lt $MAX_WAIT ]; do
    sleep 2
    WAITED=$((WAITED + 2))

    # 检查进程是否还在
    if ! ps -p $NEW_PID > /dev/null 2>&1; then
        echo "❌ 进程已退出，启动失败！"
        echo "   请查看日志: cat $LOG_FILE"
        exit 1
    fi

    # 检查端口是否已在监听
    if ss -tlnp 2>/dev/null | grep -q ":${PORT} " || netstat -tlnp 2>/dev/null | grep -q ":${PORT} "; then
        STARTED=true
        break
    fi

    echo "   ...已等待 ${WAITED}s"
done

if [ "$STARTED" = true ]; then
    echo "✅ 启动成功！PID: $NEW_PID (耗时 ${WAITED}s)"
    echo ""
    echo "📋 接下来："
    echo "   1. 浏览器访问: http://${PUBLIC_IP}:${PORT}/setup  → 创建管理员账号"
    echo "   2. 浏览器访问: http://${PUBLIC_IP}:${PORT}/login  → 系统登录"
    echo "   3. 查看日志: tail -f $LOG_FILE"
    echo "   4. 停止服务: kill $NEW_PID"
else
    echo "⚠️  超时：进程存在但端口 ${PORT} 未监听（等了 ${MAX_WAIT}s）"
    echo "   请查看日志排查: cat $LOG_FILE"
fi
