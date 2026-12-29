package app;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class MainScreen {

    private Stage stage = new Stage();
    private BorderPane root = new BorderPane();

    public void show() {
        Label lblUser = new Label(CurrentUser.name + " (" + CurrentUser.role + ")");
        lblUser.getStyleClass().add("user");

        Button btnParts = new Button("Spare Parts");
        Button btnInventory = new Button("Inventory");
        Button btnPurchases = new Button("Purchases");
        Button btnSales = new Button("Sales");
        Button btnCustomers = new Button("Customers");
        Button btnSuppliers = new Button("Suppliers");
        Button btnEmployees = new Button("Employees");
        Button btnReports = new Button("Reports");
        Button btnLogout = new Button("Logout");

        btnParts.setOnAction(e -> root.setCenter(new PartsScreen().getView()));
        btnInventory.setOnAction(e -> root.setCenter(new InventoryScreen().getView()));
        btnPurchases.setOnAction(e -> root.setCenter(new PurchasesScreen().getView()));
        btnSales.setOnAction(e -> root.setCenter(new SalesScreen().getView()));
        btnCustomers.setOnAction(e -> root.setCenter(new CustomersScreen().getView()));
        btnSuppliers.setOnAction(e -> root.setCenter(new SuppliersScreen().getView()));
        btnEmployees.setOnAction(e -> root.setCenter(new EmployeesScreen().getView()));
        btnEmployees.setDisable(!CurrentUser.role.equals("Owner"));
        btnReports.setOnAction(e -> root.setCenter(new ReportsScreen().getView()));
        btnReports.setDisable(CurrentUser.role.equals("Employee"));
        btnLogout.setOnAction(e -> {
            stage.close();
            new LoginScreen().start(new Stage());
        });

        VBox menu = new VBox(8, lblUser, btnParts, btnInventory, btnPurchases, btnSales, btnCustomers,
                btnSuppliers, btnEmployees, btnReports, btnLogout);
        menu.getStyleClass().add("menu");

        root.setLeft(menu);
        root.setCenter(new PartsScreen().getView());

        Scene scene = new Scene(root, 1100, 680);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
        stage.setTitle("Auto Spare Parts System");
        stage.setScene(scene);
        stage.show();
    }
}
