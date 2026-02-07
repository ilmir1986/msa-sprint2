# Отчёт по реализации автоматизации развёртывания и тестирования (Задание 4)

## Цель
Автоматизировать сборку, тестирование и развёртывание микросервиса `booking-service` в локальном Kubernetes-кластере (Minikube) с использованием Helm и GitLab CI (локально через `gitlab-ci-local`).

---

## Внесённые изменения

### 1. **Docker-образ сервиса**
- Реализован `Dockerfile` на базе `golang:1.21-alpine`.
- Добавлены необходимые пакеты (`curl`).
- Сервис слушает порт `8080` и предоставляет эндпоинты:
    - `/ping` → `"pong"` (health check),
    - `/health` → `"ok"` (livenessProbe),
    - `/ready` → `"ready"` (readinessProbe),
    - `/feature` → доступен при `ENABLE_FEATURE_X=true`.

### 2. **Helm-чарт**
- Обновлён `deployment.yaml`:
    - Подключены `livenessProbe` и `readinessProbe`,
    - Добавлена передача переменных окружения (`env`),
    - Указаны `resources` (requests/limits).
- Созданы два профиля конфигурации:
    - `values-staging.yaml`: фича-флаг включён, 1 реплика,
    - `values-prod.yaml`: фича-флаг выключен, 2 реплики, увеличенные ресурсы.

### 3. **CI/CD-пайплайн (.gitlab-ci.yml)**
Реализованы 4 стадии:
- **build**: `docker build -t booking-service:$CI_COMMIT_SHORT_SHA`
- **test**: запуск контейнера и проверка `/ping`, `/health`, `/ready`
- **deploy**:
  ```bash
  minikube image load booking-service:$CI_COMMIT_SHORT_SHA
  helm upgrade --install ... --set-string env[0].value=true
  ```
- **tag**: заглушка (локальное тегирование отключено)

> 💡 Использован `--set-string` для корректной передачи значения `"true"` как строки.

### 4. **Service Discovery**
- Сервис доступен по DNS-имени `booking-service` внутри кластера.
- Проверка через `check-dns.sh` (запуск `busybox` + `wget http://booking-service/ping`).
- Локальный доступ через `kubectl port-forward`.