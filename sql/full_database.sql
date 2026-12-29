DROP DATABASE IF EXISTS auto_spare_parts;
CREATE DATABASE auto_spare_parts;
USE auto_spare_parts;

CREATE TABLE Branch (
    Branch_ID       INT AUTO_INCREMENT,
    Branch_Name     VARCHAR(50)  NOT NULL,
    Branch_Location VARCHAR(100) NOT NULL,
    Phone           VARCHAR(20),
    Manager_ID      INT,
    PRIMARY KEY (Branch_ID),
    UNIQUE (Branch_Name),
    UNIQUE (Manager_ID)
);

CREATE TABLE Employee (
    Employee_ID   INT AUTO_INCREMENT,
    Branch_ID     INT,
    Employee_Name VARCHAR(60) NOT NULL,
    Phone         VARCHAR(20),
    Role          VARCHAR(10) NOT NULL DEFAULT 'Employee',
    Username      VARCHAR(30) NOT NULL,
    Password      VARCHAR(64) NOT NULL,
    PRIMARY KEY (Employee_ID),
    UNIQUE (Username),
    FOREIGN KEY (Branch_ID) REFERENCES Branch (Branch_ID),
    CHECK (Role IN ('Owner', 'Manager', 'Employee')),
    CHECK (Role = 'Owner' OR Branch_ID IS NOT NULL)
);

ALTER TABLE Branch ADD CONSTRAINT branch_manager_fk
    FOREIGN KEY (Manager_ID) REFERENCES Employee (Employee_ID);

CREATE TABLE Spare_Part (
    Part_ID          INT AUTO_INCREMENT,
    Part_Number      VARCHAR(40)   NOT NULL,
    Part_Name        VARCHAR(80)   NOT NULL,
    Manufacturer     VARCHAR(50)   NOT NULL,
    Purchase_Price   NUMERIC(10,2) NOT NULL,
    Selling_Price    NUMERIC(10,2) NOT NULL,
    Part_Type        VARCHAR(10)   NOT NULL,
    Minimum_Quantity INT           NOT NULL DEFAULT 0,
    PRIMARY KEY (Part_ID),
    UNIQUE (Part_Number, Manufacturer),
    CHECK (Purchase_Price >= 0),
    CHECK (Selling_Price >= 0),
    CHECK (Part_Type IN ('Original', 'Commercial')),
    CHECK (Minimum_Quantity >= 0)
);

CREATE TABLE Car_Model (
    Model_ID           INT AUTO_INCREMENT,
    Make               VARCHAR(30)  NOT NULL,
    Model_Name         VARCHAR(40)  NOT NULL,
    Manufacturing_Year NUMERIC(4,0) NOT NULL,
    PRIMARY KEY (Model_ID),
    UNIQUE (Make, Model_Name, Manufacturing_Year),
    CHECK (Manufacturing_Year > 1950)
);

CREATE TABLE Part_Compatibility (
    Part_ID  INT,
    Model_ID INT,
    PRIMARY KEY (Part_ID, Model_ID),
    FOREIGN KEY (Part_ID)  REFERENCES Spare_Part (Part_ID) ON DELETE CASCADE,
    FOREIGN KEY (Model_ID) REFERENCES Car_Model (Model_ID) ON DELETE CASCADE
);

CREATE TABLE Supplier (
    Supplier_ID   INT AUTO_INCREMENT,
    Supplier_Name VARCHAR(60) NOT NULL,
    Address       VARCHAR(100),
    Email         VARCHAR(80),
    PRIMARY KEY (Supplier_ID)
);

CREATE TABLE Supplier_Phone (
    Supplier_ID INT,
    Phone       VARCHAR(20),
    PRIMARY KEY (Supplier_ID, Phone),
    FOREIGN KEY (Supplier_ID) REFERENCES Supplier (Supplier_ID) ON DELETE CASCADE
);

CREATE TABLE Customer (
    Customer_ID    INT AUTO_INCREMENT,
    Customer_Name  VARCHAR(60) NOT NULL,
    Customer_Level VARCHAR(12) NOT NULL DEFAULT 'Regular',
    PRIMARY KEY (Customer_ID),
    CHECK (Customer_Level IN ('First-Class', 'Regular'))
);

CREATE TABLE Customer_Phone (
    Customer_ID INT,
    Phone       VARCHAR(20),
    PRIMARY KEY (Customer_ID, Phone),
    FOREIGN KEY (Customer_ID) REFERENCES Customer (Customer_ID) ON DELETE CASCADE
);

CREATE TABLE Purchase (
    Purchase_ID   INT AUTO_INCREMENT,
    Supplier_ID   INT  NOT NULL,
    Branch_ID     INT  NOT NULL,
    Purchase_Date DATE NOT NULL,
    PRIMARY KEY (Purchase_ID),
    FOREIGN KEY (Supplier_ID) REFERENCES Supplier (Supplier_ID),
    FOREIGN KEY (Branch_ID)   REFERENCES Branch (Branch_ID)
);

CREATE TABLE Purchase_Details (
    Purchase_ID INT,
    Part_ID     INT,
    Quantity    INT           NOT NULL,
    Unit_Price  NUMERIC(10,2) NOT NULL,
    PRIMARY KEY (Purchase_ID, Part_ID),
    FOREIGN KEY (Purchase_ID) REFERENCES Purchase (Purchase_ID) ON DELETE CASCADE,
    FOREIGN KEY (Part_ID)     REFERENCES Spare_Part (Part_ID),
    CHECK (Quantity > 0),
    CHECK (Unit_Price >= 0)
);

CREATE TABLE Sale (
    Sale_ID      INT AUTO_INCREMENT,
    Branch_ID    INT          NOT NULL,
    Customer_ID  INT          NOT NULL,
    Employee_ID  INT          NOT NULL,
    Sale_Date    DATE         NOT NULL,
    Payment_Type VARCHAR(6)   NOT NULL,
    Discount     NUMERIC(5,2) NOT NULL DEFAULT 0,
    PRIMARY KEY (Sale_ID),
    FOREIGN KEY (Branch_ID)   REFERENCES Branch (Branch_ID),
    FOREIGN KEY (Customer_ID) REFERENCES Customer (Customer_ID),
    FOREIGN KEY (Employee_ID) REFERENCES Employee (Employee_ID),
    CHECK (Payment_Type IN ('Cash', 'Credit')),
    CHECK (Discount BETWEEN 0 AND 100)
);

CREATE TABLE Sale_Details (
    Sale_ID    INT,
    Part_ID    INT,
    Quantity   INT           NOT NULL,
    Unit_Price NUMERIC(10,2) NOT NULL,
    PRIMARY KEY (Sale_ID, Part_ID),
    FOREIGN KEY (Sale_ID) REFERENCES Sale (Sale_ID) ON DELETE CASCADE,
    FOREIGN KEY (Part_ID) REFERENCES Spare_Part (Part_ID),
    CHECK (Quantity > 0),
    CHECK (Unit_Price >= 0)
);

CREATE TABLE Sale_Return (
    Sale_ID         INT,
    Return_No       INT,
    Part_ID         INT  NOT NULL,
    Return_Quantity INT  NOT NULL,
    Return_Date     DATE NOT NULL,
    PRIMARY KEY (Sale_ID, Return_No),
    FOREIGN KEY (Sale_ID, Part_ID) REFERENCES Sale_Details (Sale_ID, Part_ID),
    CHECK (Return_Quantity > 0)
);

CREATE TABLE Payment (
    Payment_ID   INT AUTO_INCREMENT,
    Customer_ID  INT           NOT NULL,
    Payment_Date DATE          NOT NULL,
    Amount       NUMERIC(10,2) NOT NULL,
    PRIMARY KEY (Payment_ID),
    FOREIGN KEY (Customer_ID) REFERENCES Customer (Customer_ID),
    CHECK (Amount > 0)
);

CREATE TABLE Inventory (
    Inventory_ID  INT AUTO_INCREMENT,
    Part_ID       INT         NOT NULL,
    Branch_ID     INT         NOT NULL,
    Location_Type VARCHAR(10) NOT NULL,
    Quantity      INT         NOT NULL DEFAULT 0,
    PRIMARY KEY (Inventory_ID),
    UNIQUE (Part_ID, Branch_ID, Location_Type),
    FOREIGN KEY (Part_ID)   REFERENCES Spare_Part (Part_ID),
    FOREIGN KEY (Branch_ID) REFERENCES Branch (Branch_ID),
    CHECK (Location_Type IN ('Warehouse', 'Shop')),
    CHECK (Quantity >= 0)
);

CREATE TABLE Stock_Transfer (
    Transfer_ID   INT AUTO_INCREMENT,
    Part_ID       INT         NOT NULL,
    Branch_ID     INT         NOT NULL,
    From_Location VARCHAR(10) NOT NULL,
    Quantity      INT         NOT NULL,
    Transfer_Date DATE        NOT NULL,
    PRIMARY KEY (Transfer_ID),
    FOREIGN KEY (Part_ID)   REFERENCES Spare_Part (Part_ID),
    FOREIGN KEY (Branch_ID) REFERENCES Branch (Branch_ID),
    CHECK (From_Location IN ('Warehouse', 'Shop')),
    CHECK (Quantity > 0)
);

INSERT INTO Branch (Branch_ID, Branch_Name, Branch_Location, Phone) VALUES
(1, 'Bethlehem Branch', 'Bethlehem', '02-555-0001'),
(2, 'Jerusalem Branch', 'Jerusalem', '02-555-0002');

INSERT INTO Employee (Employee_ID, Branch_ID, Employee_Name, Phone, Role, Username, Password) VALUES
(1, NULL, 'Aboud', '059-555-0201', 'Owner', 'owner', SHA2('owner123', 256)),
(2, 1, 'Issa Hanna', '059-555-0202', 'Manager', 'issa', SHA2('issa123', 256)),
(3, 1, 'Yousef Nasser', '059-555-0203', 'Employee', 'yousef', SHA2('yousef123', 256)),
(4, 1, 'Rana Saleh', '059-555-0204', 'Employee', 'rana', SHA2('rana123', 256)),
(5, 2, 'Omar Barakat', '059-555-0205', 'Manager', 'omar', SHA2('omar123', 256)),
(6, 2, 'Sami Jaber', '059-555-0206', 'Employee', 'sami', SHA2('sami123', 256)),
(7, 2, 'Dina Rishmawi', '059-555-0207', 'Employee', 'dina', SHA2('dina123', 256));

UPDATE Branch SET Manager_ID = 2 WHERE Branch_ID = 1;
UPDATE Branch SET Manager_ID = 5 WHERE Branch_ID = 2;

INSERT INTO Spare_Part (Part_ID, Part_Number, Part_Name, Manufacturer, Purchase_Price, Selling_Price, Part_Type, Minimum_Quantity) VALUES
(1, 'OF-1042', 'Oil Filter', 'Bosch', 18, 30, 'Original', 5),
(2, 'OF-2210', 'Oil Filter', 'Mann', 14, 24, 'Commercial', 5),
(3, 'AF-3305', 'Air Filter', 'Bosch', 28, 45, 'Commercial', 5),
(4, 'BP-5101', 'Front Brake Pads', 'Brembo', 120, 185, 'Original', 3),
(5, 'BP-5150', 'Front Brake Pads', 'TRW', 75, 120, 'Commercial', 3),
(6, 'SP-6001', 'Spark Plug', 'NGK', 16, 28, 'Original', 8),
(7, 'BT-7060', 'Car Battery 60Ah', 'Varta', 270, 380, 'Original', 2),
(8, 'HL-9001', 'Headlight Bulb', 'Osram', 15, 28, 'Original', 5),
(9, 'WB-9105', 'Wiper Blade', 'Bosch', 22, 40, 'Commercial', 4),
(10, 'RD-8301', 'Radiator', 'Valeo', 340, 495, 'Commercial', 1);

INSERT INTO Car_Model (Model_ID, Make, Model_Name, Manufacturing_Year) VALUES
(1, 'Toyota', 'Corolla', 2015),
(2, 'Hyundai', 'Accent', 2016),
(3, 'Skoda', 'Octavia', 2017),
(4, 'Kia', 'Picanto', 2018),
(5, 'Volkswagen', 'Golf', 2015);

INSERT INTO Part_Compatibility (Part_ID, Model_ID) VALUES
(1, 1),
(1, 2),
(2, 3),
(2, 5),
(3, 1),
(3, 3),
(4, 1),
(4, 5),
(5, 2),
(5, 3),
(5, 4),
(6, 1),
(6, 2),
(6, 4),
(7, 1),
(7, 2),
(8, 3),
(8, 4),
(8, 5),
(9, 1),
(9, 2),
(9, 4),
(10, 2);

INSERT INTO Supplier (Supplier_ID, Supplier_Name, Address, Email) VALUES
(1, 'Al-Quds Auto Trading', 'Ramallah', 'sales@alquds-auto.example'),
(2, 'Hadar Brake Systems', 'Tel Aviv', 'orders@hadar-brakes.example'),
(3, 'Hebron Electric Parts', 'Hebron', 'info@hebron-electric.example');

INSERT INTO Supplier_Phone (Supplier_ID, Phone) VALUES
(1, '02-555-0101'),
(1, '059-555-0101'),
(2, '03-555-0102'),
(3, '02-555-0103');

INSERT INTO Customer (Customer_ID, Customer_Name, Customer_Level) VALUES
(1, 'Bethlehem Garage', 'First-Class'),
(2, 'Star Taxi Office', 'First-Class'),
(3, 'Ahmad Salem', 'Regular'),
(4, 'Lina Haddad', 'Regular'),
(5, 'Khaled Mansour', 'Regular'),
(6, 'George Khoury', 'Regular');

INSERT INTO Customer_Phone (Customer_ID, Phone) VALUES
(1, '059-555-0301'),
(2, '059-555-0302'),
(3, '059-555-0303'),
(4, '059-555-0304'),
(5, '059-555-0305'),
(6, '059-555-0306'),
(1, '02-555-0301');

INSERT INTO Purchase (Purchase_ID, Supplier_ID, Branch_ID, Purchase_Date) VALUES
(1, 1, 1, '2026-10-03'),
(2, 1, 2, '2026-10-04'),
(3, 2, 1, '2026-10-05'),
(4, 2, 2, '2026-10-06'),
(5, 3, 1, '2026-10-10'),
(6, 3, 2, '2026-10-12'),
(7, 3, 1, '2026-11-16'),
(8, 1, 2, '2026-12-02');

INSERT INTO Purchase_Details (Purchase_ID, Part_ID, Quantity, Unit_Price) VALUES
(1, 1, 12, 18),
(1, 2, 10, 14),
(1, 6, 24, 16),
(2, 1, 10, 18),
(2, 3, 8, 28),
(2, 6, 16, 16),
(3, 4, 6, 115),
(3, 5, 8, 75),
(4, 4, 4, 115),
(4, 5, 6, 75),
(5, 7, 4, 270),
(5, 8, 10, 15),
(5, 9, 8, 22),
(5, 10, 2, 340),
(6, 7, 3, 270),
(6, 9, 6, 22),
(7, 1, 6, 18),
(7, 3, 5, 28),
(8, 2, 6, 14),
(8, 8, 8, 15);

INSERT INTO Sale (Sale_ID, Branch_ID, Customer_ID, Employee_ID, Sale_Date, Payment_Type, Discount) VALUES
(1, 1, 1, 3, '2026-10-08', 'Credit', 10),
(2, 2, 2, 6, '2026-10-10', 'Cash', 8),
(3, 1, 3, 4, '2026-10-14', 'Cash', 0),
(4, 1, 1, 3, '2026-10-20', 'Credit', 10),
(5, 2, 4, 7, '2026-10-22', 'Cash', 0),
(6, 2, 2, 6, '2026-10-28', 'Credit', 10),
(7, 1, 5, 4, '2026-11-04', 'Cash', 5),
(8, 2, 2, 6, '2026-11-09', 'Cash', 8),
(9, 1, 6, 3, '2026-11-12', 'Credit', 0),
(10, 1, 1, 2, '2026-11-19', 'Cash', 12),
(11, 2, 3, 7, '2026-11-24', 'Cash', 0),
(12, 1, 5, 4, '2026-12-02', 'Cash', 0),
(13, 2, 2, 6, '2026-12-07', 'Credit', 10),
(14, 1, 1, 3, '2026-12-10', 'Credit', 10),
(15, 2, 4, 5, '2026-12-15', 'Cash', 0),
(16, 1, 3, 4, '2026-12-20', 'Cash', 0);

INSERT INTO Sale_Details (Sale_ID, Part_ID, Quantity, Unit_Price) VALUES
(1, 1, 2, 30),
(1, 6, 4, 28),
(2, 1, 3, 30),
(3, 9, 2, 40),
(4, 4, 2, 175),
(4, 8, 2, 28),
(5, 3, 1, 45),
(5, 6, 4, 28),
(6, 5, 1, 120),
(6, 7, 1, 380),
(7, 1, 1, 30),
(7, 5, 1, 120),
(8, 3, 3, 45),
(8, 9, 1, 40),
(9, 7, 1, 380),
(10, 1, 3, 30),
(10, 2, 2, 24),
(10, 3, 1, 45),
(11, 1, 1, 30),
(11, 6, 4, 28),
(12, 6, 4, 28),
(12, 8, 1, 28),
(13, 7, 2, 380),
(13, 9, 2, 40),
(14, 2, 1, 24),
(14, 5, 2, 120),
(15, 8, 3, 28),
(16, 6, 4, 28),
(16, 9, 2, 40);

INSERT INTO Sale_Return (Sale_ID, Return_No, Part_ID, Return_Quantity, Return_Date) VALUES
(4, 1, 8, 1, '2026-10-25'),
(8, 1, 3, 1, '2026-11-12'),
(14, 1, 5, 1, '2026-12-14');

INSERT INTO Payment (Payment_ID, Customer_ID, Payment_Date, Amount) VALUES
(1, 1, '2026-10-26', 300),
(2, 2, '2026-11-03', 250),
(3, 6, '2026-11-28', 200),
(4, 1, '2026-12-16', 150);

INSERT INTO Stock_Transfer (Part_ID, Branch_ID, From_Location, Quantity, Transfer_Date) VALUES
(1, 1, 'Warehouse', 8, '2026-10-06'),
(2, 1, 'Warehouse', 6, '2026-10-06'),
(6, 1, 'Warehouse', 12, '2026-10-06'),
(1, 2, 'Warehouse', 6, '2026-10-07'),
(3, 2, 'Warehouse', 5, '2026-10-07'),
(6, 2, 'Warehouse', 10, '2026-10-07'),
(4, 1, 'Warehouse', 4, '2026-10-07'),
(5, 1, 'Warehouse', 5, '2026-10-07'),
(4, 2, 'Warehouse', 2, '2026-10-08'),
(5, 2, 'Warehouse', 4, '2026-10-08'),
(7, 1, 'Warehouse', 2, '2026-10-11'),
(8, 1, 'Warehouse', 6, '2026-10-11'),
(9, 1, 'Warehouse', 5, '2026-10-11'),
(7, 2, 'Warehouse', 3, '2026-10-13'),
(9, 2, 'Warehouse', 4, '2026-10-13'),
(3, 1, 'Warehouse', 4, '2026-11-18'),
(5, 1, 'Shop', 1, '2026-11-25'),
(8, 2, 'Warehouse', 5, '2026-12-03');

INSERT INTO Inventory (Part_ID, Branch_ID, Location_Type, Quantity) VALUES
(1, 1, 'Warehouse', 10),
(1, 1, 'Shop', 2),
(1, 2, 'Warehouse', 4),
(1, 2, 'Shop', 2),
(2, 1, 'Warehouse', 4),
(2, 1, 'Shop', 3),
(2, 2, 'Warehouse', 6),
(2, 2, 'Shop', 0),
(3, 1, 'Warehouse', 1),
(3, 1, 'Shop', 3),
(3, 2, 'Warehouse', 3),
(3, 2, 'Shop', 2),
(4, 1, 'Warehouse', 2),
(4, 1, 'Shop', 2),
(4, 2, 'Warehouse', 2),
(4, 2, 'Shop', 2),
(5, 1, 'Warehouse', 4),
(5, 1, 'Shop', 2),
(5, 2, 'Warehouse', 2),
(5, 2, 'Shop', 3),
(6, 1, 'Warehouse', 12),
(6, 1, 'Shop', 0),
(6, 2, 'Warehouse', 6),
(6, 2, 'Shop', 2),
(7, 1, 'Warehouse', 2),
(7, 1, 'Shop', 1),
(7, 2, 'Warehouse', 0),
(7, 2, 'Shop', 0),
(8, 1, 'Warehouse', 4),
(8, 1, 'Shop', 4),
(8, 2, 'Warehouse', 3),
(8, 2, 'Shop', 2),
(9, 1, 'Warehouse', 3),
(9, 1, 'Shop', 1),
(9, 2, 'Warehouse', 2),
(9, 2, 'Shop', 1),
(10, 1, 'Warehouse', 2),
(10, 1, 'Shop', 0),
(10, 2, 'Warehouse', 0),
(10, 2, 'Shop', 0);

SELECT COUNT(*) AS Sales_Count FROM Sale;
