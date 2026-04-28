# 📚 Library Management System

A comprehensive Library Management System built with **JavaFX**, **MySQL**, and **Maven**.  
Features role-based access, book borrowing with cart, fine calculation, JasperReports, and modern UI.

## ✨ Features

- 🔐 **User Authentication** (Login/Register with password hashing)
- 👥 **Role-based Dashboards** (Admin vs. Member)
- 📖 **Book Management** (CRUD, search, categories)
- 🛒 **Shopping Cart** for members to borrow multiple books
- 📊 **Reports** (JasperReports: book inventory, borrowing history, overdue books, user activity)
- ⚙️ **Fine Calculation** for overdue returns
- 📋 **Audit Logs** for all system actions
- 🖼️ **Modern UI** with CSS, animations, and background images

## 🛠️ Tech Stack

- **Java 19** (or 17+)
- **JavaFX 20** (Maven dependency)
- **MySQL 8.0** (JDBC)
- **Maven** (build tool)
- **JasperReports** (report generation)
- **jBCrypt** (password hashing)
- **Log4j2** (logging)

## 🚀 How to Run

1. **Clone the repository**
   ```bash
   git clone https://github.com/LeeMiles-ux/LibraryManagementSystem.git
2.Import as Maven project in IntelliJ or Eclipse

3.Setup MySQL

4.Create database library_db

5.Run the SQL script in database/schema.sql (provided in repo)

6.Update database credentials in DatabaseConnection.java

7.Run the application

bash: mvn clean javafx:run
mvn clean javafx:run
Login credentials (temporary bypass: admin / admin123)
