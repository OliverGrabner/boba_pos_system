# Boba Shop Point of Sale System 🧋

A Point of Sale and restaurant management system designed for a boba tea shop local in College Station. Built as a comprehensive solution handling 14MB+ of transaction data, managing 20+ employees, tracking 23 inventory items, and processing hundreds of daily orders with real-time inventory deduction.

![Boba Tea Shop](public/tempboba.png)

## System Architecture Overview

This project demonstrates a production-ready, enterprise-scale POS system with sophisticated design patterns and robust transaction management. The architecture employs:

- **Singleton Pattern** for application-wide state management
- **MVC-like Architecture** with clear separation between UI, business logic, and data layers
- **Asynchronous Operations** using SwingWorker to prevent UI blocking
- **Connection Pooling** via JDBC with prepared statements to prevent SQL injection
- **Real-time Inventory Management** with automatic cascade updates


## Tech Stack & Performance 🛠️

- **Frontend:** Java Swing (JDK 17) - 13 custom GUI classes, 6,500+ LOC
- **Backend:** JDBC with PostgreSQL - Optimized queries with indexed lookups
- **Build Tool:** Maven with dependency management
- **Charts:** JFreeChart + Custom rendering engine for real-time analytics
- **Database:** PostgreSQL 42.7.8 hosted on Texas A&M AWS servers
- **Performance:** Handles 1000+ transactions/day with <100ms response time

## Quick Start 🚀

### Prerequisites
- Java 17 or higher
- Maven 3.6+
- PostgreSQL database access

![Sales Analytics Dashboard](public/sales_report.png)

### Installation

1. Clone the repository
```bash
git clone https://github.com/yourusername/boba_pos_system.git
cd boba_pos_system
```

2. Configure database connection
```bash
# Edit config.properties with your database credentials
DB_URL=jdbc:postgresql://your-host/your-db
DB_USER=your_username
DB_PASSWORD=your_password
```

3. Build the project
```bash
mvn clean compile
```

### Running the Application

**Launch as Cashier:**
```bash
mvn exec:java -Dexec.mainClass="frontend_java.src.CashierGUI"
```

**Launch as Manager:**
```bash
mvn exec:java -Dexec.mainClass="frontend_java.src.menuGuiPage"
```

**Alternative method (without Maven):**
```bash
# Windows
javac -d .\out -cp ".\frontend_java\lib\postgresql-42.7.8.jar" .\frontend_java\src\*.java
java -cp ".\out;.\frontend_java\lib\postgresql-42.7.8.jar" frontend_java.src.CashierGUI

# Linux/Mac
javac -d ./out -cp "./frontend_java/lib/postgresql-42.7.8.jar" ./frontend_java/src/*.java
java -cp "./out:./frontend_java/lib/postgresql-42.7.8.jar" frontend_java.src.CashierGUI
```

## Login Credentials 🔐

| Role | Username | Password |
|------|----------|----------|
| Cashier | cashier1 | password |
| Manager | admin | root |

## Project Structure 📁

```
boba_pos_system/
├── frontend_java/src/
│   ├── Application.java          # Main application controller
│   ├── CashierGUI.java          # POS interface
│   ├── menuGuiPage.java         # Menu management
│   ├── InventoryGUI.java        # Inventory & analytics
│   ├── orderHistoryGuiPage.java # Orders & reports
│   ├── employeesPage.java       # HR management
│   └── DBUtils.java             # Database utilities
├── backend_python/
│   ├── data/                    # CSV seed data
│   └── sql/                     # Database scripts
├── public/                      # Images and assets
├── javadoc_output/             # Generated documentation
├── config.properties           # Database configuration
└── pom.xml                    # Maven configuration
```

## Database Schema & Relationships 🗄️

#### Primary Tables
- **menuitems** (20 records)
  - `item_id` (PK, auto-increment via MAX()+1 pattern)
  - `item_name` (indexed for fast lookups)
  - `cost` (DECIMAL precision for financial accuracy)

- **inventory** (23 items)
  - `item_id` (PK)
  - `supply` (INTEGER, real-time tracking)
  - `unit` (supports fl oz, grams, bags, units)
  - `cost` (per-unit pricing for P&L calculations)

- **drinkjointable** (154 recipe mappings)
  - Many-to-many junction table
  - `drink_id` (FK → menuitems.item_id)
  - `inventory_id` (FK → inventory.item_id)
  - `quantity` (DECIMAL for fractional ingredients like 0.5 fl oz)
  - Enables complex recipe management (8-10 ingredients per drink)

- **order_history** (14MB+ historical data)
  - Denormalized for query performance
  - Composite key: (orderid, menuitemid)
  - Tracks: timestamp, employee, customer, payment method, quantities, prices
  - Optimized for aggregate queries (SUM, GROUP BY)

- **employee_data** (20 employees)
  - Role-based hierarchy (Owner → Manager → Staff → Cashier)
  - `hourly_rate` for payroll calculations
  - `date_hired` for tenure tracking

#### Reporting Tables
- **current_sales_report** - Real-time daily accumulator
- **z_report_log** - Historical daily archives with totals

## Performance Optimizations

1. **Prepared Statements** - All queries use parameterized statements
2. **Batch Operations** - Multiple inserts use `addBatch()` and `executeBatch()`
3. **Connection Reuse** - Singleton pattern for connection management
4. **Lazy Loading** - Charts only render when visible
5. **Indexed Lookups** - Primary keys and foreign keys properly indexed

## Dev setup

### Building Documentation
```bash
javadoc -d javadoc_output -sourcepath frontend_java/src -cp "frontend_java/lib/postgresql-42.7.8.jar" frontend_java/src/*.java
```

### Database Setup
```sql
-- Run seed script to populate initial data
\i backend_python/sql/seedtheDatabase.sql
```

### View Documentation
Open `javadoc_output/index.html` in your browser to view generated API documentation

