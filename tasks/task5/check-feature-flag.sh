#!/bin/bash
set -e

echo "▶️ Проверка Feature Flag (X-Feature-Enabled: true)..."

# Удаляем старый под, если есть
kubectl delete pod feature-tester --grace-period=0 --force --ignore-not-found=true >/dev/null 2>&1

# Запускаем временный под
kubectl run feature-tester --image=curlimages/curl --restart=Never --command -- sleep 3600 >/dev/null
sleep 15

# Делаем запрос с заголовком
response=$(kubectl exec feature-tester -- curl -s -H "X-Feature-Enabled: true" http://booking-service/ping)

# Удаляем под
kubectl delete pod feature-tester --grace-period=0 --force >/dev/null 2>&1

# Проверяем результат
if [ "$response" = "pong-v2" ]; then
    echo "✅ Feature flag test PASSED"
else
    echo "❌ Feature flag test FAILED: got '$response'"
    exit 1
fi