package org.gcm.client.net;

import javafx.application.Platform;
import org.gcm.client.ui.controllers.EditTourController;
import org.gcm.common.Message;
import org.gcm.common.dto.PoiDto;
import org.gcm.common.enums.MessageType;
import org.gcm.common.ocsf.AbstractClient;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
public class GcmClient extends AbstractClient {

    private static GcmClient instance;
    public static EditTourController editTourController;
    private Object lastResponse;
    private boolean isWaitingForResponse = false;
    private Map<Long, Integer> toursCountByCity = new HashMap<>();

    private GcmClient(String host, int port) throws IOException {
        super(host, port);
        openConnection();
        System.out.println("Client connected to server on " + host + ":" + port);
    }
    public Map<Long, Integer> getToursCountPerCity() {
        return toursCountByCity;
    }

    public static void initialize(String host, int port) throws IOException {
        if (instance == null) {
            instance = new GcmClient(host, port);
        }
        GcmClient.getInstance().sendRequest(new Message(MessageType.GET_TOURS_COUNT_PER_CITY, null));

    }

    public static GcmClient getInstance() {
        return instance;
    }

    @Override
    protected void handleMessageFromServer(Object msg) {
        if (msg instanceof Message) {
            Message message = (Message) msg;
            System.out.println("📩 Response received: " + message.getType());

            switch (message.getType()) {
                case GET_CITY_POIS_RESPONSE:
                    if (editTourController != null) {
                        List<PoiDto> pois = (List<PoiDto>) message.getData();
                        Platform.runLater(() -> {
                            editTourController.setPoisList(pois);
                        });
                    }
                    break;
                case GET_TOURS_COUNT_PER_CITY_RESPONSE:
                    toursCountByCity = (Map<Long, Integer>) message.getData();
                    break;

            }

            lastResponse = message.getData();
            isWaitingForResponse = false;

        } else {
            System.out.println("Unknown message type received: " + msg.getClass());
        }
    }
    public void refreshToursCountPerCity() {
        sendRequest(new Message(MessageType.GET_TOURS_COUNT_PER_CITY, null));
    }

    public void sendRequest(Message message) {
        try {
            isWaitingForResponse = true;
            sendToServer(message);
        } catch (IOException e) {
            System.err.println("Failed to send message to server.");
            e.printStackTrace();
        }
    }

    public Object waitForResponse(long timeoutMs) {
        long start = System.currentTimeMillis();
        while (isWaitingForResponse) {
            if (System.currentTimeMillis() - start > timeoutMs) {
                isWaitingForResponse = false;
                throw new RuntimeException("Timeout waiting for server response.");
            }
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Interrupted while waiting for response", e);
            }
        }
        return lastResponse;
    }

}

