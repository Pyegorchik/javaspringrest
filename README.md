# Hotel Booking System - Микросервисная архитектура

Система бронирования отелей на Spring Boot с микросервисной архитектурой, JWT аутентификацией и распределёнными транзакциями.

## Архитектура
```
┌─────────────┐      ┌──────────────┐      ┌──────────────────┐
│   Gateway   │──────│ Eureka Server│──────│  Hotel Service   │
│  (Port 8080)│      │  (Port 8761) │      │   (Port 8081)    │
└─────────────┘      └──────────────┘      └──────────────────┘
       │                                             │
       │                                             │
       └─────────────────┬───────────────────────────┘
                         │
                  ┌──────────────────┐
                  │ Booking Service  │
                  │   (Port 8082)    │
                  └──────────────────┘
```

## Сервисы

- **Eureka Server** (8761) - Service Discovery
- **API Gateway** (8080) - Единая точка входа, маршрутизация
- **Hotel Service** (8081) - Управление отелями и номерами
- **Booking Service** (8082) - Бронирования, аутентификация

## Технологии

- Java 17+
- Spring Boot 3.2.0
- Spring Cloud (Eureka, Gateway)
- Spring Security + JWT
- Spring Data JPA + H2
- Spring Retry
- JUnit 5 + MockMvc

## Запуск

### 1. Сборка проекта
```bash
mvn clean install
```

### 2. Запуск сервисов (в разных терминалах)
```bash
# Terminal 1: Eureka Server
cd eureka-server && mvn spring-boot:run

# Terminal 2: Hotel Service (подождать 30 сек после Eureka)
cd hotel-service && mvn spring-boot:run

# Terminal 3: Booking Service
cd booking-service && mvn spring-boot:run

# Terminal 4: Gateway
cd api-gateway && mvn spring-boot:run
```

### 3. Проверка

- Eureka Dashboard: http://localhost:8761
- Swagger Hotel Service: http://localhost:8081/swagger-ui.html
- Swagger Booking Service: http://localhost:8082/swagger-ui.html
- Gateway: http://localhost:8080

## API Примеры

### Регистрация пользователя
```bash
curl -X POST http://localhost:8080/api/user/register \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","password":"password123"}'
```

Ответ: `{"token":"eyJhbGc...", "username":"testuser", "role":"USER"}`

### Вход
```bash
curl -X POST http://localhost:8080/api/user/auth \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"password123"}'
```

### Список отелей
```bash
TOKEN="your_jwt_token"
curl http://localhost:8080/api/hotels \
  -H "Authorization: Bearer $TOKEN"
```

### Создать бронирование
```bash
curl -X POST http://localhost:8080/api/booking \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "roomId": 1,
    "startDate": "2025-01-20",
    "endDate": "2025-01-25",
    "autoSelect": false
  }'
```

### Автоподбор номера
```bash
curl -X POST http://localhost:8080/api/booking \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "startDate": "2025-02-01",
    "endDate": "2025-02-05",
    "autoSelect": true
  }'
```

### Статистика загруженности
```bash
curl http://localhost:8080/api/hotels/statistics \
  -H "Authorization: Bearer $TOKEN"
```

## Тестирование
```bash
# Все тесты
mvn test

# Конкретный сервис
cd booking-service && mvn test

# Конкретный тест
mvn test -Dtest=ConcurrentBookingTest
```

## Предзаполненные данные

### Пользователи (пароль: password123)
- `admin` - ADMIN
- `john` - USER
- `alice` - USER

### Отели и номера
- 5 отелей
- 20+ номеров с разной загруженностью (times_booked: 0-12)

## Основные фичи

✅ JWT аутентификация (срок жизни токена: 1 час)  
✅ Роли USER/ADMIN с @PreAuthorize  
✅ Двухшаговые транзакции (PENDING → CONFIRMED/CANCELLED)  
✅ Компенсация при сбоях (releaseRoom)  
✅ Retry + Timeout на вызовах между сервисами  
✅ Pessimistic locking для race conditions  
✅ Идемпотентность (requestId)  
✅ Валидация дат (@Valid)  
✅ Swagger UI  
✅ Тесты на параллельные бронирования

## Порты

| Сервис          | Порт |
|-----------------|------|
| Eureka Server   | 8761 |
| API Gateway     | 8080 |
| Hotel Service   | 8081 |
| Booking Service | 8082 |
