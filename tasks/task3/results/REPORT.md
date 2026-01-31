# Отчёт по реализации GraphQL Federation в Hotelio

## Внесённые изменения

### 1. **Обновление `docker-compose.yml`**
- Добавлена внешняя сеть `hotelio-net` для совместной работы с монолитом.
- Добавлен новый сервис `promocode-subgraph`.
- Все сервисы переведены в единую Docker-сеть.

```yaml
networks:
  hotelio-net:
    external: true
```

---

### 2. **Реализация `booking-subgraph`**

#### ACL
- Добавлена проверка заголовка `userid` в резолвере `bookingsByUser`.
- Пользователь может видеть только свои бронирования.

#### Интеграция с монолитом
- Исправлен URL вызова: `http://hotelio-monolith:8080` (внутренний порт контейнера).
- Добавлено логирование для диагностики.

#### Federation
- Добавлено поле `hotel: Hotel!` в тип `Booking`.
- Объявлена ссылка на `Hotel` через `extend type Hotel @key(fields: "id")`.

#### Схема
```graphql
type Booking @key(fields: "id") {
  id: ID!
  userId: String!
  hotelId: String!
  hotel: Hotel!
  promoCode: String
  discountPercent: Float!
}
```

---

### 3. **Реализация `hotel-subgraph`**

#### Оптимизация N+1
- Реализован `DataLoader` для батчинга запросов.
- Добавлен метод `hotelsByIds` для массовой загрузки.
- `__resolveReference` использует DataLoader для эффективного получения данных.

#### REST-интеграция
- Вызовы к монолиту через `http://hotelio-monolith:8080/api/hotels/{id}`.

---

### 4. **Создание `promocode-subgraph`**

#### Переопределение поля
- Поле `discountPercent` переопределено через `@override(from: "booking")`.
- Добавлен тип `DiscountInfo` с расширенной информацией о промокоде.

#### Схема
```graphql
extend type Booking @key(fields: "id") {
  id: ID! @external
  promoCode: String @external
  discountPercent: Float! @override(from: "booking")
  discountInfo: DiscountInfo @requires(fields: "promoCode")
}
```

---

### 5. **Настройка `apollo-gateway`**

#### Проксирование заголовков
- Реализован `AuthenticatedDataSource` для передачи всех заголовков (включая `userid`) в субграфы.
- Без этого ACL не работал — заголовки не доходили до `booking-subgraph`.

#### Агрегация суперграфа
- Подключены все три субграфа: `booking`, `hotel`, `promocode`.

---

## Тестирование

### Запрос
```graphql
query {
  bookingsByUser(userId: "user1") {
    id
    hotel {
      name
      city
    }
    discountPercent
    discountInfo {
      isValid
      originalDiscount
      finalDiscount
    }
  }
}
```

### Заголовки
```json
{ "userid": "user1" }
```
