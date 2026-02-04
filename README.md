# wallet-service
A production-ready REST API service for wallet operations with properly separated controllers and services.

## Architecture

### Clean Separation of Concerns

**3 Controllers** (REST API Layer):
- `WalletController` → Wallet creation and retrieval
- `TransactionController` → Credit/Debit operations
- `TransferController` → Wallet-to-wallet transfers

**3 Services** (Business Logic Layer):
- `WalletService` → Wallet lifecycle management
- `TransactionService` → Transaction processing
- `TransferService` → Transfer orchestration

**3 Repositories** (Data Access Layer):
- `WalletRepository` → Wallet CRUD + pessimistic locking
- `TransactionRepository` → Transaction persistence + idempotency
- `TransferRepository` → Transfer persistence + idempotency

### Prerequisites
- Java 17+
- Maven 3.6+

### Build and Run

```bash
cd wallet-service-v2
mvn clean install
mvn spring-boot:run
```

Service starts on: `http://localhost:8080`

## API Endpoints

### 1. Wallet API (`/api/wallets`)

#### Create Wallet
```http
POST /api/wallets
Content-Type: application/json

{
  "initialBalance": 10000  // optional, in minor units (kobo/cents)
}
```

**Example:**
```bash
curl -X POST http://localhost:8080/api/wallets \
  -H "Content-Type: application/json" \
  -d '{"initialBalance": 10000}'
```

**Response:**
```json
{
  "success": true,
  "message": "Wallet created successfully",
  "data": {
    "id": 1,
    "balance": 10000,
    "createdAt": "2025-02-03T10:00:00",
    "updatedAt": "2025-02-03T10:00:00"
  }
}
```

#### Get Wallet Details
```http
GET /api/wallets/{id}
```

**Example:**
```bash
curl http://localhost:8080/api/wallets/1
```

**Response:**
```json
{
  "success": true,
  "message": "Operation successful",
  "data": {
    "id": 1,
    "balance": 10000,
    "createdAt": "2025-02-03T10:00:00",
    "updatedAt": "2025-02-03T10:00:00"
  }
}
```

---

### 2. Transaction API (`/api/transactions`)

#### Process Transaction (Credit or Debit)
```http
POST /api/transactions
Content-Type: application/json

{
  "walletId": 1,
  "type": "CREDIT",        // or "DEBIT"
  "amount": 5000,          // in minor units
  "idempotencyKey": "unique-key-123",
  "description": "Payment received"  // optional
}
```

**Credit Example:**
```bash
curl -X POST http://localhost:8080/api/transactions \
  -H "Content-Type: application/json" \
  -d '{
    "walletId": 1,
    "type": "CREDIT",
    "amount": 5000,
    "idempotencyKey": "credit-001",
    "description": "Salary payment"
  }'
```

**Debit Example:**
```bash
curl -X POST http://localhost:8080/api/transactions \
  -H "Content-Type: application/json" \
  -d '{
    "walletId": 1,
    "type": "DEBIT",
    "amount": 2000,
    "idempotencyKey": "debit-001",
    "description": "Bill payment"
  }'
```

**Response:**
```json
{
  "success": true,
  "message": "Transaction processed successfully",
  "data": {
    "id": 1,
    "walletId": 1,
    "type": "CREDIT",
    "amount": 5000,
    "idempotencyKey": "credit-001",
    "description": "Salary payment",
    "createdAt": "2025-02-03T10:05:00"
  }
}
```

**Rules:**
- `CREDIT`: Adds funds to wallet
- `DEBIT`: Removes funds (requires sufficient balance)
- Same `idempotencyKey` returns original transaction without re-applying

---

### 3. Transfer API (`/api/transfers`)

#### Transfer Between Wallets
```http
POST /api/transfers
Content-Type: application/json

{
  "sourceWalletId": 1,
  "targetWalletId": 2,
  "amount": 3000,          // in minor units
  "idempotencyKey": "unique-key-456",
  "description": "Payment to supplier"  // optional
}
```

**Example:**
```bash
curl -X POST http://localhost:8080/api/transfers \
  -H "Content-Type: application/json" \
  -d '{
    "sourceWalletId": 1,
    "targetWalletId": 2,
    "amount": 3000,
    "idempotencyKey": "transfer-001",
    "description": "Monthly rent"
  }'
```

**Response:**
```json
{
  "success": true,
  "message": "Transfer completed successfully",
  "data": {
    "id": 1,
    "sourceWalletId": 1,
    "targetWalletId": 2,
    "amount": 3000,
    "idempotencyKey": "transfer-001",
    "description": "Monthly rent",
    "createdAt": "2025-02-03T10:10:00"
  }
}
```

**Rules:**
- Atomically debits source and credits target
- Source must have sufficient balance
- Source and target must be different wallets
- Same `idempotencyKey` returns original transfer without re-applying
- Deadlock-free (wallets locked in consistent order)

**Test Coverage:**
- Wallet creation and retrieval
- Credit transactions
- Debit transactions with balance validation
- Transaction idempotency
- Wallet-to-wallet transfers
- Transfer with insufficient balance
- Transfer to same wallet (rejected)
- Transfer idempotency
- End-to-end workflow

## Error Responses

### Wallet Not Found (404)
```json
{
  "success": false,
  "message": "Wallet not found",
  "error": "Wallet not found: 999",
  "timestamp": "2025-02-03T10:00:00"
}
```

### Insufficient Balance (400)
```json
{
  "success": false,
  "message": "Insufficient balance",
  "error": "Insufficient balance in wallet 1. Required: 10000, Available: 5000",
  "timestamp": "2025-02-03T10:00:00"
}
```

### Duplicate Idempotency Key (409)
```json
{
  "success": false,
  "message": "Duplicate request",
  "error": "Duplicate idempotency key: test-001",
  "timestamp": "2025-02-03T10:00:00"
}
```

### Validation Error (400)
```json
{
  "success": false,
  "message": "Validation failed",
  "errors": {
    "amount": "Amount must be positive",
    "idempotencyKey": "Idempotency key is required"
  }
}
```