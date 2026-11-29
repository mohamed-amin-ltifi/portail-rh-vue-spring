package com.portail.employes.repository;

import com.portail.employes.model.Department;
import com.portail.employes.model.Employee;
import com.portail.employes.model.EmployeeStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class EmployeeRepositoryTest {

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    private Department it;
    private Department rh;

    @BeforeEach
    void setUp() {
        it = departmentRepository.save(new Department("Informatique", null));
        rh = departmentRepository.save(new Department("RH", null));
        departmentRepository.save(new Department("Finance", null));
        save("Sarah", "Benali", "Développeuse", "48000", EmployeeStatus.ACTIVE, it);
        save("Thomas", "Martin", "Architecte", "62000", EmployeeStatus.ON_LEAVE, it);
        save("Camille", "Dubois", "Responsable RH", null, EmployeeStatus.ACTIVE, rh);
    }

    private Employee save(String first, String last, String job, String salary, EmployeeStatus status, Department d) {
        Employee e = new Employee();
        e.setFirstName(first);
        e.setLastName(last);
        e.setEmail(first.toLowerCase() + "@entreprise.fr");
        e.setJobTitle(job);
        e.setSalary(salary != null ? new BigDecimal(salary) : null);
        e.setHireDate(LocalDate.of(2020, 1, 1));
        e.setStatus(status);
        e.setDepartment(d);
        return employeeRepository.saveAndFlush(e);
    }

    private List<String> lastNames(Page<Employee> page) {
        return page.map(Employee::getLastName).getContent();
    }

    @Test
    void search_withoutFiltersReturnsAllSorted() {
        Page<Employee> page = employeeRepository.search(null, null, null, PageRequest.of(0, 10, Sort.by("lastName")));
        assertThat(lastNames(page)).containsExactly("Benali", "Dubois", "Martin");
    }

    @Test
    void search_matchesTextAcrossNameEmailAndJobTitle() {
        PageRequest pr = PageRequest.of(0, 10, Sort.by("lastName"));
        assertThat(lastNames(employeeRepository.search("%mart%", null, null, pr))).containsExactly("Martin");
        assertThat(lastNames(employeeRepository.search("%camille@%", null, null, pr))).containsExactly("Dubois");
        assertThat(lastNames(employeeRepository.search("%architecte%", null, null, pr))).containsExactly("Martin");
    }

    @Test
    void search_combinesDepartmentAndStatusFilters() {
        PageRequest pr = PageRequest.of(0, 10, Sort.by("lastName"));
        assertThat(lastNames(employeeRepository.search(null, it.getId(), null, pr))).containsExactly("Benali", "Martin");
        assertThat(lastNames(employeeRepository.search(null, it.getId(), EmployeeStatus.ACTIVE, pr))).containsExactly("Benali");
    }

    @Test
    void search_paginates() {
        Page<Employee> page = employeeRepository.search(null, null, null, PageRequest.of(1, 2, Sort.by("lastName")));
        assertThat(page.getTotalElements()).isEqualTo(3);
        assertThat(page.getTotalPages()).isEqualTo(2);
        assertThat(lastNames(page)).containsExactly("Martin");
    }

    @Test
    void emailMustBeUnique() {
        assertThatThrownBy(() -> save("Sarah", "Autre", "Dev", null, EmployeeStatus.ACTIVE, null))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void aggregates() {
        assertThat(employeeRepository.averageSalary()).isEqualByComparingTo("55000");
        assertThat(employeeRepository.countByStatus(EmployeeStatus.ACTIVE)).isEqualTo(2);
        assertThat(employeeRepository.countByDepartmentId(it.getId())).isEqualTo(2);
        assertThat(employeeRepository.existsByEmailIgnoreCase("SARAH@entreprise.fr")).isTrue();

        List<Object[]> counts = departmentRepository.countEmployeesByDepartment();
        assertThat(counts).extracting(r -> r[1] + "=" + r[2]).containsExactly("Finance=0", "Informatique=2", "RH=1");
    }
}
