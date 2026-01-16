package org.gcm.server.service;

import org.gcm.common.dto.UserDto;
import org.gcm.server.repo.GcmRepository;
import org.gcm.server.entity.AppUser;
import org.gcm.server.entity.CustomerProfile;
import org.gcm.common.dto.CustomerCardDto;
import org.gcm.common.dto.EmployeeCardDto;
import org.gcm.common.dto.PurchaseReportDto;

import java.util.List;


public class UserService {
    private static UserService instance;
    private GcmRepository repository;

    private UserService() {
        this.repository = GcmRepository.getInstance();
    }

    public static UserService getInstance() {
        if (instance == null) instance = new UserService();
        return instance;
    }

    public UserDto login(String username, String password) {
        AppUser user = repository.findUserByUsername(username);

        if (user != null && user.getPassword().equals(password)) {
            return new UserDto(user.getUserId(), user.getUsername(), user.getEmail(), user.getRole());
        }
        return null;
    }

    public boolean register(String username, String password, String email, String first, String last, String phone) {
        if (repository.findUserByUsername(username) != null) return false;

        AppUser user = new AppUser(username, password, email, "CUSTOMER", phone);
        if (repository.save(user)) {
            CustomerProfile profile = new CustomerProfile(user.getUserId(), first, last);
            repository.save(profile);
            return true;
        }
        return false;
    }
    public CustomerCardDto getCustomerCardForSelf(Long customerId) {
        Object[] base = repository.findCustomerCardBase(customerId);
        if (base == null) return null;

        // purchases של הלקוחה (כבר יש אצלך תשתית לדוח רכישות - תחברי לכאן)
        // אם כבר יש מתודה שמחזירה List<PurchaseReportDto> לפי userId -> השתמשי בה כאן.
        List<PurchaseReportDto> purchases = PurchaseService.getInstance().getPurchaseReport(customerId);


        return new CustomerCardDto(
                (Long) base[0],
                (String) base[2], (String) base[1],
                (String) base[3],
                purchases
        );
    }

    public CustomerCardDto getCustomerCardForManager(Long managerId, Long customerId) {
        AppUser manager = repository.findById(AppUser.class, managerId);
        if (manager == null) return null;

        String role = manager.getRole() == null ? "" : manager.getRole().toUpperCase();
        boolean isManager = role.equals("ADMIN") || role.equals("MANAGER");
        if (!isManager) return null;

        Object[] base = repository.findCustomerCardBase(customerId);
        if (base == null) return null;

        // מנהלת רואה *רק* purchases לפי מה שאמרת -> נחזיר purchases, ושאר שדות אפשר להשאיר/להחזיר גם.
        List<PurchaseReportDto> purchases = PurchaseService.getInstance().getPurchaseReport(customerId);


        return new CustomerCardDto(
                (Long) base[0],
                null, (String) base[1],
                // email - אם את רוצה שמנהלת לא תראה, תשאירי null
                null,   // phone - כנ"ל
                // firstName
                // lastName
                purchases
        );
    }

    public EmployeeCardDto getEmployeeCard(Long userId) {
        Object[] base = repository.findEmployeeCardBase(userId);
        if (base == null) return null;

        return new EmployeeCardDto(
                (Long) base[0],
                (String) base[1],
                (String) base[2],
                (String) base[3],
                (String) base[4],
                (String) base[5]
        );
    }

}