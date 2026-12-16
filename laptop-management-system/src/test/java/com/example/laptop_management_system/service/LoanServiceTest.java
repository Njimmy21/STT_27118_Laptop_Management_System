package com.example.laptop_management_system.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.laptop_management_system.domain.Custodian;
import com.example.laptop_management_system.domain.Laptop;
import com.example.laptop_management_system.domain.LaptopStatus;
import com.example.laptop_management_system.domain.Loan;
import com.example.laptop_management_system.domain.LoanStatus;
import com.example.laptop_management_system.domain.Student;
import com.example.laptop_management_system.repository.ConditionReportRepository;
import com.example.laptop_management_system.repository.LaptopRepository;
import com.example.laptop_management_system.repository.LoanRepository;

@ExtendWith(MockitoExtension.class)
class LoanServiceTest {

    @Mock
    LoanRepository loanRepository;

    @Mock
    ConditionReportRepository conditionReportRepository;

    @Mock
    LaptopRepository laptopRepository;

    @InjectMocks
    LoanService service;

    private Laptop laptop(LaptopStatus status) {
        Laptop l = new Laptop();
        l.setId(UUID.randomUUID());
        l.setAssetTag("LAP-001");
        l.setSerialNumber("SN-001");
        l.setStatus(status);
        return l;
    }

    private Loan loan(Laptop laptop) {
        Loan loan = new Loan();
        loan.setLoanDate(LocalDate.now().plusDays(5));
        loan.setDaysRequested(3);
        Student student = new Student();
        student.setId(UUID.randomUUID());
        Custodian custodian = new Custodian();
        custodian.setId(UUID.randomUUID());
        loan.setStudent(student);
        loan.setCustodian(custodian);
        loan.setLaptop(laptop);
        return loan;
    }

    private Loan existingLoan(LoanStatus status, Laptop laptop) {
        Loan l = new Loan();
        l.setId(UUID.randomUUID());
        l.setStatus(status);
        l.setLaptop(laptop);
        return l;
    }

   

    @Test
    @DisplayName("UT-16 save: missing loan date is refused")
    void saveNoDate() {
        Loan l = loan(laptop(LaptopStatus.AVAILABLE));
        l.setLoanDate(null);
        assertEquals("Loan date is required", service.save(l));
        verify(loanRepository, never()).save(any(Loan.class));
    }

    @Test
    @DisplayName("UT-17 save: missing custodian is refused")
    void saveNoCustodian() {
        Loan l = loan(laptop(LaptopStatus.AVAILABLE));
        l.setCustodian(null);
        assertEquals("Custodian is required", service.save(l));
    }

    @Test
    @DisplayName("UT-18 save: missing student is refused")
    void saveNoStudent() {
        Loan l = loan(laptop(LaptopStatus.AVAILABLE));
        l.setStudent(null);
        assertEquals("Student is required", service.save(l));
    }

    @Test
    @DisplayName("UT-19 save: missing laptop is refused")
    void saveNoLaptop() {
        assertEquals("Laptop is required", service.save(loan(null)));
    }

    @Test
    @DisplayName("UT-20 save: laptop id not in the inventory is refused")
    void saveLaptopNotFound() {
        Laptop lp = laptop(LaptopStatus.AVAILABLE);
        when(laptopRepository.findById(lp.getId())).thenReturn(Optional.empty());
        assertEquals("The laptop with that id does not exist", service.save(loan(lp)));
    }

    @Test
    @DisplayName("UT-21 save: a RETIRED laptop is refused")
    void saveLaptopNotAvailable() {
        Laptop lp = laptop(LaptopStatus.RETIRED);
        when(laptopRepository.findById(lp.getId())).thenReturn(Optional.of(lp));
        assertEquals("That laptop is not available, its status is RETIRED", service.save(loan(lp)));
    }

    @Test
    @DisplayName("UT-22 save: zero days is refused (boundary)")
    void saveDaysBoundary() {
        Laptop lp = laptop(LaptopStatus.AVAILABLE);
        when(laptopRepository.findById(lp.getId())).thenReturn(Optional.of(lp));
        Loan l = loan(lp);
        l.setDaysRequested(0);
        assertEquals("Days requested must be at least 1", service.save(l));
    }

    @Test
    @DisplayName("UT-23 save: a date in the past is refused")
    void savePastDate() {
        Laptop lp = laptop(LaptopStatus.AVAILABLE);
        when(laptopRepository.findById(lp.getId())).thenReturn(Optional.of(lp));
        Loan l = loan(lp);
        l.setLoanDate(LocalDate.now().minusDays(1));
        assertEquals("Loan date cannot be in the past", service.save(l));
    }

    @Test
    @DisplayName("UT-24 save: a laptop already on loan is refused")
    void saveLaptopBusy() {
        Laptop lp = laptop(LaptopStatus.AVAILABLE);
        when(laptopRepository.findById(lp.getId())).thenReturn(Optional.of(lp));
        when(loanRepository.existsBySerialNumberAndStatusIn(eq("SN-001"), any())).thenReturn(true);
        assertEquals("That laptop is already on loan", service.save(loan(lp)));
    }

    @Test
    @DisplayName("UT-25 save: a custodian with a loan on that date is refused")
    void saveCustodianBusy() {
        Laptop lp = laptop(LaptopStatus.AVAILABLE);
        when(laptopRepository.findById(lp.getId())).thenReturn(Optional.of(lp));
        when(loanRepository.existsByCustodianIdAndLoanDateAndStatusNot(any(), any(), any())).thenReturn(true);
        assertEquals("Custodian already has a loan on that date", service.save(loan(lp)));
    }

    @Test
    @DisplayName("UT-26 save: a valid loan is stored as REQUESTED with the laptop serial copied")
    void saveOk() {
        Laptop lp = laptop(LaptopStatus.AVAILABLE);
        when(laptopRepository.findById(lp.getId())).thenReturn(Optional.of(lp));
        ArgumentCaptor<Loan> captor = ArgumentCaptor.forClass(Loan.class);

        String result = service.save(loan(lp));

        assertEquals("Loan saved successfully", result);
        verify(loanRepository).save(captor.capture());
        assertEquals(LoanStatus.REQUESTED, captor.getValue().getStatus());
        assertEquals("SN-001", captor.getValue().getSerialNumber());
    }


    @Test
    @DisplayName("UT-27 delete: an ISSUED loan cannot be deleted")
    void deleteIssued() {
        Loan l = existingLoan(LoanStatus.ISSUED, null);
        when(loanRepository.findById(l.getId())).thenReturn(Optional.of(l));

        String result = service.delete(l.getId());

        assertTrue(result.startsWith("Cannot delete"));
        verify(loanRepository, never()).deleteById(any());
    }

    @Test
    @DisplayName("UT-28 delete: a loan with condition reports cannot be deleted")
    void deleteWithReports() {
        Loan l = existingLoan(LoanStatus.RETURNED, null);
        when(loanRepository.findById(l.getId())).thenReturn(Optional.of(l));
        when(conditionReportRepository.existsByLoan(l)).thenReturn(true);

        assertEquals("That loan has condition reports, delete them first", service.delete(l.getId()));
        verify(loanRepository, never()).deleteById(any());
    }

    @Test
    @DisplayName("UT-29 delete: a RETURNED loan without reports is deleted")
    void deleteOk() {
        Loan l = existingLoan(LoanStatus.RETURNED, null);
        when(loanRepository.findById(l.getId())).thenReturn(Optional.of(l));

        assertEquals("Loan deleted successfully", service.delete(l.getId()));
        verify(loanRepository).deleteById(l.getId());
    }

    

    @Test
    @DisplayName("UT-30 updateStatus: RETURNED to ISSUED is refused")
    void statusInvalid() {
        Loan l = existingLoan(LoanStatus.RETURNED, null);
        when(loanRepository.findById(l.getId())).thenReturn(Optional.of(l));

        assertEquals("Cannot change status from RETURNED to ISSUED",
                service.updateStatus(l.getId(), LoanStatus.ISSUED));
    }

    @Test
    @DisplayName("UT-31 updateStatus: issuing a loan makes the laptop ASSIGNED")
    void issueAssignsLaptop() {
        Laptop lp = laptop(LaptopStatus.AVAILABLE);
        Loan l = existingLoan(LoanStatus.REQUESTED, lp);
        when(loanRepository.findById(l.getId())).thenReturn(Optional.of(l));

        assertEquals("Loan status updated successfully", service.updateStatus(l.getId(), LoanStatus.ISSUED));

        assertEquals(LaptopStatus.ASSIGNED, lp.getStatus());
        assertEquals(LoanStatus.ISSUED, l.getStatus());
        verify(laptopRepository).save(lp);
    }

    @Test
    @DisplayName("UT-32 updateStatus: issuing is refused when the laptop is not AVAILABLE")
    void issueWithUnavailableLaptop() {
        Laptop lp = laptop(LaptopStatus.UNDER_REPAIR);
        Loan l = existingLoan(LoanStatus.REQUESTED, lp);
        when(loanRepository.findById(l.getId())).thenReturn(Optional.of(l));

        assertEquals("Cannot issue: the laptop status is UNDER_REPAIR",
                service.updateStatus(l.getId(), LoanStatus.ISSUED));

        assertEquals(LoanStatus.REQUESTED, l.getStatus());
    }

    @Test
    @DisplayName("UT-33 updateStatus: returning a loan makes the laptop AVAILABLE again")
    void returnFreesLaptop() {
        Laptop lp = laptop(LaptopStatus.ASSIGNED);
        Loan l = existingLoan(LoanStatus.ISSUED, lp);
        when(loanRepository.findById(l.getId())).thenReturn(Optional.of(l));

        service.updateStatus(l.getId(), LoanStatus.RETURNED);

        assertEquals(LaptopStatus.AVAILABLE, lp.getStatus());
        assertEquals(LoanStatus.RETURNED, l.getStatus());
    }

    @Test
    @DisplayName("UT-34 updateStatus: refusing a REQUESTED loan leaves the laptop untouched")
    void refuseRequestedLeavesLaptop() {
        Laptop lp = laptop(LaptopStatus.AVAILABLE);
        Loan l = existingLoan(LoanStatus.REQUESTED, lp);
        when(loanRepository.findById(l.getId())).thenReturn(Optional.of(l));

        service.updateStatus(l.getId(), LoanStatus.REFUSED);

        assertEquals(LaptopStatus.AVAILABLE, lp.getStatus());
        verify(laptopRepository, never()).save(any(Laptop.class));
    }

    @Test
    @DisplayName("UT-35 cancelDay: laptops of the cancelled ISSUED loans become AVAILABLE")
    void cancelDayFreesLaptops() {
        Laptop lp = laptop(LaptopStatus.ASSIGNED);
        Loan l = existingLoan(LoanStatus.ISSUED, lp);
        UUID custodianId = UUID.randomUUID();
        LocalDate date = LocalDate.now().plusDays(10);
        when(loanRepository.findByCustodianIdAndLoanDateAndStatus(custodianId, date, LoanStatus.ISSUED))
                .thenReturn(List.of(l));
        when(loanRepository.cancelLoansOfDay(custodianId, date, LoanStatus.REFUSED, LoanStatus.RETURNED))
                .thenReturn(1);

        assertEquals("1 loans cancelled", service.cancelDay(custodianId, date));

        assertEquals(LaptopStatus.AVAILABLE, lp.getStatus());
    }
}