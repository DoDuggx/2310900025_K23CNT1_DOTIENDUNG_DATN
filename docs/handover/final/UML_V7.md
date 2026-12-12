# UML nghiệp vụ V7

Sơ đồ dưới đây bổ sung cho Hình 3.8 của báo cáo. Các lớp `OrderDetails`, `OrderLine` và `Payment` minh họa record DTO đọc dữ liệu. Nghiệp vụ giao dịch chạy qua service và repository.

```mermaid
classDiagram
    class OrderDetails {
        id
        paymentMethod
        OrderStatus status
        PaymentStatus paymentStatus
        long totalAmount
    }
    class OrderLine {
        productId
        sku
        long unitPrice
        int quantity
    }
    class Payment {
        id
        provider
        long amount
        PaymentStatus status
    }
    class SePayAttempt {
        code
        createdAt
        Long transactionId
    }
    class OrderService {
        create()
        cancel()
        adminStatus()
    }
    class SePayService {
        createAttempt()
        instructions()
        retry()
        accept()
    }
    class SePayWebhook {
        verify(timestamp, signature, body)
    }
    class CommerceRepository {
        lockOrder()
        confirmSePay()
    }
    class SePayController
    OrderDetails "1" *-- "1..*" OrderLine
    OrderDetails "1" o-- "0..*" Payment
    OrderService --> SePayService
    OrderService --> CommerceRepository
    SePayService --> CommerceRepository
    SePayService --> SePayAttempt
    SePayController --> SePayService
    SePayController --> SePayWebhook
```

`totalAmount`, `amount` và `unitPrice` là số nguyên VND. Trạng thái thanh toán trên DTO suy từ lượt mới nhất. Sơ đồ tuần tự AI và SePay nằm trong [Kiến trúc và các luồng](ARCHITECTURE_V7.md).
