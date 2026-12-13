# Vehicle Parking Management System

A Java-based vehicle parking management application integrated with Oracle Database and a web interface. The system manages vehicle registration, parking slot allocation, vehicle entry and exit, and parking fee calculation.

## Features

- Vehicle registration and management
- Automatic parking slot allocation
- Parking slot availability tracking
- Vehicle entry and exit management
- Parking duration calculation
- Parking fee calculation
- Oracle Database connectivity
- Web-based user interface

## Technologies Used

- Java 17+
- Oracle Database
- JDBC
- HTML5
- CSS3
- Oracle JDBC Driver
- Visual Studio Code

## Project Structure

```text
VehicleParkingManagement/
├── database/
│   └── parking.sql
├── lib/
│   └── ojdbc17.jar
├── src/
│   ├── DBConnection.java
│   ├── Main.java
│   ├── ParkingService.java
│   ├── ParkingManager.java
│   ├── VehicleManager.java
│   ├── Vehicle.java
│   ├── FeeCalculator.java
│   ├── TestConnection.java
│   ├── TestParking.java
│   ├── TestExit.java
│   └── TestVehicle.java
├── web/
│   ├── index.html
│   └── css/
│       └── style.css
├── .gitignore
└── README.md
```

## Database Setup

1. Start Oracle Database.
2. Create the required database user.
3. Connect to Oracle Database.
4. Execute `database/parking.sql` to create the tables and sample parking slots.

## Configuration

Set these environment variables before running the application:

- `ORACLE_DB_USER` – Oracle database username.
- `ORACLE_DB_PASSWORD` – Oracle database password.

Never store database credentials directly in source code or commit them to GitHub.

## How to Run

Open PowerShell in the project directory.

### 1. Compile the Java files

```powershell
javac -cp "lib\ojdbc17.jar" -d out src\*.java
```

### 2. Start the application

```powershell
java -cp "out;lib\ojdbc17.jar" Main
```

### 3. Open the website

Visit:

http://localhost:8080

## Author

Vishnumolakala Sravani