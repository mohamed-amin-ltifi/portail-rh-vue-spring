package com.portail.employes.config;

import com.portail.employes.model.Department;
import com.portail.employes.model.Employee;
import com.portail.employes.model.EmployeeStatus;
import com.portail.employes.repository.DepartmentRepository;
import com.portail.employes.repository.EmployeeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Inserts demo data on first start when the database is empty. Disable with app.seed-data=false. */
@Component
@ConditionalOnProperty(name = "app.seed-data", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private int sequence = 1;

    public DataSeeder(DepartmentRepository departmentRepository, EmployeeRepository employeeRepository) {
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (departmentRepository.count() > 0) {
            return;
        }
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
        log.info("Données de démonstration insérées");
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
        return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
}
