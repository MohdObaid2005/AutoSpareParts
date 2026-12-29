package app;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class ReportsScreen {

    private ComboBox<String> cmbReport = new ComboBox<>();
    private ComboBox<String> cmbBranch = new ComboBox<>();
    private DatePicker dpFrom = new DatePicker(LocalDate.now().minusMonths(3));
    private DatePicker dpTo = new DatePicker(LocalDate.now());
    private TextField txtValue = new TextField();
    private Label lblCount = new Label();
    private TableView<List<Object>> table = new TableView<>();

    public VBox getView() {
        Label title = new Label("Reports");
        title.getStyleClass().add("title");

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().add(new Tab("Reports", reportsView()));
        tabs.getTabs().add(new Tab("Charts", new ChartsScreen().getView()));
        VBox.setVgrow(tabs, Priority.ALWAYS);

        VBox view = new VBox(12, title, tabs);
        view.getStyleClass().add("page");
        return view;
    }

    private VBox reportsView() {
        cmbReport.getItems().addAll(
                "1 - Available parts in a branch",
                "2 - Out of stock parts in a branch",
                "3 - Parts below minimum in a branch",
                "4 - Parts that fit a car",
                "5 - Original parts of a manufacturer",
                "6 - Commercial parts of a manufacturer",
                "7 - Stock of a part in all branches",
                "8 - Parts bought from a supplier",
                "9 - Suppliers of a part",
                "10 - Purchase invoices of a branch",
                "11 - Total purchases of each branch",
                "12 - Most purchased parts",
                "13 - Sales invoices of a branch",
                "14 - Total sales of each branch",
                "15 - Top five sold parts",
                "16 - Quantity sold of each part in a branch",
                "17 - Purchases of a customer",
                "18 - Credit sales",
                "19 - Returned parts",
                "20 - Parts moved from warehouse to shop",
                "21 - Warehouse quantity of each branch",
                "22 - Employees of a branch",
                "23 - Parts not sold",
                "24 - Branches with sales more than an amount",
                "25 - Customers debts",
                "26 - Total discount of each customer level",
                "27 - Best employee in a branch",
                "28 - Branch managers");
        cmbReport.setPromptText("Choose a report");
        cmbReport.setOnAction(e -> changeFields());

        Helper.fillCombo(cmbBranch, "SELECT Branch_ID, Branch_Name FROM Branch ORDER BY Branch_ID");
        for (String branch : cmbBranch.getItems()) {
            if (cmbBranch.getValue() == null || branch.startsWith(CurrentUser.branchId + " - ")) {
                cmbBranch.setValue(branch);
            }
        }
        cmbBranch.setDisable(true);
        dpFrom.setDisable(true);
        dpTo.setDisable(true);
        txtValue.setDisable(true);
        dpFrom.setPrefWidth(130);
        dpTo.setPrefWidth(130);

        Button btnShow = new Button("Show");
        btnShow.setOnAction(e -> showReport());
        VBox.setVgrow(table, Priority.ALWAYS);

        VBox box = new VBox(10, new HBox(10, cmbReport, txtValue, btnShow),
                new HBox(10, new Label("Branch"), cmbBranch, new Label("From"), dpFrom, new Label("To"), dpTo),
                table, lblCount);
        box.getStyleClass().add("tab-content-box");
        return box;
    }

    private void changeFields() {
        int number = Helper.getId(cmbReport);

        boolean needBranch = number <= 3 || number == 10 || number == 13 || number == 16 || number == 20
                || number == 22 || number == 27;
        boolean needDate = (number >= 10 && number <= 20 && number != 17) || number == 23 || number == 24
                || number == 26 || number == 27;
        boolean needValue = (number >= 4 && number <= 9) || number == 17 || number == 24;

        cmbBranch.setDisable(!needBranch || CurrentUser.role.equals("Manager"));
        dpFrom.setDisable(!needDate);
        dpTo.setDisable(!needDate);
        txtValue.setDisable(!needValue);
        txtValue.clear();

        if (number == 4) {
            txtValue.setPromptText("Car, like Corolla 2015");
        } else if (number == 5 || number == 6) {
            txtValue.setPromptText("Manufacturer");
        } else if (number == 7 || number == 9) {
            txtValue.setPromptText("Part number");
        } else if (number == 8) {
            txtValue.setPromptText("Supplier name");
        } else if (number == 17) {
            txtValue.setPromptText("Customer name");
        } else if (number == 24) {
            txtValue.setPromptText("Amount");
        } else {
            txtValue.setPromptText("");
        }
    }

    private void showReport() {
        if (cmbReport.getValue() == null) {
            Helper.showError("Choose a report");
            return;
        }
        if (dpFrom.getValue() == null || dpTo.getValue() == null) {
            Helper.showError("Choose the dates");
            return;
        }
        if (!txtValue.isDisabled() && txtValue.getText().isEmpty()) {
            Helper.showError("Enter: " + txtValue.getPromptText());
            return;
        }
        int number = Helper.getId(cmbReport);
        if (number <= 14) {
            showStockAndPurchases(number);
        } else {
            showSalesAndCustomers(number);
        }
    }

    private void showStockAndPurchases(int number) {
        int branch = Helper.getId(cmbBranch);
        String from = dpFrom.getValue().toString();
        String to = dpTo.getValue().toString();
        String value = txtValue.getText();

        if (number == 1) {
            loadTable("SELECT p.Part_Number, p.Part_Name, p.Selling_Price, SUM(i.Quantity) AS Total_Quantity "
                    + "FROM Spare_Part p JOIN Inventory i ON p.Part_ID = i.Part_ID "
                    + "WHERE i.Branch_ID = ? "
                    + "GROUP BY p.Part_ID, p.Part_Number, p.Part_Name, p.Selling_Price "
                    + "HAVING SUM(i.Quantity) > 0", branch);
        } else if (number == 2) {
            loadTable("SELECT p.Part_Number, p.Part_Name "
                    + "FROM Spare_Part p JOIN Inventory i ON p.Part_ID = i.Part_ID "
                    + "WHERE i.Branch_ID = ? "
                    + "GROUP BY p.Part_ID, p.Part_Number, p.Part_Name "
                    + "HAVING SUM(i.Quantity) = 0", branch);
        } else if (number == 3) {
            loadTable("SELECT p.Part_Number, p.Part_Name, SUM(i.Quantity) AS Total_Quantity, p.Minimum_Quantity "
                    + "FROM Spare_Part p JOIN Inventory i ON p.Part_ID = i.Part_ID "
                    + "WHERE i.Branch_ID = ? "
                    + "GROUP BY p.Part_ID, p.Part_Number, p.Part_Name, p.Minimum_Quantity "
                    + "HAVING SUM(i.Quantity) < p.Minimum_Quantity", branch);
        } else if (number == 4) {
            loadTable("SELECT p.Part_Number, p.Part_Name, p.Manufacturer, p.Selling_Price, "
                    + "m.Make, m.Model_Name, m.Manufacturing_Year "
                    + "FROM Spare_Part p "
                    + "JOIN Part_Compatibility c ON p.Part_ID = c.Part_ID "
                    + "JOIN Car_Model m ON c.Model_ID = m.Model_ID "
                    + "WHERE CONCAT(m.Make, ' ', m.Model_Name, ' ', m.Manufacturing_Year) LIKE ?", "%" + value + "%");
        } else if (number == 5) {
            loadTable("SELECT Part_Number, Part_Name, Selling_Price FROM Spare_Part "
                    + "WHERE Part_Type = 'Original' AND Manufacturer = ?", value);
        } else if (number == 6) {
            loadTable("SELECT Part_Number, Part_Name, Selling_Price FROM Spare_Part "
                    + "WHERE Part_Type = 'Commercial' AND Manufacturer = ? "
                    + "ORDER BY Selling_Price", value);
        } else if (number == 7) {
            loadTable("SELECT b.Branch_Name, i.Location_Type, i.Quantity "
                    + "FROM Inventory i "
                    + "JOIN Branch b ON i.Branch_ID = b.Branch_ID "
                    + "JOIN Spare_Part p ON i.Part_ID = p.Part_ID "
                    + "WHERE p.Part_Number = ? "
                    + "ORDER BY b.Branch_Name, i.Location_Type", value);
        } else if (number == 8) {
            loadTable("SELECT s.Supplier_Name, p.Part_Number, p.Part_Name, u.Purchase_Date, d.Quantity, d.Unit_Price "
                    + "FROM Purchase u "
                    + "JOIN Supplier s ON u.Supplier_ID = s.Supplier_ID "
                    + "JOIN Purchase_Details d ON u.Purchase_ID = d.Purchase_ID "
                    + "JOIN Spare_Part p ON d.Part_ID = p.Part_ID "
                    + "WHERE s.Supplier_Name LIKE ? "
                    + "ORDER BY u.Purchase_Date, p.Part_Name", "%" + value + "%");
        } else if (number == 9) {
            loadTable("SELECT DISTINCT s.Supplier_ID, s.Supplier_Name "
                    + "FROM Supplier s "
                    + "JOIN Purchase u ON s.Supplier_ID = u.Supplier_ID "
                    + "JOIN Purchase_Details d ON u.Purchase_ID = d.Purchase_ID "
                    + "JOIN Spare_Part p ON d.Part_ID = p.Part_ID "
                    + "WHERE p.Part_Number = ?", value);
        } else if (number == 10) {
            loadTable("SELECT u.Purchase_ID, u.Purchase_Date, s.Supplier_Name, "
                    + "SUM(d.Quantity * d.Unit_Price) AS Total_Amount "
                    + "FROM Purchase u "
                    + "JOIN Supplier s ON u.Supplier_ID = s.Supplier_ID "
                    + "JOIN Purchase_Details d ON u.Purchase_ID = d.Purchase_ID "
                    + "WHERE u.Branch_ID = ? AND u.Purchase_Date BETWEEN ? AND ? "
                    + "GROUP BY u.Purchase_ID, u.Purchase_Date, s.Supplier_Name "
                    + "ORDER BY u.Purchase_Date", branch, from, to);
        } else if (number == 11) {
            loadTable("SELECT b.Branch_Name, SUM(d.Quantity * d.Unit_Price) AS Total_Purchases "
                    + "FROM Branch b "
                    + "JOIN Purchase u ON b.Branch_ID = u.Branch_ID "
                    + "JOIN Purchase_Details d ON u.Purchase_ID = d.Purchase_ID "
                    + "WHERE u.Purchase_Date BETWEEN ? AND ? "
                    + "GROUP BY b.Branch_ID, b.Branch_Name", from, to);
        } else if (number == 12) {
            loadTable("SELECT p.Part_Number, p.Part_Name, COUNT(*) AS Times_Purchased, "
                    + "SUM(d.Quantity) AS Total_Quantity "
                    + "FROM Purchase u "
                    + "JOIN Purchase_Details d ON u.Purchase_ID = d.Purchase_ID "
                    + "JOIN Spare_Part p ON d.Part_ID = p.Part_ID "
                    + "WHERE u.Purchase_Date BETWEEN ? AND ? "
                    + "GROUP BY p.Part_ID, p.Part_Number, p.Part_Name "
                    + "ORDER BY Times_Purchased DESC, Total_Quantity DESC", from, to);
        } else if (number == 13) {
            loadTable("SELECT s.Sale_ID, s.Sale_Date, c.Customer_Name, e.Employee_Name, s.Payment_Type, s.Discount, "
                    + "ROUND(SUM(d.Quantity * d.Unit_Price) * (1 - s.Discount / 100), 2) AS Total_Amount "
                    + "FROM Sale s "
                    + "JOIN Customer c ON s.Customer_ID = c.Customer_ID "
                    + "JOIN Employee e ON s.Employee_ID = e.Employee_ID "
                    + "JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID "
                    + "WHERE s.Branch_ID = ? AND s.Sale_Date BETWEEN ? AND ? "
                    + "GROUP BY s.Sale_ID, s.Sale_Date, c.Customer_Name, e.Employee_Name, s.Payment_Type, s.Discount "
                    + "ORDER BY s.Sale_Date", branch, from, to);
        } else if (number == 14) {
            loadTable("SELECT b.Branch_Name, "
                    + "ROUND(SUM(d.Quantity * d.Unit_Price * (1 - s.Discount / 100)), 2) AS Total_Sales "
                    + "FROM Branch b "
                    + "JOIN Sale s ON b.Branch_ID = s.Branch_ID "
                    + "JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID "
                    + "WHERE s.Sale_Date BETWEEN ? AND ? "
                    + "GROUP BY b.Branch_ID, b.Branch_Name", from, to);
        }
    }

    private void showSalesAndCustomers(int number) {
        int branch = Helper.getId(cmbBranch);
        String from = dpFrom.getValue().toString();
        String to = dpTo.getValue().toString();
        String value = txtValue.getText();

        if (number == 15) {
            loadTable("SELECT p.Part_Number, p.Part_Name, SUM(d.Quantity) AS Total_Sold "
                    + "FROM Sale s "
                    + "JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID "
                    + "JOIN Spare_Part p ON d.Part_ID = p.Part_ID "
                    + "WHERE s.Sale_Date BETWEEN ? AND ? "
                    + "GROUP BY p.Part_ID, p.Part_Number, p.Part_Name "
                    + "ORDER BY Total_Sold DESC LIMIT 5", from, to);
        } else if (number == 16) {
            loadTable("SELECT p.Part_Number, p.Part_Name, SUM(d.Quantity) AS Total_Sold "
                    + "FROM Sale s "
                    + "JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID "
                    + "JOIN Spare_Part p ON d.Part_ID = p.Part_ID "
                    + "WHERE s.Branch_ID = ? AND s.Sale_Date BETWEEN ? AND ? "
                    + "GROUP BY p.Part_ID, p.Part_Number, p.Part_Name "
                    + "ORDER BY p.Part_Name", branch, from, to);
        } else if (number == 17) {
            loadTable("SELECT c.Customer_Name, s.Sale_ID, s.Sale_Date, "
                    + "ROUND(SUM(d.Quantity * d.Unit_Price) * (1 - s.Discount / 100), 2) AS Total_Amount "
                    + "FROM Sale s "
                    + "JOIN Customer c ON s.Customer_ID = c.Customer_ID "
                    + "JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID "
                    + "WHERE c.Customer_Name LIKE ? "
                    + "GROUP BY c.Customer_Name, s.Sale_ID, s.Sale_Date, s.Discount "
                    + "ORDER BY s.Sale_Date", "%" + value + "%");
        } else if (number == 18) {
            loadTable("SELECT s.Sale_ID, s.Sale_Date, c.Customer_Name, "
                    + "ROUND(SUM(d.Quantity * d.Unit_Price) * (1 - s.Discount / 100), 2) AS Total_Amount "
                    + "FROM Sale s "
                    + "JOIN Customer c ON s.Customer_ID = c.Customer_ID "
                    + "JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID "
                    + "WHERE s.Payment_Type = 'Credit' AND s.Sale_Date BETWEEN ? AND ? "
                    + "GROUP BY s.Sale_ID, s.Sale_Date, c.Customer_Name, s.Discount "
                    + "ORDER BY s.Sale_Date", from, to);
        } else if (number == 19) {
            loadTable("SELECT r.Sale_ID, r.Return_No, p.Part_Number, p.Part_Name, r.Return_Quantity, r.Return_Date "
                    + "FROM Sale_Return r JOIN Spare_Part p ON r.Part_ID = p.Part_ID "
                    + "WHERE r.Return_Date BETWEEN ? AND ? "
                    + "ORDER BY r.Return_Date", from, to);
        } else if (number == 20) {
            loadTable("SELECT t.Transfer_Date, p.Part_Number, p.Part_Name, t.Quantity "
                    + "FROM Stock_Transfer t JOIN Spare_Part p ON t.Part_ID = p.Part_ID "
                    + "WHERE t.From_Location = 'Warehouse' AND t.Branch_ID = ? AND t.Transfer_Date BETWEEN ? AND ? "
                    + "ORDER BY t.Transfer_Date", branch, from, to);
        } else if (number == 21) {
            loadTable("SELECT b.Branch_Name, SUM(i.Quantity) AS Warehouse_Quantity "
                    + "FROM Branch b JOIN Inventory i ON b.Branch_ID = i.Branch_ID "
                    + "WHERE i.Location_Type = 'Warehouse' "
                    + "GROUP BY b.Branch_ID, b.Branch_Name");
        } else if (number == 22) {
            loadTable("SELECT Employee_Name, Role FROM Employee WHERE Branch_ID = ? ORDER BY Employee_Name", branch);
        } else if (number == 23) {
            loadTable("SELECT Part_Number, Part_Name FROM Spare_Part "
                    + "WHERE Part_ID NOT IN "
                    + "(SELECT d.Part_ID FROM Sale s JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID "
                    + "WHERE s.Sale_Date BETWEEN ? AND ?)", from, to);
        } else if (number == 24) {
            double amount;
            try {
                amount = Double.parseDouble(value);
            } catch (NumberFormatException e) {
                Helper.showError("Amount must be a number");
                return;
            }
            loadTable("SELECT b.Branch_Name, "
                    + "ROUND(SUM(d.Quantity * d.Unit_Price * (1 - s.Discount / 100)), 2) AS Total_Sales "
                    + "FROM Branch b "
                    + "JOIN Sale s ON b.Branch_ID = s.Branch_ID "
                    + "JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID "
                    + "WHERE s.Sale_Date BETWEEN ? AND ? "
                    + "GROUP BY b.Branch_ID, b.Branch_Name "
                    + "HAVING SUM(d.Quantity * d.Unit_Price * (1 - s.Discount / 100)) > ?", from, to, amount);
        } else if (number == 25) {
            loadTable("SELECT Customer_Name, ROUND(SUM(Amount), 2) AS Amount_Owed FROM ("
                    + "SELECT c.Customer_Name, d.Quantity * d.Unit_Price * (1 - s.Discount / 100) AS Amount "
                    + "FROM Customer c "
                    + "JOIN Sale s ON c.Customer_ID = s.Customer_ID "
                    + "JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID "
                    + "WHERE s.Payment_Type = 'Credit' "
                    + "UNION ALL "
                    + "SELECT c.Customer_Name, -1 * r.Return_Quantity * d.Unit_Price * (1 - s.Discount / 100) "
                    + "FROM Customer c "
                    + "JOIN Sale s ON c.Customer_ID = s.Customer_ID "
                    + "JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID "
                    + "JOIN Sale_Return r ON d.Sale_ID = r.Sale_ID AND d.Part_ID = r.Part_ID "
                    + "WHERE s.Payment_Type = 'Credit' "
                    + "UNION ALL "
                    + "SELECT c.Customer_Name, -1 * p.Amount "
                    + "FROM Customer c JOIN Payment p ON c.Customer_ID = p.Customer_ID"
                    + ") AS Account GROUP BY Customer_Name");
        } else if (number == 26) {
            loadTable("SELECT c.Customer_Level, "
                    + "ROUND(SUM(d.Quantity * d.Unit_Price * s.Discount / 100), 2) AS Total_Discount "
                    + "FROM Customer c "
                    + "JOIN Sale s ON c.Customer_ID = s.Customer_ID "
                    + "JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID "
                    + "WHERE s.Sale_Date BETWEEN ? AND ? "
                    + "GROUP BY c.Customer_Level", from, to);
        } else if (number == 27) {
            loadTable("SELECT e.Employee_Name, "
                    + "ROUND(SUM(d.Quantity * d.Unit_Price * (1 - s.Discount / 100)), 2) AS Total_Sales "
                    + "FROM Employee e "
                    + "JOIN Sale s ON e.Employee_ID = s.Employee_ID "
                    + "JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID "
                    + "WHERE s.Branch_ID = ? AND s.Sale_Date BETWEEN ? AND ? "
                    + "GROUP BY e.Employee_ID, e.Employee_Name "
                    + "ORDER BY Total_Sales DESC LIMIT 1", branch, from, to);
        } else if (number == 28) {
            loadTable("SELECT b.Branch_Name, e.Employee_Name AS Manager_Name "
                    + "FROM Branch b JOIN Employee e ON b.Manager_ID = e.Employee_ID");
        }
    }

    private void loadTable(String sql, Object... values) {
        table.getColumns().clear();
        table.getItems().clear();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                stmt.setObject(i + 1, values[i]);
            }
            ResultSet rs = stmt.executeQuery();
            int columns = rs.getMetaData().getColumnCount();

            for (int i = 0; i < columns; i++) {
                int index = i;
                String name = rs.getMetaData().getColumnLabel(i + 1).replace("_", " ");
                TableColumn<List<Object>, Object> column = new TableColumn<>(name);
                column.setCellValueFactory(row -> new SimpleObjectProperty<>(row.getValue().get(index)));
                table.getColumns().add(column);
            }

            while (rs.next()) {
                List<Object> row = new ArrayList<>();
                for (int i = 1; i <= columns; i++) {
                    row.add(rs.getObject(i));
                }
                table.getItems().add(row);
            }
            lblCount.setText("Rows: " + table.getItems().size());
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }
}
