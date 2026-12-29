USE auto_spare_parts;

SELECT p.Part_Number, p.Part_Name, p.Selling_Price, SUM(i.Quantity) AS Total_Quantity
FROM Spare_Part p JOIN Inventory i ON p.Part_ID = i.Part_ID
WHERE i.Branch_ID = 1
GROUP BY p.Part_ID, p.Part_Number, p.Part_Name, p.Selling_Price
HAVING SUM(i.Quantity) > 0;

SELECT p.Part_Number, p.Part_Name
FROM Spare_Part p JOIN Inventory i ON p.Part_ID = i.Part_ID
WHERE i.Branch_ID = 2
GROUP BY p.Part_ID, p.Part_Number, p.Part_Name
HAVING SUM(i.Quantity) = 0;


SELECT p.Part_Number, p.Part_Name, SUM(i.Quantity) AS Total_Quantity, p.Minimum_Quantity
FROM Spare_Part p JOIN Inventory i ON p.Part_ID = i.Part_ID
WHERE i.Branch_ID = 2
GROUP BY p.Part_ID, p.Part_Number, p.Part_Name, p.Minimum_Quantity
HAVING SUM(i.Quantity) < p.Minimum_Quantity;

SELECT p.Part_Number, p.Part_Name, p.Manufacturer, p.Selling_Price
FROM Spare_Part p
JOIN Part_Compatibility c ON p.Part_ID = c.Part_ID
JOIN Car_Model m ON c.Model_ID = m.Model_ID
WHERE m.Make = 'Toyota' AND m.Model_Name = 'Corolla' AND m.Manufacturing_Year = 2015;

SELECT Part_Number, Part_Name, Selling_Price
FROM Spare_Part
WHERE Part_Type = 'Original' AND Manufacturer = 'Bosch';

SELECT Part_Number, Part_Name, Selling_Price
FROM Spare_Part
WHERE Part_Type = 'Commercial' AND Manufacturer = 'Bosch'
ORDER BY Selling_Price;

SELECT b.Branch_Name, i.Location_Type, i.Quantity
FROM Inventory i
JOIN Branch b ON i.Branch_ID = b.Branch_ID
JOIN Spare_Part p ON i.Part_ID = p.Part_ID
WHERE p.Part_Number = 'OF-1042'
ORDER BY b.Branch_Name, i.Location_Type;

SELECT p.Part_Number, p.Part_Name, u.Purchase_Date, d.Quantity, d.Unit_Price
FROM Purchase u
JOIN Purchase_Details d ON u.Purchase_ID = d.Purchase_ID
JOIN Spare_Part p ON d.Part_ID = p.Part_ID
WHERE u.Supplier_ID = 1
ORDER BY u.Purchase_Date, p.Part_Name;

SELECT DISTINCT s.Supplier_ID, s.Supplier_Name
FROM Supplier s
JOIN Purchase u ON s.Supplier_ID = u.Supplier_ID
JOIN Purchase_Details d ON u.Purchase_ID = d.Purchase_ID
JOIN Spare_Part p ON d.Part_ID = p.Part_ID
WHERE p.Part_Number = 'OF-1042';

SELECT u.Purchase_ID, u.Purchase_Date, s.Supplier_Name, SUM(d.Quantity * d.Unit_Price) AS Total_Amount
FROM Purchase u
JOIN Supplier s ON u.Supplier_ID = s.Supplier_ID
JOIN Purchase_Details d ON u.Purchase_ID = d.Purchase_ID
WHERE u.Branch_ID = 1 AND u.Purchase_Date BETWEEN '2026-10-01' AND '2026-12-31'
GROUP BY u.Purchase_ID, u.Purchase_Date, s.Supplier_Name
ORDER BY u.Purchase_Date;

SELECT b.Branch_Name, SUM(d.Quantity * d.Unit_Price) AS Total_Purchases
FROM Branch b
JOIN Purchase u ON b.Branch_ID = u.Branch_ID
JOIN Purchase_Details d ON u.Purchase_ID = d.Purchase_ID
WHERE u.Purchase_Date BETWEEN '2026-10-01' AND '2026-10-31'
GROUP BY b.Branch_ID, b.Branch_Name;

SELECT p.Part_Number, p.Part_Name, COUNT(*) AS Times_Purchased, SUM(d.Quantity) AS Total_Quantity
FROM Purchase u
JOIN Purchase_Details d ON u.Purchase_ID = d.Purchase_ID
JOIN Spare_Part p ON d.Part_ID = p.Part_ID
WHERE u.Purchase_Date BETWEEN '2026-10-01' AND '2026-12-31'
GROUP BY p.Part_ID, p.Part_Number, p.Part_Name
ORDER BY Times_Purchased DESC, Total_Quantity DESC;

SELECT s.Sale_ID, s.Sale_Date, c.Customer_Name, e.Employee_Name, s.Payment_Type, s.Discount,
       ROUND(SUM(d.Quantity * d.Unit_Price) * (1 - s.Discount / 100), 2) AS Total_Amount
FROM Sale s
JOIN Customer c ON s.Customer_ID = c.Customer_ID
JOIN Employee e ON s.Employee_ID = e.Employee_ID
JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID
WHERE s.Branch_ID = 1 AND s.Sale_Date BETWEEN '2026-10-01' AND '2026-12-31'
GROUP BY s.Sale_ID, s.Sale_Date, c.Customer_Name, e.Employee_Name, s.Payment_Type, s.Discount
ORDER BY s.Sale_Date;

SELECT b.Branch_Name, ROUND(SUM(d.Quantity * d.Unit_Price * (1 - s.Discount / 100)), 2) AS Total_Sales
FROM Branch b
JOIN Sale s ON b.Branch_ID = s.Branch_ID
JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID
WHERE s.Sale_Date BETWEEN '2026-12-01' AND '2026-12-31'
GROUP BY b.Branch_ID, b.Branch_Name;


SELECT p.Part_Number, p.Part_Name, SUM(d.Quantity) AS Total_Sold
FROM Sale s
JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID
JOIN Spare_Part p ON d.Part_ID = p.Part_ID
WHERE s.Sale_Date BETWEEN '2026-10-01' AND '2026-12-31'
GROUP BY p.Part_ID, p.Part_Number, p.Part_Name
ORDER BY Total_Sold DESC
LIMIT 5;


SELECT p.Part_Number, p.Part_Name, SUM(d.Quantity) AS Total_Sold
FROM Sale s
JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID
JOIN Spare_Part p ON d.Part_ID = p.Part_ID
WHERE s.Branch_ID = 1 AND s.Sale_Date BETWEEN '2026-10-01' AND '2026-12-31'
GROUP BY p.Part_ID, p.Part_Number, p.Part_Name
ORDER BY p.Part_Name;


SELECT s.Sale_ID, s.Sale_Date,
       ROUND(SUM(d.Quantity * d.Unit_Price) * (1 - s.Discount / 100), 2) AS Total_Amount
FROM Sale s JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID
WHERE s.Customer_ID = 1
GROUP BY s.Sale_ID, s.Sale_Date, s.Discount
ORDER BY s.Sale_Date;


SELECT s.Sale_ID, s.Sale_Date, c.Customer_Name,
       ROUND(SUM(d.Quantity * d.Unit_Price) * (1 - s.Discount / 100), 2) AS Total_Amount
FROM Sale s
JOIN Customer c ON s.Customer_ID = c.Customer_ID
JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID
WHERE s.Payment_Type = 'Credit' AND s.Sale_Date BETWEEN '2026-10-01' AND '2026-12-31'
GROUP BY s.Sale_ID, s.Sale_Date, c.Customer_Name, s.Discount
ORDER BY s.Sale_Date;


SELECT r.Sale_ID, r.Return_No, p.Part_Number, p.Part_Name, r.Return_Quantity, r.Return_Date
FROM Sale_Return r JOIN Spare_Part p ON r.Part_ID = p.Part_ID
WHERE r.Return_Date BETWEEN '2026-10-01' AND '2026-12-31'
ORDER BY r.Return_Date;

 
SELECT t.Transfer_Date, p.Part_Number, p.Part_Name, t.Quantity
FROM Stock_Transfer t JOIN Spare_Part p ON t.Part_ID = p.Part_ID
WHERE t.Branch_ID = 1 AND t.From_Location = 'Warehouse'
  AND t.Transfer_Date BETWEEN '2026-10-01' AND '2026-12-31'
ORDER BY t.Transfer_Date;


SELECT b.Branch_Name, SUM(i.Quantity) AS Warehouse_Quantity
FROM Branch b JOIN Inventory i ON b.Branch_ID = i.Branch_ID
WHERE i.Location_Type = 'Warehouse'
GROUP BY b.Branch_ID, b.Branch_Name;

SELECT Employee_Name, Role
FROM Employee
WHERE Branch_ID = 1
ORDER BY Employee_Name;


SELECT Part_Number, Part_Name
FROM Spare_Part
WHERE Part_ID NOT IN
    (SELECT d.Part_ID
     FROM Sale s JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID
     WHERE s.Sale_Date BETWEEN '2026-11-01' AND '2026-12-31');


SELECT b.Branch_Name, ROUND(SUM(d.Quantity * d.Unit_Price * (1 - s.Discount / 100)), 2) AS Total_Sales
FROM Branch b
JOIN Sale s ON b.Branch_ID = s.Branch_ID
JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID
WHERE s.Sale_Date BETWEEN '2026-11-01' AND '2026-12-31'
GROUP BY b.Branch_ID, b.Branch_Name
HAVING SUM(d.Quantity * d.Unit_Price * (1 - s.Discount / 100)) > 1200;


SELECT Customer_Name, ROUND(SUM(Amount), 2) AS Amount_Owed
FROM (
    SELECT c.Customer_Name, d.Quantity * d.Unit_Price * (1 - s.Discount / 100) AS Amount
    FROM Customer c
    JOIN Sale s ON c.Customer_ID = s.Customer_ID
    JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID
    WHERE s.Payment_Type = 'Credit'

    UNION ALL

    SELECT c.Customer_Name, -1 * r.Return_Quantity * d.Unit_Price * (1 - s.Discount / 100)
    FROM Customer c
    JOIN Sale s ON c.Customer_ID = s.Customer_ID
    JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID
    JOIN Sale_Return r ON d.Sale_ID = r.Sale_ID AND d.Part_ID = r.Part_ID
    WHERE s.Payment_Type = 'Credit'

    UNION ALL

    SELECT c.Customer_Name, -1 * p.Amount
    FROM Customer c
    JOIN Payment p ON c.Customer_ID = p.Customer_ID
) AS Account
GROUP BY Customer_Name;


SELECT c.Customer_Level, ROUND(SUM(d.Quantity * d.Unit_Price * s.Discount / 100), 2) AS Total_Discount
FROM Customer c
JOIN Sale s ON c.Customer_ID = s.Customer_ID
JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID
WHERE s.Sale_Date BETWEEN '2026-10-01' AND '2026-12-31'
GROUP BY c.Customer_Level;


SELECT e.Employee_Name, ROUND(SUM(d.Quantity * d.Unit_Price * (1 - s.Discount / 100)), 2) AS Total_Sales
FROM Employee e
JOIN Sale s ON e.Employee_ID = s.Employee_ID
JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID
WHERE s.Branch_ID = 1 AND s.Sale_Date BETWEEN '2026-12-01' AND '2026-12-31'
GROUP BY e.Employee_ID, e.Employee_Name
ORDER BY Total_Sales DESC
LIMIT 1;

SELECT b.Branch_Name, e.Employee_Name AS Manager_Name
FROM Branch b JOIN Employee e ON b.Manager_ID = e.Employee_ID;
