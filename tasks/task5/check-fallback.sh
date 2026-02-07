#!/bin/bash
set -e

echo "▶️ Testing fallback route..."

# Сохраняем оригинальный VirtualService
kubectl get virtualservice booking-service -o yaml > /tmp/vs-original.yaml

# --- Применяем временный (100% v2) ---
cat <<EOF | kubectl apply -f -
apiVersion: networking.istio.io/v1beta1
kind: VirtualService
metadata:
  name: booking-service
spec:
  hosts:
    - booking-service
  http:
    - route:
        - destination:
            host: booking-service
            subset: v2
EOF

sleep 5

# Тестируем
kubectl run fallback-tester --image=curlimages/curl --restart=Never --command -- sleep 3600 >/dev/null
sleep 15
response=$(kubectl exec fallback-tester -- curl -s http://booking-service/ping)
kubectl delete pod fallback-tester --grace-period=0 --force >/dev/null 2>&1

# --- Восстанавливаем оригинал ---
# Удаляем временный
kubectl delete virtualservice booking-service

# Создаём оригинал
kubectl create -f /tmp/vs-original.yaml >/dev/null

rm /tmp/vs-original.yaml

if [ "$response" = "pong-v2" ]; then
    echo "✅ Fallback test PASSED"
else
    echo "❌ Fallback test FAILED: got '$response'"
    exit 1
fi