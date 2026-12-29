package app;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class EmployeesScreen {

    private TableView<Employee> table = new TableView<>();
    private TextField txtName = new TextField();
    private TextField txtPhone = new TextField();
    private ComboBox<String> cmbBranch = new ComboBox<>();
    private TextField txtUsername = new TextField();
    private PasswordField txtPassword = new PasswordField();

    public VBox getView() {
        Label title = new Label("Employees");
        title.getStyleClass().add("title");

        Helper.addColumn(table, "ID", "id");
        Helper.addColumn(table, "Name", "name");
        Helper.addColumn(table, "Phone", "phone");
        Helper.addColumn(table, "Branch", "branch");
        Helper.addColumn(table, "Role", "role");
        Helper.addColumn(table, "Username", "username");
        table.setOnMouseClicked(e -> fillFields());

        Helper.fillCombo(cmbBranch, "SELECT Branch_ID, Branch_Name FROM Branch ORDER BY Branch_ID");
        txtPassword.setPromptText("Empty = no change");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Name"), txtName, new Label("Phone"), txtPhone, new Label("Branch"), cmbBranch);
        grid.addRow(1, new Label("Username"), txtUsername, new Label("Password"), txtPassword);

        Button btnAdd = new Button("Add");
        Button btnUpdate = new Button("Update");
        Button btnManager = new Button("Make Manager");
        Button btnClear = new Button("Clear");
        btnAdd.setOnAction(e -> addEmployee());
        btnUpdate.setOnAction(e -> updateEmployee());
        btnManager.setOnAction(e -> makeManager());
        btnClear.setOnAction(e -> clearFields());

        loadEmployees();
        VBox view = new VBox(12, title, table, grid, new HBox(10, btnAdd, btnUpdate, btnManager, btnClear));
        view.getStyleClass().add("page");
        return view;
    }

    private void loadEmployees() {
        String sql = "SELECT e.Employee_ID, e.Employee_Name, e.Phone, b.Branch_Name, e.Role, e.Username "
                + "FROM Employee e JOIN Branch b ON e.Branch_ID = b.Branch_ID ORDER BY e.Employee_ID";

        table.getItems().clear();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                table.getItems().add(new Employee(rs.getInt("Employee_ID"), rs.getString("Employee_Name"),
                        rs.getString("Phone"), rs.getString("Branch_Name"), rs.getString("Role"),
                        rs.getString("Username")));
            }
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }

    private void addEmployee() {
        if (!checkFields()) {
            return;
        }
        if (txtPassword.getText().isEmpty()) {
            Helper.showError("Enter a password");
            return;
        }
        String sql = "INSERT INTO Employee (Employee_Name, Phone, Branch_ID, Role, Username, Password) "
                + "VALUES (?, ?, ?, 'Employee', ?, SHA2(?, 256))";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setString(1, txtName.getText());
            stmt.setString(2, txtPhone.getText());
            stmt.setInt(3, Helper.getId(cmbBranch));
            stmt.setString(4, txtUsername.getText());
            stmt.setString(5, txtPassword.getText());
            stmt.executeUpdate();
            clearFields();
            loadEmployees();
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }

    private void updateEmployee() {
        Employee employee = table.getSelectionModel().getSelectedItem();
        if (employee == null) {
            Helper.showError("Select an employee first");
            return;
        }
        if (!checkFields()) {
            return;
        }
        if (employee.getRole().equals("Manager") && !cmbBranch.getValue().endsWith(employee.getBranch())) {
            Helper.showError("Choose another manager for this branch first");
            return;
        }
        String sql = "UPDATE Employee SET Employee_Name = ?, Phone = ?, Branch_ID = ?, Username = ? "
                + "WHERE Employee_ID = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setString(1, txtName.getText());
            stmt.setString(2, txtPhone.getText());
            stmt.setInt(3, Helper.getId(cmbBranch));
            stmt.setString(4, txtUsername.getText());
            stmt.setInt(5, employee.getId());
            stmt.executeUpdate();
            if (!txtPassword.getText().isEmpty()) {
                changePassword(con, employee.getId());
            }
            clearFields();
            loadEmployees();
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }

    private void changePassword(Connection con, int employeeId) throws SQLException {
        String sql = "UPDATE Employee SET Password = SHA2(?, 256) WHERE Employee_ID = ?";
        try (PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setString(1, txtPassword.getText());
            stmt.setInt(2, employeeId);
            stmt.executeUpdate();
        }
    }

    private void makeManager() {
        Employee employee = table.getSelectionModel().getSelectedItem();
        if (employee == null) {
            Helper.showError("Select an employee first");
            return;
        }
        String oldSql = "UPDATE Employee SET Role = 'Employee' WHERE Role = 'Manager' AND Branch_ID = "
                + "(SELECT Branch_ID FROM Branch WHERE Branch_Name = ?)";
        String newSql = "UPDATE Employee SET Role = 'Manager' WHERE Employee_ID = ?";
        String branchSql = "UPDATE Branch SET Manager_ID = ? WHERE Branch_Name = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement oldManager = con.prepareStatement(oldSql);
             PreparedStatement newManager = con.prepareStatement(newSql);
             PreparedStatement branch = con.prepareStatement(branchSql)) {
            con.setAutoCommit(false);
            try {
                oldManager.setString(1, employee.getBranch());
                oldManager.executeUpdate();
                newManager.setInt(1, employee.getId());
                newManager.executeUpdate();
                branch.setInt(1, employee.getId());
                branch.setString(2, employee.getBranch());
                branch.executeUpdate();
                con.commit();
            } catch (Exception e) {
                con.rollback();
                Helper.showError(e.getMessage());
            }
            clearFields();
            loadEmployees();
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }

    private boolean checkFields() {
        if (txtName.getText().isEmpty() || txtUsername.getText().isEmpty() || cmbBranch.getValue() == null) {
            Helper.showError("Enter the name, branch and username");
            return false;
        }
        return true;
    }

    private void fillFields() {
        Employee employee = table.getSelectionModel().getSelectedItem();
        if (employee != null) {
            txtName.setText(employee.getName());
            txtPhone.setText(employee.getPhone());
            txtUsername.setText(employee.getUsername());
            txtPassword.clear();
            for (String branch : cmbBranch.getItems()) {
                if (branch.endsWith(employee.getBranch())) {
                    cmbBranch.setValue(branch);
                }
            }
        }
    }

    private void clearFields() {
        txtName.clear();
        txtPhone.clear();
        cmbBranch.setValue(null);
        txtUsername.clear();
        txtPassword.clear();
        table.getSelectionModel().clearSelection();
    }
}
