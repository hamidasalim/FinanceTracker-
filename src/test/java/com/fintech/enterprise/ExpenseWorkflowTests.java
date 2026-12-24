package com.fintech.enterprise;

import com.fintech.enterprise.model.*;
import com.fintech.enterprise.repository.DepartmentRepository;
import com.fintech.enterprise.repository.ExpenseRepository;
import com.fintech.enterprise.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Each test runs in a transaction that is rolled back, so no data is left behind. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ExpenseWorkflowTests {

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired DepartmentRepository departments;
    @Autowired ExpenseRepository expenses;

    private Department department;
    private Expense expense;

    @BeforeEach
    void setUp() {
        users.save(new User(null, "test-manager", "x", Role.MANAGER));
        User employee = users.save(new User(null, "test-employee", "x", Role.EMPLOYEE));
        department = departments.save(new Department(null, "Test department", new BigDecimal("1000"), BigDecimal.ZERO));

        expense = new Expense();
        expense.setTitle("Lunch");
        expense.setAmount(new BigDecimal("85.50"));
        expense.setCategory(ExpenseCategory.MEALS);
        expense.setSubmittedBy(employee);
        expense.setDepartment(department);
        expense = expenses.save(expense);
    }

    private void assertSpent(String amount) {
        assertThat(departments.findById(department.getId()).orElseThrow().getSpentAmount()).isEqualByComparingTo(amount);
    }

    @Test
    void signUpIgnoresRequestedRole() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"test-sneaky\",\"password\":\"secret\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isOk());
        assertThat(users.findByUsername("test-sneaky").orElseThrow().getRole()).isEqualTo(Role.EMPLOYEE);
    }

    @Test
    void employeeCannotApproveOrDeny() throws Exception {
        for (String action : new String[]{"approve", "deny"}) {
            mvc.perform(patch("/api/expenses/" + expense.getId() + "/" + action)
                            .with(user("test-employee").roles("EMPLOYEE")))
                    .andExpect(status().isForbidden());
        }
        assertThat(expense.getStatus()).isEqualTo(ExpenseStatus.PENDING);
        assertSpent("0");
    }

    @Test
    void approvalCountsOnceAndDeletingGivesItBack() throws Exception {
        String url = "/api/expenses/" + expense.getId();
        var manager = user("test-manager").roles("MANAGER");

        mvc.perform(patch(url + "/approve").with(manager)).andExpect(status().isOk());
        assertSpent("85.50");

        mvc.perform(patch(url + "/approve").with(manager)).andExpect(status().isBadRequest());
        assertSpent("85.50");

        mvc.perform(delete(url).with(manager)).andExpect(status().isNoContent());
        assertSpent("0");
    }

    @Test
    void denialRecordsLoggedInReviewerAndLeavesBudgetAlone() throws Exception {
        mvc.perform(patch("/api/expenses/" + expense.getId() + "/deny/999999")
                        .with(user("test-manager").roles("MANAGER")))
                .andExpect(status().isOk());
        assertThat(expense.getStatus()).isEqualTo(ExpenseStatus.DENIED);
        assertThat(expense.getReviewedBy().getUsername()).isEqualTo("test-manager");
        assertSpent("0");
    }
}
