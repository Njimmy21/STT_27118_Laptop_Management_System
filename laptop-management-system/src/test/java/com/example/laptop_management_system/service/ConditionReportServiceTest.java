package com.example.laptop_management_system.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.laptop_management_system.domain.ConditionReport;
import com.example.laptop_management_system.domain.Loan;
import com.example.laptop_management_system.domain.LoanStatus;
import com.example.laptop_management_system.repository.ConditionReportRepository;
import com.example.laptop_management_system.repository.LoanRepository;

@ExtendWith(MockitoExtension.class)
class ConditionReportServiceTest {

    @Mock
    ConditionReportRepository conditionReportRepository;

    @Mock
    LoanRepository loanRepository;

    @InjectMocks
    ConditionReportService service;

    private Loan loan(LoanStatus status) {
        Loan l = new Loan();
        l.setId(UUID.randomUUID());
        l.setStatus(status);
        return l;
    }

    private ConditionReport report(int penalty) {
        ConditionReport r = new ConditionReport();
        r.setIssue("Scratch");
        r.setRemarks("minor");
        r.setPenaltyAmount(penalty);
        return r;
    }

    @Test
    @DisplayName("UT-36 save report: an unknown loan is refused")
    void unknownLoan() {
        UUID id = UUID.randomUUID();
        when(loanRepository.findById(id)).thenReturn(Optional.empty());

        assertEquals("The loan with that id does not exist", service.save(id, report(0)));
    }

    @Test
    @DisplayName("UT-37 save report: only RETURNED loans can have a report")
    void loanNotReturned() {
        Loan l = loan(LoanStatus.ISSUED);
        when(loanRepository.findById(l.getId())).thenReturn(Optional.of(l));

        assertEquals("Condition reports are only for RETURNED loans", service.save(l.getId(), report(0)));
        verify(conditionReportRepository, never()).save(any(ConditionReport.class));
    }

    @Test
    @DisplayName("UT-38 save report: a negative penalty is refused")
    void negativePenalty() {
        Loan l = loan(LoanStatus.RETURNED);
        when(loanRepository.findById(l.getId())).thenReturn(Optional.of(l));

        assertEquals("Penalty amount cannot be negative", service.save(l.getId(), report(-500)));
        verify(conditionReportRepository, never()).save(any(ConditionReport.class));
    }

    @Test
    @DisplayName("UT-39 save report: a valid report is linked to the loan and dated today")
    void validReport() {
        Loan l = loan(LoanStatus.RETURNED);
        when(loanRepository.findById(l.getId())).thenReturn(Optional.of(l));
        ArgumentCaptor<ConditionReport> captor = ArgumentCaptor.forClass(ConditionReport.class);

        String result = service.save(l.getId(), report(50));

        assertEquals("Condition report saved successfully", result);
        verify(conditionReportRepository).save(captor.capture());
        assertEquals(l, captor.getValue().getLoan());
        assertEquals(LocalDate.now(), captor.getValue().getInspectedDate());
        assertNull(captor.getValue().getId());
    }
}