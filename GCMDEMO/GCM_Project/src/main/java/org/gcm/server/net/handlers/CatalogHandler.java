package org.gcm.server.net.handlers;

import org.gcm.common.Message;
import org.gcm.common.dto.TourDto;
import org.gcm.common.enums.MessageType;
import org.gcm.common.ocsf.ConnectionToClient;
import org.gcm.server.service.CatalogService;
import org.gcm.common.dto.CityDto;
import java.util.List;
import org.gcm.common.dto.CustomerPickDto;



import java.util.Map;

public class CatalogHandler {

    private final CatalogService catalogService;

    public CatalogHandler(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    public void handleGetCatalog(Message request, ConnectionToClient client) {
        HandlerUtil.safeSend(client,
                new Message(MessageType.GET_CATALOG_RESPONSE, catalogService.getCatalog())
        );
    }

    public void handleGetCityTours(Message request, ConnectionToClient client) {
        if (request.getData() instanceof Long) {
            HandlerUtil.safeSend(client,
                    new Message(MessageType.GET_CITY_TOURS_RESPONSE,
                            catalogService.getCityTours((Long) request.getData(), null))
            );
        } else if (request.getData() instanceof Object[]) {
            Object[] params = (Object[]) request.getData();
            HandlerUtil.safeSend(client,
                    new Message(MessageType.GET_CITY_TOURS_RESPONSE,
                            catalogService.getCityTours((Long) params[0], (Long) params[1]))
            );
        }
    }

    public void handleGetCityPois(Message request, ConnectionToClient client) {
        Long cityIdForPois = (Long) request.getData();
        HandlerUtil.safeSend(client,
                new Message(MessageType.GET_CITY_POIS_RESPONSE, catalogService.getCityPois(cityIdForPois))
        );
    }

    public void handleAddTour(Message request, ConnectionToClient client) {
        TourDto tourDto = (TourDto) request.getData();
        catalogService.addTour(tourDto);
        HandlerUtil.safeSend(client, new Message(MessageType.ADD_TOUR_RESPONSE, true));
    }

    public void handleUpdateTour(Message request, ConnectionToClient client) {
        TourDto dtoToUpdate = (TourDto) request.getData();
        boolean ok = catalogService.updateTour(dtoToUpdate);
        HandlerUtil.safeSend(client, new Message(MessageType.UPDATE_TOUR_RESPONSE, ok));
    }
    public void handleGetToursCountPerCity(Message request, ConnectionToClient client) {
        try {
            Map<Long, Integer> counts = catalogService.getToursCountPerCity();
            HandlerUtil.safeSend(client,
                    new Message(MessageType.GET_TOURS_COUNT_PER_CITY_RESPONSE, counts));
        } catch (Exception e) {
            e.printStackTrace();
            HandlerUtil.safeSend(client,
                    new Message(MessageType.ERROR_RESPONSE, "Failed to load tours count: " + e.getMessage()));
        }
    }

    public void handleSearchCatalog(Message request, ConnectionToClient client) {
        try {
            String q = (request.getData() == null) ? "" : request.getData().toString().trim();

            if (q.isEmpty()) {
                HandlerUtil.safeSend(client,
                        new Message(MessageType.SEARCH_CATALOG_RESPONSE, catalogService.getCatalog()));
                return;
            }

            List<CityDto> results = catalogService.searchCatalog(q);
            HandlerUtil.safeSend(client,
                    new Message(MessageType.SEARCH_CATALOG_RESPONSE, results));

        } catch (Exception e) {
            e.printStackTrace();
            HandlerUtil.safeSend(client,
                    new Message(MessageType.ERROR_RESPONSE, "Search failed: " + e.getMessage()));
        }
    }
    public void handleSearchCustomers(Message request, ConnectionToClient client) {
        Object[] arr = (Object[]) request.getData();
        Long requesterId = (Long) arr[0];
        String q = (String) arr[1];

        List<CustomerPickDto> list = catalogService.searchCustomers(requesterId, q);

        HandlerUtil.safeSend(client,
                new Message(MessageType.SEARCH_CUSTOMERS_RESPONSE, list)
        );
    }



}
