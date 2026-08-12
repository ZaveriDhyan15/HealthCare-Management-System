Healthcare Management System (HCMS)
A console-based Healthcare Management System developed with Java, JDBC, Data Structures, and MySQL. The project supports patient registration, disease-based doctor assignment, appointment management, emergency handling, billing, and administrative reports.
> This is an academic/demo project. It is not intended for real medical use.
Features
Admin Panel
Admin login using MySQL data
Generate bills using a stored procedure and trigger
Add doctors with validated details
Update existing bills
View doctors sorted by:
Field/specialization from A to Z
Experience from highest to lowest within a field
Doctor name from A to Z when both values are equal
Complete active appointments
View emergency case logs
View revenue reports using `COUNT`, `SUM`, `AVG`, and `GROUP BY`
Patient Panel
Register as a patient
Select one of six diseases or enter an Other Disease
Book an appointment
Validate that the appointment disease matches the registered disease
Automatically assign a doctor by specialization
Update patient information
Cancel active appointments
Reschedule active appointments
Print treatment summaries
Register an emergency case
Display a simulated appointment email notification
Validations
Names accept letters and spaces only
Empty and spaces-only names are rejected
Age must be between 1 and 100
Gender must be Male, Female, or Other
Phone number must:
Contain exactly 10 digits
Start with `98`
Not contain all zeros
Not repeat the same digit ten times
Email must:
Be lowercase
Contain exactly one `@`
Contain exactly one dot
Contain no spaces
Have text before `@`
Have a valid domain
End with `.com`
Blood group must be valid
`Dead` is rejected as a disease
Appointment and reschedule dates must:
Be valid calendar dates
Use the year 2026
Not be backdated
Appointment time uses 24-hour `hh:mm` format
All application validation uses basic Java loops and `if/else`; no regular-expression validation library is used.
Data Structures
Data Structure	Use
`ArrayList<Patient>`	Stores loaded patients
`ArrayList<Doctor>`	Stores loaded doctors
`ArrayList<Appointment>`	Stores loaded appointments
`HashMap<Integer, Patient>`	Finds patients by ID
`HashMap<Integer, Doctor>`	Finds doctors by ID
`HashMap<String, String>`	Maps diseases to specializations
Arrays	Stores fixed diseases, blood groups, and specializations
`Comparator<Doctor>`	Sorts doctors by field and experience
`Comparable<Appointment>`	Supports appointment severity ordering
DBMS Concepts
MySQL tables
Primary keys and auto-increment IDs
JDBC connectivity
`PreparedStatement`
`CallableStatement`
Joins
Aggregate functions
Stored procedure: `sp_generate_bill`
Trigger: `trg_billing_total`
The current academic schema intentionally does not create foreign-key constraints in the `appointment` and `billing` tables.
Project Structure
```text
healthcare-management-system/
├── src/
│   ├── HealthCareManagement.java
│   ├── Patient.java
│   ├── Doctor.java
│   ├── Appointment.java
│   ├── Billing.java
│   └── DBConnection.java
├── database/
│   └── healthcare_db.sql
├── docs/
│   ├── GITHUB_LINKEDIN_GUIDE.md
│   ├── LINKEDIN_POST_TEMPLATE.md
│   └── VALIDATION_REPORT.md
├── lib/
│   └── README.md
├── screenshots/
│   └── README.md
├── .gitignore
├── LICENSE
├── PROJECT_CHECKLIST.md
├── run_windows.bat
├── run_linux.sh
└── README.md
```
Requirements
JDK 8 or later
XAMPP with MySQL/MariaDB
phpMyAdmin
MySQL Connector/J
Git, if publishing through the command line
Database Setup
Open XAMPP.
Start MySQL. Apache is also needed if you use phpMyAdmin.
Open `http://localhost/phpmyadmin`.
Select Import.
Choose `database/healthcare_db.sql`.
Select Go.
Confirm that the `healthcare_db` database was created.
The SQL script recreates the database, so importing it deletes any existing `healthcare_db` data.
MySQL Connector Setup
Download MySQL Connector/J from the official MySQL website.
Copy the connector JAR into the local `lib` directory.
Rename it to:
```text
mysql-connector-j.jar
```
The JAR is ignored by Git and is not included in this repository.
Run on Windows
Double-click:
```text
run_windows.bat
```
Or use Command Prompt from the repository root:
```bat
mkdir out
javac -cp "lib\mysql-connector-j.jar" -d out src\*.java
java -cp "out;lib\mysql-connector-j.jar" HealthCareManagement
```
Run on Linux or macOS
```bash
chmod +x run_linux.sh
./run_linux.sh
```
Or run manually:
```bash
mkdir -p out
javac -cp "lib/mysql-connector-j.jar" -d out src/*.java
java -cp "out:lib/mysql-connector-j.jar" HealthCareManagement
```
Local Database Configuration
The included demo connection uses:
```text
Host: localhost
Port: 3306
Database: healthcare_db
Username: root
Password: empty
```
Do not commit real production credentials. The included configuration is for local XAMPP demonstration only.
Demo Admin Login
```text
Username: admin
Password: admin123
```
These are demonstration credentials from the SQL sample data.
Screenshots to Add
Before sharing the repository, add screenshots for:
Main login menu
Patient registration and disease menu
Appointment confirmation email
Doctor list sorted by field
Bill receipt
Revenue report
Instructions are available in `screenshots/README.md`.
Author
YOUR NAME  
GitHub: ZaveriDhyan15
LinkedIn: https://www.linkedin.com/in/dhyan-zaveri-a45792376?utm_source=share_via&utm_content=profile&utm_medium=member_android
Replace the placeholders above before publishing.
