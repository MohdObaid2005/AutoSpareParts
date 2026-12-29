package app;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class PartsScreen {

    private TableView<Part> table = new TableView<>();
    private TextField txtSearch = new TextField();
    private TextField txtNumber = new TextField();
    private TextField txtName = new TextField();
    private TextField txtManufacturer = new TextField();
    private ComboBox<String> cmbType = new ComboBox<>();
    private TextField txtPurchasePrice = new TextField();
    private TextField txtSellingPrice = new TextField();
    private TextField txtMinimum = new TextField();

    public VBox getView() {
        Label title = new Label("Spare Parts");
        title.getStyleClass().add("title");

        txtSearch.setPromptText("Name, number or car model");
        txtSearch.setPrefWidth(250);
        Button btnSearch = new Button("Search");
        btnSearch.setOnAction(e -> loadParts());

        Helper.addColumn(table, "ID", "id");
        Helper.addColumn(table, "Number", "number");
        Helper.addColumn(table, "Name", "name");
        Helper.addColumn(table, "Manufacturer", "manufacturer");
        Helper.addColumn(table, "Type", "type");
        Helper.addColumn(table, "Purchase Price", "purchasePrice");
        Helper.addColumn(table, "Selling Price", "sellingPrice");
        Helper.addColumn(table, "Minimum", "minimum");
        table.setOnMouseClicked(e -> fillFields());

        cmbType.getItems().addAll("Original", "Commercial");
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Number"), txtNumber, new Label("Name"), txtName,
                new Label("Manufacturer"), txtManufacturer);
        grid.addRow(1, new Label("Type"), cmbType, new Label("Purchase Price"), txtPurchasePrice,
                new Label("Selling Price"), txtSellingPrice);
        grid.addRow(2, new Label("Minimum"), txtMinimum);

        Button btnAdd = new Button("Add");
        Button btnUpdate = new Button("Update");
        Button btnDelete = new Button("Delete");
        Button btnClear = new Button("Clear");
        btnAdd.setOnAction(e -> addPart());
        btnUpdate.setOnAction(e -> updatePart());
        btnDelete.setOnAction(e -> deletePart());
        btnClear.setOnAction(e -> clearFields());

        if (CurrentUser.role.equals("Owner")) {
            btnAdd.setDisable(true);
            btnUpdate.setDisable(true);
        }
        if (!CurrentUser.role.equals("Manager")) {
            btnDelete.setDisable(true);
        }

        loadParts();
        VBox view = new VBox(12, title, new HBox(10, txtSearch, btnSearch), table, grid,
                new HBox(10, btnAdd, btnUpdate, btnDelete, btnClear));
        view.getStyleClass().add("page");
        return view;
    }

    private void loadParts() {
        String sql = "SELECT * FROM Spare_Part "
                + "WHERE Part_Name LIKE ? OR Part_Number LIKE ? OR Part_ID IN "
                + "(SELECT c.Part_ID FROM Part_Compatibility c JOIN Car_Model m ON c.Model_ID = m.Model_ID "
                + "WHERE m.Model_Name LIKE ?) "
                + "ORDER BY Part_ID";
        String search = "%" + txtSearch.getText() + "%";

        table.getItems().clear();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setString(1, search);
            stmt.setString(2, search);
            stmt.setString(3, search);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                table.getItems().add(new Part(rs.getInt("Part_ID"), rs.getString("Part_Number"),
                        rs.getString("Part_Name"), rs.getString("Manufacturer"), rs.getString("Part_Type"),
                        rs.getDouble("Purchase_Price"), rs.getDouble("Selling_Price"),
                        rs.getInt("Minimum_Quantity")));
            }
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }

    private void addPart() {
        if (!checkFields()) {
            return;
        }
        String sql = "INSERT INTO Spare_Part (Part_Number, Part_Name, Manufacturer, Part_Type, "
                + "Purchase_Price, Selling_Price, Minimum_Quantity) VALUES (?, ?, ?, ?, ?, ?, ?)";
        String inventorySql = "INSERT INTO Inventory (Part_ID, Branch_ID, Location_Type, Quantity) "
                + "SELECT ?, Branch_ID, ?, 0 FROM Branch";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
             PreparedStatement inventoryStmt = con.prepareStatement(inventorySql)) {
            stmt.setString(1, txtNumber.getText());
            stmt.setString(2, txtName.getText());
            stmt.setString(3, txtManufacturer.getText());
            stmt.setString(4, cmbType.getValue());
            stmt.setDouble(5, Double.parseDouble(txtPurchasePrice.getText()));
            stmt.setDouble(6, Double.parseDouble(txtSellingPrice.getText()));
            stmt.setInt(7, Integer.parseInt(txtMinimum.getText()));
            stmt.executeUpdate();

            ResultSet keys = stmt.getGeneratedKeys();
            keys.next();
            inventoryStmt.setInt(1, keys.getInt(1));
            inventoryStmt.setString(2, "Warehouse");
            inventoryStmt.executeUpdate();
            inventoryStmt.setString(2, "Shop");
            inventoryStmt.executeUpdate();

            clearFields();
            loadParts();
        } catch (NumberFormatException e) {
            Helper.showError("Prices and minimum must be numbers");
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }

    private void updatePart() {
        Part part = table.getSelectionModel().getSelectedItem();
        if (part == null) {
            Helper.showError("Select a part first");
            return;
        }
        if (!checkFields()) {
            return;
        }
        String sql = "UPDATE Spare_Part SET Part_Number = ?, Part_Name = ?, Manufacturer = ?, Part_Type = ?, "
                + "Purchase_Price = ?, Selling_Price = ?, Minimum_Quantity = ? WHERE Part_ID = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            double purchasePrice = Double.parseDouble(txtPurchasePrice.getText());
            double sellingPrice = Double.parseDouble(txtSellingPrice.getText());
            boolean priceChanged = purchasePrice != part.getPurchasePrice() || sellingPrice != part.getSellingPrice();
            if (priceChanged && !CurrentUser.role.equals("Manager")) {
                Helper.showError("Only the manager can change prices");
                return;
            }
            stmt.setString(1, txtNumber.getText());
            stmt.setString(2, txtName.getText());
            stmt.setString(3, txtManufacturer.getText());
            stmt.setString(4, cmbType.getValue());
            stmt.setDouble(5, purchasePrice);
            stmt.setDouble(6, sellingPrice);
            stmt.setInt(7, Integer.parseInt(txtMinimum.getText()));
            stmt.setInt(8, part.getId());
            stmt.executeUpdate();
            clearFields();
            loadParts();
        } catch (NumberFormatException e) {
            Helper.showError("Prices and minimum must be numbers");
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }

    private void deletePart() {
        Part part = table.getSelectionModel().getSelectedItem();
        if (part == null) {
            Helper.showError("Select a part first");
            return;
        }
        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt1 = con.prepareStatement("DELETE FROM Inventory WHERE Part_ID = ?");
             PreparedStatement stmt2 = con.prepareStatement("DELETE FROM Spare_Part WHERE Part_ID = ?")) {
            con.setAutoCommit(false);
            try {
                stmt1.setInt(1, part.getId());
                stmt1.executeUpdate();
                stmt2.setInt(1, part.getId());
                stmt2.executeUpdate();
                con.commit();
            } catch (Exception e) {
                con.rollback();
                Helper.showError("This part is used in invoices, you cannot delete it");
            }
            clearFields();
            loadParts();
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }

    private boolean checkFields() {
        if (txtNumber.getText().isEmpty() || txtName.getText().isEmpty() || txtManufacturer.getText().isEmpty()
                || cmbType.getValue() == null) {
            Helper.showError("Fill all the fields");
            return false;
        }
        return true;
    }

    private void fillFields() {
        Part part = table.getSelectionModel().getSelectedItem();
        if (part != null) {
            txtNumber.setText(part.getNumber());
            txtName.setText(part.getName());
            txtManufacturer.setText(part.getManufacturer());
            cmbType.setValue(part.getType());
            txtPurchasePrice.setText(part.getPurchasePrice() + "");
            txtSellingPrice.setText(part.getSellingPrice() + "");
            txtMinimum.setText(part.getMinimum() + "");
        }
    }

    private void clearFields() {
        txtNumber.clear();
        txtName.clear();
        txtManufacturer.clear();
        cmbType.setValue(null);
        txtPurchasePrice.clear();
        txtSellingPrice.clear();
        txtMinimum.clear();
        table.getSelectionModel().clearSelection();
    }
}
