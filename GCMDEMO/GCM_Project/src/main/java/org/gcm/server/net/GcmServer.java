package org.gcm.server.net;

import org.gcm.common.Message;
import org.gcm.common.enums.MessageType;
import org.gcm.common.ocsf.AbstractServer;
import org.gcm.common.ocsf.ConnectionToClient;
import org.gcm.server.net.handlers.*;
import org.gcm.server.repo.GcmRepository;
import org.gcm.server.service.*;

public class GcmServer extends AbstractServer {

    private final GcmRepository repository;
    private final UserService userService;
    private final CatalogService catalogService;
    private final RequestService requestService;
    private final MapService mapService;
    private StatisticsService statisticsService;
    private final StatisticsHandler statisticsHandler = new StatisticsHandler(StatisticsService.getInstance());
    private final AuthHandler authHandler;
    private final CatalogHandler catalogHandler;
    private final RequestHandler requestHandler;
    private final MapHandler mapHandler;
    private final PurchaseHandler purchaseHandler;
    private final CustomerCardHandler customerCardHandler;


    public GcmServer(int port) {
        super(port);

        this.repository = GcmRepository.getInstance();


        this.userService = UserService.getInstance();
        this.catalogService = CatalogService.getInstance();
        this.requestService = RequestService.getInstance();
        this.mapService = MapService.getInstance();
        this.statisticsService = StatisticsService.getInstance();

        this.authHandler = new AuthHandler(userService);
        this.catalogHandler = new CatalogHandler(catalogService);
        this.requestHandler = new RequestHandler(requestService);
        this.mapHandler = new MapHandler(mapService, repository);
        this.purchaseHandler = new PurchaseHandler(repository);
        this.customerCardHandler = new CustomerCardHandler(CustomerCardService.getInstance());


        System.out.println("🚀 Server initialized with Repository.");
    }

    @Override
    protected void handleMessageFromClient(Object msg, ConnectionToClient client) {
        if (!(msg instanceof Message)) return;
        Message request = (Message) msg;

        System.out.println("📩 Request: " + request.getType());

        try {
            switch (request.getType()) {

                case LOGIN_REQUEST -> authHandler.handle(request, client);
                case REGISTER_REQUEST -> authHandler.handle(request, client);
                case GET_CATALOG_REQUEST -> catalogHandler.handleGetCatalog(request, client);
                case GET_CITY_TOURS -> catalogHandler.handleGetCityTours(request, client);
                case GET_CITY_POIS -> catalogHandler.handleGetCityPois(request, client);
                case ADD_TOUR_REQUEST -> catalogHandler.handleAddTour(request, client);
                case UPDATE_TOUR_REQUEST -> catalogHandler.handleUpdateTour(request, client);
                case WORKER_UPDATE_REQUEST -> requestHandler.handleWorkerUpdate(request, client);
                case GET_PENDING_REQUESTS -> requestHandler.handleGetPending(request, client);
                case APPROVE_REQUEST -> requestHandler.handleApprove(request, client);
                case REJECT_REQUEST -> requestHandler.handleReject(request, client);
                case ADD_CITY_REQUEST -> requestHandler.handleAddCityRequest(request, client);
                case UPDATE_CITY_REQUEST -> requestHandler.handleUpdateCityRequest(request, client);
                case DELETE_CITY_REQUEST -> requestHandler.handleDeleteCityRequest(request, client);
                case ADD_POI_REQUEST -> requestHandler.handleAddPoiRequest(request, client);
                case GET_MAP_REQUEST -> mapHandler.handleGetMap(request, client);
                case PURCHASE_TOUR_REQUEST -> purchaseHandler.handlePurchase(request, client);
                case GET_PURCHASE_REPORT -> purchaseHandler.handlePurchaseReport(request, client);
                case GET_DAILY_STATISTICS_REQUEST -> statisticsHandler.handle(request, client);
                case GET_TOURS_COUNT_PER_CITY -> catalogHandler.handleGetToursCountPerCity(request, client);
                case SEARCH_CATALOG_REQUEST -> catalogHandler.handleSearchCatalog(request, client);
                case GET_ALL_CUSTOMERS_REQUEST -> customerCardHandler.handleGetAllCustomers(request, client);


                case GET_CUSTOMER_CARD_REQUEST -> {
                    // אם זה Long -> לקוחה
                    if (request.getData() instanceof Long) {
                        purchaseHandler.handleGetCustomerCard(request, client);
                    } else {
                        // Object[]{managerId, customerId}
                        purchaseHandler.handleGetCustomerCardForManager(request, client);
                    }
                }
                case UPDATE_CUSTOMER_CARD_REQUEST -> customerCardHandler.handleUpdateCard(request, client);
                case GET_EMPLOYEE_CARD_REQUEST -> purchaseHandler.handleGetEmployeeCard(request, client);


                default -> System.out.println("Unknown Request: " + request.getType());
            }
        } catch (Exception e) {
            e.printStackTrace();
            HandlerUtil.safeSend(client, new Message(MessageType.ERROR_RESPONSE, "Server Error: " + e.getMessage()));
        }
    }

    @Override
    protected void serverStarted() { System.out.println("✅ Server listening on port " + getPort()); }

    @Override
    protected void serverStopped() { System.out.println("🛑 Server stopped."); }

    @Override
    protected void clientConnected(ConnectionToClient client) { System.out.println("➕ Client connected."); }
}
