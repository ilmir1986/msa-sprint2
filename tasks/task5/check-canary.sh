#!/bin/bash
set -e

echo "▶️ Checking canary release (90% v1, 10% v2)..."

# Удаляем старый тестовый под, если есть
kubectl delete pod canary-tester --ignore-not-found=true --force >/dev/null 2>&1

# Запускаем временный под с curl
kubectl run canary-tester --image=curlimages/curl --restart=Never --command -- sleep 3600 >/dev/null
sleep 15

v1_count=0
v2_count=0

# Делаем 100 запросов
for i in {1..100}; do
    response=$(kubectl exec canary-tester -- curl -s http://booking-service/ping)
    if [[ "$response" == "pong-v1" ]]; then
        ((v1_count++))
    elif [[ "$response" == "pong-v2" ]]; then
        ((v2_count++))
    fi
done

# Удаляем тестовый под
kubectl delete pod canary-tester --force >/dev/null 2>&1

# Выводим результат
echo "Result: v1=$v1_count, v2=$v2_count"

# Проверяем условие: v2 >= 5 и v1 > v2 (для 90/10 при 100 запросах)
if [ $v2_count -ge 5 ] && [ $v1_count -gt $v2_count ]; then
    echo "✅ Canary test PASSED"
else
    echo "❌ Canary test FAILED"
    exit 1
fi