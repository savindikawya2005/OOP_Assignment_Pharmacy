# PharmaCare — Pharmacy Management System

Desktop application built in Java Swing + MySQL (JDBC) for the Object Oriented Programming group project.

## Modules (6 Group Members)

1. **User Management & Login** (`UserService`, `LoginFrame`, `UserDialog`)
2. **Medicine Inventory** (`MedicineService`, `MedicineDialog`)
3. **Billing & Sales (POS)** (`SalesService`, `SalesDialog`)
4. **Customers & Prescriptions** (`PrescriptionService`, `PrescriptionDialog`)
5. **Suppliers & Purchase Orders** (`SupplierService`, `SupplierDialog`)
6. **Reports & Summary** (`ReportService`, `ReportDialog`)

## Setup Steps

### 1. Import the Database (XAMPP / MySQL)
1. Start **Apache** and **MySQL** in XAMPP.
2. Open `http://localhost/phpmyadmin`.
3. Click **Import** and choose `database/pharmacy_schema.sql`.
4. If your MySQL username or password is not `root` with an empty password, update `USER` and `PASSWORD` in `src/pharmacy/db/Database.java`.

### 2. Run the Application
- **In VS Code:** Open the `PharmaCare` folder in VS Code (with the *Extension Pack for Java* installed). `.vscode/settings.json` already links `src/` and `lib/mysql-connector-j-26.10.0.jar`. Open `src/pharmacy/Main.java` and click **Run**.
- **From Terminal (Windows):** Run `.\run.bat` inside the `PharmaCare` folder.

## Test Accounts

| Role | Username | Password | Allowed Modules |
| --- | --- | --- | --- |
| ADMIN | `admin` | `admin123` | All 6 modules + Activity Log |
| PHARMACIST | `nimali` | `pharma123` | Medicines, Prescriptions, Suppliers |
| CASHIER | `kasun` | `cashier123` | Billing & Sales, Medicines (view only) |

## Generated Files
- `logs/activity_log.txt` — records logins, edits, sales, and blocked access attempts.
- `exports/` — saved text receipts and exported summary reports.
