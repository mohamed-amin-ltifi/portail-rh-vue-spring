package com.portail.employes.config;

import com.portail.employes.model.*;
import com.portail.employes.repository.AnnouncementRepository;
import com.portail.employes.repository.AppUserRepository;
import com.portail.employes.repository.DepartmentRepository;
import com.portail.employes.repository.EmployeeRepository;
import com.portail.employes.repository.LeaveRequestRepository;
import com.portail.employes.repository.NotificationRepository;
import com.portail.employes.service.WorkingDays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;

/**
 * Inserts demo data on first start when the database is empty. Disable with app.seed-data=false.
 * Demo accounts: admin / admin123 (RH), sarah.benali / employe123 and thomas.martin / employe123.
 */
@Component
@ConditionalOnProperty(name = "app.seed-data", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final AppUserRepository userRepository;
    private final LeaveRequestRepository leaveRepository;
    private final AnnouncementRepository announcementRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private int sequence = 1;

    public DataSeeder(DepartmentRepository departmentRepository, EmployeeRepository employeeRepository,
                      AppUserRepository userRepository, LeaveRequestRepository leaveRepository,
                      AnnouncementRepository announcementRepository, NotificationRepository notificationRepository,
                      PasswordEncoder passwordEncoder, Clock clock) {
        this.announcementRepository = announcementRepository;
        this.notificationRepository = notificationRepository;
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.leaveRepository = leaveRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (departmentRepository.count() == 0) {
            seedDirectory();
        }
        if (userRepository.count() == 0) {
            seedAccountsAndLeaves();
        }
        if (announcementRepository.count() == 0) {
            seedAnnouncements();
        }
    }

    private void seedAnnouncements() {
        LocalDateTime now = LocalDateTime.now(clock);
        announcement("Bienvenue sur le nouveau portail RH", AnnouncementCategory.INFO, true, now.minusDays(6),
                "Le portail RH remplace les formulaires papier. Vous pouvez désormais poser vos congés, suivre votre "
                        + "solde et consulter l'annuaire de l'entreprise en ligne. Pensez à changer votre mot de passe "
                        + "lors de votre première connexion.");
        announcement("Soirée de fin d'année le 18 décembre", AnnouncementCategory.EVENT, false, now.minusDays(3),
                "Toute l'équipe est conviée à la soirée de fin d'année, à partir de 19 h dans les locaux. "
                        + "Merci de confirmer votre présence auprès des RH avant le 12 décembre.");
        announcement("Rappel : posez vos congés de fin d'année", AnnouncementCategory.HR, false, now.minusDays(2),
                "Les demandes de congés pour la période des fêtes doivent être déposées au plus tard deux semaines "
                        + "à l'avance afin de garantir la continuité de service.");
        announcement("Maintenance du VPN samedi matin", AnnouncementCategory.IT, false, now.minusDays(1),
                "Le VPN sera indisponible samedi de 8 h à 12 h pour une mise à jour de sécurité.");
    }

    private void announcement(String title, AnnouncementCategory category, boolean pinned, LocalDateTime at, String content) {
        Announcement a = new Announcement();
        a.setTitle(title);
        a.setContent(content);
        a.setCategory(category);
        a.setPinned(pinned);
        a.setAuthorUsername("admin");
        a.setAuthorName("Camille Dubois");
        a.setCreatedAt(at);
        announcementRepository.save(a);
    }

    private void seedDirectory() {
        Department it = departmentRepository.save(new Department("Informatique", "Développement et infrastructure"));
        Department rh = departmentRepository.save(new Department("Ressources humaines", "Recrutement et gestion du personnel"));
        Department fin = departmentRepository.save(new Department("Finance", "Comptabilité et contrôle de gestion"));
        Department com = departmentRepository.save(new Department("Commercial", "Ventes et relation client"));

        employee("Sarah", "Benali", "Développeuse full-stack", "48000", "2021-03-15", EmployeeStatus.ACTIVE, it);
        employee("Thomas", "Martin", "Architecte logiciel", "62000", "2018-09-01", EmployeeStatus.ACTIVE, it);
        employee("Yasmine", "Haddad", "Ingénieure DevOps", "52000", "2022-01-10", EmployeeStatus.ON_LEAVE, it);
        employee("Lucas", "Bernard", "Développeur back-end", "45000", "2023-06-05", EmployeeStatus.ACTIVE, it);
        employee("Camille", "Dubois", "Responsable RH", "50000", "2019-04-22", EmployeeStatus.ACTIVE, rh);
        employee("Karim", "Mansour", "Chargé de recrutement", "38000", "2022-11-14", EmployeeStatus.ACTIVE, rh);
        employee("Julie", "Moreau", "Contrôleuse de gestion", "47000", "2020-02-03", EmployeeStatus.ACTIVE, fin);
        employee("Antoine", "Petit", "Comptable", "39000", "2017-07-19", EmployeeStatus.INACTIVE, fin);
        employee("Inès", "Lefèvre", "Commerciale grands comptes", "44000", "2021-10-11", EmployeeStatus.ACTIVE, com);
        employee("Mehdi", "Rousseau", "Directeur commercial", "70000", "2016-05-30", EmployeeStatus.ACTIVE, com);
        employee("Léa", "Garnier", "Chargée de clientèle", "34000", "2024-02-26", EmployeeStatus.ACTIVE, com);
        employee("Nicolas", "Fontaine", "Stagiaire développement", null, "2025-09-01", EmployeeStatus.ACTIVE, it);
        log.info("Annuaire de démonstration inséré");
    }

    private void seedAccountsAndLeaves() {
        Employee camille = byEmail("camille.dubois@entreprise.fr");
        userRepository.save(new AppUser("admin", passwordEncoder.encode("admin123"), Role.ADMIN, camille));
        Employee sarah = byEmail("sarah.benali@entreprise.fr");
        Employee thomas = byEmail("thomas.martin@entreprise.fr");
        userRepository.save(new AppUser("sarah.benali", passwordEncoder.encode("employe123"), Role.EMPLOYEE, sarah));
        userRepository.save(new AppUser("thomas.martin", passwordEncoder.encode("employe123"), Role.EMPLOYEE, thomas));

        LocalDate today = LocalDate.now(clock);
        LocalDate nextMonday = today.with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        // Kept inside the current calendar year so the demo balance is meaningful.
        LocalDate sameYearAnchor = nextMonday.getYear() == today.getYear() ? nextMonday : today;

        leave(byEmail("yasmine.haddad@entreprise.fr"), LeaveType.PAID_LEAVE, today.minusDays(2), today.plusDays(5),
                LeaveStatus.APPROVED, "Vacances");
        leave(sarah, LeaveType.PAID_LEAVE, sameYearAnchor, sameYearAnchor.plusDays(4), LeaveStatus.PENDING, "Congés d'hiver");
        leave(sarah, LeaveType.RTT, today.minusMonths(2), today.minusMonths(2), LeaveStatus.APPROVED, null);
        leave(thomas, LeaveType.PAID_LEAVE, today.minusMonths(3), today.minusMonths(3).plusDays(9), LeaveStatus.APPROVED, "Voyage");
        leave(byEmail("karim.mansour@entreprise.fr"), LeaveType.UNPAID, today.minusMonths(1), today.minusMonths(1).plusDays(2),
                LeaveStatus.REJECTED, "Projet personnel");
        leave(byEmail("julie.moreau@entreprise.fr"), LeaveType.PAID_LEAVE, sameYearAnchor.plusDays(7), sameYearAnchor.plusDays(11),
                LeaveStatus.PENDING, null);
        AppUser admin = userRepository.findByUsernameIgnoreCase("admin").orElseThrow();
        LocalDateTime now = LocalDateTime.now(clock);
        notificationRepository.save(new Notification(admin, "Nouvelle demande de congé de Sarah Benali", "/conges", now.minusDays(1)));
        notificationRepository.save(new Notification(admin, "Nouvelle demande de congé de Julie Moreau", "/conges", now.minusHours(5)));
        AppUser sarahUser = userRepository.findByUsernameIgnoreCase("sarah.benali").orElseThrow();
        notificationRepository.save(new Notification(sarahUser, "Votre RTT a été validée", "/conges", now.minusDays(20)));
        log.info("Comptes de démonstration créés : admin/admin123, sarah.benali/employe123, thomas.martin/employe123");
    }

    private Employee byEmail(String email) {
        return employeeRepository.findAll().stream().filter(e -> e.getEmail().equals(email)).findFirst().orElseThrow();
    }

    private void leave(Employee employee, LeaveType type, LocalDate start, LocalDate end, LeaveStatus status, String reason) {
        if (start.getYear() != end.getYear() || WorkingDays.between(start, end) == 0) {
            return; // keep demo data consistent with the business rules
        }
        LeaveRequest l = new LeaveRequest();
        l.setEmployee(employee);
        l.setType(type);
        l.setStartDate(start);
        l.setEndDate(end);
        l.setWorkingDays(WorkingDays.between(start, end));
        l.setReason(reason);
        l.setStatus(status);
        l.setCreatedAt(LocalDateTime.now(clock).minusDays(10));
        if (status != LeaveStatus.PENDING) {
            l.setDecidedBy("admin");
            l.setDecidedAt(LocalDateTime.now(clock).minusDays(5));
            if (status == LeaveStatus.REJECTED) {
                l.setDecisionComment("Période de recrutement chargée");
            }
        }
        leaveRepository.save(l);
    }

    private void employee(String first, String last, String job, String salary, String hired,
                          EmployeeStatus status, Department department) {
        Employee e = new Employee();
        e.setFirstName(first);
        e.setLastName(last);
        e.setEmail(stripAccents(first + "." + last).toLowerCase() + "@entreprise.fr");
        e.setPhone(String.format("+33 6 12 34 %02d %02d", 10 + sequence, 20 + 3 * sequence++));
        e.setJobTitle(job);
        e.setSalary(salary != null ? new BigDecimal(salary) : null);
        e.setHireDate(LocalDate.parse(hired));
        e.setStatus(status);
        e.setDepartment(department);
        employeeRepository.save(e);
    }

    private static String stripAccents(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
}
