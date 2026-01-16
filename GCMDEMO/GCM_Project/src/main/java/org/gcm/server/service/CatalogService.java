package org.gcm.server.service;
import org.gcm.server.entity.MapEntity; // <--- CRITICAL
import org.gcm.common.dto.CityDto;
import org.gcm.common.dto.PoiDto;
import org.gcm.common.dto.TourDto;
import org.gcm.server.repo.GcmRepository;
import org.gcm.server.entity.*;
import org.hibernate.Session;
import org.hibernate.Transaction;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gcm.common.dto.CustomerPickDto;


public class CatalogService {
    private static CatalogService instance;
    private GcmRepository repository;

    private CatalogService() {
        repository = GcmRepository.getInstance();
    }

    public static CatalogService getInstance() {
        if (instance == null) instance = new CatalogService();
        return instance;
    }

    // --- GET CATALOG ---
    public List<CityDto> getCatalog() {
        List<City> cities = repository.findAll(City.class);
        List<CityDto> dtos = new ArrayList<>();
        for (City c : cities) {
            dtos.add(new CityDto(c.getCityId(), c.getCityName(), c.getCityDesc(), 0, 0.0, "$"));
        }
        return dtos;
    }
    public boolean updateTour(TourDto dto) {
        Transaction tx = null;

        try (Session session = repository.openSession()) {
            tx = session.beginTransaction();

            Tour tour = session.get(Tour.class, dto.getTourId());
            if (tour == null) return false;

            // update basic fields
            tour.setTourName(dto.getTourName());
            tour.setDescription(dto.getDescription());
            tour.setPrice(dto.getPrice());
            tour.setActive(true);

            // IMPORTANT: clear old stops (requires orphanRemoval=true on mapping)
            tour.getStops().clear();
            session.flush(); // force delete before inserting new ones

            // re-add stops in order
            int order = 1;
            for (Long poiId : dto.getPoiIds()) {
                Poi poi = session.get(Poi.class, poiId);
                if (poi == null) continue;

                TourStop ts = new TourStop();
                ts.setTour(tour);
                ts.setPoi(poi);
                ts.setStopOrder(order++);
                ts.setRecommendedMinutes(10); // or from dto list

                tour.getStops().add(ts);
            }

            tx.commit();
            return true;

        } catch (Exception e) {
            if (tx != null) tx.rollback();
            e.printStackTrace();
            return false;
        }
    }

    public Map<Long, Integer> getToursCountPerCity() {
        return repository.getToursCountPerCity();
    }


    public List<TourDto> getCityTours(Long cityId, Long userId) {
        List<Tour> tours = repository.findToursByCity(cityId);
        List<TourDto> dtos = new ArrayList<>();

        boolean isPrivileged = false;
        if (userId != null) {
            AppUser user = repository.findById(AppUser.class, userId);
            if (user != null && !user.getRole().equals("CUSTOMER")) isPrivileged = true;
        }

        for (Tour t : tours) {
            TourDto dto = new TourDto(t.getTourId(), t.getCityId(), t.getTourName(), t.getDescription(), t.getPrice(), "2h");

            boolean purchased = isPrivileged || (userId != null && repository.hasPurchased(userId, t.getTourId()));
            dto.setPurchased(purchased);

            List<String> names = new ArrayList<>();
            List<Long> ids = new ArrayList<>();

            if (t.getStops() != null) {
                for (TourStop stop : t.getStops()) {
                    if (stop.getPoi() != null) {
                        names.add(stop.getPoi().getPoiName()); // "Eiffel Tower"
                        ids.add(stop.getPoi().getPoiId());     // 101
                    }
                }
            }

            dto.setPoiNames(names);
            dto.setPoiIds(ids);

            dtos.add(dto);
        }
        return dtos;
    }


    public void addTour(TourDto tourDto) {
        Session session = repository.openSession();
        Transaction tx = null;

        try {
            tx = session.beginTransaction();

            Tour tourEntity = new Tour();
            tourEntity.setTourName(tourDto.getTourName());
            tourEntity.setDescription(tourDto.getDescription());
            tourEntity.setCityId(tourDto.getCityId());
            tourEntity.setPrice(tourDto.getPrice());

            if (tourDto.getPoiIds() != null && !tourDto.getPoiIds().isEmpty()) {
                int order = 1;
                for (Long poiId : tourDto.getPoiIds()) {
                    Poi poi = session.get(Poi.class, poiId);
                    if (poi != null) {

                        TourStop stop = new TourStop();
                        stop.setTour(tourEntity);
                        stop.setPoi(poi);
                        stop.setStopOrder(order++);
                        stop.setRecommendedMinutes(30);


                        tourEntity.getStops().add(stop);
                    }
                }
            }

            session.save(tourEntity);

            tx.commit();
            System.out.println("✅ Tour Saved with " + tourEntity.getStops().size() + " stops.");

        } catch (Exception e) {
            if (tx != null) tx.rollback();
            e.printStackTrace();
        } finally {
            session.close();
        }
    }
    public List<PoiDto> getCityPois(Long cityId) {
        List<Poi> pois = repository.findAll(Poi.class);
        List<PoiDto> dtos = new ArrayList<>();
        for (Poi p : pois) {
            if (p.getCityId().equals(cityId)) {
                dtos.add(new PoiDto(p.getPoiId(), p.getPoiName(), p.getDescription(), p.getLat(), p.getLng(), p.getCityId()));            }
        }
        return dtos;
    }

    // CatalogService.java

    public boolean addCity(CityDto dto) {
        Transaction tx = null;
        try (Session session = repository.openSession()) {
            tx = session.beginTransaction();

            City city = new City(dto.getCityName(), dto.getDescription());
            session.persist(city);

            tx.commit();
            return true;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            e.printStackTrace();
            return false;
        }
    }

    public boolean updateCity(Long cityId, CityDto dto) {
        Transaction tx = null;
        try (Session session = repository.openSession()) {
            tx = session.beginTransaction();

            City existing = session.get(City.class, cityId);
            if (existing == null) return false;

            existing.setCityName(dto.getCityName());
            existing.setCityDesc(dto.getDescription());

            tx.commit();
            return true;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            e.printStackTrace();
            return false;
        }
    }

    public boolean addPoi(PoiDto dto) {
        Transaction tx = null;
        try (Session session = repository.openSession()) {
            tx = session.beginTransaction();

            Poi poi = new Poi();
            poi.setPoiName(dto.getName());
            poi.setDescription(dto.getDescription());
            poi.setLat(dto.getLat());
            poi.setLng(dto.getLng());
            poi.setCityId(dto.getCityId());

            PoiCategory defaultCat = session.get(PoiCategory.class, 1L);
            if (defaultCat == null) return false;
            poi.setCategory(defaultCat);

            MapEntity defaultMap = session.get(MapEntity.class, 1L);
            if (defaultMap == null) return false;
            poi.setMap(defaultMap);

            session.persist(poi);

            tx.commit();
            return true;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            e.printStackTrace();
            return false;
        }
    }

    public boolean updatePoi(Long poiId, PoiDto dto) {
        Transaction tx = null;
        try (Session session = repository.openSession()) {
            tx = session.beginTransaction();

            Poi existing = session.get(Poi.class, poiId);
            if (existing == null) return false;

            existing.setPoiName(dto.getName());
            existing.setDescription(dto.getDescription());
            existing.setLat(dto.getLat());
            existing.setLng(dto.getLng());

            tx.commit();
            return true;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            e.printStackTrace();
            return false;
        }
    }

    public List<CityDto> searchCatalog(String q) {
        String needle = (q == null) ? "" : q.trim().toLowerCase();
        if (needle.isEmpty()) return getCatalog();

        // if you want to avoid huge result sets, enforce min length=2:
        // if (needle.length() < 2) return new ArrayList<>();

        String pattern = "%" + needle + "%";

        List<Long> idsFromCity = repository.findCityIdsByCityNameOrDescLike(pattern);
        List<Long> idsFromPoi  = repository.findCityIdsByPoiNameOrDescLike(pattern);

        java.util.LinkedHashSet<Long> merged = new java.util.LinkedHashSet<>();
        if (idsFromCity != null) merged.addAll(idsFromCity);
        if (idsFromPoi  != null) merged.addAll(idsFromPoi);

        List<Long> cityIds = new ArrayList<>(merged);
        if (cityIds.isEmpty()) return new ArrayList<>();

        List<City> cities = repository.findCitiesByIds(cityIds);

        Map<Long, Integer> poisCount = repository.countPoisByCityIds(cityIds);
        Map<Long, Integer> toursCount = repository.getToursCountPerCity(); // existing
        Map<Long, Integer> mapsCount = repository.countDistinctMapsByCityIds(cityIds);

        List<CityDto> out = new ArrayList<>();
        for (City c : cities) {
            int poiN  = (poisCount == null) ? 0 : poisCount.getOrDefault(c.getCityId(), 0);
            int tourN = (toursCount == null) ? 0 : toursCount.getOrDefault(c.getCityId(), 0);
            int mapN  = (mapsCount == null) ? 0 : mapsCount.getOrDefault(c.getCityId(), 0);

            // Build "map descriptions" from existing fields (provider+zoom)
            List<MapEntity> maps = repository.findDistinctMapsByCityId(c.getCityId());
            List<String> mapDescs = new ArrayList<>();
            if (maps != null) {
                for (MapEntity m : maps) {
                    if (m == null) continue;
                    String desc = (m.getProvider() == null ? "map" : m.getProvider()) + " (zoom=" + m.getZoom() + ")";
                    mapDescs.add(desc);
                }
            }

            String baseDesc = (c.getCityDesc() == null) ? "" : c.getCityDesc();
            String summary =
                    baseDesc
                            + "\n\nMaps: " + mapN
                            + "\nPOIs: " + poiN
                            + "\nTours: " + tourN
                            + (mapDescs.isEmpty() ? "" : ("\nMap details: " + String.join(" | ", mapDescs)));

            CityDto dto = new CityDto(
                    c.getCityId(),
                    c.getCityName(),
                    summary,
                    0,
                    0.0,
                    "$"
            );

            out.add(dto);
        }
        return out;
    }
    public List<CustomerPickDto> searchCustomers(Long requesterId, String query) {
        // הרשאה: רק מנהלת/אדמין (לפי אצלך)
        AppUser requester = repository.findById(AppUser.class, requesterId);
        if (requester == null) return null;

        String role = requester.getRole() == null ? "" : requester.getRole().toUpperCase();

        // התאימי אם אצלך מנהלת נקראת ADMIN / MANAGER
        boolean isManager = role.equals("ADMIN") || role.equals("MANAGER");
        if (!isManager) return null;

        List<Object[]> rows = repository.searchCustomersBasic(query, 20);

        List<CustomerPickDto> out = new ArrayList<>();
        for (Object[] r : rows) {
            out.add(new CustomerPickDto((Long) r[0], (String) r[1]));
        }
        return out;
    }




}