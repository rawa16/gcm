package org.gcm.server.net.handlers;

import org.gcm.common.Message;
import org.gcm.common.enums.MessageType;
import org.gcm.common.ocsf.ConnectionToClient;
import org.gcm.server.entity.AppUser;
import org.gcm.server.repo.GcmRepository;
import org.gcm.server.service.PurchaseService;
import org.gcm.common.dto.CustomerCardDto;
import org.gcm.common.dto.EmployeeCardDto;
import org.gcm.server.service.UserService;


public class PurchaseHandler {

    private final GcmRepository repository;
    private final UserService userService = UserService.getInstance();


    public PurchaseHandler(GcmRepository repository) {
        this.repository = repository;
    }

    public void handlePurchase(Message request, ConnectionToClient client) {
        Object[] pData = (Object[]) request.getData();
        Long pUserId = (Long) pData[0];
        Long pTourId = (Long) pData[1];

        AppUser user = repository.findById(AppUser.class, pUserId);
        if (user == null) {
            HandlerUtil.safeSend(client, new Message(MessageType.ERROR_RESPONSE, "User not found"));
            return;
        }

        boolean success = purchaseService.purchaseTour(pUserId, pTourId);
        HandlerUtil.safeSend(client, new Message(MessageType.PURCHASE_TOUR_RESPONSE, success));
    }

    private final PurchaseService purchaseService = PurchaseService.getInstance();

    public void handlePurchaseReport(Message request, ConnectionToClient client) {
        try {
            Long userId = (Long) request.getData();  // מי הלקוחה

            HandlerUtil.safeSend(client,
                    new Message(
                            MessageType.GET_PURCHASE_REPORT_RESPONSE,
                            purchaseService.getPurchaseReport(userId)
                    )
            );
        } catch (Exception e) {
            e.printStackTrace();
            HandlerUtil.safeSend(client,
                    new Message(MessageType.ERROR_RESPONSE,
                            "Failed to load purchase report"));
        }
    }

    // data: Long customerId  (לקוחה רואה את עצמה)
    public void handleGetCustomerCard(Message request, ConnectionToClient client) {
        Long customerId = (Long) request.getData();
        CustomerCardDto dto = userService.getCustomerCardForSelf(customerId);
        HandlerUtil.safeSend(client, new Message(MessageType.GET_CUSTOMER_CARD_RESPONSE, dto));
    }

    // data: Object[]{managerId, customerId} (מנהלת רואה לקוחה)
    public void handleGetCustomerCardForManager(Message request, ConnectionToClient client) {
        Object[] arr = (Object[]) request.getData();
        Long managerId = (Long) arr[0];
        Long customerId = (Long) arr[1];

        CustomerCardDto dto = userService.getCustomerCardForManager(managerId, customerId);
        HandlerUtil.safeSend(client, new Message(MessageType.GET_CUSTOMER_CARD_RESPONSE, dto));
    }

    // data: Long employeeUserId
    public void handleGetEmployeeCard(Message request, ConnectionToClient client) {
        Long id = (Long) request.getData();
        EmployeeCardDto dto = userService.getEmployeeCard(id);
        HandlerUtil.safeSend(client, new Message(MessageType.GET_EMPLOYEE_CARD_RESPONSE, dto));
    }

}

