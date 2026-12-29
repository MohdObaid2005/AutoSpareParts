package app;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class InventoryScreen {

    private TableView<InventoryItem> table = new TableView<>();
    private ComboBox<String> cmbBranch = new ComboBox<>();
    private CheckBox chkLow = new CheckBox("Below minimum only");
    private ComboBox<String> cmbFrom = new ComboBox<>();
    private TextField txtQuantity = new TextField();

    public VBox getView() {
        Label title = new Label("Inventory");
        title.getStyleClass().add("title");

        Helper.fillCombo(cmbBranch, "SELECT Branch_ID, Branch_Name FROM Branch ORDER BY Branch_ID");
        if (!cmbBranch.getItems().isEmpty()) {
            cmbBranch.setValue(cmbBranch.getItems().get(0));
        }
        for (String branch : cmbBranch.getItems()) {
            if (branch.startsWith(CurrentUser.branchId + " - ")) {
                cmbBranch.setValue(branch);
            }
        }
        cmbBranch.setOnAction(e -> loadInventory());
        chkLow.setOnAction(e -> loadInventory());

        Helper.addColumn(table, "Part ID", "partId");
        Helper.addColumn(table, "Number", "number");
        Helper.addColumn(table, "Name", "name");
        Helper.addColumn(table, "Warehouse", "warehouse");
        Helper.addColumn(table, "Shop", "shop");
        Helper.addColumn(table, "Total", "total");
        Helper.addColumn(table, "Minimum", "minimum");

        cmbFrom.getItems().addAll("Warehouse", "Shop");
        cmbFrom.setValue("Warehouse");
        txtQuantity.setPromptText("Quantity");
        Button btnMove = new Button("Move");
        btnMove.setOnAction(e -> movePart());
        btnMove.setDisable(CurrentUser.role.equals("Owner"));

        if (cmbBranch.getValue() != null) {
            loadInventory();
        }
        VBox view = new VBox(12, title, new HBox(10, cmbBranch, chkLow), table,
                new HBox(10, new Label("Move selected part from"), cmbFrom, txtQuantity, btnMove));
        view.getStyleClass().add("page");
        return view;
    }

    private void loadInventory() {
        String sql = "SELECT p.Part_ID, p.Part_Number, p.Part_Name, p.Minimum_Quantity, "
                + "SUM(CASE WHEN i.Location_Type = 'Warehouse' THEN i.Quantity ELSE 0 END) AS Warehouse, "
                + "SUM(CASE WHEN i.Location_Type = 'Shop' THEN i.Quantity ELSE 0 END) AS Shop, "
                + "SUM(i.Quantity) AS Total "
                + "FROM Spare_Part p JOIN Inventory i ON p.Part_ID = i.Part_ID "
                + "WHERE i.Branch_ID = ? "
                + "GROUP BY p.Part_ID, p.Part_Number, p.Part_Name, p.Minimum_Quantity ";
        if (chkLow.isSelected()) {
            sql = sql + "HAVING SUM(i.Quantity) < p.Minimum_Quantity ";
        }
        sql = sql + "ORDER BY p.Part_ID";

        table.getItems().clear();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, Helper.getId(cmbBranch));
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                table.getItems().add(new InventoryItem(rs.getInt("Part_ID"), rs.getString("Part_Number"),
                        rs.getString("Part_Name"), rs.getInt("Warehouse"), rs.getInt("Shop"),
                        rs.getInt("Total"), rs.getInt("Minimum_Quantity")));
            }
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }

    private void movePart() {
        InventoryItem item = table.getSelectionModel().getSelectedItem();
        if (item == null) {
            Helper.showError("Select a part first");
            return;
        }
        if (Helper.getId(cmbBranch) != CurrentUser.branchId) {
            Helper.showError("You can move parts in your branch only");
            return;
        }
        int quantity;
        try {
            quantity = Integer.parseInt(txtQuantity.getText());
        } catch (NumberFormatException e) {
            Helper.showError("Quantity must be a number");
            return;
        }
        String from = cmbFrom.getValue();
        String to = from.equals("Warehouse") ? "Shop" : "Warehouse";
        int available = from.equals("Warehouse") ? item.getWarehouse() : item.getShop();
        if (quantity <= 0 || quantity > available) {
            Helper.showError("Available quantity is " + available);
            return;
        }

        String updateSql = "UPDATE Inventory SET Quantity = Quantity + ? "
                + "WHERE Part_ID = ? AND Branch_ID = ? AND Location_Type = ?";
        String transferSql = "INSERT INTO Stock_Transfer (Part_ID, Branch_ID, From_Location, Quantity, Transfer_Date) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement update = con.prepareStatement(updateSql);
             PreparedStatement transfer = con.prepareStatement(transferSql)) {
            con.setAutoCommit(false);
            try {
                update.setInt(1, -quantity);
                update.setInt(2, item.getPartId());
                update.setInt(3, CurrentUser.branchId);
                update.setString(4, from);
                update.executeUpdate();

                update.setInt(1, quantity);
                update.setString(4, to);
                update.executeUpdate();

                transfer.setInt(1, item.getPartId());
                transfer.setInt(2, CurrentUser.branchId);
                transfer.setString(3, from);
                transfer.setInt(4, quantity);
                transfer.setString(5, LocalDate.now().toString());
                transfer.executeUpdate();
                con.commit();
            } catch (Exception e) {
                con.rollback();
                Helper.showError(e.getMessage());
            }
            txtQuantity.clear();
            loadInventory();
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }
}
