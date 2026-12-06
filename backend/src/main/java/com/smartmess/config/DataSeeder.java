package com.smartmess.config;

import com.smartmess.dto.billing.GenerateBillsRequest;
import com.smartmess.entity.Attendance;
import com.smartmess.entity.Customer;
import com.smartmess.entity.Payment;
import com.smartmess.entity.User;
import com.smartmess.entity.enums.*;
import com.smartmess.repository.AttendanceRepository;
import com.smartmess.repository.CustomerRepository;
import com.smartmess.repository.PaymentRepository;
import com.smartmess.repository.UserRepository;
import com.smartmess.service.BillingService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final AttendanceRepository attendanceRepository;
    private final PaymentRepository paymentRepository;
    private final BillingService billingService;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    public DataSeeder(UserRepository userRepository,
                      CustomerRepository customerRepository,
                      AttendanceRepository attendanceRepository,
                      PaymentRepository paymentRepository,
                      BillingService billingService,
                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.attendanceRepository = attendanceRepository;
        this.paymentRepository = paymentRepository;
        this.billingService = billingService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedEnabled) return;

        if (userRepository.count() == 0) {
            User owner = new User();
            owner.setUsername("owner");
            owner.setFullName("Rajesh Sharma");
            owner.setEmail("owner@smartmess.in");
            owner.setPasswordHash(passwordEncoder.encode("owner123"));
            owner.setRole(Role.OWNER);
            owner.setActive(true);
            userRepository.save(owner);

            User staff = new User();
            staff.setUsername("staff");
            staff.setFullName("Sunil Verma");
            staff.setEmail("staff@smartmess.in");
            staff.setPasswordHash(passwordEncoder.encode("staff123"));
            staff.setRole(Role.STAFF);
            staff.setActive(true);
            userRepository.save(staff);
        }

        if (customerRepository.count() > 0) {
            return;
        }

        LocalDate today = LocalDate.now();
        List<Customer> customers = new ArrayList<>();
        customers.add(createCustomer("MESS-0001", "Aarav Patel", Gender.MALE, "9820112233", "70.00", "1500.00", today.minusDays(75), CustomerStatus.ACTIVE, "Room 204, Sai Residency, Pune"));
        customers.add(createCustomer("MESS-0002", "Priya Deshmukh", Gender.FEMALE, "9820223344", "75.00", "2000.00", today.minusDays(60), CustomerStatus.ACTIVE, "Flat 12, Shanti Niketan, Pune"));
        customers.add(createCustomer("MESS-0003", "Rohan Kulkarni", Gender.MALE, "9820334455", "70.00", "500.00", today.minusDays(45), CustomerStatus.ACTIVE, "Hostel Block B, Room 18"));
        customers.add(createCustomer("MESS-0004", "Sneha Joshi", Gender.FEMALE, "9820445566", "65.00", "0.00", today.minusDays(40), CustomerStatus.ACTIVE, "Lane 4, Koregaon Park"));
        customers.add(createCustomer("MESS-0005", "Vikram Singh", Gender.MALE, "9820556677", "80.00", "1200.00", today.minusDays(35), CustomerStatus.ACTIVE, "MG Road PG, 2nd Floor"));
        customers.add(createCustomer("MESS-0006", "Neha Gupta", Gender.FEMALE, "9820667788", "70.00", "800.00", today.minusDays(25), CustomerStatus.ACTIVE, "Shivaji Nagar, Sector 3"));
        customers.add(createCustomer("MESS-0007", "Karan Mehta", Gender.MALE, "9820778899", "70.00", "0.00", today.minusDays(90), CustomerStatus.INACTIVE, "Moved to Mumbai"));
        customers = customerRepository.saveAll(customers);

        // Seed initial advance deposit records
        int idx = 1;
        for (Customer c : customers) {
            if (c.getAdvanceBalance().compareTo(BigDecimal.ZERO) > 0) {
                Payment adv = new Payment();
                adv.setReceiptNumber(String.format("RCP-INIT-%04d", idx++));
                adv.setCustomer(c);
                adv.setAmount(c.getAdvanceBalance());
                adv.setPaymentType(PaymentType.ADVANCE_DEPOSIT);
                adv.setPaymentMethod(PaymentMethod.UPI);
                adv.setPaymentDate(c.getJoiningDate());
                adv.setNotes("Initial advance deposit");
                adv.setRecordedBy("owner");
                paymentRepository.save(adv);
            }
        }

        // Seed attendance for previous month and current month up to yesterday
        YearMonth prevMonth = YearMonth.from(today).minusMonths(1);
        seedAttendanceForRange(customers, prevMonth.atDay(1), prevMonth.atEndOfMonth());
        if (today.getDayOfMonth() > 1) {
            seedAttendanceForRange(customers, today.withDayOfMonth(1), today.minusDays(1));
        }

        // Generate & approve previous month bills so Dashboard, Billing, Payments, and WhatsApp screens look rich immediately
        GenerateBillsRequest req = new GenerateBillsRequest();
        req.setYear(prevMonth.getYear());
        req.setMonth(prevMonth.getMonthValue());
        req.setAutoApplyAdvance(false);
        var prevBills = billingService.generateMonthlyBills(req);
        for (var b : prevBills) {
            billingService.approveBill(b.getId());
        }
    }

    private Customer createCustomer(String code, String name, Gender gender, String mobile,
                                    String price, String advance, LocalDate joiningDate,
                                    CustomerStatus status, String address) {
        Customer c = new Customer();
        c.setCustomerCode(code);
        c.setFullName(name);
        c.setGender(gender);
        c.setCountryCode("+91");
        c.setMobileNumber(mobile);
        c.syncFullMobile();
        c.setPricePerTiffin(new BigDecimal(price));
        c.setAdvanceBalance(new BigDecimal(advance));
        c.setJoiningDate(joiningDate);
        c.setStatus(status);
        c.setAddress(address);
        return c;
    }

    private void seedAttendanceForRange(List<Customer> customers, LocalDate start, LocalDate end) {
        List<Attendance> batch = new ArrayList<>();
        LocalDate d = start;
        while (!d.isAfter(end)) {
            int daySeed = d.getDayOfMonth();
            for (int i = 0; i < customers.size(); i++) {
                Customer c = customers.get(i);
                if (c.getStatus() != CustomerStatus.ACTIVE) continue;
                if (c.getJoiningDate().isAfter(d)) continue;

                Attendance lunch = new Attendance();
                lunch.setCustomer(c);
                lunch.setAttendanceDate(d);
                lunch.setMealSession(MealSession.LUNCH);
                lunch.setStatus(((daySeed + i) % 7 == 0) ? AttendanceStatus.ABSENT : AttendanceStatus.PRESENT);
                lunch.setMarkedBy("owner");
                batch.add(lunch);

                Attendance dinner = new Attendance();
                dinner.setCustomer(c);
                dinner.setAttendanceDate(d);
                dinner.setMealSession(MealSession.DINNER);
                dinner.setStatus(((daySeed + i) % 5 == 0) ? AttendanceStatus.ABSENT : AttendanceStatus.PRESENT);
                dinner.setMarkedBy("owner");
                batch.add(dinner);
            }
            d = d.plusDays(1);
        }
        attendanceRepository.saveAll(batch);
    }
}
