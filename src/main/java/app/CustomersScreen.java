package app;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class CustomersScreen {

    private TableView<Customer> table = new TableView<>();
    private TextField txtName = new TextField();
    private ComboBox<String> cmbLevel = new ComboBox<>();
    private TextField txtPhone = new TextField();
    private TextField txtAmount = new TextField();

    public VBox getView() {
        Label title = new Label("Customers");
        title.getStyleClass().add("title");

        Helper.addColumn(table, "ID", "id");
        Helper.addColumn(table, "Name", "name");
        Helper.addColumn(table, "Level", "level");
        Helper.addColumn(table, "Phone", "phone");
        Helper.addColumn(table, "Debt", "debt");
        table.setOnMouseClicked(e -> fillFields());

        cmbLevel.getItems().addAll("Regular", "First-Class");
        cmbLevel.setValue("Regular");

        Button btnAdd = new Button("Add");
        Button btnUpdate = new Button("Update");
        Button btnPay = new Button("Add Payment");
        btnAdd.setOnAction(e -> addCustomer());
        btnUpdate.setOnAction(e -> updateCustomer());
        btnPay.setOnAction(e -> addPayment());
        if (CurrentUser.role.equals("Owner")) {
            btnAdd.setDisable(true);
            btnUpdate.setDisable(true);
            btnPay.setDisable(true);
        }

        loadCustomers();
        VBox view = new VBox(12, title, table,
                new HBox(10, new Label("Name"), txtName, new Label("Level"), cmbLevel,
                        new Label("New phone"), txtPhone, btnAdd, btnUpdate),
                new HBox(10, new Label("Payment amount"), txtAmount, btnPay));
        view.getStyleClass().add("page");
        return view;
    }

    private void loadCustomers() {
        String sql = "SELECT c.Customer_ID, c.Customer_Name, c.Customer_Level, MIN(h.Phone) AS Phone "
                + "FROM Customer c LEFT JOIN Customer_Phone h ON c.Customer_ID = h.Customer_ID "
                + "GROUP BY c.Customer_ID, c.Customer_Name, c.Customer_Level ORDER BY c.Customer_ID";

        table.getItems().clear();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("Customer_ID");
                table.getItems().add(new Customer(id, rs.getString("Customer_Name"),
                        rs.getString("Customer_Level"), rs.getString("Phone"), getDebt(con, id)));
            }
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }

    private double getDebt(Connection con, int customerId) throws SQLException {
        double sales = getSum(con, "SELECT SUM(d.Quantity * d.Unit_Price * (1 - s.Discount / 100)) "
                + "FROM Sale s JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID "
                + "WHERE s.Payment_Type = 'Credit' AND s.Customer_ID = ?", customerId);
        double returns = getSum(con, "SELECT SUM(r.Return_Quantity * d.Unit_Price * (1 - s.Discount / 100)) "
                + "FROM Sale s JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID "
                + "JOIN Sale_Return r ON d.Sale_ID = r.Sale_ID AND d.Part_ID = r.Part_ID "
                + "WHERE s.Payment_Type = 'Credit' AND s.Customer_ID = ?", customerId);
        double payments = getSum(con, "SELECT SUM(Amount) FROM Payment WHERE Customer_ID = ?", customerId);
        return Math.round((sales - returns - payments) * 100) / 100.0;
    }

    private double getSum(Connection con, String sql, int customerId) throws SQLException {
        try (PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, customerId);
            ResultSet rs = stmt.executeQuery();
            rs.next();
            return rs.getDouble(1);
        }
    }

    private void addCustomer() {
        if (txtName.getText().isEmpty()) {
            Helper.showError("Enter the customer name");
            return;
        }
        String sql = "INSERT INTO Customer (Customer_Name, Customer_Level) VALUES (?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, txtName.getText());
            stmt.setString(2, cmbLevel.getValue());
            stmt.executeUpdate();
            ResultSet keys = stmt.getGeneratedKeys();
            keys.next();
            addPhone(con, keys.getInt(1));
            clearFields();
            loadCustomers();
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }

    private void updateCustomer() {
        Customer customer = table.getSelectionModel().getSelectedItem();
        if (customer == null || txtName.getText().isEmpty()) {
            Helper.showError("Select a customer and enter the name");
            return;
        }
        String sql = "UPDATE Customer SET Customer_Name = ?, Customer_Level = ? WHERE Customer_ID = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setString(1, txtName.getText());
            stmt.setString(2, cmbLevel.getValue());
            stmt.setInt(3, customer.getId());
            stmt.executeUpdate();
            addPhone(con, customer.getId());
            clearFields();
            loadCustomers();
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }

    private void addPhone(Connection con, int customerId) throws SQLException {
        if (txtPhone.getText().isEmpty()) {
            return;
        }
        String sql = "INSERT INTO Customer_Phone (Customer_ID, Phone) VALUES (?, ?)";
        try (PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, customerId);
            stmt.setString(2, txtPhone.getText());
            stmt.executeUpdate();
        }
    }

    private void addPayment() {
        Customer customer = table.getSelectionModel().getSelectedItem();
        if (customer == null) {
            Helper.showError("Select a customer first");
            return;
        }
        String sql = "INSERT INTO Payment (Customer_ID, Payment_Date, Amount) VALUES (?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            double amount = Double.parseDouble(txtAmount.getText());
            if (amount <= 0 || amount > customer.getDebt()) {
                Helper.showError("The customer debt is " + customer.getDebt());
                return;
            }
            stmt.setInt(1, customer.getId());
            stmt.setString(2, LocalDate.now().toString());
            stmt.setDouble(3, amount);
            stmt.executeUpdate();
            txtAmount.clear();
            loadCustomers();
        } catch (NumberFormatException e) {
            Helper.showError("Amount must be a number");
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }

    private void fillFields() {
        Customer customer = table.getSelectionModel().getSelectedItem();
        if (customer != null) {
            txtName.setText(customer.getName());
            cmbLevel.setValue(customer.getLevel());
            txtPhone.clear();
        }
    }

    private void clearFields() {
        txtName.clear();
        cmbLevel.setValue("Regular");
        txtPhone.clear();
        table.getSelectionModel().clearSelection();
    }
}
