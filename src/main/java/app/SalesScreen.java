package app;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class SalesScreen {

    private ComboBox<String> cmbCustomer = new ComboBox<>();
    private ComboBox<String> cmbPayment = new ComboBox<>();
    private TextField txtDiscount = new TextField("0");
    private ComboBox<String> cmbPart = new ComboBox<>();
    private TextField txtQuantity = new TextField();
    private TableView<InvoiceItem> newItems = new TableView<>();
    private Label lblTotal = new Label("Total: 0.0");

    private TableView<Sale> table = new TableView<>();
    private TableView<InvoiceItem> items = new TableView<>();
    private TextField txtReturn = new TextField();
    private ComboBox<String> cmbEditPayment = new ComboBox<>();
    private TextField txtEditDiscount = new TextField();

    public VBox getView() {
        Label title = new Label("Sales");
        title.getStyleClass().add("title");

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().add(new Tab("All Sales", listView()));
        if (!CurrentUser.role.equals("Owner")) {
            tabs.getTabs().add(new Tab("New Sale", newView()));
        }

        VBox view = new VBox(12, title, tabs);
        view.getStyleClass().add("page");
        return view;
    }

    private VBox listView() {
        Helper.addColumn(table, "Invoice", "id");
        Helper.addColumn(table, "Date", "date");
        Helper.addColumn(table, "Branch", "branch");
        Helper.addColumn(table, "Customer", "customer");
        Helper.addColumn(table, "Employee", "employee");
        Helper.addColumn(table, "Payment", "paymentType");
        Helper.addColumn(table, "Discount %", "discount");
        Helper.addColumn(table, "Total", "total");
        table.setOnMouseClicked(e -> loadItems());

        addItemColumns(items);
        items.setPrefHeight(150);

        txtReturn.setPromptText("Quantity");
        Button btnReturn = new Button("Return Selected Item");
        btnReturn.setOnAction(e -> returnItem());
        btnReturn.setDisable(CurrentUser.role.equals("Owner"));

        cmbEditPayment.getItems().addAll("Cash", "Credit");
        Button btnUpdate = new Button("Update Invoice");
        btnUpdate.setOnAction(e -> updateSale());
        btnUpdate.setDisable(!CurrentUser.role.equals("Manager"));

        loadSales();
        VBox box = new VBox(10, table, new Label("Invoice items"), items,
                new HBox(10, txtReturn, btnReturn),
                new HBox(10, new Label("Payment"), cmbEditPayment, new Label("Discount %"), txtEditDiscount, btnUpdate));
        box.getStyleClass().add("tab-content-box");
        return box;
    }

    private VBox newView() {
        Helper.fillCombo(cmbCustomer, "SELECT Customer_ID, CONCAT(Customer_Name, ' (', Customer_Level, ')') FROM Customer");
        loadShopParts();
        cmbCustomer.setPromptText("Customer");
        cmbPart.setPromptText("Part");
        cmbPayment.getItems().addAll("Cash", "Credit");
        cmbPayment.setValue("Cash");
        txtQuantity.setPromptText("Quantity");
        txtDiscount.setOnKeyReleased(e -> showTotal());
        addItemColumns(newItems);

        Button btnAdd = new Button("Add Item");
        Button btnRemove = new Button("Remove Item");
        Button btnSave = new Button("Save Invoice");
        btnAdd.setOnAction(e -> addItem());
        btnRemove.setOnAction(e -> {
            newItems.getItems().remove(newItems.getSelectionModel().getSelectedItem());
            showTotal();
        });
        btnSave.setOnAction(e -> saveSale());

        VBox box = new VBox(10,
                new HBox(10, cmbCustomer, cmbPayment, new Label("Discount %"), txtDiscount),
                new HBox(10, cmbPart, txtQuantity, btnAdd, btnRemove),
                newItems, lblTotal, btnSave);
        box.getStyleClass().add("tab-content-box");
        return box;
    }

    private void addItemColumns(TableView<InvoiceItem> itemsTable) {
        Helper.addColumn(itemsTable, "Part", "name");
        Helper.addColumn(itemsTable, "Quantity", "quantity");
        Helper.addColumn(itemsTable, "Price", "price");
        Helper.addColumn(itemsTable, "Total", "total");
    }

    private void loadShopParts() {
        Helper.fillCombo(cmbPart, "SELECT p.Part_ID, CONCAT(p.Part_Name, ' ', p.Manufacturer) "
                + "FROM Spare_Part p JOIN Inventory i ON p.Part_ID = i.Part_ID "
                + "WHERE i.Location_Type = 'Shop' AND i.Quantity > 0 AND i.Branch_ID = " + CurrentUser.branchId);
    }

    private void loadSales() {
        String sql = "SELECT s.Sale_ID, s.Sale_Date, b.Branch_Name, c.Customer_Name, e.Employee_Name, "
                + "s.Payment_Type, s.Discount, "
                + "ROUND(SUM(d.Quantity * d.Unit_Price) * (1 - s.Discount / 100), 2) AS Total "
                + "FROM Sale s "
                + "JOIN Branch b ON s.Branch_ID = b.Branch_ID "
                + "JOIN Customer c ON s.Customer_ID = c.Customer_ID "
                + "JOIN Employee e ON s.Employee_ID = e.Employee_ID "
                + "JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID ";
        if (!CurrentUser.role.equals("Owner")) {
            sql = sql + "WHERE s.Branch_ID = ? ";
        }
        sql = sql + "GROUP BY s.Sale_ID, s.Sale_Date, b.Branch_Name, c.Customer_Name, e.Employee_Name, "
                + "s.Payment_Type, s.Discount ORDER BY s.Sale_ID DESC";

        table.getItems().clear();
        items.getItems().clear();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            if (!CurrentUser.role.equals("Owner")) {
                stmt.setInt(1, CurrentUser.branchId);
            }
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                table.getItems().add(new Sale(rs.getInt("Sale_ID"), rs.getString("Sale_Date"),
                        rs.getString("Branch_Name"), rs.getString("Customer_Name"), rs.getString("Employee_Name"),
                        rs.getString("Payment_Type"), rs.getDouble("Discount"), rs.getDouble("Total")));
            }
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }

    private void loadItems() {
        Sale sale = table.getSelectionModel().getSelectedItem();
        if (sale == null) {
            return;
        }
        cmbEditPayment.setValue(sale.getPaymentType());
        txtEditDiscount.setText(sale.getDiscount() + "");

        String sql = "SELECT p.Part_ID, p.Part_Name, d.Quantity, d.Unit_Price "
                + "FROM Sale_Details d JOIN Spare_Part p ON d.Part_ID = p.Part_ID WHERE d.Sale_ID = ?";
        items.getItems().clear();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, sale.getId());
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                items.getItems().add(new InvoiceItem(rs.getInt("Part_ID"), rs.getString("Part_Name"),
                        rs.getInt("Quantity"), rs.getDouble("Unit_Price")));
            }
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }

    private void addItem() {
        if (cmbPart.getValue() == null) {
            Helper.showError("Choose a part");
            return;
        }
        int partId = Helper.getId(cmbPart);
        for (InvoiceItem item : newItems.getItems()) {
            if (item.getPartId() == partId) {
                Helper.showError("This part is already in the invoice");
                return;
            }
        }
        String sql = "SELECT p.Selling_Price, i.Quantity "
                + "FROM Spare_Part p JOIN Inventory i ON p.Part_ID = i.Part_ID "
                + "WHERE p.Part_ID = ? AND i.Branch_ID = ? AND i.Location_Type = 'Shop'";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            int quantity = Integer.parseInt(txtQuantity.getText());
            stmt.setInt(1, partId);
            stmt.setInt(2, CurrentUser.branchId);
            ResultSet rs = stmt.executeQuery();
            rs.next();
            if (quantity <= 0 || quantity > rs.getInt("Quantity")) {
                Helper.showError("Available in shop: " + rs.getInt("Quantity"));
                return;
            }
            newItems.getItems().add(new InvoiceItem(partId, cmbPart.getValue(), quantity, rs.getDouble("Selling_Price")));
            txtQuantity.clear();
            showTotal();
        } catch (NumberFormatException e) {
            Helper.showError("Quantity must be a number");
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }

    private void showTotal() {
        double total = 0;
        for (InvoiceItem item : newItems.getItems()) {
            total = total + item.getTotal();
        }
        try {
            total = total * (1 - Double.parseDouble(txtDiscount.getText()) / 100);
            lblTotal.setText("Total: " + Math.round(total * 100) / 100.0);
        } catch (NumberFormatException e) {
            lblTotal.setText("Total: ");
        }
    }

    private void saveSale() {
        if (cmbCustomer.getValue() == null || newItems.getItems().isEmpty()) {
            Helper.showError("Choose a customer and add items");
            return;
        }
        String saleSql = "INSERT INTO Sale (Branch_ID, Customer_ID, Employee_ID, Sale_Date, Payment_Type, Discount) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        String detailsSql = "INSERT INTO Sale_Details (Sale_ID, Part_ID, Quantity, Unit_Price) VALUES (?, ?, ?, ?)";
        String inventorySql = "UPDATE Inventory SET Quantity = Quantity - ? "
                + "WHERE Part_ID = ? AND Branch_ID = ? AND Location_Type = 'Shop'";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement sale = con.prepareStatement(saleSql, Statement.RETURN_GENERATED_KEYS);
             PreparedStatement details = con.prepareStatement(detailsSql);
             PreparedStatement inventory = con.prepareStatement(inventorySql)) {
            double discount = Double.parseDouble(txtDiscount.getText());
            if (discount < 0 || discount > 100) {
                Helper.showError("Discount must be between 0 and 100");
                return;
            }
            con.setAutoCommit(false);
            try {
                sale.setInt(1, CurrentUser.branchId);
                sale.setInt(2, Helper.getId(cmbCustomer));
                sale.setInt(3, CurrentUser.id);
                sale.setString(4, LocalDate.now().toString());
                sale.setString(5, cmbPayment.getValue());
                sale.setDouble(6, discount);
                sale.executeUpdate();
                ResultSet keys = sale.getGeneratedKeys();
                keys.next();
                int saleId = keys.getInt(1);

                for (InvoiceItem item : newItems.getItems()) {
                    details.setInt(1, saleId);
                    details.setInt(2, item.getPartId());
                    details.setInt(3, item.getQuantity());
                    details.setDouble(4, item.getPrice());
                    details.executeUpdate();

                    inventory.setInt(1, item.getQuantity());
                    inventory.setInt(2, item.getPartId());
                    inventory.setInt(3, CurrentUser.branchId);
                    inventory.executeUpdate();
                }
                con.commit();
                newItems.getItems().clear();
                txtDiscount.setText("0");
                showTotal();
                loadShopParts();
                loadSales();
                Helper.showInfo("Sale invoice " + saleId + " saved");
            } catch (Exception e) {
                con.rollback();
                Helper.showError(e.getMessage());
            }
        } catch (NumberFormatException e) {
            Helper.showError("Discount must be a number");
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }

    private void updateSale() {
        Sale sale = table.getSelectionModel().getSelectedItem();
        if (sale == null) {
            Helper.showError("Select an invoice first");
            return;
        }
        String sql = "UPDATE Sale SET Payment_Type = ?, Discount = ? WHERE Sale_ID = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            double discount = Double.parseDouble(txtEditDiscount.getText());
            if (discount < 0 || discount > 100) {
                Helper.showError("Discount must be between 0 and 100");
                return;
            }
            stmt.setString(1, cmbEditPayment.getValue());
            stmt.setDouble(2, discount);
            stmt.setInt(3, sale.getId());
            stmt.executeUpdate();
            loadSales();
        } catch (NumberFormatException e) {
            Helper.showError("Discount must be a number");
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }

    private void returnItem() {
        Sale sale = table.getSelectionModel().getSelectedItem();
        InvoiceItem item = items.getSelectionModel().getSelectedItem();
        if (sale == null || item == null) {
            Helper.showError("Select an invoice and an item first");
            return;
        }
        String returnedSql = "SELECT SUM(Return_Quantity) FROM Sale_Return WHERE Sale_ID = ? AND Part_ID = ?";
        String numberSql = "SELECT MAX(Return_No) FROM Sale_Return WHERE Sale_ID = ?";
        String insertSql = "INSERT INTO Sale_Return (Sale_ID, Return_No, Part_ID, Return_Quantity, Return_Date) "
                + "VALUES (?, ?, ?, ?, ?)";
        String inventorySql = "UPDATE Inventory SET Quantity = Quantity + ? "
                + "WHERE Part_ID = ? AND Branch_ID = ? AND Location_Type = 'Shop'";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement returned = con.prepareStatement(returnedSql);
             PreparedStatement number = con.prepareStatement(numberSql);
             PreparedStatement insert = con.prepareStatement(insertSql);
             PreparedStatement inventory = con.prepareStatement(inventorySql)) {
            int quantity = Integer.parseInt(txtReturn.getText());

            returned.setInt(1, sale.getId());
            returned.setInt(2, item.getPartId());
            ResultSet rs1 = returned.executeQuery();
            rs1.next();
            int left = item.getQuantity() - rs1.getInt(1);
            if (quantity <= 0 || quantity > left) {
                Helper.showError("You can return " + left + " only");
                return;
            }

            number.setInt(1, sale.getId());
            ResultSet rs2 = number.executeQuery();
            rs2.next();
            int returnNo = rs2.getInt(1) + 1;

            con.setAutoCommit(false);
            try {
                insert.setInt(1, sale.getId());
                insert.setInt(2, returnNo);
                insert.setInt(3, item.getPartId());
                insert.setInt(4, quantity);
                insert.setString(5, LocalDate.now().toString());
                insert.executeUpdate();

                inventory.setInt(1, quantity);
                inventory.setInt(2, item.getPartId());
                inventory.setInt(3, CurrentUser.branchId);
                inventory.executeUpdate();
                con.commit();
                txtReturn.clear();
                loadShopParts();
                Helper.showInfo("Item returned");
            } catch (Exception e) {
                con.rollback();
                Helper.showError(e.getMessage());
            }
        } catch (NumberFormatException e) {
            Helper.showError("Quantity must be a number");
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }
}
