package org.gcm.client.ui.controllers;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.gcm.client.session.ClientSession;
import org.gcm.client.net.GcmClient;
import org.gcm.common.Message;
import org.gcm.common.dto.CityDto;
import org.gcm.common.dto.UserDto;
import org.gcm.common.enums.MessageType;
import java.io.IOException;
import java.util.List;
import java.util.Map;

public class CatalogController {

    @FXML private TilePane gridCities;
    @FXML private Label lblWelcome;
    @FXML private Label lblRole;
    @FXML private Button btnContentDashboard;
    @FXML private Button btnMessageBox;
    @FXML private javafx.scene.control.TextField tfSearch;
    public static CatalogController instance;
    @FXML private Button btnCustomerHistory;
    @FXML private Button btnMyCard;




    @FXML private java.util.Map<Long, Integer> getToursCountPerCity = new java.util.HashMap<>();
@FXML
    public void initialize() {
    instance = this;
        UserDto currentUser = ClientSession.getInstance().getUser();
        if (currentUser != null) {
            lblWelcome.setText(currentUser.getUsername());

            String role = currentUser.getRole();
            if (lblRole != null) lblRole.setText(role);

            boolean isWorker = "CONTENT_MANAGER".equalsIgnoreCase(role) || "CONTENT_WORKER".equalsIgnoreCase(role);
            boolean isManager = "ADMIN".equalsIgnoreCase(role) || "Manager".equalsIgnoreCase(role);
            boolean isCustomer = "CUSTOMER".equalsIgnoreCase(role);

            
            if (btnContentDashboard != null) {
                boolean canManageContent = isManager || isWorker;
                btnContentDashboard.setVisible(canManageContent);
                btnContentDashboard.setManaged(canManageContent);
            }

            if (btnMessageBox != null) {
                btnMessageBox.setVisible(isManager);
                btnMessageBox.setManaged(isManager);
            }
            if (btnCustomerHistory != null) {
                btnCustomerHistory.setVisible(isManager);
                btnCustomerHistory.setManaged(isManager);
            }


            if (btnMyCard != null) {
                btnMyCard.setVisible(isCustomer);
                btnMyCard.setManaged(isCustomer);
            }


            GcmClient.getInstance().sendRequest(new Message(MessageType.GET_TOURS_COUNT_PER_CITY, null));
        }

        loadRealCatalogData();
    }

    private void loadRealCatalogData() {
        new Thread(() -> {
            try {
                GcmClient.getInstance().sendRequest(new Message(MessageType.GET_CATALOG_REQUEST, null));
                Object response = GcmClient.getInstance().waitForResponse(5000);

                if (response instanceof Message) {
                    Message msg = (Message) response;
                    if (msg.getType() == MessageType.GET_CATALOG_RESPONSE) {
                        List<CityDto> cities = (List<CityDto>) msg.getData();
                        Platform.runLater(() -> displayCities(cities));
                    }
                }
                else if (response instanceof List) {
                    List<CityDto> cities = (List<CityDto>) response;
                    Platform.runLater(() -> displayCities(cities));
                }
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    private void displayCities(List<CityDto> cities) {
        gridCities.getChildren().clear();
        for (CityDto city : cities) {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/org/gcm/client/CityCard.fxml"));
                VBox card = loader.load();
                Map<Long, Integer> counts = GcmClient.getInstance().getToursCountPerCity();
                int count = (counts == null) ? 0 : counts.getOrDefault(city.getCityId(), 0);

                ((Label) card.lookup("#lblCityName")).setText(city.getCityName() + " (" + count + " tours)");
                ((Label) card.lookup("#lblCityDesc")).setText(city.getDescription());
                ((Button) card.lookup("#btnViewTours")).setOnAction(e -> handleViewCity(city));

                gridCities.getChildren().add(card);
            } catch (IOException e) { e.printStackTrace(); }
        }
    }

    private void handleViewCity(CityDto city) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/org/gcm/client/CityToursView.fxml"));
            javafx.scene.Parent root = loader.load();

            CityToursController controller = loader.getController();
            controller.setCityData(city);

            Stage stage = (Stage) gridCities.getScene().getWindow();
            stage.setScene(new Scene(root));
        } catch (IOException e) { e.printStackTrace(); }
    }

    @FXML public void handleLogout() {
        try {
            ClientSession.getInstance().logout();
            Stage stage = (Stage) gridCities.getScene().getWindow();
            stage.setScene(new Scene(FXMLLoader.load(getClass().getResource("/org/gcm/client/LoginView.fxml"))));
        } catch (IOException e) { e.printStackTrace(); }
    }

    @FXML public void openContentDashboard() {
        try {
            Stage stage = (Stage) gridCities.getScene().getWindow();
            stage.setScene(new Scene(FXMLLoader.load(getClass().getResource("/org/gcm/client/ContentDashboard.fxml"))));
        } catch (IOException e) { e.printStackTrace(); }
    }

    @FXML public void openMessageBox() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/org/gcm/client/ManagerRequestsView.fxml"));
            javafx.scene.Parent root = loader.load();
            

            Stage stage = (Stage) gridCities.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Manager Requests");

        } catch (IOException e) { e.printStackTrace(); }
    }
    @FXML
    private void handleRefresh() {
        new Thread(() -> {
            try {
                // 1) Ask server for counts (updates GcmClient map)
                GcmClient.getInstance().sendRequest(
                        new Message(MessageType.GET_TOURS_COUNT_PER_CITY, null)
                );
                GcmClient.getInstance().waitForResponse(5000);

                // 2) Ask server for catalog cities again (whatever your message type is)
                GcmClient.getInstance().sendRequest(
                        new Message(MessageType.GET_CATALOG_REQUEST, null)
                );
                Object resp = GcmClient.getInstance().waitForResponse(5000);

                // 3) Cast response to your cities list type
                @SuppressWarnings("unchecked")
                List<CityDto> cities = (List<CityDto>) resp;

                // 4) Redraw UI
                javafx.application.Platform.runLater(() -> displayCities(cities));

            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }





    @FXML
    private void handleSearch() {
        String q = (tfSearch == null || tfSearch.getText() == null) ? "" : tfSearch.getText().trim();

        new Thread(() -> {
            try {
                if (q.isEmpty()) {
                    GcmClient.getInstance().sendRequest(new Message(MessageType.GET_CATALOG_REQUEST, null));
                } else {
                    GcmClient.getInstance().sendRequest(new Message(MessageType.SEARCH_CATALOG_REQUEST, q));
                }

                Object resp = GcmClient.getInstance().waitForResponse(5000);

                @SuppressWarnings("unchecked")
                List<CityDto> cities = (List<CityDto>) resp;

                Platform.runLater(() -> displayCities(cities));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    @FXML
    public void openCustomerHistory() {
        try {
            Stage stage = (Stage) gridCities.getScene().getWindow();
            stage.setScene(new Scene(
                    FXMLLoader.load(getClass().getResource("/org/gcm/client/ManagerCustomerHistoryView.fxml"))
            ));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void openMyCard() {
        try {
            Stage stage = (Stage) gridCities.getScene().getWindow();
            stage.setScene(new Scene(
                    FXMLLoader.load(getClass().getResource("/org/gcm/client/CustomerCardView.fxml"))
            ));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }


}