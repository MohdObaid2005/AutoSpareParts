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

public class PurchasesScreen {

    private ComboBox<String> cmbSupplier = new ComboBox<>();
    private ComboBox<String> cmbPart = new ComboBox<>();
    private TextField txtQuantity = new TextField();
    private TextField txtPrice = new TextField();
    private TableView<InvoiceItem> newItems = new TableView<>();
    private Label lblTotal = new Label("Total: 0.0");

    private TableView<Purchase> table = new TableView<>();
    private TableView<InvoiceItem> items = new TableView<>();

    public VBox getView() {
        Label title = new Label("Purchases");
        title.getStyleClass().add("title");

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().add(new Tab("All Purchases", listView()));
        if (!CurrentUser.role.equals("Owner")) {
            tabs.getTabs().add(new Tab("New Purchase", newView()));
        }

        VBox view = new VBox(12, title, tabs);
        view.getStyleClass().add("page");
        return view;
    }

    private VBox listView() {
        Helper.addColumn(table, "Invoice", "id");
        Helper.addColumn(table, "Date", "date");
        Helper.addColumn(table, "Branch", "branch");
        Helper.addColumn(table, "Supplier", "supplier");
        Helper.addColumn(table, "Total", "total");
        table.setOnMouseClicked(e -> loadItems());

        addItemColumns(items);
        items.setPrefHeight(180);
        loadPurchases();

        VBox box = new VBox(10, table, new Label("Invoice items"), items);
        box.getStyleClass().add("tab-content-box");
        return box;
    }

    private VBox newView() {
        Helper.fillCombo(cmbSupplier, "SELECT Supplier_ID, Supplier_Name FROM Supplier");
        Helper.fillCombo(cmbPart, "SELECT Part_ID, CONCAT(Part_Name, ' ', Manufacturer) FROM Spare_Part");
        cmbSupplier.setPromptText("Supplier");
        cmbPart.setPromptText("Part");
        txtQuantity.setPromptText("Quantity");
        txtPrice.setPromptText("Unit price");
        addItemColumns(newItems);

        Button btnAdd = new Button("Add Item");
        Button btnRemove = new Button("Remove Item");
        Button btnSave = new Button("Save Invoice");
        btnAdd.setOnAction(e -> addItem());
        btnRemove.setOnAction(e -> {
            newItems.getItems().remove(newItems.getSelectionModel().getSelectedItem());
            showTotal();
        });
        btnSave.setOnAction(e -> savePurchase());

        VBox box = new VBox(10, cmbSupplier, new HBox(10, cmbPart, txtQuantity, txtPrice, btnAdd, btnRemove),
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

    private void loadPurchases() {
        String sql = "SELECT u.Purchase_ID, u.Purchase_Date, b.Branch_Name, s.Supplier_Name, "
                + "SUM(d.Quantity * d.Unit_Price) AS Total "
                + "FROM Purchase u "
                + "JOIN Branch b ON u.Branch_ID = b.Branch_ID "
                + "JOIN Supplier s ON u.Supplier_ID = s.Supplier_ID "
                + "JOIN Purchase_Details d ON u.Purchase_ID = d.Purchase_ID ";
        if (!CurrentUser.role.equals("Owner")) {
            sql = sql + "WHERE u.Branch_ID = ? ";
        }
        sql = sql + "GROUP BY u.Purchase_ID, u.Purchase_Date, b.Branch_Name, s.Supplier_Name "
                + "ORDER BY u.Purchase_ID DESC";

        table.getItems().clear();
        items.getItems().clear();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            if (!CurrentUser.role.equals("Owner")) {
                stmt.setInt(1, CurrentUser.branchId);
            }
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                table.getItems().add(new Purchase(rs.getInt("Purchase_ID"), rs.getString("Purchase_Date"),
                        rs.getString("Branch_Name"), rs.getString("Supplier_Name"), rs.getDouble("Total")));
            }
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }

    private void loadItems() {
        Purchase purchase = table.getSelectionModel().getSelectedItem();
        if (purchase == null) {
            return;
        }
        String sql = "SELECT p.Part_ID, p.Part_Name, d.Quantity, d.Unit_Price "
                + "FROM Purchase_Details d JOIN Spare_Part p ON d.Part_ID = p.Part_ID WHERE d.Purchase_ID = ?";

        items.getItems().clear();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, purchase.getId());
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
        try {
            int quantity = Integer.parseInt(txtQuantity.getText());
            double price = Double.parseDouble(txtPrice.getText());
            if (quantity <= 0 || price < 0) {
                Helper.showError("Quantity must be more than 0 and price cannot be negative");
                return;
            }
            newItems.getItems().add(new InvoiceItem(partId, cmbPart.getValue(), quantity, price));
            txtQuantity.clear();
            txtPrice.clear();
            showTotal();
        } catch (NumberFormatException e) {
            Helper.showError("Quantity and price must be numbers");
        }
    }

    private void showTotal() {
        double total = 0;
        for (InvoiceItem item : newItems.getItems()) {
            total = total + item.getTotal();
        }
        lblTotal.setText("Total: " + total);
    }

    private void savePurchase() {
        if (cmbSupplier.getValue() == null || newItems.getItems().isEmpty()) {
            Helper.showError("Choose a supplier and add items");
            return;
        }
        String purchaseSql = "INSERT INTO Purchase (Supplier_ID, Branch_ID, Purchase_Date) VALUES (?, ?, ?)";
        String detailsSql = "INSERT INTO Purchase_Details (Purchase_ID, Part_ID, Quantity, Unit_Price) VALUES (?, ?, ?, ?)";
        String inventorySql = "UPDATE Inventory SET Quantity = Quantity + ? "
                + "WHERE Part_ID = ? AND Branch_ID = ? AND Location_Type = 'Warehouse'";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement purchase = con.prepareStatement(purchaseSql, Statement.RETURN_GENERATED_KEYS);
             PreparedStatement details = con.prepareStatement(detailsSql);
             PreparedStatement inventory = con.prepareStatement(inventorySql)) {
            con.setAutoCommit(false);
            try {
                purchase.setInt(1, Helper.getId(cmbSupplier));
                purchase.setInt(2, CurrentUser.branchId);
                purchase.setString(3, LocalDate.now().toString());
                purchase.executeUpdate();
                ResultSet keys = purchase.getGeneratedKeys();
                keys.next();
                int purchaseId = keys.getInt(1);

                for (InvoiceItem item : newItems.getItems()) {
                    details.setInt(1, purchaseId);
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
                showTotal();
                loadPurchases();
                Helper.showInfo("Purchase invoice " + purchaseId + " saved");
            } catch (Exception e) {
                con.rollback();
                Helper.showError(e.getMessage());
            }
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }
}
