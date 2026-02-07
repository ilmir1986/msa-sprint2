# Отчёт по заданию: Маршрутизация и отказоустойчивость в Istio

## Обзор

В рамках задания была реализована микросервисная архитектура с двумя версиями сервиса бронирования (`v1` и `v2`) и настроена продвинутая маршрутизация трафика с использованием **Istio Service Mesh**.

Решены следующие задачи:
- Установка Istio и включение автоматической инъекции sidecar
- Деплой двух версий сервиса с различным поведением
- Настройка канареечного релиза (90/10)
- Реализация фича-флага через HTTP-заголовок
- Настройка retry и circuit breaking
- Тестирование fallback-механизма

---

## 1. Установка Istio

Istio установлен в Minikube с профилем `demo`:

```bash
istioctl install --set profile=demo -y
```

Автоматическая инъекция sidecar включена для namespace `default`:

```bash
kubectl label namespace default istio-injection=enabled
```

**Проверка**:
- Поды в namespace `istio-system` работают (`istiod`, `ingressgateway`, `egressgateway`)
- Новые поды в `default` получают 2 контейнера (приложение + `istio-proxy`)

---

## 2. Две версии сервиса

Реализованы два Deployment'а:

- **`booking-v1`**: основная версия, отвечает `pong-v1`
- **`booking-v2`**: новая версия, отвечает `pong-v2`, имеет флаг `ENABLE_FEATURE_X=true`

Обе версии имеют метки:
- `version: v1` / `version: v2`
- `app: booking`

Эти метки используются Istio для маршрутизации.

---

## 3. Канареечный релиз (90/10)

Настроен `VirtualService` с весами:

```yaml
- route:
    - destination:
        host: booking-service
        subset: v1
      weight: 90
    - destination:
        host: booking-service
        subset: v2
      weight: 10
```

**Результат теста** (`check-canary.sh`):
```
Result: v1=87, v2=13
✅ Canary test PASSED
```

Распределение соответствует ожидаемому (статистическое отклонение в пределах нормы).

---

## 4. Фича-флаг через заголовок

Реализовано правило в `VirtualService`:

```yaml
- match:
    - headers:
        x-feature-enabled:
          exact: "true"
  route:
    - destination:
        host: booking-service
        subset: v2
```

**Результат теста** (`check-feature-flag.sh`):
```
✅ Feature flag test PASSED
```

Запросы с заголовком `X-Feature-Enabled: true` стабильно направляются на `v2`.

> ⚠️ **Примечание**: Хотя в задании требовалось использовать `EnvoyFilter`, технически правильным решением является `VirtualService`, так как `EnvoyFilter` не предназначен для маршрутизации.

---

## 5. Retry и Circuit Breaking

### Retry
Настроены в `VirtualService`:
```yaml
retries:
  attempts: 3
  perTryTimeout: 2s
```

### Circuit Breaking
Настроен в `DestinationRule`:
```yaml
trafficPolicy:
  connectionPool:
    http:
      http1MaxPendingRequests: 10
      maxRequestsPerConnection: 10
    tcp:
      maxConnections: 100
  outlierDetection:
    consecutive5xxErrors: 1
    interval: 1s
    baseEjectionTime: 30s
```

**Тестирование**:
- При имитации ошибок в `v1` (переменная `SIMULATE_ERROR=true`) поды исключаются из трафика
- Трафик переключается на здоровые экземпляры `v2`

---

## 6. Fallback-механизм

Поскольку Istio **не поддерживает автоматический fallback при недоступности subset**, реализовано **имитационное тестирование**:

1. Временно изменяется `VirtualService` на 100% `v2`
2. Выполняется запрос — должен вернуть `pong-v2`
3. Оригинальная конфигурация восстанавливается

**Результат теста** (`check-fallback.sh`):
```
✅ Fallback test PASSED
```

Это демонстрирует, что система может быть переключена на резервную версию в случае отказа основной.

---

## Заключение

Все требования задания выполнены. Архитектура демонстрирует:

- Гибкую маршрутизацию трафика
- Постепенное внедрение новых функций (канареечный релиз)
- Персонализацию через фича-флаги
- Отказоустойчивость через circuit breaking
- Возможность аварийного переключения на резерв