package app;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class SuppliersScreen {

    private TableView<Supplier> table = new TableView<>();
    private TextField txtName = new TextField();
    private TextField txtAddress = new TextField();
    private TextField txtEmail = new TextField();
    private TextField txtPhone = new TextField();

    public VBox getView() {
        Label title = new Label("Suppliers");
        title.getStyleClass().add("title");

        Helper.addColumn(table, "ID", "id");
        Helper.addColumn(table, "Name", "name");
        Helper.addColumn(table, "Address", "address");
        Helper.addColumn(table, "Email", "email");
        Helper.addColumn(table, "Phone", "phone");
        table.setOnMouseClicked(e -> fillFields());

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Name"), txtName, new Label("Address"), txtAddress);
        grid.addRow(1, new Label("Email"), txtEmail, new Label("New phone"), txtPhone);

        Button btnAdd = new Button("Add");
        Button btnUpdate = new Button("Update");
        Button btnClear = new Button("Clear");
        btnAdd.setOnAction(e -> addSupplier());
        btnUpdate.setOnAction(e -> updateSupplier());
        btnClear.setOnAction(e -> clearFields());
        if (CurrentUser.role.equals("Owner")) {
            btnAdd.setDisable(true);
            btnUpdate.setDisable(true);
        }

        loadSuppliers();
        VBox view = new VBox(12, title, table, grid, new HBox(10, btnAdd, btnUpdate, btnClear));
        view.getStyleClass().add("page");
        return view;
    }

    private void loadSuppliers() {
        String sql = "SELECT s.Supplier_ID, s.Supplier_Name, s.Address, s.Email, MIN(h.Phone) AS Phone "
                + "FROM Supplier s LEFT JOIN Supplier_Phone h ON s.Supplier_ID = h.Supplier_ID "
                + "GROUP BY s.Supplier_ID, s.Supplier_Name, s.Address, s.Email ORDER BY s.Supplier_ID";

        table.getItems().clear();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                table.getItems().add(new Supplier(rs.getInt("Supplier_ID"), rs.getString("Supplier_Name"),
                        rs.getString("Address"), rs.getString("Email"), rs.getString("Phone")));
            }
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }

    private void addSupplier() {
        if (txtName.getText().isEmpty()) {
            Helper.showError("Enter the supplier name");
            return;
        }
        String sql = "INSERT INTO Supplier (Supplier_Name, Address, Email) VALUES (?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, txtName.getText());
            stmt.setString(2, txtAddress.getText());
            stmt.setString(3, txtEmail.getText());
            stmt.executeUpdate();
            ResultSet keys = stmt.getGeneratedKeys();
            keys.next();
            addPhone(con, keys.getInt(1));
            clearFields();
            loadSuppliers();
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }

    private void updateSupplier() {
        Supplier supplier = table.getSelectionModel().getSelectedItem();
        if (supplier == null || txtName.getText().isEmpty()) {
            Helper.showError("Select a supplier and enter the name");
            return;
        }
        String sql = "UPDATE Supplier SET Supplier_Name = ?, Address = ?, Email = ? WHERE Supplier_ID = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setString(1, txtName.getText());
            stmt.setString(2, txtAddress.getText());
            stmt.setString(3, txtEmail.getText());
            stmt.setInt(4, supplier.getId());
            stmt.executeUpdate();
            addPhone(con, supplier.getId());
            clearFields();
            loadSuppliers();
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }

    private void addPhone(Connection con, int supplierId) throws SQLException {
        if (txtPhone.getText().isEmpty()) {
            return;
        }
        String sql = "INSERT INTO Supplier_Phone (Supplier_ID, Phone) VALUES (?, ?)";
        try (PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, supplierId);
            stmt.setString(2, txtPhone.getText());
            stmt.executeUpdate();
        }
    }

    private void fillFields() {
        Supplier supplier = table.getSelectionModel().getSelectedItem();
        if (supplier != null) {
            txtName.setText(supplier.getName());
            txtAddress.setText(supplier.getAddress());
            txtEmail.setText(supplier.getEmail());
            txtPhone.clear();
        }
    }

    private void clearFields() {
        txtName.clear();
        txtAddress.clear();
        txtEmail.clear();
        txtPhone.clear();
        table.getSelectionModel().clearSelection();
    }
}
