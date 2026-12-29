package app;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class LoginScreen extends Application {

    private TextField txtUsername = new TextField();
    private PasswordField txtPassword = new PasswordField();
    private Label lblMessage = new Label();

    @Override
    public void start(Stage stage) {
        Label title = new Label("Alam Al-Sayarat");
        title.getStyleClass().add("title");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setAlignment(Pos.CENTER);
        grid.addRow(0, new Label("Username"), txtUsername);
        grid.addRow(1, new Label("Password"), txtPassword);

        Button btnLogin = new Button("Login");
        btnLogin.setDefaultButton(true);
        btnLogin.setOnAction(e -> login(stage));

        VBox root = new VBox(15, title, grid, btnLogin, lblMessage);
        root.setAlignment(Pos.CENTER);

        Scene scene = new Scene(root, 400, 300);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
        stage.setTitle("Login");
        stage.setScene(scene);
        stage.show();
    }

    private void login(Stage stage) {
        String sql = "SELECT Employee_ID, Employee_Name, Role, Branch_ID FROM Employee "
                + "WHERE Username = ? AND Password = SHA2(?, 256)";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setString(1, txtUsername.getText());
            stmt.setString(2, txtPassword.getText());
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                CurrentUser.id = rs.getInt("Employee_ID");
                CurrentUser.name = rs.getString("Employee_Name");
                CurrentUser.role = rs.getString("Role");
                CurrentUser.branchId = rs.getInt("Branch_ID");
                stage.close();
                new MainScreen().show();
            } else {
                lblMessage.setText("Wrong username or password");
            }
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
    }
}
